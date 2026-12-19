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
import java.util.EnumSet;
import java.util.List;

import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Box;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Region;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Slot;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.StackSide;

import junit.framework.TestCase;

/**
 * Invariants of the shared stack panel and of the three buttons at the right of the library, over many sizes and in
 * every arrangement: pure geometry, no display needed. Plain JUnit, also run in AllTests.
 */
public class TableTopLayoutStackInvariantsTest extends TestCase {
	private static final int[][] SIZES = { { 800, 600 }, { 1024, 768 }, { 1200, 800 }, { 1600, 900 }, { 1900, 520 },
			{ 2400, 1000 }, { 900, 900 } };

	private static boolean inside(Box b, Box outer) {
		return b.x >= outer.x && b.y >= outer.y && b.x + b.width <= outer.x + outer.width
				&& b.y + b.height <= outer.y + outer.height;
	}

	public void testStackSideKnowsItsDirection() {
		assertTrue(StackSide.TOP.isHorizontal());
		assertTrue(StackSide.BOTTOM.isHorizontal());
		assertFalse(StackSide.LEFT.isHorizontal());
		assertFalse(StackSide.RIGHT.isHorizontal());
	}

	public void testWithStackKeepsEveryRegionApartInsideTheCanvas() {
		for (int[] size : SIZES) {
			for (StackSide side : StackSide.values()) {
				for (boolean pilesLeft : new boolean[] { false, true }) {
					for (boolean handOnTop : new boolean[] { false, true }) {
						List<Region> base = TableTopLayout.regions(size[0], size[1], EnumSet.noneOf(Zone.class), pilesLeft,
								handOnTop);
						List<Region> regions = TableTopLayout.withStack(base, side, 150);
						String what = size[0] + "x" + size[1] + " " + side + " left=" + pilesLeft + " top=" + handOnTop;
						Box canvas = new Box(0, 0, size[0], size[1]);
						for (Region r : regions)
							assertTrue(what + ": " + r + " in canvas", inside(r.box, canvas));
						for (int i = 0; i < regions.size(); i++)
							for (int j = i + 1; j < regions.size(); j++)
								assertFalse(what + ": " + regions.get(i) + " overlaps " + regions.get(j),
										regions.get(i).box.intersects(regions.get(j).box));
						assertNotNull(what, TableTopLayout.find(regions, Zone.BATTLEFIELD, false));
						assertNotNull(what, TableTopLayout.find(regions, Zone.HAND, false));
					}
				}
			}
		}
	}

	public void testWithStackKeepsTheOtherRegionsAsTheyAre() {
		for (int[] size : SIZES) {
			List<Region> base = TableTopLayout.regions(size[0], size[1], EnumSet.of(Zone.GRAVEYARD));
			for (StackSide side : StackSide.values()) {
				List<Region> regions = TableTopLayout.withStack(base, side, 120);
				for (Zone z : new Zone[] { Zone.HAND, Zone.GRAVEYARD }) {
					assertEquals(size[0] + "x" + size[1] + " " + z, TableTopLayout.find(base, z, false).box,
							TableTopLayout.find(regions, z, false).box);
				}
				for (Zone z : new Zone[] { Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE })
					assertEquals(TableTopLayout.find(base, z, true).box, TableTopLayout.find(regions, z, true).box);
			}
		}
	}

	public void testBattlefieldAndPanelTogetherAreTheWholeBattlefield() {
		for (int[] size : SIZES) {
			List<Region> base = TableTopLayout.regions(size[0], size[1], EnumSet.noneOf(Zone.class));
			Region battle = TableTopLayout.find(base, Zone.BATTLEFIELD, false);
			for (StackSide side : StackSide.values()) {
				List<Region> regions = TableTopLayout.withStack(base, side, 140);
				Region stack = TableTopLayout.find(regions, Zone.STACK, false);
				if (stack == null) { // no room: the list is the same
					assertSame(base, regions);
					continue;
				}
				Region rest = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
				int area = rest.box.width * rest.box.height + stack.box.width * stack.box.height;
				assertEquals(size[0] + "x" + size[1] + " " + side, battle.box.width * battle.box.height, area);
				assertEquals(side.isHorizontal(), stack.horizontal);
			}
		}
	}

	public void testNoRoomForAPanelLeavesTheRegionsAlone() {
		List<Region> base = TableTopLayout.regions(300, 200, EnumSet.noneOf(Zone.class));
		assertSame(base, TableTopLayout.withStack(base, StackSide.RIGHT, 190));
		assertSame(base, TableTopLayout.withStack(base, StackSide.BOTTOM, 190));
	}

	public void testWithStackBooleanIsRightOrLeft() {
		List<Region> base = TableTopLayout.regions(1200, 800, EnumSet.noneOf(Zone.class));
		Region right = TableTopLayout.find(TableTopLayout.withStack(base, true, 150), Zone.STACK, false);
		Region left = TableTopLayout.find(TableTopLayout.withStack(base, false, 150), Zone.STACK, false);
		assertTrue(right.box.x > left.box.x);
		assertFalse(right.horizontal);
		assertFalse(left.horizontal);
	}

	public void testPanelIsFacingTheOtherTable() {
		List<Region> base = TableTopLayout.regions(1200, 800, EnumSet.noneOf(Zone.class));
		Region battle = TableTopLayout.find(base, Zone.BATTLEFIELD, false);
		Region top = TableTopLayout.find(TableTopLayout.withStack(base, StackSide.TOP, 140), Zone.STACK, false);
		Region bottom = TableTopLayout.find(TableTopLayout.withStack(base, StackSide.BOTTOM, 140), Zone.STACK, false);
		assertEquals(battle.box.y, top.box.y);
		assertEquals(battle.box.y + battle.box.height, bottom.box.y + bottom.box.height);
		assertEquals(battle.box.width, top.box.width);
		assertEquals(battle.box.width, bottom.box.width);
	}

	public void testStackSlotsInEveryPanel() {
		for (int[] size : SIZES) {
			List<Region> base = TableTopLayout.regions(size[0], size[1], EnumSet.noneOf(Zone.class));
			for (StackSide side : StackSide.values()) {
				Region stack = TableTopLayout.find(TableTopLayout.withStack(base, side, 140), Zone.STACK, false);
				if (stack == null)
					continue;
				assertTrue(TableTopLayout.stackSlots(stack, 0).isEmpty());
				for (int n : new int[] { 1, 2, 3, 5, 8, 13, 30 }) {
					List<Slot> slots = TableTopLayout.stackSlots(stack, n);
					String what = size[0] + "x" + size[1] + " " + side + " n=" + n;
					assertEquals(what, n, slots.size());
					for (int i = 0; i < n; i++) {
						Slot s = slots.get(i);
						assertEquals(what, i, s.index);
						assertTrue(what + " " + s + " in " + stack.box, inside(s.box, stack.box));
						assertEquals("same size " + what, slots.get(0).box.width, s.box.width);
						assertEquals("same size " + what, slots.get(0).box.height, s.box.height);
						if (i > 0) {
							if (side.isHorizontal())
								assertTrue(what + ": further right", s.box.x > slots.get(i - 1).box.x);
							else
								assertTrue(what + ": lower", s.box.y > slots.get(i - 1).box.y);
						}
					}
				}
			}
		}
	}

	public void testSingleCardOfTheStackIsFullyInTheMiddleOfTheColumn() {
		Region stack = TableTopLayout.find(TableTopLayout.withStack(TableTopLayout.regions(1200, 800, EnumSet.noneOf(Zone.class)),
				StackSide.RIGHT, 150), Zone.STACK, false);
		Slot only = TableTopLayout.stackSlots(stack, 1).get(0);
		Box c = stack.content();
		assertEquals(c.y, only.box.y);
		assertTrue("centered", Math.abs((only.box.x + only.box.width / 2) - (c.x + c.width / 2)) <= 1);
	}

	public void testButtonsAreInAColumnAtTheRightOfTheLibrary() {
		for (int[] size : SIZES) {
			for (boolean pilesLeft : new boolean[] { false, true }) {
				List<Region> regions = TableTopLayout.regions(size[0], size[1], EnumSet.noneOf(Zone.class), pilesLeft, false);
				Region lib = TableTopLayout.find(regions, Zone.LIBRARY, true);
				Box card = TableTopLayout.pileCard(lib);
				Box untap = TableTopLayout.nextTurnButton(lib);
				Box draw = TableTopLayout.drawButton(lib);
				Box end = TableTopLayout.endTurnButton(lib);
				String what = size[0] + "x" + size[1] + " left=" + pilesLeft;
				assertNotNull(what, untap);
				List<Box> boxes = new ArrayList<>();
				boxes.add(untap);
				if (draw != null)
					boxes.add(draw);
				if (end != null) {
					assertNotNull("no end button without a draw one " + what, draw);
					boxes.add(end);
				}
				for (int i = 0; i < boxes.size(); i++) {
					Box b = boxes.get(i);
					assertTrue(what + " not over the card", b.x >= card.x + card.width);
					assertTrue(what + " inside the zone " + b, inside(b, lib.box));
					assertTrue(what + " small", b.width <= TableTopLayout.MAX_BUTTON_WIDTH);
					assertEquals(what + " same column", untap.x, b.x);
					assertEquals(what + " same size", untap.width, b.width);
					assertEquals(what + " same size", untap.height, b.height);
					for (int j = i + 1; j < boxes.size(); j++) {
						assertFalse(what + " apart", b.intersects(boxes.get(j)));
						assertTrue(what + " top down: untap, draw, end turn", boxes.get(j).y > b.y);
					}
				}
			}
		}
	}

	public void testPilesWidthNeverExceedsTheCanvas() {
		int last = 0;
		for (int w = 100; w <= 2400; w += 100) {
			int piles = TableTopLayout.pilesWidth(w, 800);
			assertTrue(piles <= w);
			assertTrue("never negative", piles > 0);
			assertTrue("grows with the canvas (at most)", piles >= last - 0);
			last = piles;
		}
	}
}
