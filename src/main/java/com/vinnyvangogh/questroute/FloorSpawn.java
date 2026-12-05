package com.vinnyvangogh.questroute;

import java.util.Objects;
import net.runelite.api.coords.WorldPoint;

/**
 * One kind of ground item on one tile, by who owns it: the identity "said once
 * per spawn" is counted by. Ownership is recorded when ItemSpawned arrives so
 * the lootable check is a field read.
 */
final class FloorSpawn
{
	final WorldPoint at;
	final int itemId;
	/** A {@code TileItem.OWNERSHIP_*} value. */
	final int ownership;

	FloorSpawn(WorldPoint at, int itemId, int ownership)
	{
		this.at = at;
		this.itemId = itemId;
		this.ownership = ownership;
	}

	@Override
	public boolean equals(Object o)
	{
		if (!(o instanceof FloorSpawn))
		{
			return false;
		}
		FloorSpawn other = (FloorSpawn) o;
		return itemId == other.itemId && ownership == other.ownership && Objects.equals(at, other.at);
	}

	@Override
	public int hashCode()
	{
		return Objects.hash(at, itemId, ownership);
	}
}
