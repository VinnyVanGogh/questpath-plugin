package com.vinnyvangogh.questroute;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Rule-aware cost advice (a forbidden step is never the suggestion) and long-label wrapping. */
public class CostAdviceTest
{
	// A 1 Defence pure: Defence 3 is the cheapest combat level by raw levels.
	private static final CombatStats PURE = new CombatStats(60, 60, 1, 60, 50, 1, 1);

	private static List<BuildRule> noDefence()
	{
		return Collections.singletonList(BuildRule.local("defence", BuildRule.NO_XP, 0, ""));
	}

	@Test
	public void noXpSkillIsFlaggedAndSortedLast()
	{
		Map<Skill, Integer> deltas = CombatMath.levelsToNextCombat(PURE);
		assertTrue(deltas.containsKey(Skill.DEFENCE));

		List<CostAdvice.Step> steps = CostAdvice.order(deltas, PURE, SkillXp.unknown(), noDefence());
		CostAdvice.Step first = steps.get(0);
		assertTrue(first.allowed());
		assertFalse(first.skill == Skill.DEFENCE);

		CostAdvice.Step defence = null;
		for (CostAdvice.Step step : steps)
		{
			if (step.skill == Skill.DEFENCE)
			{
				defence = step;
			}
		}
		assertEquals("no xp rule", defence.blockedBy);
		assertEquals(Skill.DEFENCE, steps.get(steps.size() - 1).skill);
	}

	@Test
	public void withoutRulesNothingIsBlocked()
	{
		for (CostAdvice.Step step : CostAdvice.order(CombatMath.levelsToNextCombat(PURE), PURE,
			SkillXp.unknown(), null))
		{
			assertTrue(step.allowed());
		}
	}

	@Test
	public void hardCapBlocksOnlyPastTheCap()
	{
		List<BuildRule> rules = Arrays.asList(BuildRule.local("strength", BuildRule.HARD_CAP, 60, ""));
		assertNull(CostAdvice.blockedBy(rules, Skill.STRENGTH, 60));
		assertEquals("capped at 60", CostAdvice.blockedBy(rules, Skill.STRENGTH, 61));
		assertNull(CostAdvice.blockedBy(rules, Skill.ATTACK, 99));
	}

	@Test
	public void softCapAndGoalNeverBlock()
	{
		List<BuildRule> rules = Arrays.asList(
			BuildRule.local("strength", BuildRule.SOFT_CAP, 0, ""),
			BuildRule.local("attack", BuildRule.GOAL, 70, ""));
		assertNull(CostAdvice.blockedBy(rules, Skill.STRENGTH, 99));
		assertNull(CostAdvice.blockedBy(rules, Skill.ATTACK, 99));
	}

	@Test
	public void longLabelsWrapInsteadOfClipping()
	{
		String longText = "Recipe for Disaster/Another Cook's Quest";
		assertTrue(Ui.row(longText).getText().startsWith("<html>"));
		assertEquals(longText, Ui.row(longText).getToolTipText());
		JLabel shortRow = Ui.row("Cook's Assistant");
		assertEquals("Cook's Assistant", shortRow.getText());
		JCheckBox box = Ui.check("Shop route: where and why", true, java.awt.Color.WHITE, null);
		assertTrue(box.getText().startsWith("<html>"));
		JButton button = Ui.button("Say again: Draynor Seed Market (Draynor)", null);
		assertTrue(button.getText().startsWith("<html>"));
	}
}
