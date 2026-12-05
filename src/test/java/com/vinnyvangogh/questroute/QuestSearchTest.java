package com.vinnyvangogh.questroute;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class QuestSearchTest
{
	@Test
	public void textOrAPickedStatusIsASearch()
	{
		assertTrue(QuestRoutePanel.searching("shilo village", null));
		assertTrue(QuestRoutePanel.searching("", QuestStatus.COMPLETE));
	}

	@Test
	public void anEmptyOrBlankBoxIsNot()
	{
		assertFalse(QuestRoutePanel.searching("", null));
		assertFalse(QuestRoutePanel.searching("   ", null));
		assertFalse(QuestRoutePanel.searching(null, null));
	}
}
