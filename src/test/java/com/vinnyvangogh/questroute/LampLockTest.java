package com.vinnyvangogh.questroute;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A skill the game will not accept yet is never suggested for a lamp. */
public class LampLockTest
{
	private static final List<String> SKILLS =
		Arrays.asList("herblore", "runecraft", "sailing", "construction", "mining");

	private static PlayerState account(long constructionXp, String... quests)
	{
		Map<String, Long> xp = new HashMap<>();
		xp.put("construction", constructionXp);
		Set<String> done = new HashSet<>(Arrays.asList(quests));
		return new PlayerState(new HashMap<>(), xp, done, Collections.emptyList());
	}

	private static Map<String, LampVerdict> advise(PlayerState account) throws Exception
	{
		Lamp lamp = LampCatalogue.load(new Gson()).forItem(2528, "Lamp");
		Map<String, LampVerdict> out = new HashMap<>();
		for (LampVerdict v : LampAdvisor.advise(lamp, account, SKILLS, new LampAdvisor.Inputs()))
		{
			out.put(v.skill(), v);
		}
		return out;
	}

	@Test
	public void lockedSkillsAreBlockedUnrankedAndSayWhy() throws Exception
	{
		PlayerState a = account(0);
		Map<String, LampVerdict> v = advise(a.withLocked(LampAdvisor.locks(a, 0, true)));
		Map<String, String> why = new HashMap<>();
		why.put("herblore", "needs Druidic Ritual");
		why.put("runecraft", "needs Rune Mysteries");
		why.put("sailing", "needs Pandemonium");
		why.put("construction", "needs a player-owned house");
		why.forEach((skill, reason) ->
		{
			assertEquals(skill, LampVerdict.State.BLOCKED, v.get(skill).state());
			assertEquals(skill, 0, v.get(skill).rank());
			assertEquals(skill, reason, v.get(skill).reason());
		});
		assertEquals("the only open skill takes first place", 1, v.get("mining").rank());
	}

	@Test
	public void unlockedSkillsAreRankedAsBefore() throws Exception
	{
		PlayerState a = account(0, "Druidic Ritual", "Rune Mysteries", "Pandemonium");
		assertTrue(LampAdvisor.locks(a, 1, true).isEmpty());
		List<Integer> ranks = new ArrayList<>();
		advise(a.withLocked(LampAdvisor.locks(a, 1, true))).values().forEach(v -> ranks.add(v.rank()));
		Collections.sort(ranks);
		assertEquals(Arrays.asList(1, 2, 3, 4, 5), ranks);
	}

	@Test
	public void constructionExperienceProvesAHouse()
	{
		assertFalse(LampAdvisor.locks(account(400), 0, true).containsKey("construction"));
		assertFalse(LampAdvisor.locks(account(0), 3, true).containsKey("construction"));
		assertTrue(LampAdvisor.locks(account(0), 0, true).containsKey("construction"));
	}

	@Test
	public void aWorldWithNoFlagsIsFreeToPlay()
	{
		assertFalse(LampAdvisor.membersWorld(java.util.EnumSet.noneOf(net.runelite.api.WorldType.class)));
		assertFalse(LampAdvisor.membersWorld(java.util.EnumSet.of(net.runelite.api.WorldType.PVP)));
		assertTrue(LampAdvisor.membersWorld(java.util.EnumSet.of(net.runelite.api.WorldType.MEMBERS)));
	}

	@Test
	public void aFreeToPlayWorldLocksExactlyTheMembersSkills()
	{
		PlayerState a = account(400, "Druidic Ritual", "Rune Mysteries", "Pandemonium");
		Map<String, String> locks = LampAdvisor.locks(a, 1, false);
		assertEquals(new HashSet<>(Arrays.asList("agility", "herblore", "thieving", "fletching", "slayer",
			"farming", "construction", "hunter", "sailing")), locks.keySet());
		assertEquals(Collections.singleton("members worlds only"), new HashSet<>(locks.values()));
		assertTrue("every key is a square on the lamp",
			LampSkillWidgets.skills().stream().map(Lamp::normalise).collect(java.util.stream.Collectors.toSet())
				.containsAll(locks.keySet()));
		assertEquals("runecraft is free to play, still behind its quest", "needs Rune Mysteries",
			LampAdvisor.locks(account(0), 0, false).get("runecraft"));
	}
}
