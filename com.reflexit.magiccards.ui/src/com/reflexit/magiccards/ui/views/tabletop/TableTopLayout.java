/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the stack panel, smaller buttons: Untap/Upkeep, Draw, End Turn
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
	/** Extra room under the first card of the graveyard and of the exile, for the tops of the cards stacked on it (part of a card height). */
	static final double GRAVE_STACK_PART = 0.16;
	/** The room kept to the right and under the first card of the exile for the cards stacked on it. */
	static final int STACK_DX = 44;
	static final int STACK_DY = 20;
	/**
	 * How far a stacked card is moved to the right and down from the one under it, at most: enough to read the name of
	 * the cards under the top one (the top of an upright card of the graveyard is its upper edge, the top of the
	 * exile cards, which lie down, is their left edge). Only the {@link #STACK_VISIBLE} last cards are moved.
	 */
	static final int STACK_STEP_X = 14;
	static final int STACK_STEP_Y = 22;
	static final int STACK_STEP_X_EXILE = 22;
	static final int STACK_STEP_Y_EXILE = 8;
	/** The cards shown in a stack: the top one and the names of the two under it; the user shows the zone for more. */
	static final int STACK_VISIBLE = 3;
	/** The piles column takes at most this part of the width. */
	static final double PILES_MAX_WIDTH_PART = 0.30;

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
		/** For a pile: the size of the card shown in full on top of it (the graveyard and exile cards are smaller). */
		final int fullWidth;
		final int fullHeight;
		/** For the stack: its cards are cascaded to the right (a panel along the top or bottom edge), not downwards. */
		public final boolean horizontal;

		Region(Zone zone, boolean pile, Box box) {
			this(zone, pile, box, null, 0, 0, 0, false);
		}

		Region(Zone zone, boolean pile, Box box, boolean horizontal) {
			this(zone, pile, box, null, 0, 0, 0, horizontal);
		}

		Region(Zone zone, boolean pile, Box box, Box pileCard, int canvasHeight, int fullWidth, int fullHeight) {
			this(zone, pile, box, pileCard, canvasHeight, fullWidth, fullHeight, false);
		}

		Region(Zone zone, boolean pile, Box box, Box pileCard, int canvasHeight, int fullWidth, int fullHeight,
				boolean horizontal) {
			this.horizontal = horizontal;
			this.zone = zone;
			this.pile = pile;
			this.box = box;
			this.pileCard = pileCard;
			this.canvasHeight = canvasHeight;
			this.fullWidth = fullWidth;
			this.fullHeight = fullHeight;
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

	/** The place of one card of a zone (the cards of the exile lie down, their top to the left). */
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
		return regions(width, height, expanded, false);
	}

	/**
	 * @param pilesLeft
	 *            the column of the piles is at the left of the table instead of the right (the left table of two
	 *            tables side by side: the piles of both are then at the outer sides)
	 */
	public static List<Region> regions(int width, int height, Set<Zone> expanded, boolean pilesLeft) {
		return regions(width, height, expanded, pilesLeft, false);
	}

	/**
	 * @param handOnTop
	 *            the column of the battlefield is upside down: the hand at the top, then the strips, the battlefield
	 *            below (the top table of two tables, top and bottom: both battlefields are then side by side in the middle)
	 */
	public static List<Region> regions(int width, int height, Set<Zone> expanded, boolean pilesLeft, boolean handOnTop) {
		return regions(width, height, expanded, pilesLeft, handOnTop, false, 0);
	}

	/**
	 * @param singleRow
	 *            the battlefield is one row of cards (two tables top and bottom): the height is shared by the battlefield
	 *            and the hand so that the cards of both are as big as possible, the same size
	 * @param reserve
	 *            only with {@code singleRow}: the height that the shared stack panel will take at an edge of the
	 *            battlefield (see {@link #withStack}), which is added to it
	 */
	public static List<Region> regions(int width, int height, Set<Zone> expanded, boolean pilesLeft, boolean handOnTop,
			boolean singleRow, int reserve) {
		return regions(width, height, expanded, pilesLeft, handOnTop, singleRow, reserve, 0);
	}

	/**
	 * @param stackColumnW
	 *            the width of a column for the shared stack, at the side of the battlefield, the hand and the strips
	 *            (between them and the piles, whatever side the piles are): they are narrower and a (non pile) STACK region,
	 *            as high as the canvas, takes its place. 0: no column.
	 */
	public static List<Region> regions(int width, int height, Set<Zone> expanded, boolean pilesLeft, boolean handOnTop,
			boolean singleRow, int reserve, int stackColumnW) {
		List<Region> res = new ArrayList<>();
		// the three zones show the same card: the library and the graveyard upright, in zones of the same height (with
		// the same little room under the card, used by the cards stacked on the graveyard), the exile (rarely used)
		// lying down, its top to the left, in a zone that is just its card
		int pileCardH = pileCardHeight(width, height);
		int lyingW = pileCardH;
		int pileCardW = (int) (pileCardH * ASPECT);
		int lyingH = pileCardW;
		int pileW = pileCardH + 2 * GAP + STACK_DX;
		int mainAllW = Math.max(0, width - pileW);
		int pileBoxW = width - mainAllW;
		int columnW = Math.max(0, Math.min(stackColumnW, mainAllW / 2));
		int mainW = mainAllW - columnW;
		int mainX = pilesLeft ? pileBoxW : 0;
		int pileX = pilesLeft ? 0 : mainAllW;

		// (the canvas shows the shared stack as a panel, see withStack; a STACK strip is only built when asked for it)
		Zone[] stripOrder = { Zone.STACK, Zone.SCRY, Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE };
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
		if (singleRow) { // one row of cards in each: the same height for both, the stack panel apart
			handH = Math.max(0, (height - strips.size() * stripH - Math.max(0, reserve)) / 2);
			battleH = height - handH - strips.size() * stripH;
		}

		if (handOnTop) {
			int y = 0;
			res.add(new Region(Zone.BATTLEFIELD, false, new Box(mainX, height - battleH, mainW, battleH)));
			res.add(new Region(Zone.HAND, false, new Box(mainX, y, mainW, handH)));
			y += handH;
			for (int i = strips.size() - 1; i >= 0; i--) {
				res.add(new Region(strips.get(i), false, new Box(mainX, y, mainW, stripH)));
				y += stripH;
			}
		} else {
			int y = 0;
			res.add(new Region(Zone.BATTLEFIELD, false, new Box(mainX, y, mainW, battleH)));
			y += battleH;
			for (Zone z : strips) {
				res.add(new Region(z, false, new Box(mainX, y, mainW, stripH)));
				y += stripH;
			}
			res.add(new Region(Zone.HAND, false, new Box(mainX, y, mainW, height - y)));
		}

		int uprightH = HEADER + 2 * GAP + (int) (pileCardH * (1 + GRAVE_STACK_PART));
		int libH = uprightH;
		int graveH = uprightH;
		int[] ys = { 0, libH, libH + graveH };
		int[] hs = { libH, graveH, Math.max(0, height - libH - graveH) };
		Zone[] piles = { Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE };
		for (int i = 0; i < piles.length; i++) {
			boolean lying = piles[i] == Zone.EXILE;
			int cw = lying ? lyingW : pileCardW;
			int ch = lying ? lyingH : pileCardH;
			Box card = new Box(pileX + GAP, ys[i] + HEADER, cw, ch);
			int fullW = pileCardW;
			int fullH = pileCardH;
			if (piles[i] == Zone.LIBRARY) {
				// the cards of the library are not stacked: the card is a bit bigger, in the middle of the zone
				ch = (int) (pileCardH * (1 + GRAVE_STACK_PART));
				cw = (int) (ch * ASPECT);
				// the Untap/Upkeep and Draw buttons go at its right: the card moves to the left, then gets narrower, when needed
				int inner = pileBoxW;
				int need = MIN_BUTTON_WIDTH + GAP + 2;
				int x = pileX + (inner - cw) / 2;
				if (x + cw + need > pileX + inner)
					x = pileX + GAP;
				if (x + cw + need > pileX + inner) {
					cw = Math.max(30, inner - GAP - need);
					ch = (int) (cw / ASPECT);
				}
				card = new Box(x, ys[i] + HEADER, cw, ch);
				fullW = cw;
				fullH = ch;
			}
			// a card read in full is upright
			res.add(new Region(piles[i], true, new Box(pileX, ys[i], pileBoxW, hs[i]), card, height, fullW, fullH));
		}
		if (columnW > 0)
			res.add(new Region(Zone.STACK, false, new Box(mainX + mainW, 0, columnW, height), false));
		return res;
	}

	private static int pileCardHeight(int width, int height) {
		int fixed = 3 * HEADER + 6 * GAP + STACK_DY; // titles and margins of the three zones, the room of the exile stack
		int pileCardH = (int) ((height - fixed) / (2 * (1 + GRAVE_STACK_PART) + ASPECT));
		pileCardH = Math.min(pileCardH, (int) (width * PILES_MAX_WIDTH_PART) - 2 * GAP - STACK_DX); // lying down it is that wide
		return Math.max(pileCardH, 40);
	}

	/** The width of the column of the piles (library, graveyard, exile) in a canvas of this size: what is not the battlefield. */
	public static int pilesWidth(int width, int height) {
		return Math.min(width, pileCardHeight(width, height) + 2 * GAP + STACK_DX);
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

	/** The narrowest a button is useful. */
	static final int MIN_BUTTON_WIDTH = 24;
	static final int MAX_BUTTON_WIDTH = 40;

	/**
	 * The place of the big Untap/Upkeep button (the former Next Turn one): in the room at the right of the library
	 * card, level with its top (the Draw and End Turn buttons are under it: all three fit even beside a small card).
	 * The Draw button is just under it, see {@link #drawButton}.
	 *
	 * @return null when there is no room for it (a very small window)
	 */
	public static Box nextTurnButton(Region library) {
		Box c = pileCard(library);
		int x = c.x + c.width + GAP;
		int w = Math.min(MAX_BUTTON_WIDTH, library.box.x + library.box.width - 2 - x);
		if (w < MIN_BUTTON_WIDTH)
			return null;
		// square, the picture of the button: not too big next to a small library card
		w = Math.min(w, Math.max(MIN_BUTTON_WIDTH, (int) (c.height * 0.12)));
		int h = Math.min(c.height, w);
		return new Box(x, c.y, w, h);
	}

	/**
	 * The place of the big Draw button: right under the Untap/Upkeep one, same size.
	 *
	 * @return null when there is no room for it
	 */
	public static Box drawButton(Region library) {
		Box up = nextTurnButton(library);
		if (up == null)
			return null;
		Box b = new Box(up.x, up.y + up.height + GAP, up.width, up.height);
		boolean inside = b.x + b.width <= library.box.x + library.box.width && b.y + b.height <= library.box.y + library.box.height;
		return inside ? b : null;
	}

	/**
	 * The place of the End Turn button: right under the Draw one, same size.
	 *
	 * @return null when there is no room for it
	 */
	public static Box endTurnButton(Region library) {
		Box draw = drawButton(library);
		if (draw == null)
			return null;
		Box b = new Box(draw.x, draw.y + draw.height + GAP, draw.width, draw.height);
		boolean inside = b.x + b.width <= library.box.x + library.box.width && b.y + b.height <= library.box.y + library.box.height;
		return inside ? b : null;
	}

	/** The part of the name of a card that stays readable under the next card of the stack. */
	static final int STACK_NAME_STEP = 22;
	static final int STACK_MIN_STEP = 12;

	/** The edge of the battlefield where the shared stack panel is: the one facing the other table. */
	public enum StackSide {
		LEFT, RIGHT, TOP, BOTTOM;

		public boolean isHorizontal() {
			return this == TOP || this == BOTTOM;
		}
	}

	/** @see #withStack(List, StackSide, int) */
	public static List<Region> withStack(List<Region> regions, boolean onRight, int cardHeight) {
		return withStack(regions, onRight ? StackSide.RIGHT : StackSide.LEFT, cardHeight);
	}

	/**
	 * The stack is shared by both decks and shown in a panel at one edge of the battlefield of the active player: the
	 * battlefield loses that room. At the left or right edge (two tables side by side) the cards are cascaded downwards;
	 * at the top or bottom edge (two tables top and bottom) the panel is a strip and the cards are cascaded to the right.
	 *
	 * @param cardHeight
	 *            the height of the cards of the stack, which sets the size of the panel
	 * @return the regions with the battlefield reduced and a (non pile) STACK region, or the same list when there is no
	 *         battlefield or no room
	 */
	public static List<Region> withStack(List<Region> regions, StackSide side, int cardHeight) {
		return withStack(regions, side, cardHeight, true);
	}

	/** The height of the stack panel at the top or bottom of the battlefield (cards of this height). */
	public static int stackPanelHeight(int cardHeight) {
		return HEADER + 2 * GAP + cardHeight;
	}

	/** @param checkRoom false: the battlefield was made to hold the panel, it is not too big for it (see regions) */
	public static List<Region> withStack(List<Region> regions, StackSide side, int cardHeight, boolean checkRoom) {
		Region battle = find(regions, Zone.BATTLEFIELD, false);
		if (battle == null)
			return regions;
		Box b = battle.box;
		Box panel;
		Box rest;
		if (side.isHorizontal()) {
			int panelH = stackPanelHeight(cardHeight);
			if (checkRoom && panelH > b.height / 2 || panelH >= b.height)
				return regions;
			panel = new Box(b.x, side == StackSide.BOTTOM ? b.y + b.height - panelH : b.y, b.width, panelH);
			rest = new Box(b.x, side == StackSide.BOTTOM ? b.y : b.y + panelH, b.width, b.height - panelH);
		} else {
			int panelW = (int) (cardHeight * ASPECT) + 4 * GAP;
			if (panelW > b.width / 2)
				return regions;
			boolean onRight = side == StackSide.RIGHT;
			panel = new Box(onRight ? b.x + b.width - panelW : b.x, b.y, panelW, b.height);
			rest = new Box(onRight ? b.x : b.x + panelW, b.y, b.width - panelW, b.height);
		}
		List<Region> res = new ArrayList<>(regions.size() + 1);
		for (Region r : regions) {
			if (r == battle)
				res.add(new Region(Zone.BATTLEFIELD, false, rest));
			else
				res.add(r);
		}
		res.add(new Region(Zone.STACK, false, panel, side.isHorizontal()));
		return res;
	}

	/** The part of a card that stays visible under the next one in a horizontal stack: enough to read the start of the name. */
	static final int STACK_NAME_STEP_H = 64;

	/**
	 * The places of the cards of the stack (oldest first) in its panel: cascaded downwards (to the right in a horizontal
	 * panel), each a little further than the one before so that the name of every card can be read, the last one (the top
	 * of the stack) fully shown at the end. Cards get smaller, then closer, when the panel is too short.
	 */
	public static List<Slot> stackSlots(Region stack, int n) {
		return stack.horizontal ? stackSlotsRow(stack, n) : stackSlotsColumn(stack, n);
	}

	private static List<Slot> stackSlotsRow(Region stack, int n) {
		List<Slot> res = new ArrayList<>(n);
		Box c = stack.content();
		int cardH = Math.max(40, c.height);
		int cardW = (int) (cardH * ASPECT);
		int step = n > 1 ? Math.min(STACK_NAME_STEP_H, cardW) : 0;
		if (n > 1 && cardW + (n - 1) * step > c.width)
			step = Math.max(2, (c.width - cardW) / (n - 1));
		for (int i = 0; i < n; i++)
			res.add(new Slot(i, new Box(c.x + i * step, c.y, cardW, cardH), false));
		return res;
	}

	private static List<Slot> stackSlotsColumn(Region stack, int n) {
		List<Slot> res = new ArrayList<>(n);
		Box c = stack.content();
		int cardW = Math.max(10, c.width - 2 * GAP);
		int cardH = (int) (cardW / ASPECT);
		int step = n > 1 ? STACK_NAME_STEP : 0;
		if (n > 1 && cardH + (n - 1) * step > c.height) {
			step = Math.max(STACK_MIN_STEP, (c.height - cardH) / (n - 1));
			if (cardH + (n - 1) * step > c.height) { // still too tall: smaller cards
				cardH = Math.max(40, c.height - (n - 1) * step);
				cardW = (int) (cardH * ASPECT);
				if (cardH + (n - 1) * step > c.height) // a very long stack: the names squeeze
					step = Math.max(2, (c.height - cardH) / (n - 1));
			}
		} else if (cardH > c.height) {
			cardH = Math.max(40, c.height);
			cardW = (int) (cardH * ASPECT);
		}
		int x = c.x + (c.width - cardW) / 2;
		for (int i = 0; i < n; i++)
			res.add(new Slot(i, new Box(x, c.y + i * step, cardW, cardH), false));
		return res;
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
	 * The places of the cards of the graveyard or the exile (oldest first): the last three are each a little to the right
	 * and under the one before, so that the name of the two under the top one can be read; the older ones are all under
	 * the third. The last one (on top) is entirely inside the zone.
	 */
	public static List<Slot> pileSlots(Region pile, int n) {
		List<Slot> res = new ArrayList<>(n);
		Box c = pileCard(pile);
		boolean exile = pile.zone == Zone.EXILE;
		int levels = Math.min(n, STACK_VISIBLE) - 1; // how many cards are moved
		int roomX = pile.box.x + pile.box.width - GAP - (c.x + c.width);
		int roomY = pile.box.y + pile.box.height - GAP - (c.y + c.height);
		int stepX = levels > 0 ? Math.max(0, Math.min(exile ? STACK_STEP_X_EXILE : STACK_STEP_X, roomX / levels)) : 0;
		int stepY = levels > 0 ? Math.max(0, Math.min(exile ? STACK_STEP_Y_EXILE : STACK_STEP_Y, roomY / levels)) : 0;
		for (int i = 0; i < n; i++) {
			int level = Math.max(0, i - (n - 1 - levels)); // the older cards are all under the third one
			res.add(new Slot(i, new Box(c.x + level * stepX, c.y + level * stepY, c.width, c.height), exile));
		}
		return res;
	}

	/** Where a card of a pile is shown in full, on top of the pile: under the title, or higher when the bottom is cut. */
	public static Box featuredCard(Region pile) {
		Box c = pileCard(pile);
		int w = pile.fullWidth > 0 ? pile.fullWidth : c.width;
		int h = pile.fullHeight > 0 ? pile.fullHeight : c.height;
		int x = pile.box.x + (pile.box.width - w) / 2;
		int y = c.y;
		if (pile.canvasHeight > 0)
			y = Math.max(0, Math.min(y, pile.canvasHeight - GAP - h));
		return new Box(x, y, w, h);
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

	/**
	 * The biggest card of the battlefield: it is never bigger than the cards of the hand, and a little smaller when
	 * needed so that two rows of cards fit.
	 */
	public static int battlefieldCardHeight(Region battlefield, Region hand) {
		return battlefieldCardHeight(battlefield.content(), hand);
	}

	/** Same, for the part of the battlefield where the cards go. */
	public static int battlefieldCardHeight(Box content, Region hand) {
		return battlefieldCardHeight(content, hand, false);
	}

	/**
	 * Same, for a battlefield of one row of cards (the lands are not in a row of their own: two tables top and bottom,
	 * where each table is low) or of two rows.
	 */
	public static int battlefieldCardHeight(Region battlefield, Region hand, boolean singleRow) {
		return battlefieldCardHeight(battlefield.content(), hand, singleRow);
	}

	public static int battlefieldCardHeight(Box content, Region hand, boolean singleRow) {
		int rows = singleRow ? 1 : 2;
		int fit = (content.height - (rows + 1) * GAP) / rows;
		int h = Math.min(fit, hand == null ? Integer.MAX_VALUE : singleRowCardHeight(hand));
		return Math.max(h, MIN_CARD_HEIGHT);
	}

	/** How small the cards of the hand may get, at most, to overlap less (part of their height when they have the room). */
	static final double HAND_MIN_SHRINK = 0.7;

	/**
	 * The cards of the hand: one row, a little smaller than the biggest size when that avoids the overlap (a card that is
	 * overlapped hides the cost of the one before it). They are never smaller than {@link #HAND_MIN_SHRINK} of the size
	 * they have with the room, and overlap only when they still do not fit then.
	 */
	public static List<Slot> handSlots(Box area, boolean[] tapped, int maxCardHeight) {
		int n = tapped.length;
		if (n < 2)
			return slots(area, tapped, 1, maxCardHeight);
		int full = layout(area, tapped, 1, maxCardHeight).cardHeight;
		int floor = Math.max(MIN_CARD_HEIGHT, (int) (full * HAND_MIN_SHRINK));
		int usableW = area.width - 2 * GAP;
		int h = full;
		while (h > floor && naturalWidth(tapped, 0, n, h) > usableW)
			h -= 2;
		return slots(area, tapped, 1, Math.min(full, Math.max(h, floor)));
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

	/**
	 * The cards of the battlefield: when there are lands, they are in a row of their own, the second row (the one next
	 * to the hand: at the bottom, or at the top for the table whose hand is on top), the other cards in the first row.
	 * Without land, all the cards are laid out together.
	 *
	 * @param land
	 *            for each card, whether it is a land
	 * @param landsOnTop
	 *            the row of the lands is the top one (the hand is on top)
	 */
	public static List<Slot> battlefieldSlots(Box area, boolean[] tapped, boolean[] land, int maxCardHeight,
			boolean landsOnTop) {
		return battlefieldSlots(area, tapped, land, maxCardHeight, landsOnTop, false);
	}

	/**
	 * @param singleRow
	 *            all the cards (lands too) are in one row, as big as the height allows; they overlap when there are too
	 *            many for the width
	 */
	public static List<Slot> battlefieldSlots(Box area, boolean[] tapped, boolean[] land, int maxCardHeight,
			boolean landsOnTop, boolean singleRow) {
		if (singleRow)
			return slots(area, tapped, 1, maxCardHeight);
		boolean anyLand = false;
		for (boolean l : land)
			anyLand |= l;
		if (!anyLand)
			return slots(area, tapped, 3, maxCardHeight);
		int half = area.height / 2;
		Box top = new Box(area.x, area.y, area.width, half);
		Box bottom = new Box(area.x, area.y + half, area.width, area.height - half);
		List<Slot> res = new ArrayList<>(tapped.length);
		for (int pass = 0; pass < 2; pass++) {
			boolean lands = pass == 0;
			List<Integer> index = new ArrayList<>();
			for (int i = 0; i < tapped.length; i++)
				if (land[i] == lands)
					index.add(i);
			if (index.isEmpty())
				continue;
			boolean[] t = new boolean[index.size()];
			for (int i = 0; i < t.length; i++)
				t[i] = tapped[index.get(i)];
			Box row = lands == landsOnTop ? top : bottom;
			for (Slot s : slots(row, t, 1, maxCardHeight))
				res.add(new Slot(index.get(s.index), s.box, s.tapped));
		}
		return res;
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
