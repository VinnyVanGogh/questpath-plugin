package com.vinnyvangogh.questroute;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * This account's last-seen bank, kept in the RuneLite profile so a fresh
 * session judges needs against it before the bank is opened.
 *
 * <p>The client does not hold the bank's contents until it is opened, so
 * without this a relog turns a bank of four leather gloves into "you have
 * none" and the ground arrow points at a pair on the floor. Stored as item id
 * to count under Quest Route's own config group, per RS profile, so one
 * account never reads another's. A fresh bank open replaces it.
 *
 * <p>Unreadable data counts as never seen: holdings unknown, not zero.
 */
final class BankStore
{
	/** RS-profile key in {@link QuestRouteConfig#GROUP}. Frozen once published. */
	static final String KEY = "bankSnapshot";

	/** The profile-scoped config this reads and writes; the plugin backs it with ConfigManager. */
	interface ProfileConfig
	{
		/** The current RS profile key, or null when none is open. */
		String profileKey();

		String read(String key);

		void write(String key, String value);
	}

	/** The stored shape. Field names are the persisted format. */
	static final class Snapshot
	{
		long at;
		Map<String, Long> counts;

		Snapshot()
		{
		}

		Snapshot(Map<String, Long> counts, long at)
		{
			this.counts = counts;
			this.at = at;
		}
	}

	private final Gson gson;
	private final ProfileConfig config;
	private boolean dirty;
	private boolean loaded;

	BankStore(Gson gson, ProfileConfig config)
	{
		this.gson = gson;
		this.config = config;
	}

	static String encode(Gson gson, Map<Integer, Long> counts, long at)
	{
		Map<String, Long> out = new HashMap<>();
		if (counts != null)
		{
			for (Map.Entry<Integer, Long> entry : counts.entrySet())
			{
				out.put(Integer.toString(entry.getKey()), entry.getValue());
			}
		}
		return gson.toJson(new Snapshot(out, at));
	}

	/** The stored counts by item id, or null when there are none or they cannot be read. */
	static Map<Integer, Long> decode(Gson gson, String stored)
	{
		if (stored == null || stored.isEmpty())
		{
			return null;
		}
		try
		{
			Snapshot snapshot = gson.fromJson(stored, Snapshot.class);
			if (snapshot == null || snapshot.counts == null || snapshot.at <= 0)
			{
				return null;
			}
			Map<Integer, Long> out = new HashMap<>();
			for (Map.Entry<String, Long> entry : snapshot.counts.entrySet())
			{
				if (entry.getValue() == null)
				{
					return null;
				}
				out.put(Integer.parseInt(entry.getKey()), entry.getValue());
			}
			return out;
		}
		catch (JsonParseException | IllegalStateException | NumberFormatException e)
		{
			return null;
		}
	}

	/** Marks the bank as changed so the next {@link #flush} writes it. */
	void markDirty()
	{
		dirty = true;
	}

	/** Forgets session state on logout; the next login loads its own profile's bank. */
	void reset()
	{
		dirty = false;
		loaded = false;
	}

	/**
	 * Restores the saved bank into {@code owned} once per login, unless a real
	 * bank has already been seen this session. Client thread.
	 */
	void load(OwnedItems owned, IntFunction<String> nameOf)
	{
		if (loaded || config.profileKey() == null)
		{
			return;
		}
		loaded = true;
		if (owned.bankSeen())
		{
			return;
		}
		Map<Integer, Long> counts = decode(gson, config.read(KEY));
		if (counts != null)
		{
			owned.restoreBank(counts, nameOf);
		}
	}

	/** Writes the bank if it changed since the last write. No-op without a bank or a profile. */
	void flush(OwnedItems owned, long now)
	{
		if (!dirty || config.profileKey() == null || !owned.bankSeen())
		{
			return;
		}
		dirty = false;
		config.write(KEY, encode(gson, owned.bankCounts(), now));
	}
}
