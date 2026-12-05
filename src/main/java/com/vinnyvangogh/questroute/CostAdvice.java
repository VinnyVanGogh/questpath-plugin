package com.vinnyvangogh.questroute;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.runelite.api.Skill;

/**
 * Rule-aware ordering for "cost of the next combat level".
 *
 * <p>The raw cheapest step is often one a build rule forbids: Defence 3 (+2)
 * is the cheapest way up for a 1 Defence pure, and it is also exactly what a
 * "no xp in Defence" rule exists to stop. Advice that leads with it is advice
 * to end the build, so a step a blocking rule forbids is kept in the list --
 * hiding it would pretend the level cannot be bought -- but sorted after every
 * allowed step and flagged with the rule that forbids it.
 */
final class CostAdvice
{
	private CostAdvice()
	{
	}

	/** One candidate step: raise {@code skill} by {@code delta} to {@code target}. */
	static final class Step
	{
		final Skill skill;
		final int delta;
		final int target;
		/** Why a blocking rule forbids this step, or null when it is allowed. */
		final String blockedBy;

		Step(Skill skill, int delta, int target, String blockedBy)
		{
			this.skill = skill;
			this.delta = delta;
			this.target = target;
			this.blockedBy = blockedBy;
		}

		boolean allowed()
		{
			return blockedBy == null;
		}
	}

	/**
	 * The reason a blocking rule forbids taking {@code skill} to {@code target},
	 * or null when none does. NO_XP forbids any gain; HARD_CAP forbids going
	 * past its value. SOFT_CAP and GOAL never block.
	 */
	static String blockedBy(List<BuildRule> rules, Skill skill, int target)
	{
		if (rules == null)
		{
			return null;
		}
		for (BuildRule rule : rules)
		{
			if (rule.skill() != skill)
			{
				continue;
			}
			if (BuildRule.NO_XP.equals(rule.type()))
			{
				return "no xp rule";
			}
			if (BuildRule.HARD_CAP.equals(rule.type()) && rule.hasValue() && target > rule.value())
			{
				return "capped at " + rule.value();
			}
		}
		return null;
	}

	/**
	 * Steps ordered allowed-first, cheapest first within each group. A skill
	 * whose xp is unknown (negative cost) sorts last in its group rather than
	 * as free.
	 */
	static List<Step> order(Map<Skill, Integer> deltas, CombatStats stats, SkillXp xp, List<BuildRule> rules)
	{
		List<Step> steps = new ArrayList<>();
		for (Map.Entry<Skill, Integer> entry : deltas.entrySet())
		{
			Skill skill = entry.getKey();
			int target = stats.get(skill) + entry.getValue();
			steps.add(new Step(skill, entry.getValue(), target, blockedBy(rules, skill, target)));
		}
		steps.sort(Comparator
			.comparing((Step s) -> !s.allowed())
			.thenComparingLong(s ->
			{
				long cost = xp.toLevel(s.skill, s.target);
				return cost < 0 ? Long.MAX_VALUE : cost;
			}));
		return steps;
	}
}
