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

import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Box;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Region;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Slot;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.StackSide;

import junit.framework.TestCase;

/**
 * Two tables top and bottom are low: the battlefield is one row of cards (lands included) so that the cards are big.
 * The layout part is plain JUnit; the canvas part needs a display (JUnit Plug-in Test, AllUiTests.launch).
 */
public class TableTopSingleRowTest extends TestCase {
	private static Region battle(List<Region> regions) {
		return TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
	}

	public void testOneRowCardsAreBiggerThanTwoRows() {
		List<Region> r = TableTopLayout.regions(900, 420, EnumSet.noneOf(Zone.class), false, true);
		Region hand = TableTopLayout.find(r, Zone.HAND, false);
		int two = TableTopLayout.battlefieldCardHeight(battle(r), hand, false);
		int one = TableTopLayout.battlefieldCardHeight(battle(r), hand, true);
		assertTrue(one + " > " + two, one > two);
	}

	public void testOldSignatureIsTwoRows() {
		List<Region> r = TableTopLayout.regions(900, 420, EnumSet.noneOf(Zone.class), false, true);
		Region hand = TableTopLayout.find(r, Zone.HAND, false);
		assertEquals(TableTopLayout.battlefieldCardHeight(battle(r), hand, false),
				TableTopLayout.battlefieldCardHeight(battle(r), hand));
	}

	public void testOneRowNeverBiggerThanTheHandCards() {
		List<Region> r = TableTopLayout.regions(900, 420, EnumSet.noneOf(Zone.class), false, true);
		Region hand = TableTopLayout.find(r, Zone.HAND, false);
		assertTrue(TableTopLayout.battlefieldCardHeight(battle(r), hand, true) <= Math.max(TableTopLayout.MIN_CARD_HEIGHT,
				TableTopLayout.singleRowCardHeight(hand)));
	}

	public void testLandsAndOthersShareTheRow() {
		Box area = new Box(0, 0, 900, 220);
		boolean[] tapped = new boolean[4];
		boolean[] land = { true, false, true, false };
		List<Slot> two = TableTopLayout.battlefieldSlots(area, tapped, land, 150, false, false);
		List<Slot> one = TableTopLayout.battlefieldSlots(area, tapped, land, 150, false, true);
		assertEquals(4, one.size());
		for (Slot s : one)
			assertEquals(one.get(0).box.y, s.box.y);
		assertTrue("two rows: lands apart", byIndex(two, 0).box.y != byIndex(two, 1).box.y);
	}

	private static Slot byIndex(List<Slot> slots, int index) {
		for (Slot s : slots)
			if (s.index == index)
				return s;
		throw new AssertionError("no slot " + index);
	}

	public void testOneRowKeepsTheOrderOfTheCards() {
		Box area = new Box(0, 0, 900, 220);
		List<Slot> one = TableTopLayout.battlefieldSlots(area, new boolean[3], new boolean[] { true, false, true }, 150, true,
				true);
		for (int i = 1; i < one.size(); i++)
			assertTrue(one.get(i).box.x > one.get(i - 1).box.x);
	}

	public void testManyCardsOverlapInTheRow() {
		Box area = new Box(0, 0, 400, 220);
		boolean[] t = new boolean[30];
		List<Slot> one = TableTopLayout.battlefieldSlots(area, t, new boolean[30], 150, false, true);
		assertEquals(30, one.size());
		Slot last = one.get(29);
		assertTrue(last.box.x + last.box.width <= area.x + area.width);
		assertEquals(one.get(0).box.y, last.box.y);
	}

	// ---- the canvas

	private Shell shell;
	private TableTopCanvas canvas;
	private TableTopViewer viewer;

	private void open() {
		shell = new Shell(Display.getDefault());
		viewer = new TableTopViewer(shell);
		canvas = viewer.getCanvas();
		canvas.setBounds(0, 0, 900, 420);
	}

	@Override
	protected void tearDown() {
		if (shell != null)
			shell.dispose();
	}

	public void testCanvasAloneKeepsTwoRows() {
		open();
		assertFalse(canvas.singleRowBattlefield());
		canvas.setPlayer(1, true, StackSide.TOP); // no opponent: still alone
		assertFalse(canvas.singleRowBattlefield());
	}

	public void testCanvasTopBottomIsOneRow() {
		open();
		canvas.setOpponentName("Other deck");
		canvas.setPlayer(1, true, StackSide.BOTTOM);
		assertTrue(canvas.singleRowBattlefield());
		canvas.setPlayer(2, false, StackSide.TOP);
		assertTrue(canvas.singleRowBattlefield());
	}

	public void testCanvasSideBySideKeepsTwoRows() {
		open();
		canvas.setOpponentName("Other deck");
		canvas.setPlayer(1, true, StackSide.RIGHT);
		assertFalse(canvas.singleRowBattlefield());
		canvas.setPlayer(2, true, StackSide.LEFT);
		assertFalse(canvas.singleRowBattlefield());
	}

	// ---- the zones share the height

	public void testSingleRowSharesTheHeightBetweenHandAndBattlefield() {
		List<Region> r = TableTopLayout.regions(900, 440, EnumSet.noneOf(Zone.class), false, false, true, 0);
		Region hand = TableTopLayout.find(r, Zone.HAND, false);
		assertTrue(Math.abs(battle(r).box.height - hand.box.height) <= 1);
		assertEquals(440, battle(r).box.height + hand.box.height);
		assertEquals(TableTopLayout.singleRowCardHeight(hand),
				TableTopLayout.battlefieldCardHeight(battle(r), hand, true));
	}

	public void testSingleRowCardsAreBiggerThanBefore() {
		List<Region> old = TableTopLayout.regions(900, 440, EnumSet.noneOf(Zone.class), false, false);
		List<Region> one = TableTopLayout.regions(900, 440, EnumSet.noneOf(Zone.class), false, false, true, 0);
		assertTrue(TableTopLayout.singleRowCardHeight(TableTopLayout.find(one, Zone.HAND, false)) > TableTopLayout
				.singleRowCardHeight(TableTopLayout.find(old, Zone.HAND, false)));
	}

	public void testSingleRowWithoutReserveIsTheSameAsTheOldSignatureFlagOff() {
		List<Region> a = TableTopLayout.regions(900, 440, EnumSet.noneOf(Zone.class), true, true);
		List<Region> b = TableTopLayout.regions(900, 440, EnumSet.noneOf(Zone.class), true, true, false, 0);
		assertEquals(a.toString(), b.toString());
	}

	public void testReservedRoomHoldsTheStackPanel() {
		int panel = TableTopLayout.stackPanelHeight(100);
		List<Region> r = TableTopLayout.regions(900, 440, EnumSet.noneOf(Zone.class), false, false, true, panel);
		List<Region> with = TableTopLayout.withStack(r, StackSide.TOP, 100, false);
		Region stack = TableTopLayout.find(with, Zone.STACK, false);
		assertNotNull(stack);
		assertEquals(panel, stack.box.height);
		Region hand = TableTopLayout.find(with, Zone.HAND, false);
		assertTrue(Math.abs(battle(with).box.height - hand.box.height) <= 1);
	}

	public void testColumnTakesTheWidthOfTheMainZonesOnly() {
		for (boolean left : new boolean[] { false, true }) {
			List<Region> bare = TableTopLayout.regions(1000, 440, EnumSet.noneOf(Zone.class), left, false, true, 0);
			List<Region> col = TableTopLayout.regions(1000, 440, EnumSet.noneOf(Zone.class), left, false, true, 0, 150);
			Region stack = TableTopLayout.find(col, Zone.STACK, false);
			assertNotNull(stack);
			assertEquals(150, stack.box.width);
			assertEquals(440, stack.box.height);
			assertFalse(stack.horizontal);
			assertEquals(battle(bare).box.width - 150, battle(col).box.width);
			assertEquals(battle(bare).box.x, battle(col).box.x);
			assertEquals(battle(col).box.x + battle(col).box.width, stack.box.x);
			// the piles do not move
			assertEquals(TableTopLayout.find(bare, Zone.LIBRARY, true).box.toString(),
					TableTopLayout.find(col, Zone.LIBRARY, true).box.toString());
			assertEquals(battle(bare).box.height, battle(col).box.height);
		}
	}

	public void testColumnZeroIsNoColumn() {
		List<Region> a = TableTopLayout.regions(1000, 440, EnumSet.noneOf(Zone.class), false, true, true, 0);
		List<Region> b = TableTopLayout.regions(1000, 440, EnumSet.noneOf(Zone.class), false, true, true, 0, 0);
		assertEquals(a.toString(), b.toString());
		assertNull(TableTopLayout.find(b, Zone.STACK, false));
	}

	public void testNoRoomCheckStillRefusesAnImpossiblePanel() {
		List<Region> r = TableTopLayout.regions(900, 100, EnumSet.noneOf(Zone.class), false, false, true, 0);
		List<Region> with = TableTopLayout.withStack(r, StackSide.TOP, 500, false);
		assertNull(TableTopLayout.find(with, Zone.STACK, false));
	}

	// ---- the canvas: the stack with one row, the hand overlap

	private static MagicCardGame card(int id, Zone zone, String name, String type) {
		MagicCard mc = new MagicCard();
		mc.setName(name);
		mc.setType(type);
		MagicCardGame g = new MagicCardGame(mc);
		g.setDrawId(id);
		g.setArrival(id);
		g.setZone(zone);
		return g;
	}

	public void testHandCardsOverlapByTheirLeftPart() {
		open();
		shell.setSize(940, 460);
		List<MagicCardGame> hand = new ArrayList<>();
		for (int i = 0; i < 24; i++)
			hand.add(card(i + 1, Zone.HAND, "Card " + i, "Creature"));
		viewer.setInput(hand);
		Region r = TableTopLayout.find(canvas.regionsForTest(), Zone.HAND, false);
		boolean[] t = new boolean[24];
		List<Slot> slots = TableTopLayout.handSlots(r.content(), t, TableTopLayout.singleRowCardHeight(r));
		Slot first = slots.get(0);
		Slot second = slots.get(1);
		assertTrue("they overlap", first.box.x + first.box.width > second.box.x);
		int y = first.box.y + first.box.height / 2;
		// the front-most card at a point is the first of the hand that covers it
		for (int x = first.box.x; x < slots.get(23).box.x + slots.get(23).box.width; x += 7) {
			int expected = -1;
			for (int i = 0; i < slots.size() && expected < 0; i++)
				if (slots.get(i).box.contains(x, y))
					expected = i;
			if (expected >= 0)
				assertEquals("at x=" + x, hand.get(expected), canvas.cardAt(x, y));
		}
		// the cost, at the right edge of the first card, is not covered by the next ones
		assertEquals(hand.get(0), canvas.cardAt(first.box.x + first.box.width - 2, y));
	}

	public void testCanvasStackIsAColumnAtTheRightWithAStack() {
		open();
		shell.setSize(940, 460);
		canvas.setOpponentName("Other deck");
		canvas.setPlayer(1, true, StackSide.TOP);
		List<MagicCardGame> cards = new ArrayList<>();
		cards.add(card(1, Zone.STACK, "Spell", "Instant"));
		cards.add(card(2, Zone.BATTLEFIELD, "Bear", "Creature"));
		cards.add(card(3, Zone.HAND, "Card", "Creature"));
		viewer.setInput(cards);
		List<Region> regions = canvas.regionsForTest();
		Region stack = TableTopLayout.find(regions, Zone.STACK, false);
		assertNotNull("the stack panel", stack);
		assertFalse("a column, not a third row", stack.horizontal);
		assertEquals("as high as the table, less the room of the active player mark", canvas.getClientArea().height - canvas.pillStrip(), stack.box.height);
		Region battle = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		Region hand = TableTopLayout.find(regions, Zone.HAND, false);
		assertEquals("at the right of the battlefield", battle.box.x + battle.box.width, stack.box.x);
		assertEquals("and of the hand", hand.box.x + hand.box.width, stack.box.x);
		// the cards keep the same size as without a stack: only the width is lost
		canvas.setPlayer(1, true, StackSide.TOP);
		viewer.setInput(new ArrayList<>(cards.subList(1, 3)));
		Region bare = TableTopLayout.find(canvas.regionsForTest(), Zone.BATTLEFIELD, false);
		assertEquals(bare.box.height, battle.box.height);
		assertTrue(battle.box.width < bare.box.width);
	}

	public void testCanvasWithoutStackHasNoPanelAndSharesTheHeight() {
		open();
		canvas.setOpponentName("Other deck");
		canvas.setPlayer(2, false, StackSide.BOTTOM);
		viewer.setInput(new ArrayList<>(List.of(card(1, Zone.HAND, "Card", "Creature"))));
		List<Region> regions = canvas.regionsForTest();
		assertNull(TableTopLayout.find(regions, Zone.STACK, false));
		assertTrue(Math.abs(TableTopLayout.find(regions, Zone.BATTLEFIELD, false).box.height
				- TableTopLayout.find(regions, Zone.HAND, false).box.height) <= 1);
	}
}
