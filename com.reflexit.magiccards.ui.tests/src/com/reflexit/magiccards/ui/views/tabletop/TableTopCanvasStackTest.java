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
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Box;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Region;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.StackSide;

import junit.framework.TestCase;

/**
 * The shared stack, the big buttons and the library search on a real canvas. Needs a display: runs as a JUnit Plug-in
 * Test (AllUiTests.launch) in AllTests.
 */
public class TableTopCanvasStackTest extends TestCase {
	private Shell shell;
	private TableTopViewer viewer;
	private TableTopCanvas canvas;

	@Override
	protected void setUp() {
		shell = new Shell(Display.getDefault());
		shell.setSize(1100, 760);
		viewer = new TableTopViewer(shell);
		canvas = viewer.getCanvas();
		canvas.setBounds(0, 0, 1080, 720);
	}

	@Override
	protected void tearDown() {
		shell.dispose();
	}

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

	private void flush() {
		canvas.update();
		while (Display.getDefault().readAndDispatch()) {
			// let the paint and the asynchronous calls happen
		}
	}

	private void click(int button, int x, int y) {
		org.eclipse.swt.widgets.Event e = new org.eclipse.swt.widgets.Event();
		e.button = button;
		e.x = x;
		e.y = y;
		canvas.notifyListeners(org.eclipse.swt.SWT.MouseDown, e);
	}

	private static org.eclipse.swt.graphics.Point middle(Box b) {
		return new org.eclipse.swt.graphics.Point(b.x + b.width / 2, b.y + b.height / 2);
	}

	private List<MagicCardGame> stackOf(int n) {
		List<MagicCardGame> l = new ArrayList<>();
		for (int i = 0; i < n; i++)
			l.add(card(i + 1, Zone.STACK, "Spell " + i, "Instant"));
		return l;
	}

	private Region stackRegion() {
		return TableTopLayout.find(canvas.regionsForTest(), Zone.STACK, false);
	}

	public void testNoStackPanelWithoutStackCards() {
		viewer.setInput(new ArrayList<>(Arrays.asList(card(1, Zone.HAND, "Hand", "Creature"))));
		assertNull(stackRegion());
	}

	public void testStackPanelAppearsWithStackCards() {
		viewer.setInput(stackOf(2));
		flush();
		Region stack = stackRegion();
		assertNotNull(stack);
		assertFalse(stack.horizontal);
		assertNotNull("the battlefield stays", TableTopLayout.find(canvas.regionsForTest(), Zone.BATTLEFIELD, false));
	}

	public void testPanelFollowsTheSideGivenByThePage() {
		viewer.setInput(stackOf(2));
		canvas.setPlayer(1, true, StackSide.LEFT);
		Region left = stackRegion();
		canvas.setPlayer(1, true, StackSide.RIGHT);
		Region right = stackRegion();
		assertTrue(left.box.x < right.box.x);
		canvas.setPlayer(2, true, StackSide.BOTTOM);
		Region bottom = stackRegion();
		assertTrue(bottom.horizontal);
		assertTrue(bottom.box.y > left.box.y || bottom.box.height < left.box.height);
		canvas.setPlayer(2, true, StackSide.TOP);
		assertTrue(stackRegion().horizontal);
	}

	public void testClickOnTheCardsOfTheStackSelectsTheOneUnderThePointer() {
		List<MagicCardGame> cards = stackOf(3);
		viewer.setInput(cards);
		flush();
		List<TableTopLayout.Slot> slots = TableTopLayout.stackSlots(stackRegion(), 3);
		Box top = slots.get(2).box;
		click(1, middle(top).x, middle(top).y);
		assertSame("the last card (on top) is fully shown", cards.get(2),
				((IStructuredSelection) viewer.getSelection()).getFirstElement());
		Box first = slots.get(0).box;
		click(1, first.x + first.width / 2, first.y + 3); // the strip of its name, not covered by the next card
		assertSame(cards.get(0), ((IStructuredSelection) viewer.getSelection()).getFirstElement());
	}

	public void testClickOnTheHorizontalStack() {
		List<MagicCardGame> cards = stackOf(3);
		viewer.setInput(cards);
		canvas.setPlayer(1, true, StackSide.BOTTOM);
		flush();
		List<TableTopLayout.Slot> slots = TableTopLayout.stackSlots(stackRegion(), 3);
		Box first = slots.get(0).box;
		click(1, first.x + 5, first.y + first.height / 2); // the left strip of the first card
		assertSame(cards.get(0), ((IStructuredSelection) viewer.getSelection()).getFirstElement());
	}

	public void testStackCardsAreListedForTheArrowKeys() {
		List<MagicCardGame> cards = stackOf(3);
		viewer.setInput(cards);
		viewer.setSelection(new org.eclipse.jface.viewers.StructuredSelection(cards.get(0)));
		canvas.moveSelection(1);
		assertSame("right: the next card of the stack", cards.get(1),
				((IStructuredSelection) viewer.getSelection()).getFirstElement());
		canvas.moveSelection(1);
		canvas.moveSelection(1);
		assertSame("it stops at the top of the stack", cards.get(2),
				((IStructuredSelection) viewer.getSelection()).getFirstElement());
		canvas.moveSelection(-1);
		assertSame(cards.get(1), ((IStructuredSelection) viewer.getSelection()).getFirstElement());
	}

	public void testWhoCastTheCardOfTheStack() {
		MagicCardGame mine = card(1, Zone.STACK, "Bolt", "Instant");
		MagicCardGame theirs = card(2, Zone.STACK, "Giant Growth", "Instant");
		MagicCardGame inHand = card(3, Zone.HAND, "Forest", "Land");
		viewer.setInput(new ArrayList<>(Arrays.asList(mine, theirs, inHand)));
		canvas.setOwnerFunction(c -> c == theirs ? 2 : 1);
		canvas.setPlayerNames("Burn", "Elves");
		assertNull("alone, nobody to tell", canvas.stackOwnerTip(mine));
		canvas.setOpponentName("Elves");
		assertEquals("Cast by Burn", canvas.stackOwnerTip(mine));
		assertEquals("Cast by Elves", canvas.stackOwnerTip(theirs));
		assertNull("only the stack tells", canvas.stackOwnerTip(inHand));
		assertNull(canvas.stackOwnerTip(null));
	}

	public void testOwnerTipWithoutNames() {
		MagicCardGame mine = card(1, Zone.STACK, "Bolt", "Instant");
		viewer.setInput(new ArrayList<>(Arrays.asList(mine)));
		canvas.setOpponentName("Elves");
		canvas.setOwnerFunction(c -> 2);
		assertEquals("Player 2" + "", canvas.stackOwnerTip(mine).replace("Cast by ", ""));
	}

	public void testSelectedStackCardStaysSelectedAndPaints() {
		List<MagicCardGame> cards = stackOf(3);
		viewer.setInput(cards);
		canvas.setOpponentName("Elves");
		canvas.setOwnerFunction(c -> c == cards.get(1) ? 2 : 1);
		canvas.setPlayerNames("A", "B");
		viewer.setSelection(new org.eclipse.jface.viewers.StructuredSelection(cards.get(1)));
		flush(); // paints the owner outline and the selection around it
		assertEquals(1, ((IStructuredSelection) viewer.getSelection()).size());
	}

	public void testPaintsEveryArrangementWithPlayersAndStack() {
		List<MagicCardGame> cards = stackOf(6);
		for (int i = 0; i < 5; i++)
			cards.add(card(10 + i, Zone.BATTLEFIELD, "Forest " + i, "Basic Land - Forest"));
		for (int i = 0; i < 7; i++)
			cards.add(card(20 + i, Zone.HAND, "Card " + i, "Creature"));
		viewer.setInput(cards);
		canvas.setOpponentName("Elves");
		canvas.setPlayerNames("Burn", "Elves");
		for (StackSide side : StackSide.values()) {
			for (boolean active : new boolean[] { true, false }) {
				for (int number = 1; number <= 2; number++) {
					canvas.setPlayer(number, active, side);
					canvas.setPilesLeft(side == StackSide.RIGHT);
					canvas.setHandOnTop(side == StackSide.BOTTOM);
					flush();
				}
			}
		}
		assertFalse(canvas.isDisposed());
	}

	public void testPaintsWithTheStackAndAnExpandedLibraryAndTheSearch() {
		List<MagicCardGame> cards = stackOf(4);
		for (int i = 0; i < 12; i++)
			cards.add(card(40 + i, Zone.LIBRARY, "Lib " + i, i % 3 == 0 ? "Basic Land - Forest" : "Creature"));
		viewer.setInput(cards);
		viewer.setExpandedZones(EnumSet.of(Zone.LIBRARY));
		canvas.setLibraryFilter("land");
		flush();
		canvas.setLibraryFilter("o:nothing");
		flush();
		canvas.setLibraryFilter("");
		flush();
		assertFalse(canvas.isDisposed());
	}

	// ---- the big buttons

	private AtomicInteger[] listen() {
		AtomicInteger[] counts = { new AtomicInteger(), new AtomicInteger(), new AtomicInteger() };
		canvas.setNextTurnListener(counts[0]::incrementAndGet);
		canvas.setDrawListener(counts[1]::incrementAndGet);
		canvas.setEndTurnListener(counts[2]::incrementAndGet);
		return counts;
	}

	public void testEachButtonCallsItsOwnListener() {
		viewer.setInput(new ArrayList<>(Arrays.asList(card(1, Zone.LIBRARY, "L", "Land"))));
		flush();
		AtomicInteger[] counts = listen();
		Box[] boxes = { canvas.nextTurnButtonBox(), canvas.drawButtonBox(), canvas.endTurnButtonBox() };
		for (int i = 0; i < 3; i++) {
			assertNotNull("button " + i, boxes[i]);
			click(1, middle(boxes[i]).x, middle(boxes[i]).y);
			flush();
			for (int j = 0; j < 3; j++)
				assertEquals("button " + i + " calls " + j, j == i ? 1 : 0, counts[j].get() - (j < i ? 1 : 0));
		}
	}

	public void testDisabledButtonsDoNothingAndComeBack() {
		viewer.setInput(new ArrayList<>(Arrays.asList(card(1, Zone.LIBRARY, "L", "Land"))));
		flush();
		AtomicInteger[] counts = listen();
		canvas.setButtonStates(false, false, false);
		for (Box b : new Box[] { canvas.nextTurnButtonBox(), canvas.drawButtonBox(), canvas.endTurnButtonBox() }) {
			click(1, middle(b).x, middle(b).y);
			flush();
		}
		for (AtomicInteger c : counts)
			assertEquals("a disabled button does nothing", 0, c.get());
		canvas.setButtonStates(true, false, true); // only Draw is off
		for (Box b : new Box[] { canvas.nextTurnButtonBox(), canvas.drawButtonBox(), canvas.endTurnButtonBox() }) {
			click(1, middle(b).x, middle(b).y);
			flush();
		}
		assertEquals(1, counts[0].get());
		assertEquals(0, counts[1].get());
		assertEquals(1, counts[2].get());
	}

	public void testButtonsAreOnlyForTheLeftButton() {
		viewer.setInput(new ArrayList<>(Arrays.asList(card(1, Zone.LIBRARY, "L", "Land"))));
		flush();
		AtomicInteger[] counts = listen();
		for (Box b : new Box[] { canvas.nextTurnButtonBox(), canvas.drawButtonBox(), canvas.endTurnButtonBox() }) {
			click(3, middle(b).x, middle(b).y);
			flush();
		}
		for (AtomicInteger c : counts)
			assertEquals(0, c.get());
	}

	public void testButtonsAreSmallAndStacked() {
		viewer.setInput(new ArrayList<MagicCardGame>());
		flush();
		Box untap = canvas.nextTurnButtonBox();
		Box draw = canvas.drawButtonBox();
		Box end = canvas.endTurnButtonBox();
		assertTrue(untap.width <= 40);
		assertTrue(draw.y > untap.y);
		assertTrue(end.y > draw.y);
	}

	public void testButtonStatesCanBeSetBeforeAnyCard() {
		canvas.setButtonStates(false, true, false);
		canvas.setButtonStates(false, true, false); // the same again: nothing to do
		flush();
		assertFalse(canvas.isDisposed());
	}

	// ---- the search of the library

	public void testSearchOfTheLibraryStrip() {
		List<MagicCardGame> cards = new ArrayList<>();
		cards.add(card(1, Zone.LIBRARY, "Forest", "Basic Land - Forest"));
		cards.add(card(2, Zone.LIBRARY, "Llanowar Elves", "Creature - Elf Druid"));
		cards.add(card(3, Zone.LIBRARY, "Island", "Basic Land - Island"));
		viewer.setInput(cards);
		viewer.setExpandedZones(EnumSet.of(Zone.LIBRARY));
		assertEquals(3, canvas.shownCardsOf(Zone.LIBRARY, true).size());
		canvas.setLibraryFilter("land");
		assertEquals(2, canvas.shownCardsOf(Zone.LIBRARY, true).size());
		assertEquals("the pile always has all the cards", 3, canvas.shownCardsOf(Zone.LIBRARY, false).size());
		canvas.setLibraryFilter("  llano  ");
		assertEquals(1, canvas.shownCardsOf(Zone.LIBRARY, true).size());
		canvas.setLibraryFilter("zzz");
		assertEquals(0, canvas.shownCardsOf(Zone.LIBRARY, true).size());
		canvas.setLibraryFilter(null);
		assertEquals(3, canvas.shownCardsOf(Zone.LIBRARY, true).size());
	}

	public void testSearchFiltersTheLibraryGraveyardAndExileOnly() {
		List<MagicCardGame> cards = new ArrayList<>();
		cards.add(card(1, Zone.GRAVEYARD, "Elves", "Creature"));
		cards.add(card(2, Zone.HAND, "Elves", "Creature"));
		viewer.setInput(cards);
		canvas.setLibraryFilter("land");
		assertEquals(0, canvas.shownCardsOf(Zone.GRAVEYARD, true).size());
		assertEquals(1, canvas.shownCardsOf(Zone.HAND, true).size());
	}
}
