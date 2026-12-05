package com.vinnyvangogh.questroute;

import com.vinnyvangogh.questroute.shop.AccountKind;
import net.runelite.api.TileItem;

/**
 * Whether the account can pick a floor item up, going by who the client says
 * owns it.
 *
 * <p>An ironman cannot pick up other players' drops (OSRS Wiki, Ironman Mode,
 * "Restrictions": "Pick up drops from other players' kills"), so boxing or
 * announcing one would point at something it can never take. A group ironman
 * can loot its own group's drops (OSRS Wiki, Group Ironman Mode: members "are
 * able to loot drops from killing their group members"), which the client
 * reports as {@link TileItem#OWNERSHIP_GROUP}. Normal accounts see everything,
 * as before.
 */
final class FloorOwnership
{
	private FloorOwnership()
	{
	}

	/**
	 * @param ownership a {@link TileItem} {@code OWNERSHIP_*} value
	 */
	static boolean lootable(int ownership, AccountKind kind)
	{
		if (kind == AccountKind.NORMAL)
		{
			return true;
		}
		if (ownership == TileItem.OWNERSHIP_SELF || ownership == TileItem.OWNERSHIP_NONE)
		{
			return true;
		}
		// Another player's item is never lootable by an ironman variant; an
		// account type not read yet is treated as one rather than claiming it.
		return ownership == TileItem.OWNERSHIP_GROUP && kind == AccountKind.GROUP_IRONMAN;
	}
}
