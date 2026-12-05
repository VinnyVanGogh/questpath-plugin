package com.vinnyvangogh.questroute;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

/** The sidebar list leaves members items out on a free world and names them instead. */
public class SidebarMembersTest
{
	private static final List<GrandExchangeShoppingList.Line> LINES = Arrays.asList(
		new GrandExchangeShoppingList.Line("Rope", 954, 1),
		new GrandExchangeShoppingList.Line("Vial", 229, 2));

	private static List<String> names(java.util.Set<Integer> ids, boolean in)
	{
		return GrandExchangeShoppingList.having(LINES, ids, in).stream()
			.map(GrandExchangeShoppingList.Line::name).collect(Collectors.toList());
	}

	@Test
	public void membersItemsMoveOutOfTheBuyableList()
	{
		assertEquals(Collections.singletonList("Rope"), names(Collections.singleton(229), false));
		assertEquals(Collections.singletonList("Vial"), names(Collections.singleton(229), true));
	}

	@Test
	public void onAMembersWorldNothingChanges()
	{
		assertEquals(Arrays.asList("Rope", "Vial"), names(Collections.emptySet(), false));
		assertEquals(Collections.emptyList(), names(Collections.emptySet(), true));
	}
}
