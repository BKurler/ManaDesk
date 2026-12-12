/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.tabletop;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.reflexit.magiccards.core.model.MagicCardGame.Zone;

/**
 * Pure geometry of the table-top Draw view: where the zones are in a canvas of a given size, and where the cards
 * of a zone are inside it. No SWT here, so it can be unit tested.
 * <p>
 * The screen is split in a left column (the battlefield on top, optional strips for the zones the player asked to
 * see spread out, the hand at the bottom) and a right column of three piles (library, graveyard, exile).
 */
public final class TableTopLayout {
	/** Width / height of a card. */
	public static final double ASPECT = 293.0 / 408.0;
	/** Height of the title line of a zone. */
	public static final int HEADER = 16;
	/** Space between cards and around a zone content. */
	public static final int GAP = 6;
	/** Smallest card height we accept before the cards overlap instead of shrinking. */
	public static final int MIN_CARD_HEIGHT = 70;
	/** More rows are used only while the cards stay at least this part of the height they have in one row. */
	static final double MIN_ROW_SHRINK = 0.5;
	private static final int MAX_ROWS = 4;
	/** The part of the height taken by the hand, by each spread out zone (together at most {@link #STRIPS_PART}), and by a pile card. */
	static final double HAND_PART = 0.38;
	static final double STRIPS_PART = 0.36;
	static final double PILE_CARD_PART = 0.36;

	private TableTopLayout() {
	}

	/** A rectangle (SWT-free). */
	public static final class Box {
		public final int x;
		public final int y;
		public final int width;
		public final int height;

		public Box(int x, int y, int width, int height) {
			this.x = x;
			this.y = y;
			this.width = Math.max(0, width);
			this.height = Math.max(0, height);
		}

		public boolean contains(int px, int py) {
			return px >= x && py >= y && px < x + width && py < y + height;
		}

		public boolean intersects(Box o) {
			return x < o.x + o.width && o.x < x + width && y < o.y + o.height && o.y < y + height;
		}

		@Override
		public boolean equals(Object obj) {
			if (!(obj instanceof Box))
				return false;
			Box o = (Box) obj;
			return x == o.x && y == o.y && width == o.width && height == o.height;
		}

		@Override
		public int hashCode() {
			return ((x * 31 + y) * 31 + width) * 31 + height;
		}

		@Override
		public String toString() {
			return "[" + x + "," + y + " " + width + "x" + height + "]";
		}
	}

	/** One zone of the screen: the battlefield, the hand, a pile... */
	public static final class Region {
		public final Zone zone;
		/** true for the stack of a pile zone (library, graveyard, exile), false for a zone showing all its cards */
		public final boolean pile;
		public final Box box;
		/** For a pile: where its first card is drawn, under the title. */
		final Box pileCard;
		/** For a pile: the height of the canvas, the card of a pile that is shown in full must stay inside. */
		final int canvasHeight;

		Region(Zone zone, boolean pile, Box box) {
			this(zone, pile, box, null, 0);
		}

		Region(Zone zone, boolean pile, Box box, Box pileCard, int canvasHeight) {
			this.zone = zone;
			this.pile = pile;
			this.box = box;
			this.pileCard = pileCard;
			this.canvasHeight = canvasHeight;
		}

		/** How many rows of cards the zone may use: only the battlefield wraps, the others overlap their cards. */
		public int maxRows() {
			return zone == Zone.BATTLEFIELD && !pile ? 3 : 1;
		}

		/** The area under the title line where the cards go. */
		public Box content() {
			return new Box(box.x + GAP, box.y + HEADER, box.width - 2 * GAP, box.height - HEADER - GAP);
		}

		@Override
		public String toString() {
			return zone + (pile ? " pile " : " ") + box;
		}
	}

	/** The place of one card of a zone. */
	public static final class Slot {
		public final int index;
		public final Box box;
		public final boolean tapped;

		Slot(int index, Box box, boolean tapped) {
			this.index = index;
			this.box = box;
			this.tapped = tapped;
		}

		@Override
		public String toString() {
			return index + (tapped ? "T " : " ") + box;
		}
	}

	/**
	 * The zones of the screen.
	 *
	 * @param expanded
	 *            the zones shown as a spread strip above the hand, besides their pile (library, graveyard, exile)
	 *            or on their own (scry)
	 * @return battlefield, then the strips in a fixed order (scry, library, graveyard, exile), the hand, then the
	 *         three piles
	 */
	public static List<Region> regions(int width, int height, Set<Zone> expanded) {
		List<Region> res = new ArrayList<>();
		// the library shows a big card; the graveyard and the exile show the top of their cards, one under the other
		int pileCardH = Math.min((int) (height * PILE_CARD_PART), (int) ((width / 4.0 - 2 * GAP) / ASPECT));
		pileCardH = Math.max(pileCardH, 40);
		int pileCardW = (int) (pileCardH * ASPECT);
		int pileW = pileCardW + 2 * GAP;
		int left = Math.max(0, width - pileW);

		Zone[] stripOrder = { Zone.SCRY, Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE };
		List<Zone> strips = new ArrayList<>();
		for (Zone z : stripOrder) {
			if (expanded != null && expanded.contains(z))
				strips.add(z);
		}
		int handH = (int) (height * HAND_PART);
		int stripH = (int) (height * 0.25);
		if (strips.size() * stripH > height * STRIPS_PART)
			stripH = (int) (height * STRIPS_PART) / strips.size();
		int battleH = height - handH - strips.size() * stripH;

		int y = 0;
		res.add(new Region(Zone.BATTLEFIELD, false, new Box(0, y, left, battleH)));
		y += battleH;
		for (Zone z : strips) {
			res.add(new Region(z, false, new Box(0, y, left, stripH)));
			y += stripH;
		}
		res.add(new Region(Zone.HAND, false, new Box(0, y, left, height - y)));

		int libH = Math.min(HEADER + pileCardH + 2 * GAP, (int) (height * 0.5));
		int rest = height - libH;
		int graveH = (int) (rest * 0.65); // the exile is the smallest: its cards may be cut at the bottom
		int[] ys = { 0, libH, libH + graveH };
		int[] hs = { libH, graveH, height - libH - graveH };
		Zone[] piles = { Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE };
		for (int i = 0; i < piles.length; i++) {
			Box card = new Box(left + (width - left - pileCardW) / 2, ys[i] + HEADER, pileCardW, pileCardH);
			res.add(new Region(piles[i], true, new Box(left, ys[i], width - left, hs[i]), card, height));
		}
		return res;
	}

	/** The region of a zone, or null. {@code pile} selects the pile of a pile zone over its strip. */
	public static Region find(List<Region> regions, Zone zone, boolean pile) {
		for (Region r : regions) {
			if (r.zone == zone && r.pile == pile)
				return r;
		}
		return null;
	}

	/** The region under a point (a pile wins over nothing else - regions do not overlap), or null. */
	public static Region regionAt(List<Region> regions, int x, int y) {
		for (Region r : regions) {
			if (r.box.contains(x, y))
				return r;
		}
		return null;
	}

	/** The box of the single visible card of a pile, centered in the content of the pile. */
	public static Box pileCard(Region pile) {
		if (pile.pileCard != null)
			return pile.pileCard;
		Box c = pile.content();
		int h = c.height;
		int w = (int) (h * ASPECT);
		if (w > c.width) {
			w = c.width;
			h = (int) (w / ASPECT);
		}
		return new Box(c.x + (c.width - w) / 2, c.y + (c.height - h) / 2, w, h);
	}

	/**
	 * The places of the cards of the graveyard or the exile (oldest first): the cards are one under the other, each
	 * showing its top, the last one hidden behind the zone under (or cut by the bottom of the screen).
	 */
	public static List<Slot> pileSlots(Region pile, int n) {
		List<Slot> res = new ArrayList<>(n);
		Box c = pileCard(pile);
		int strip = Math.max(12, (int) (c.height * 0.1));
		int room = pile.box.y + pile.box.height - GAP - strip - c.y; // for the tops of all but the last card
		int step = n > 1 ? Math.max(0, Math.min(strip, room / (n - 1))) : 0;
		for (int i = 0; i < n; i++)
			res.add(new Slot(i, new Box(c.x, c.y + i * step, c.width, c.height), false));
		return res;
	}

	/** Where a card of a pile is shown in full, on top of the pile: under the title, or higher when the bottom is cut. */
	public static Box featuredCard(Region pile) {
		Box c = pileCard(pile);
		int y = c.y;
		if (pile.canvasHeight > 0)
			y = Math.max(0, Math.min(y, pile.canvasHeight - GAP - c.height));
		return new Box(c.x, y, c.width, c.height);
	}

	/** The height of the cards {@link #slots} would give for this many cards in this area. */
	public static int cardHeight(Box area, boolean[] tapped) {
		return layout(area, tapped, MAX_ROWS, Integer.MAX_VALUE).cardHeight;
	}

	public static int cardHeight(Box area, boolean[] tapped, int maxRows) {
		return layout(area, tapped, maxRows, Integer.MAX_VALUE).cardHeight;
	}

	/**
	 * Places the cards of a zone in a content area: one row when they fit, else the biggest cards that still fit in
	 * up to four rows, else overlapped in the rows. A later card is drawn over an earlier one.
	 *
	 * @param tapped
	 *            for each card, whether it is turned sideways (it needs a wider slot)
	 */
	public static List<Slot> slots(Box area, boolean[] tapped) {
		return layout(area, tapped, MAX_ROWS, Integer.MAX_VALUE).slots;
	}

	/** Same, in at most this many rows (1: one row, the cards overlap when there are too many). */
	public static List<Slot> slots(Box area, boolean[] tapped, int maxRows) {
		return layout(area, tapped, maxRows, Integer.MAX_VALUE).slots;
	}

	/** Same, with cards never taller than {@code maxCardHeight} (they shrink below it when there are many). */
	public static List<Slot> slots(Box area, boolean[] tapped, int maxRows, int maxCardHeight) {
		return layout(area, tapped, maxRows, maxCardHeight).slots;
	}

	/** The height of the cards of a zone that shows them one row: what the other zones must not exceed. */
	public static int singleRowCardHeight(Region region) {
		return cardHeight(region.content(), new boolean[1], 1);
	}

	private static final class Result {
		final List<Slot> slots;
		final int cardHeight;

		Result(List<Slot> slots, int cardHeight) {
			this.slots = slots;
			this.cardHeight = cardHeight;
		}
	}

	private static Result layout(Box area, boolean[] tapped, int maxRows, int maxCardH) {
		int n = tapped.length;
		List<Slot> res = new ArrayList<>(n);
		if (n == 0)
			return new Result(res, 0);
		int usableW = area.width - 2 * GAP;
		Result best = null;
		// big cards matter more than showing every one fully: a row more only while the cards stay big, else overlap
		int minH = Math.max(MIN_CARD_HEIGHT, (int) (Math.min(area.height - 2 * GAP, maxCardH) * MIN_ROW_SHRINK));
		for (int rows = 1; rows <= Math.min(maxRows, MAX_ROWS); rows++) {
			int cardH = Math.min(maxCardH, (area.height - (rows + 1) * GAP) / rows);
			if (cardH < minH && rows > 1)
				break;
			cardH = Math.max(cardH, 20);
			int perRow = (n + rows - 1) / rows;
			boolean fits = true;
			for (int r = 0; r < rows && fits; r++) {
				int from = r * perRow;
				int to = Math.min(n, from + perRow);
				if (from >= to)
					break;
				if (naturalWidth(tapped, from, to, cardH) > usableW)
					fits = false;
			}
			best = place(area, tapped, rows, perRow, cardH, usableW);
			if (fits)
				return best;
		}
		return best;
	}

	private static int slotWidth(boolean tapped, int cardH) {
		return tapped ? cardH : (int) (cardH * ASPECT);
	}

	private static int naturalWidth(boolean[] tapped, int from, int to, int cardH) {
		int w = 0;
		for (int i = from; i < to; i++)
			w += slotWidth(tapped[i], cardH) + (i < to - 1 ? GAP : 0);
		return w;
	}

	private static Result place(Box area, boolean[] tapped, int rows, int perRow, int cardH, int usableW) {
		int n = tapped.length;
		List<Slot> res = new ArrayList<>(n);
		int cardW = (int) (cardH * ASPECT);
		for (int r = 0; r < rows; r++) {
			int from = r * perRow;
			int to = Math.min(n, from + perRow);
			if (from >= to)
				break;
			int natural = naturalWidth(tapped, from, to, cardH);
			// advance of each card; shrunk (cards overlap) only when the row does not fit
			double factor = 1.0;
			if (natural > usableW && to - from > 1) {
				int lastW = slotWidth(tapped[to - 1], cardH);
				int advances = natural - lastW;
				factor = Math.max(0.0, (double) (usableW - lastW) / advances);
			}
			int rowY = area.y + GAP + r * (cardH + GAP);
			double x = area.x + GAP;
			for (int i = from; i < to; i++) {
				int sw = slotWidth(tapped[i], cardH);
				Box b;
				if (tapped[i])
					b = new Box((int) x, rowY + cardH - cardW, cardH, cardW);
				else
					b = new Box((int) x, rowY, cardW, cardH);
				res.add(new Slot(i, b, tapped[i]));
				x += (sw + GAP) * factor;
			}
		}
		return new Result(res, cardH);
	}

	/** The index of the card under the point (the front-most one), or -1. */
	public static int hit(List<Slot> slots, int x, int y) {
		for (int i = slots.size() - 1; i >= 0; i--) {
			if (slots.get(i).box.contains(x, y))
				return slots.get(i).index;
		}
		return -1;
	}
}
