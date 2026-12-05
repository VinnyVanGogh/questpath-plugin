package com.vinnyvangogh.questroute;

import com.vinnyvangogh.questroute.shop.AccountKind;
import net.runelite.api.TileItem;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * Whose floor items an account may pick up. An ironman cannot loot another
 * player's drop (OSRS Wiki, Ironman Mode, "Restrictions"), so the plugin must
 * not box, arrow or speak it.
 */
public class FloorOwnershipTest
{
	@Test
	public void ironmanDoesNotSeeAnotherPlayersDrop()
	{
		assertFalse(FloorOwnership.lootable(TileItem.OWNERSHIP_OTHER, AccountKind.IRONMAN));
	}

	@Test
	public void ironmanSeesItsOwnDropsAndWorldSpawns()
	{
		assertTrue(FloorOwnership.lootable(TileItem.OWNERSHIP_SELF, AccountKind.IRONMAN));
		assertTrue(FloorOwnership.lootable(TileItem.OWNERSHIP_NONE, AccountKind.IRONMAN));
	}

	@Test
	public void normalAccountSeesEverythingAsBefore()
	{
		assertTrue(FloorOwnership.lootable(TileItem.OWNERSHIP_OTHER, AccountKind.NORMAL));
		assertTrue(FloorOwnership.lootable(TileItem.OWNERSHIP_GROUP, AccountKind.NORMAL));
		assertTrue(FloorOwnership.lootable(TileItem.OWNERSHIP_SELF, AccountKind.NORMAL));
		assertTrue(FloorOwnership.lootable(TileItem.OWNERSHIP_NONE, AccountKind.NORMAL));
	}

	@Test
	public void groupIronmanMayLootItsOwnGroupsDropsButNotOutsiders()
	{
		// Wiki, Group Ironman Mode: members "are able to loot drops from killing their group members".
		assertTrue(FloorOwnership.lootable(TileItem.OWNERSHIP_GROUP, AccountKind.GROUP_IRONMAN));
		assertTrue(FloorOwnership.lootable(TileItem.OWNERSHIP_SELF, AccountKind.GROUP_IRONMAN));
		assertTrue(FloorOwnership.lootable(TileItem.OWNERSHIP_NONE, AccountKind.GROUP_IRONMAN));
		assertFalse(FloorOwnership.lootable(TileItem.OWNERSHIP_OTHER, AccountKind.GROUP_IRONMAN));
	}

	@Test
	public void plainIronmanCannotLootGroupOwnedItems()
	{
		assertFalse(FloorOwnership.lootable(TileItem.OWNERSHIP_GROUP, AccountKind.IRONMAN));
	}

	@Test
	public void anUnknownAccountTypeDoesNotClaimAnotherPlayersDrop()
	{
		assertFalse(FloorOwnership.lootable(TileItem.OWNERSHIP_OTHER, AccountKind.UNKNOWN));
		assertTrue(FloorOwnership.lootable(TileItem.OWNERSHIP_SELF, AccountKind.UNKNOWN));
	}

	@Test
	public void spawnsOfDifferentOwnershipAreDistinct()
	{
		WorldPoint at = new WorldPoint(3200, 3200, 0);
		FloorSpawn mine = new FloorSpawn(at, 526, TileItem.OWNERSHIP_SELF);
		FloorSpawn theirs = new FloorSpawn(at, 526, TileItem.OWNERSHIP_OTHER);
		assertNotEquals(mine, theirs);
		assertEquals(mine, new FloorSpawn(at, 526, TileItem.OWNERSHIP_SELF));
		assertEquals(TileItem.OWNERSHIP_OTHER, theirs.ownership);
	}
}
