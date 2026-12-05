package com.vinnyvangogh.questroute;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.time.Instant;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Draws {@link FloatingNotes} in the world: short lines that appear where
 * something happened, drift up, and fade.
 *
 * <p>Everything about *when* a note exists lives in {@link FloatingNotes} and
 * is tested there. This class only turns those into pixels, which is the part
 * no test can usefully hold: a canvas, a projection, and a colour.
 */
class FloatingNoteOverlay extends Overlay
{
	/** How high above the tile the first note sits. */
	private static final int BASE_HEIGHT = 180;

	/** The gap between stacked notes, so a burst reads as a list. */
	private static final int STACK_GAP = 16;

	/** How far a note drifts upward across its whole life. */
	private static final int DRIFT = 30;

	/**
	 * The share of a note's life spent at full opacity before it starts
	 * fading. Fading from the first frame makes a note look broken at the
	 * moment it most needs to be read.
	 */
	private static final double SOLID_UNTIL = 0.6;

	private final QuestRoutePlugin plugin;
	private final QuestRouteConfig config;
	private final Client client;
	private final FloatingNotes notes;

	FloatingNoteOverlay(QuestRoutePlugin plugin, QuestRouteConfig config, Client client,
		FloatingNotes notes)
	{
		this.plugin = plugin;
		this.config = config;
		this.client = client;
		this.notes = notes;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	/**
	 * Nothing here may throw. This runs inside RuneLite's render loop once a
	 * frame, and an uncaught exception does not fail one frame quietly -- it
	 * can take the overlay down for the rest of the session. Same guard, and
	 * the same reasoning, as {@link GroundItemOverlay#render}.
	 */
	@Override
	public Dimension render(Graphics2D g)
	{
		try
		{
			paint(g);
		}
		catch (RuntimeException e)
		{
			// Deliberately swallowed after being logged by nothing: a broken
			// frame of decoration must never cost the player the overlays
			// that actually matter.
			return null;
		}
		return null;
	}

	private void paint(Graphics2D g)
	{
		if (config == null || !config.floatingNotes() || plugin == null || client == null)
		{
			return;
		}

		List<FloatingNotes.Note> live = notes.live(Instant.now());
		if (live.isEmpty())
		{
			return;
		}

		g.setFont(OverlayTheme.smallFont());
		int index = 0;
		for (FloatingNotes.Note note : live)
		{
			double age = note.age(Instant.now());
			LocalPoint local = LocalPoint.fromWorld(client, note.at());
			if (local == null)
			{
				// The note's tile is not in the loaded scene -- the player
				// walked away, or it was somewhere they cannot see. Skipped
				// rather than clamped to the screen edge, which would park a
				// stray line in the corner with nothing to explain it.
				index++;
				continue;
			}

			int height = BASE_HEIGHT + (index * STACK_GAP) + (int) (DRIFT * age);
			Point at = Perspective.getCanvasTextLocation(client, g, local, note.text(), height);
			if (at != null)
			{
				draw(g, note, at.getX(), at.getY(), age);
			}
			index++;
		}
	}

	/**
	 * Draws one note, picking its item name out in a second colour.
	 *
	 * <p>Split rather than tinted whole: the name is the word that has to
	 * survive being read from across a room, and a line in one flat colour
	 * makes "Psst -- got your" exactly as loud as "Big fishing net". Drawn as
	 * up to three runs, advancing by the measured width of each, because
	 * {@link OverlayTheme#shadowed} draws one string in one colour.
	 *
	 * <p>A note whose accent is empty, or whose accent is not actually inside
	 * its text, draws flat -- the search failing is not a reason to drop the
	 * line.
	 */
	private static void draw(Graphics2D g, FloatingNotes.Note note, int x, int y, double age)
	{
		String text = note.text();
		String accent = note.accent();
		int at = accent.isEmpty() ? -1 : text.indexOf(accent);
		if (at < 0)
		{
			OverlayTheme.shadowed(g, text, x, y, fade(age, OverlayTheme.GOOD));
			return;
		}

		String before = text.substring(0, at);
		String after = text.substring(at + accent.length());
		int cursor = x;
		if (!before.isEmpty())
		{
			OverlayTheme.shadowed(g, before, cursor, y, fade(age, OverlayTheme.GOOD));
			cursor += g.getFontMetrics().stringWidth(before);
		}
		OverlayTheme.shadowed(g, accent, cursor, y, fade(age, OverlayTheme.ACCENT));
		cursor += g.getFontMetrics().stringWidth(accent);
		if (!after.isEmpty())
		{
			OverlayTheme.shadowed(g, after, cursor, y, fade(age, OverlayTheme.GOOD));
		}
	}

	/**
	 * Full colour for most of a note's life, then a fade to nothing.
	 *
	 * <p>Alpha is clamped into 0-255 rather than trusted: {@link
	 * FloatingNotes.Note#age} already clamps its fraction, but an alpha
	 * outside that range is an {@code IllegalArgumentException} inside the
	 * render loop, which is the one place this class must never throw.
	 */
	private static Color fade(double age, Color base)
	{
		double remaining = age <= SOLID_UNTIL ? 1.0 : 1.0 - ((age - SOLID_UNTIL) / (1.0 - SOLID_UNTIL));
		int alpha = (int) Math.round(255 * remaining);
		alpha = Math.max(0, Math.min(255, alpha));
		return new Color(base.getRed(), base.getGreen(), base.getBlue(), alpha);
	}
}
