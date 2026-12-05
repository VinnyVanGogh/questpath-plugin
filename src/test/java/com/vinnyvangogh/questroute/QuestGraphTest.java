package com.vinnyvangogh.questroute;

import com.google.gson.Gson;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The wire contract for the bundled quest graph, and the version gate that
 * keeps a shape this build does not understand from being parsed as if it
 * did.
 */
public class QuestGraphTest
{
	private static final Gson GSON = new Gson();

	@Test
	public void parsesAnItemsObtainSources()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":4,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\","
			+ "\"items\":[{\"name\":\"Pot\",\"sources\":[\"Shop: Leenz's General Supplies (1 Coins)\","
			+ "\"Shop: Little Munty's Little Shop (1 Coins)\"]}]}]}", QuestGraph.class);

		List<String> sources = graph.quests().get(0).items().get(0).sources();
		assertEquals(2, sources.size());
		assertEquals("Shop: Leenz's General Supplies (1 Coins)", sources.get(0));
	}

	/**
	 * An item line with no sources key at all -- an older export, or an item
	 * questpath knows no source for -- must parse to an empty list, never
	 * null, so the panel can render "no tooltip" without a null check at
	 * every call site.
	 */
	@Test
	public void anItemWithNoSourcesKeyParsesToAnEmptyList()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":4,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\","
			+ "\"items\":[{\"name\":\"Rope\"}]}]}", QuestGraph.class);

		assertTrue(graph.quests().get(0).items().get(0).sources().isEmpty());
	}

	/**
	 * The item id the overlays draw the game's own sprite from.
	 *
	 * Sent by questpath rather than searched for by name in the client,
	 * because the name alone is ambiguous: "Bucket" matches a Meiyerditch
	 * bucket and an animation-only bucket as readily as the real one, and
	 * questpath's catalogue has already settled which is meant.
	 */
	@Test
	public void parsesAnItemsGameItemId()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":4,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\","
			+ "\"items\":[{\"name\":\"Bucket\",\"item_id\":1925}]}]}", QuestGraph.class);

		assertEquals(1925, graph.quests().get(0).items().get(0).itemId());
	}

	/**
	 * An item questpath could not identify carries no id, and must arrive as
	 * 0 rather than as some other item.
	 *
	 * Zero is the "draw nothing" signal every icon caller checks. It is not
	 * item 0, which is a real item -- which is exactly why questpath omits
	 * the field instead of sending a zero, and why nothing downstream may
	 * treat 0 as an id to look up.
	 */
	@Test
	public void anItemWithNoIdParsesToZeroSoNothingIsDrawn()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":4,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\","
			+ "\"items\":[{\"name\":\"Rope\"}]}]}", QuestGraph.class);

		assertEquals(0, graph.quests().get(0).items().get(0).itemId());
	}

	/**
	 * Pins the bump: a graph shape change must raise the version, and this
	 * constant is what load() refuses a mismatch against. A regression here
	 * would silently start parsing an old bundle's missing field as an
	 * absence rather than refusing the bundle outright -- 2 added
	 * Item.sources(), 3 added Item.itemId(), 4 added Item.unresolved(),
	 * 5 added boosts(), 6 added prerequisites_started_only, 7 added shops
	 * and Item.shop_names, 8 added Quest.start_x/start_y.
	 *
	 * <p>5, 6, 7 and 8 are the four that most need refusing rather than
	 * tolerating, and for the same reason: each carries information whose
	 * *absence* reads as a confident answer rather than as a gap. A
	 * requirement's boostable flag permits a boost and never says how large
	 * one can be, so a bundle without the boost table cannot tell a
	 * one-level shortfall from a fifty-level one. A bundle without
	 * prerequisites_started_only cannot tell "needs Desert Treasure I
	 * finished" from "needs it merely begun", so it demands completion of a
	 * quest that only has to be started, and blocks something the account
	 * can genuinely do. A bundle without shops and shop_names would parse an
	 * item's outstanding shops as "cannot be bought anywhere" rather than
	 * "this build does not carry that field yet" -- and the first of those
	 * is exactly the wrong answer to feed a shortest-path button. A bundle
	 * without start_x/start_y has nothing for {@link QuestGraph.Quest#hasStart()}
	 * to read but absence either way, which happens to degrade safely here --
	 * the arrival prompt simply never fires -- but only because {@code
	 * hasStart()} exists to be checked at all; refusing the version outright
	 * is what stops a future field from being added the same way and quietly
	 * misread.
	 */
	@Test
	public void supportedVersionWasBumpedForItemNotes()
	{
		// 9 added shop reachability and monster drop locations. Both are the
		// same kind of hazard the comment above describes: a bundle without
		// reachability parses every shop as open, which is precisely the
		// wrong answer to hand a shortest-path button -- it is how the
		// Fishing Guild Shop was offered to an account nine levels short of
		// entering.
		//
		// 10 adds group_name and alternatives. 337 item rows carried no id at
		// all, because the wiki states them as a category -- "A light
		// source", "Any pickaxe" -- and a category is not a catalogue row.
		// They travelled as unresolved, which the panel renders as "can't
		// look up", for things a Grand Exchange plainly sells. A bundle
		// without these fields parses such a line as one nothing is known
		// about, when in fact questpath knows exactly which items satisfy it
		// and which of them the account can use -- the same shape of wrong
		// answer as an unreachable shop read as open.
		// 11 adds Item.notes. Nearly half the wiki's requirement lines carry a
		// parenthetical and the bundle dropped all of them, so a caveat that
		// changes what the player buys reached them as nothing at all. The
		// case that surfaced it: The Knight's Sword asks for "2 or 4 iron bars
		// (4 if you want your own blurite sword)", the bundle said two, and an
		// ironman who wanted the second sword bought two. Read as absent, this
		// field says "this item has no caveats" -- a confident claim rather
		// than a gap, which is the test for whether a bump is needed.
		//
		// 12 adds diary_tasks. A bundle missing the key entirely reads every
		// diary task as nonexistent rather than as "this build predates diary
		// routing" -- the same confident-wrong-answer shape as every bump
		// above, which is why QuestGraph#parse refuses a v12 document with no
		// diary_tasks key at all rather than defaulting it to an empty list.
		assertEquals(12, QuestGraph.SUPPORTED_VERSION);
	}

	/**
	 * A wiki line the catalogue could not place arrives marked, with the
	 * wiki's own words as its name and no id.
	 *
	 * 354 of the wiki's 1,301 item lines are like this, and every one of them
	 * used to be dropped from the bundle without trace -- so a quest whose
	 * wiki page lists five items presented four and called it the list. "Any
	 * fruit blast excluding a premade fr' blast" is one of them: the item
	 * exists, the catalogue holds it as 2084, and the phrasing defeats the
	 * resolver.
	 */
	@Test
	public void anUnresolvedLineArrivesMarkedAndWithoutAnId()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":4,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\","
			+ "\"items\":[{\"name\":\"Any fruit blast excluding a premade fr' blast\","
			+ "\"unresolved\":true}]}]}", QuestGraph.class);

		QuestGraph.Item item = graph.quests().get(0).items().get(0);
		assertTrue(item.unresolved());
		assertEquals(0, item.itemId());
		assertEquals("Any fruit blast excluding a premade fr' blast", item.name());
	}

	/** An ordinary item is not marked unresolved. */
	@Test
	public void aResolvedLineIsNotMarked()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":4,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\","
			+ "\"items\":[{\"name\":\"Ashes\",\"item_id\":592}]}]}", QuestGraph.class);

		assertFalse(graph.quests().get(0).items().get(0).unresolved());
	}

	/**
	 * The top-level shop table version 7 introduced: a name to match against
	 * an item's shop_names and a tile a pathfinder can actually walk to.
	 */
	@Test
	public void parsesTheShopTable()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":7,\"quests\":[],"
			+ "\"shops\":[{\"name\":\"Tynan's Fishing Supplies\",\"x\":3053,\"y\":3237,\"town\":\"Catherby\"}]}",
			QuestGraph.class);

		QuestGraph.Shop shop = graph.shops().get(0);
		assertEquals("Tynan's Fishing Supplies", shop.name());
		assertEquals(3053, shop.x());
		assertEquals(3237, shop.y());
		assertEquals("Catherby", shop.town());
		assertEquals(0, shop.plane());
	}

	/** A graph with no shops key at all -- an older export -- parses to an empty list, never null. */
	@Test
	public void aGraphWithNoShopsKeyParsesToAnEmptyList()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":7,\"quests\":[]}", QuestGraph.class);

		assertTrue(graph.shops().isEmpty());
	}

	/**
	 * An item's shop_names names shops in the graph's own shop table by exact
	 * string, which {@link QuestGraph#shop} resolves back to a tile.
	 */
	@Test
	public void anItemsShopNamesResolveAgainstTheShopTable()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":7,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\","
			+ "\"items\":[{\"name\":\"Bucket\",\"shop_names\":[\"Tynan's Fishing Supplies\"]}]}],"
			+ "\"shops\":[{\"name\":\"Tynan's Fishing Supplies\",\"x\":3053,\"y\":3237,\"town\":\"Catherby\"}]}",
			QuestGraph.class);

		List<String> shopNames = graph.quests().get(0).items().get(0).shopNames();
		assertEquals(1, shopNames.size());
		QuestGraph.Shop shop = graph.shop(shopNames.get(0));
		assertEquals(3053, shop.x());
		assertEquals(3237, shop.y());
	}

	/** An item with no shop_names key parses to an empty list, never null. */
	@Test
	public void anItemWithNoShopNamesKeyParsesToAnEmptyList()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":7,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\","
			+ "\"items\":[{\"name\":\"Rope\"}]}]}", QuestGraph.class);

		assertTrue(graph.quests().get(0).items().get(0).shopNames().isEmpty());
	}

	/** A shop name the graph does not carry resolves to null, never a fabricated tile. */
	@Test
	public void anUnknownShopNameResolvesToNull()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":7,\"quests\":[]}", QuestGraph.class);

		assertNull(graph.shop("Nobody's Shop"));
	}

	/**
	 * The quest start point version 8 introduced: where the quest begins,
	 * not any per-step location -- see {@link QuestGraph#SUPPORTED_VERSION}'s
	 * own doc for why that distinction matters.
	 */
	@Test
	public void parsesAQuestsStartPoint()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":8,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\","
			+ "\"start_x\":3208,\"start_y\":3214}]}", QuestGraph.class);

		QuestGraph.Quest quest = graph.quests().get(0);
		assertTrue(quest.hasStart());
		assertEquals(3208, quest.startX());
		assertEquals(3214, quest.startY());
	}

	/**
	 * A quest with neither start_x nor start_y -- 13 of 218 in the real
	 * bundle -- must report hasStart() false rather than a fabricated (0, 0),
	 * which is itself a real, walkable tile.
	 */
	@Test
	public void aQuestWithNoStartKeysReportsNoStart()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":8,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\"}]}",
			QuestGraph.class);

		QuestGraph.Quest quest = graph.quests().get(0);
		assertFalse(quest.hasStart());
	}

	/** One quest by its exact name, the lookup the arrival trigger reads from. */
	@Test
	public void resolvesAQuestByExactName()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":8,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"Cook's Assistant\","
			+ "\"start_x\":3208,\"start_y\":3214}]}", QuestGraph.class);

		QuestGraph.Quest quest = graph.byName("Cook's Assistant");
		assertEquals(3208, quest.startX());
	}

	/** A quest name the graph does not carry resolves to null, never a fabricated quest. */
	@Test
	public void anUnknownQuestNameResolvesToNull()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":8,\"quests\":[]}", QuestGraph.class);

		assertNull(graph.byName("Nobody's Quest"));
	}

	// ------------------------------------------------------------------
	// parse() -- the shared validation load() and QuestGraphFetcher both
	// hold a document to, regardless of whether it came from the jar or the
	// network. See docs/agent-briefs/03-self-updating-bundle.md.

	/** A well-formed, correctly-versioned document parses cleanly. */
	@Test
	public void parseAcceptsAWellFormedGraph() throws java.io.IOException
	{
		QuestGraph graph = QuestGraph.parse(GSON, new java.io.StringReader(
			"{\"version\":12,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\"}],\"diary_tasks\":[]}"));

		assertEquals(1, graph.quests().size());
	}

	/**
	 * A graph newer than this build understands is refused, not parsed
	 * leniently -- the exact hazard {@link #SUPPORTED_VERSION} exists to
	 * name. The message says which direction the mismatch is in, because
	 * that is the difference between "update the plugin" and "the server is
	 * behind".
	 */
	@Test
	public void parseRefusesAVersionNewerThanThisBuildUnderstands()
	{
		try
		{
			QuestGraph.parse(GSON, new java.io.StringReader(
				"{\"version\":99,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\"}]}"));
			org.junit.Assert.fail("expected an IOException for a too-new version");
		}
		catch (java.io.IOException e)
		{
			assertTrue(e.getMessage().contains("99"));
			assertTrue(e.getMessage().toLowerCase().contains("update the plugin"));
		}
	}

	/**
	 * A graph older than this build expects is refused just the same as a
	 * newer one -- a served graph one version behind is exactly as
	 * unreadable as a bundle one version behind, and a plugin fetching from
	 * a questpath instance that has not been re-exported since a shape
	 * change must not silently trust it.
	 */
	@Test
	public void parseRefusesAVersionOlderThanThisBuildExpects()
	{
		try
		{
			QuestGraph.parse(GSON, new java.io.StringReader(
				"{\"version\":8,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\"}]}"));
			org.junit.Assert.fail("expected an IOException for a too-old version");
		}
		catch (java.io.IOException e)
		{
			assertTrue(e.getMessage().contains("8"));
			assertTrue(e.getMessage().toLowerCase().contains("older"));
		}
	}

	/** A document with no quests at all is refused, the same as a missing bundle. */
	@Test
	public void parseRefusesAGraphWithNoQuests()
	{
		try
		{
			QuestGraph.parse(GSON, new java.io.StringReader("{\"version\":12,\"quests\":[]}"));
			org.junit.Assert.fail("expected an IOException for an empty graph");
		}
		catch (java.io.IOException e)
		{
			assertTrue(e.getMessage().contains("no quests"));
		}
	}

	/** Malformed JSON is refused with a message, never a null pointer downstream. */
	@Test
	public void parseRefusesMalformedJson()
	{
		try
		{
			QuestGraph.parse(GSON, new java.io.StringReader("{not json"));
			org.junit.Assert.fail("expected an IOException for malformed JSON");
		}
		catch (java.io.IOException e)
		{
			assertTrue(e.getMessage().contains("did not parse"));
		}
	}

	/**
	 * A note travels verbatim and is not parsed into anything.
	 *
	 * <p>These carry the wiki's own words -- "4 if you want your own blurite
	 * sword" -- and the moment something tries to read a number out of one,
	 * this project is back to guessing at prose. The flags that ARE modelled
	 * (optional, obtainable) are separate and stay separate.
	 */
	@Test
	public void itemNotesArriveVerbatim()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":11,\"quests\":[{\"id\":1,"
			+ "\"slug\":\"a\",\"name\":\"A\",\"items\":[{\"name\":\"Iron bar\","
			+ "\"item_id\":2351,\"quantity\":2,"
			+ "\"notes\":[\"4 if you want your own blurite sword\"]}]}]}",
			QuestGraph.class);

		QuestGraph.Item item = graph.quests().get(0).items().get(0);
		assertEquals(List.of("4 if you want your own blurite sword"), item.notes());
		assertEquals(2, item.quantity());
	}

	/** An item with no parenthetical has no notes, and that is not a null. */
	@Test
	public void anItemWithoutNotesYieldsAnEmptyList()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":11,\"quests\":[{\"id\":1,"
			+ "\"slug\":\"a\",\"name\":\"A\",\"items\":[{\"name\":\"Rope\"}]}]}",
			QuestGraph.class);

		assertTrue(graph.quests().get(0).items().get(0).notes().isEmpty());
	}

	// ------------------------------------------------------------------
	// diary_tasks -- version 12.

	/**
	 * A v12 document with no {@code diary_tasks} key at all is refused, the
	 * same as a missing shops or boosts table before it -- see {@link
	 * QuestGraph#SUPPORTED_VERSION}'s own doc. A present, empty array is a
	 * different, honest fact and must not be confused with this.
	 */
	@Test
	public void parseRefusesAV12GraphWithNoDiaryTasksKey()
	{
		try
		{
			QuestGraph.parse(GSON, new java.io.StringReader(
				"{\"version\":12,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\"}]}"));
			org.junit.Assert.fail("expected an IOException for a v12 graph missing diary_tasks");
		}
		catch (java.io.IOException e)
		{
			assertTrue(e.getMessage().contains("diary_tasks"));
		}
	}

	/** A present, empty diary_tasks array is a real, honest answer and parses cleanly. */
	@Test
	public void parseAcceptsAV12GraphWithAnEmptyDiaryTasksArray() throws java.io.IOException
	{
		QuestGraph graph = QuestGraph.parse(GSON, new java.io.StringReader(
			"{\"version\":12,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\"}],\"diary_tasks\":[]}"));

		assertTrue(graph.diaryTasks().isEmpty());
	}

	/**
	 * A diary task's identity and content, including a location candidate
	 * with its coordinates and source page.
	 */
	@Test
	public void parsesADiaryTaskWithALocation()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":12,\"quests\":[],\"diary_tasks\":["
			+ "{\"tier_id\":7,\"ordinal\":3,\"diary\":\"Ardougne\",\"tier\":\"Easy\","
			+ "\"text\":\"Enter the Fishing Guild.\",\"locations\":["
			+ "{\"page_name\":\"Fishing Guild\",\"x\":2611,\"y\":3392,\"plane\":0}]}]}",
			QuestGraph.class);

		QuestGraph.DiaryTask task = graph.diaryTasks().get(0);
		assertEquals(7L, task.tierId());
		assertEquals(3, task.ordinal());
		assertEquals("Ardougne", task.diary());
		assertEquals("Easy", task.tier());
		assertEquals("Enter the Fishing Guild.", task.text());
		assertEquals(1, task.locations().size());
		QuestGraph.Location location = task.locations().get(0);
		assertEquals("Fishing Guild", location.pageName());
		assertEquals(2611, location.x());
		assertEquals(3392, location.y());
		assertEquals(0, location.plane());
	}

	/**
	 * A task with no {@code locations} key parses to an empty list, never
	 * null -- 206 of 492 real tasks have no location row, and that must be a
	 * real, checked "location unknown" rather than a gap that crashes the
	 * first caller to iterate it.
	 */
	@Test
	public void aDiaryTaskWithNoLocationsKeyParsesToAnEmptyList()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":12,\"quests\":[],\"diary_tasks\":["
			+ "{\"tier_id\":7,\"ordinal\":3,\"diary\":\"Ardougne\",\"tier\":\"Easy\","
			+ "\"text\":\"Enter the Fishing Guild.\"}]}",
			QuestGraph.class);

		assertTrue(graph.diaryTasks().get(0).locations().isEmpty());
	}

	/** A graph with no diary_tasks key at all -- via plain fromJson -- parses the accessor to an empty list. */
	@Test
	public void aGraphWithNoDiaryTasksKeyAccessorIsAnEmptyList()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":12,\"quests\":[]}", QuestGraph.class);

		assertTrue(graph.diaryTasks().isEmpty());
	}

	@Test
	public void parsesVersion13AndRecommendedItems() throws Exception
	{
		String json = "{\"version\":13,\"quests\":[{\"id\":1,\"slug\":\"test\",\"name\":\"Test Quest\","
			+ "\"items\":[{\"name\":\"Spade\",\"item_id\":952}],"
			+ "\"recommended_items\":[{\"name\":\"Camelot teleport\",\"item_id\":8010,\"quantity\":2}]}],"
			+ "\"diary_tasks\":[]}";

		QuestGraph graph = QuestGraph.parse(GSON, new java.io.StringReader(json));
		assertEquals(13, graph.version());
		QuestGraph.Quest quest = graph.quests().get(0);
		assertEquals(1, quest.items().size());
		assertEquals("Spade", quest.items().get(0).name());
		assertEquals(1, quest.recommendedItems().size());
		assertEquals("Camelot teleport", quest.recommendedItems().get(0).name());
		assertEquals(8010, quest.recommendedItems().get(0).itemId());
		assertEquals(2, quest.recommendedItems().get(0).quantity());
	}

	@Test
	public void recommendedItemsAccessorReturnsEmptyListWhenOmitted()
	{
		QuestGraph graph = GSON.fromJson("{\"version\":12,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\"}]}",
			QuestGraph.class);
		assertNotNull(graph.quests().get(0).recommendedItems());
		assertTrue(graph.quests().get(0).recommendedItems().isEmpty());
	}

	/**
	 * 13 is the one version read beyond {@link QuestGraph#SUPPORTED_VERSION},
	 * and the only one that may be: it adds recommended_items and nothing
	 * else, and a v12 graph's lack of them is reported as "cannot say"
	 * through {@code QuestItems#graphCarriesRecommended} rather than read as
	 * "nothing recommended". 14 is read too: it only adds the optional
	 * recipe, facility and drop-gate tables (see MakeChainTest). A 15 must
	 * be refused until this build knows what it adds -- see the version doc
	 * on SUPPORTED_VERSION for why every other bump has been a refusal
	 * rather than a tolerance.
	 */
	@Test
	public void maxVersionIsFourteenAndFifteenIsRefused()
	{
		assertEquals(14, QuestGraph.MAX_VERSION);
		try
		{
			QuestGraph.parse(GSON, new java.io.StringReader(
				"{\"version\":15,\"quests\":[{\"id\":1,\"slug\":\"a\",\"name\":\"A\"}],\"diary_tasks\":[]}"));
			org.junit.Assert.fail("expected an IOException for version 15");
		}
		catch (java.io.IOException e)
		{
			assertTrue(e.getMessage().contains("15"));
			assertTrue(e.getMessage().contains("14"));
			assertTrue(e.getMessage().toLowerCase().contains("update the plugin"));
		}
	}
}
