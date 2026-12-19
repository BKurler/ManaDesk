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

import java.util.EnumSet;
import java.util.List;

import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Box;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Region;

import junit.framework.TestCase;

/**
 * The stack zone and the Draw button of the table: pure geometry, no display needed. Plain JUnit, also run in AllTests.
 */
public class TableTopStackTest extends TestCase {
	private static final int W = 1200;
	private static final int H = 800;

	public void testNoStackPanelByDefault() {
		assertNull(TableTopLayout.find(TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class)), Zone.STACK, false));
	}

	public void testStackPanelAtTheRightEdgeOfTheBattlefield() {
		List<Region> base = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		Region battle = TableTopLayout.find(base, Zone.BATTLEFIELD, false);
		List<Region> regions = TableTopLayout.withStack(base, true, 150);
		Region stack = TableTopLayout.find(regions, Zone.STACK, false);
		Region reduced = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		assertNotNull(stack);
		assertFalse(stack.pile);
		assertEquals("same height as the battlefield", battle.box.height, stack.box.height);
		assertEquals("at its right edge", battle.box.x + battle.box.width, stack.box.x + stack.box.width);
		assertEquals("the battlefield loses that room", battle.box.width, reduced.box.width + stack.box.width);
		assertFalse(stack.box.intersects(reduced.box));
		assertNotNull("the other zones stay", TableTopLayout.find(regions, Zone.HAND, false));
	}

	public void testStackPanelAtTheLeftEdgeFacingTheOtherTable() {
		List<Region> base = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		Region battle = TableTopLayout.find(base, Zone.BATTLEFIELD, false);
		List<Region> regions = TableTopLayout.withStack(base, false, 150);
		Region stack = TableTopLayout.find(regions, Zone.STACK, false);
		Region reduced = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		assertEquals(battle.box.x, stack.box.x);
		assertEquals(stack.box.x + stack.box.width, reduced.box.x);
	}

	public void testStackSlotsShowTheNameOfEveryCardAndTheTopOneLast() {
		Region stack = TableTopLayout.find(
				TableTopLayout.withStack(TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class)), true, 150), Zone.STACK,
				false);
		List<TableTopLayout.Slot> slots = TableTopLayout.stackSlots(stack, 4);
		assertEquals(4, slots.size());
		for (int i = 1; i < slots.size(); i++) {
			int shown = slots.get(i).box.y - slots.get(i - 1).box.y;
			assertTrue("the top of each card, with its name, is not covered: " + shown, shown >= TableTopLayout.STACK_MIN_STEP);
		}
		for (TableTopLayout.Slot s : slots)
			assertTrue("inside the panel " + s, s.box.y + s.box.height <= stack.box.y + stack.box.height);
		assertEquals(0, slots.get(3).index + 0 - 3);
	}

	public void testStackSlotsOfAShortPanelStayInside() {
		Region stack = TableTopLayout.find(
				TableTopLayout.withStack(TableTopLayout.regions(500, 300, EnumSet.noneOf(Zone.class)), true, 150), Zone.STACK,
				false);
		if (stack == null)
			return; // no room for a panel in such a small table
		for (TableTopLayout.Slot s : TableTopLayout.stackSlots(stack, 12))
			assertTrue("inside the panel " + s + " " + stack, s.box.y + s.box.height <= stack.box.y + stack.box.height + 1);
	}

	public void testEndTurnButtonIsUnderTheDrawButton() {
		Region lib = TableTopLayout.find(TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class)), Zone.LIBRARY, true);
		Box draw = TableTopLayout.drawButton(lib);
		Box end = TableTopLayout.endTurnButton(lib);
		assertNotNull(end);
		assertEquals(draw.x, end.x);
		assertTrue(end.y >= draw.y + draw.height);
		assertFalse(end.intersects(draw));
		assertTrue(end.y + end.height <= lib.box.y + lib.box.height);
	}

	public void testButtonsAreSmall() {
		Region lib = TableTopLayout.find(TableTopLayout.regions(1600, 900, EnumSet.noneOf(Zone.class)), Zone.LIBRARY, true);
		assertTrue(TableTopLayout.nextTurnButton(lib).width <= 40);
	}

	public void testDrawButtonIsUnderTheUntapButton() {
		Region lib = TableTopLayout.find(TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class)), Zone.LIBRARY, true);
		Box untap = TableTopLayout.nextTurnButton(lib);
		Box draw = TableTopLayout.drawButton(lib);
		assertNotNull(untap);
		assertNotNull(draw);
		assertEquals("same column", untap.x, draw.x);
		assertEquals("same size", untap.width, draw.width);
		assertEquals(untap.height, draw.height);
		assertTrue("under it", draw.y >= untap.y + untap.height);
		assertFalse(untap.intersects(draw));
		assertTrue("inside the library zone", draw.y + draw.height <= lib.box.y + lib.box.height
				&& draw.x + draw.width <= lib.box.x + lib.box.width);
		Box card = TableTopLayout.pileCard(lib);
		assertTrue("not over the card", draw.x >= card.x + card.width);
	}

	public void testDrawButtonNeverLeavesItsZone() {
		for (int[] size : new int[][] { { 200, 120 }, { 300, 400 }, { 600, 450 }, { 1600, 900 } }) {
			Region lib = TableTopLayout.find(TableTopLayout.regions(size[0], size[1], EnumSet.noneOf(Zone.class)), Zone.LIBRARY, true);
			Box draw = TableTopLayout.drawButton(lib);
			if (draw != null)
				assertTrue(size[0] + "x" + size[1] + " " + draw + " " + lib, draw.y + draw.height <= lib.box.y + lib.box.height
						&& draw.x + draw.width <= lib.box.x + lib.box.width);
		}
	}

	public void testHorizontalStackAlongTheBottomOfTheTopTable() {
		List<Region> base = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		Region battle = TableTopLayout.find(base, Zone.BATTLEFIELD, false);
		List<Region> regions = TableTopLayout.withStack(base, TableTopLayout.StackSide.BOTTOM, 150);
		Region stack = TableTopLayout.find(regions, Zone.STACK, false);
		Region reduced = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		assertTrue(stack.horizontal);
		assertEquals("full width", battle.box.width, stack.box.width);
		assertEquals("at the bottom edge", battle.box.y + battle.box.height, stack.box.y + stack.box.height);
		assertEquals(battle.box.height, reduced.box.height + stack.box.height);
		assertFalse(stack.box.intersects(reduced.box));
		assertTrue("a strip, not a column", stack.box.width > stack.box.height);
	}

	public void testHorizontalStackAlongTheTopOfTheBottomTable() {
		List<Region> base = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		Region battle = TableTopLayout.find(base, Zone.BATTLEFIELD, false);
		List<Region> regions = TableTopLayout.withStack(base, TableTopLayout.StackSide.TOP, 150);
		Region stack = TableTopLayout.find(regions, Zone.STACK, false);
		Region reduced = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		assertEquals(battle.box.y, stack.box.y);
		assertEquals(stack.box.y + stack.box.height, reduced.box.y);
	}

	public void testHorizontalStackSlotsCascadeToTheRightTopOneLast() {
		Region stack = TableTopLayout.find(TableTopLayout.withStack(TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class)),
				TableTopLayout.StackSide.BOTTOM, 150), Zone.STACK, false);
		List<TableTopLayout.Slot> slots = TableTopLayout.stackSlots(stack, 5);
		assertEquals(5, slots.size());
		for (int i = 1; i < slots.size(); i++) {
			assertTrue("each card is further right", slots.get(i).box.x > slots.get(i - 1).box.x);
			assertEquals("same row", slots.get(0).box.y, slots.get(i).box.y);
		}
		for (TableTopLayout.Slot s : TableTopLayout.stackSlots(stack, 40))
			assertTrue("inside the strip " + s, s.box.x + s.box.width <= stack.box.x + stack.box.width
					&& s.box.y + s.box.height <= stack.box.y + stack.box.height);
	}

	public void testPilesWidthIsTheColumnOfThePiles() {
		for (int[] size : new int[][] { { 1200, 800 }, { 640, 480 }, { 300, 400 }, { 1900, 520 } }) {
			List<Region> regions = TableTopLayout.regions(size[0], size[1], EnumSet.noneOf(Zone.class));
			Region lib = TableTopLayout.find(regions, Zone.LIBRARY, true);
			assertEquals(size[0] + "x" + size[1], lib.box.width, TableTopLayout.pilesWidth(size[0], size[1]));
			Region battle = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
			assertEquals("the battlefield is the rest", size[0], battle.box.width + TableTopLayout.pilesWidth(size[0], size[1]));
		}
	}
}
