package com.vinnyvangogh.questroute;

import com.google.gson.Gson;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The last-seen bank: remembered per profile, and what the ground arrow and
 * the needs lists conclude from it before the bank is opened.
 */
public class BankStoreTest
{
	private static final Gson GSON = new Gson();

	/** A config backed by a map keyed by profile, so isolation is real. */
	private static final class FakeConfig implements BankStore.ProfileConfig
	{
		final Map<String, Map<String, String>> byProfile = new HashMap<>();
		String profile = "alice";

		@Override
		public String profileKey()
		{
			return profile;
		}

		@Override
		public String read(String key)
		{
			Map<String, String> values = byProfile.get(profile);
			return values == null ? null : values.get(key);
		}

		@Override
		public void write(String key, String value)
		{
			byProfile.computeIfAbsent(profile, p -> new HashMap<>()).put(key, value);
		}
	}

	private static QuestItems.Total anyNeed() throws Exception
	{
		QuestItems probe = itemsFor(Collections.emptyMap(), true);
		for (QuestItems.Total total : probe.totals())
		{
			if (total.itemId() > 0 && total.required() > 0)
			{
				return total;
			}
		}
		throw new AssertionError("bundled graph has no item need");
	}

	private static QuestItems itemsFor(Map<String, Long> held, boolean bankSeen) throws Exception
	{
		PlayerState account = new PlayerState(new HashMap<>(), new HashMap<>(), new HashSet<String>(),
			Collections.emptyList());
		return QuestItems.of(QuestGraph.load(GSON), account, held, bankSeen);
	}

	private static QuestItems.Total find(QuestItems items, int itemId)
	{
		for (QuestItems.Total total : items.totals())
		{
			if (total.itemId() == itemId)
			{
				return total;
			}
		}
		return null;
	}

	/** Loads the saved bank into a fresh session and judges the need against it. */
	private static QuestItems judge(BankStore store, QuestItems.Total need) throws Exception
	{
		OwnedItems owned = new OwnedItems();
		store.load(owned, id -> id == need.itemId() ? need.name() : "other");
		return itemsFor(owned.heldByName(), owned.bankSeen());
	}

	private static void save(FakeConfig config, Map<Integer, Long> counts)
	{
		config.write(BankStore.KEY, BankStore.encode(GSON, counts, 1000L));
	}

	@Test
	public void savedBankBeforeItIsOpenedMeansNoArrow() throws Exception
	{
		QuestItems.Total need = anyNeed();
		FakeConfig config = new FakeConfig();
		save(config, Collections.singletonMap(need.itemId(), need.required() + 4L));

		QuestItems items = judge(new BankStore(GSON, config), need);

		assertTrue(GroundItemOverlay.holdingsKnown(items));
		assertTrue("in the saved bank, so covered", find(items, need.itemId()).covered());
	}

	@Test
	public void voiceStaysQuietUntilABankIsKnown() throws Exception
	{
		QuestItems unseen = itemsFor(Collections.<String, Long>emptyMap(), false);
		QuestItems seen = itemsFor(Collections.<String, Long>emptyMap(), true);

		assertFalse("no bank seen: no 'nearby' line", QuestRoutePlugin.shouldAnnounceFloorItems(unseen, true, true));
		assertFalse(QuestRoutePlugin.shouldAnnounceFloorItems(null, true, true));
		assertTrue(QuestRoutePlugin.shouldAnnounceFloorItems(seen, true, true));
		assertFalse("voice off", QuestRoutePlugin.shouldAnnounceFloorItems(seen, false, true));
		assertFalse("floor items off", QuestRoutePlugin.shouldAnnounceFloorItems(seen, true, false));
	}

	@Test
	public void itemMissingFromBankAndInventoryGetsAnArrow() throws Exception
	{
		QuestItems.Total need = anyNeed();
		FakeConfig config = new FakeConfig();
		save(config, Collections.<Integer, Long>emptyMap());

		QuestItems items = judge(new BankStore(GSON, config), need);

		assertTrue(GroundItemOverlay.holdingsKnown(items));
		assertFalse(find(items, need.itemId()).covered());
	}

	@Test
	public void noBankEverSeenMeansUnknownNotZero() throws Exception
	{
		QuestItems.Total need = anyNeed();

		QuestItems items = judge(new BankStore(GSON, new FakeConfig()), need);

		assertFalse("no arrow", GroundItemOverlay.holdingsKnown(items));
		assertFalse("the 'open your bank once' hint shows", items.bankSeen());
	}

	@Test
	public void eachProfileReadsOnlyItsOwnBank() throws Exception
	{
		QuestItems.Total need = anyNeed();
		FakeConfig config = new FakeConfig();
		save(config, Collections.singletonMap(need.itemId(), need.required() + 1L));

		config.profile = "bob";
		QuestItems bobs = judge(new BankStore(GSON, config), need);
		assertFalse(GroundItemOverlay.holdingsKnown(bobs));

		config.profile = "alice";
		QuestItems alices = judge(new BankStore(GSON, config), need);
		assertTrue(find(alices, need.itemId()).covered());
	}

	@Test
	public void unreadableSavedDataCountsAsNeverSeen() throws Exception
	{
		QuestItems.Total need = anyNeed();
		for (String bad : new String[] {"not json", "{\"at\":1000,\"counts\":{\"x\":3}}",
			"{\"at\":0,\"counts\":{}}", "{\"counts\":{\"5\":null},\"at\":5}", "[]"})
		{
			FakeConfig config = new FakeConfig();
			config.write(BankStore.KEY, bad);
			assertFalse(bad, GroundItemOverlay.holdingsKnown(judge(new BankStore(GSON, config), need)));
		}
	}

	@Test
	public void aRealBankOpenReplacesTheRestoredOne()
	{
		FakeConfig config = new FakeConfig();
		save(config, Collections.singletonMap(7, 5L));
		OwnedItems owned = new OwnedItems();
		new BankStore(GSON, config).load(owned, id -> "thing");
		assertEquals(Long.valueOf(5), owned.bankCounts().get(7));

		owned.restoreBank(Collections.singletonMap(9, 1L), id -> "late");
		assertNull("a bank already present is not overwritten by a restore", owned.bankCounts().get(9));
	}

	@Test
	public void flushWritesOnlyWhenChangedAndOnlyWithABank()
	{
		FakeConfig config = new FakeConfig();
		BankStore store = new BankStore(GSON, config);
		OwnedItems owned = new OwnedItems();

		store.markDirty();
		store.flush(owned, 5L);
		assertNull("no bank seen, nothing to save", config.read(BankStore.KEY));

		owned.restoreBank(Collections.singletonMap(3, 2L), id -> "x");
		store.markDirty();
		store.flush(owned, 5L);
		assertNotNull(config.read(BankStore.KEY));
		assertEquals(Long.valueOf(2), BankStore.decode(GSON, config.read(BankStore.KEY)).get(3));
	}
}
