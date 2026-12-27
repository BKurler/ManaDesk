/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - default menu item: findItem() test, the bold one is skipped on Linux
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.tabletop;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;

import junit.framework.TestCase;

/**
 * The table-top viewer on a real shell: the input, the selection that the page's actions work on, and a
 * paint of every zone. Needs a display: runs as a JUnit Plug-in Test (AllUiTests.launch) in AllTests.
 */
public class TableTopViewerTest extends TestCase {
	private Shell shell;
	private TableTopViewer viewer;

	@Override
	protected void setUp() {
		shell = new Shell(Display.getDefault());
		shell.setSize(900, 600);
		viewer = new TableTopViewer(shell);
		viewer.getControl().setBounds(0, 0, 880, 560);
	}

	@Override
	protected void tearDown() {
		shell.dispose();
	}

	private static MagicCardGame card(int id, Zone zone) {
		MagicCardGame g = new MagicCardGame(new MagicCard());
		g.setDrawId(id);
		g.setZone(zone);
		return g;
	}

	private void flush() {
		viewer.getControl().update();
		while (Display.getDefault().readAndDispatch()) {
			// let the paint happen
		}
	}

	public void testSelectionIsTheSelectedCards() {
		MagicCardGame a = card(1, Zone.HAND);
		MagicCardGame b = card(2, Zone.BATTLEFIELD);
		viewer.setInput(new ArrayList<>(Arrays.asList(a, b)));
		assertTrue(viewer.getSelection().isEmpty());
		viewer.setSelection(new StructuredSelection(b));
		IStructuredSelection sel = (IStructuredSelection) viewer.getSelection();
		assertEquals(1, sel.size());
		assertSame(b, sel.getFirstElement());
		assertSame("the page reads the selection through the viewer", b,
				((IStructuredSelection) viewer.getSelectionProvider().getSelection()).getFirstElement());
	}

	public void testSelectionListenerIsToldWhenTheSelectionChanges() {
		MagicCardGame a = card(1, Zone.HAND);
		viewer.setInput(new ArrayList<>(Arrays.asList(a)));
		final int[] count = { 0 };
		ISelectionChangedListener l = e -> count[0]++;
		viewer.addSelectionChangedListener(l);
		viewer.setSelection(new StructuredSelection(a));
		assertTrue(count[0] > 0);
	}

	public void testCardsThatLeaveAreUnselected() {
		MagicCardGame a = card(1, Zone.HAND);
		MagicCardGame b = card(2, Zone.HAND);
		viewer.setInput(new ArrayList<>(Arrays.asList(a, b)));
		viewer.setSelection(new StructuredSelection(Arrays.asList(a, b)));
		assertEquals(2, ((IStructuredSelection) viewer.getSelection()).size());
		viewer.setInput(new ArrayList<>(Arrays.asList(b)));
		IStructuredSelection sel = (IStructuredSelection) viewer.getSelection();
		assertEquals(1, sel.size());
		assertSame(b, sel.getFirstElement());
	}

	public void testPaintsEveryZoneWithoutError() {
		List<MagicCardGame> cards = new ArrayList<>();
		int id = 0;
		for (Zone z : Zone.values()) {
			for (int i = 0; i < 12; i++) {
				MagicCardGame g = card(id++, z);
				if (z == Zone.BATTLEFIELD && i % 3 == 0)
					g.setTapped(true);
				cards.add(g);
			}
		}
		viewer.setInput(cards);
		viewer.setExpandedZones(EnumSet.of(Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE));
		flush();
		viewer.setExpandedZones(EnumSet.noneOf(Zone.class));
		viewer.setInput(new ArrayList<MagicCardGame>());
		flush();
		assertFalse(viewer.getControl().isDisposed());
	}

	public void testPaintsCounterBadges() {
		List<MagicCardGame> cards = new ArrayList<>();
		int id = 0;
		for (Zone z : new Zone[] { Zone.BATTLEFIELD, Zone.EXILE }) {
			for (int i = 0; i < 3; i++) {
				MagicCardGame g = card(id++, z);
				g.addCounter("time", 3);
				g.addCounter("+1/+1", 12);
				g.addCounter("a very long name of a counter that does not fit", 1);
				g.setTapped(i == 0 && z == Zone.BATTLEFIELD);
				cards.add(g);
			}
		}
		viewer.setInput(cards);
		flush();
		assertFalse(viewer.getControl().isDisposed());
		assertEquals("time \u00d73", TableTopCanvas.counterText("time", 3));
	}

	public void testArrowsMoveThroughTheShownList() {
		List<MagicCardGame> cards = new ArrayList<>();
		for (int i = 0; i < 4; i++)
			cards.add(card(i, Zone.GRAVEYARD));
		viewer.setInput(cards);
		viewer.setExpandedZones(EnumSet.of(Zone.GRAVEYARD));
		flush();
		TableTopCanvas c = viewer.getCanvas();
		c.moveSelection(1);
		assertEquals(Arrays.asList(cards.get(0)), c.getSelectedCards());
		c.moveSelection(1);
		c.moveSelection(1);
		assertEquals(Arrays.asList(cards.get(2)), c.getSelectedCards());
		c.moveSelection(-1);
		assertEquals(Arrays.asList(cards.get(1)), c.getSelectedCards());
		for (int i = 0; i < 10; i++)
			c.moveSelection(1);
		assertEquals("stops at the end", Arrays.asList(cards.get(3)), c.getSelectedCards());
	}

	public void testCounterBadgeIsClickable() {
		MagicCardGame g = card(1, Zone.BATTLEFIELD);
		g.addCounter("time", 3);
		viewer.setInput(new ArrayList<MagicCardGame>(Arrays.asList(g)));
		shell.open(); // it paints only when it is shown
		flush();
		TableTopCanvas c = viewer.getCanvas();
		java.util.concurrent.atomic.AtomicReference<String> asked = new java.util.concurrent.atomic.AtomicReference<>();
		c.setCounterListener((card, kind, at) -> asked.set(kind));
		c.redraw();
		c.update(); // paints (the badges are known after a paint)
		org.eclipse.swt.graphics.Rectangle area = c.getClientArea();
		int hitX = -1, hitY = -1;
		for (int y = 0; y < area.height && hitX < 0; y += 2)
			for (int x = 0; x < area.width; x += 2)
				if (c.isBadgeAt(x, y)) {
					hitX = x;
					hitY = y;
					break;
				}
		assertTrue("a badge was painted", hitX >= 0);
		click(1, hitX, hitY);
		flush();
		assertEquals("time", asked.get());
		assertEquals("the card is selected too", Arrays.asList(g), c.getSelectedCards());
	}

	public void testReservedHeightAtTheBottomOfTheBattlefield() {
		assertEquals(0, TableTopCanvas.reservedHeight(false, 200));
		assertEquals("a row of cards, and a space", 200 + TableTopLayout.GAP, TableTopCanvas.reservedHeight(true, 200));
	}

	public void testTokensEmblemsAndMarkersAreCardsAndMarkersClickable() {
		List<MagicCardGame> cards = new ArrayList<>();
		for (int i = 0; i < 3; i++)
			cards.add(card(i, Zone.BATTLEFIELD));
		MagicCardGame token = card(10, Zone.BATTLEFIELD);
		token.setToken(false);
		MagicCardGame emblem = card(11, Zone.BATTLEFIELD);
		emblem.setToken(true);
		cards.add(token);
		cards.add(emblem);
		viewer.setInput(cards);
		TableTopCanvas c = viewer.getCanvas();
		java.util.Map<String, Integer> markers = new java.util.LinkedHashMap<>();
		markers.put("monarch", 1);
		markers.put("energy", 3);
		c.setMarkers(markers, new java.util.HashMap<String, MagicCard>());
		shell.open();
		flush();
		java.util.concurrent.atomic.AtomicReference<String> asked = new java.util.concurrent.atomic.AtomicReference<>();
		c.setMarkerListener((kind, at) -> asked.set(kind));
		org.eclipse.swt.graphics.Rectangle area = c.getClientArea();
		int energyX = -1, energyY = -1;
		java.util.Set<String> found = new java.util.HashSet<>();
		for (int y = 0; y < area.height; y += 3)
			for (int x = 0; x < area.width; x += 3) {
				String k = c.markerAt(x, y);
				if (k != null) {
					found.add(k);
					if (k.equals("energy")) {
						energyX = x;
						energyY = y;
					}
				}
			}
		assertEquals("both markers are cards on the table", 2, found.size());
		assertTrue(energyX >= 0);
		// the emblem is a card too, and the markers are the rightmost
		click(1, energyX, energyY);
		flush();
		assertEquals("energy", asked.get());
		assertTrue("a marker is never selected", c.getSelectedCards().isEmpty());
	}

	public void testLastCardToArriveInTheGraveyardIsOnTop() {
		MagicCardGame first = card(5, Zone.GRAVEYARD); // a high draw id, but it arrived first
		first.setArrival(1);
		MagicCardGame last = card(1, Zone.GRAVEYARD);
		last.setArrival(2);
		viewer.setInput(new ArrayList<MagicCardGame>(Arrays.asList(first, last)));
		shell.open();
		flush();
		TableTopCanvas c = viewer.getCanvas();
		org.eclipse.swt.graphics.Rectangle area = c.getClientArea();
		TableTopLayout.Region grave = TableTopLayout.find(TableTopLayout.regions(area.width, area.height,
				EnumSet.noneOf(Zone.class)), Zone.GRAVEYARD, true);
		TableTopLayout.Box b = TableTopLayout.pileSlots(grave, 2).get(1).box;
		// a point of both cards: the one on top is the last to arrive
		assertSame(last, c.cardAt(b.x + 5, b.y + 5));
	}

	public void testOneScriedCardIsOnTheLibraryTwoUseTheScryZone() {
		MagicCardGame lib = card(1, Zone.LIBRARY);
		MagicCardGame scry1 = card(2, Zone.SCRY);
		viewer.setInput(new ArrayList<MagicCardGame>(Arrays.asList(lib, scry1)));
		shell.open();
		flush();
		TableTopCanvas c = viewer.getCanvas();
		org.eclipse.swt.graphics.Rectangle area = c.getClientArea();
		TableTopLayout.Region pile = TableTopLayout.find(
				TableTopLayout.regions(area.width, area.height, EnumSet.noneOf(Zone.class)), Zone.LIBRARY, true);
		TableTopLayout.Box card = TableTopLayout.pileCard(pile);
		assertSame("the scried card is face up on top of the library", scry1,
				c.cardAt(card.x + card.width / 2, card.y + card.height / 2));
		assertNull("no zone for one card", TableTopLayout.find(
				TableTopLayout.regions(area.width, area.height, c.shownZonesForTest()), Zone.SCRY, false));
		MagicCardGame scry2 = card(3, Zone.SCRY);
		viewer.setInput(new ArrayList<MagicCardGame>(Arrays.asList(lib, scry1, scry2)));
		flush();
		assertNotNull("two cards: the scry zone", TableTopLayout.find(
				TableTopLayout.regions(area.width, area.height, c.shownZonesForTest()), Zone.SCRY, false));
	}

	public void testTheScryZoneStaysUntilTheLastCardIsMoved() {
		assertFalse(TableTopCanvas.scryZoneAfter(false, 0));
		assertFalse("a single card looked at: on the library", TableTopCanvas.scryZoneAfter(false, 1));
		assertTrue(TableTopCanvas.scryZoneAfter(false, 2));
		assertTrue("one card left of two: stays in the zone", TableTopCanvas.scryZoneAfter(true, 1));
		assertFalse("the last one moved: the zone goes", TableTopCanvas.scryZoneAfter(true, 0));
		MagicCardGame lib = card(1, Zone.LIBRARY);
		MagicCardGame a = card(2, Zone.SCRY);
		MagicCardGame b = card(3, Zone.SCRY);
		viewer.setInput(new ArrayList<MagicCardGame>(Arrays.asList(lib, a, b)));
		shell.open();
		flush();
		TableTopCanvas c = viewer.getCanvas();
		a.setZone(Zone.HAND);
		viewer.setInput(new ArrayList<MagicCardGame>(Arrays.asList(lib, a, b)));
		flush();
		org.eclipse.swt.graphics.Rectangle area = c.getClientArea();
		assertNotNull("one card left: the zone is still there", TableTopLayout.find(
				TableTopLayout.regions(area.width, area.height, c.shownZonesForTest()), Zone.SCRY, false));
		b.setZone(Zone.HAND);
		viewer.setInput(new ArrayList<MagicCardGame>(Arrays.asList(lib, a, b)));
		flush();
		assertNull("no card left: the zone goes", TableTopLayout.find(
				TableTopLayout.regions(area.width, area.height, c.shownZonesForTest()), Zone.SCRY, false));
	}

	public void testNextTurnButtonClick() {
		viewer.setInput(new ArrayList<MagicCardGame>(Arrays.asList(card(1, Zone.LIBRARY))));
		shell.open();
		flush();
		TableTopCanvas c = viewer.getCanvas();
		java.util.concurrent.atomic.AtomicInteger clicks = new java.util.concurrent.atomic.AtomicInteger();
		c.setNextTurnListener(clicks::incrementAndGet);
		TableTopLayout.Box b = c.nextTurnButtonBox();
		assertNotNull(b);
		click(1, b.x + b.width / 2, b.y + b.height / 2);
		flush();
		assertEquals(1, clicks.get());
		click(3, b.x + b.width / 2, b.y + b.height / 2); // the right button is not a click on it
		flush();
		assertEquals(1, clicks.get());
	}

	public void testNextIndex() {
		assertEquals(-1, TableTopCanvas.nextIndex(0, 0, 1));
		assertEquals(0, TableTopCanvas.nextIndex(-1, 5, 1));
		assertEquals(4, TableTopCanvas.nextIndex(-1, 5, -1));
		assertEquals(0, TableTopCanvas.nextIndex(0, 5, -1));
		assertEquals(4, TableTopCanvas.nextIndex(4, 5, 1));
		assertEquals(3, TableTopCanvas.nextIndex(2, 5, 1));
	}

	private void click(int button, int x, int y) {
		org.eclipse.swt.widgets.Event e = new org.eclipse.swt.widgets.Event();
		e.button = button;
		e.x = x;
		e.y = y;
		viewer.getControl().notifyListeners(org.eclipse.swt.SWT.MouseDown, e);
	}

	private org.eclipse.swt.graphics.Point middleOf(Zone zone) {
		org.eclipse.swt.graphics.Rectangle r = viewer.getCanvas().getClientArea();
		TableTopLayout.Region region = TableTopLayout.find(TableTopLayout.regions(r.width, r.height,
				EnumSet.noneOf(Zone.class)), zone, zone == Zone.LIBRARY || zone == Zone.GRAVEYARD || zone == Zone.EXILE);
		return new org.eclipse.swt.graphics.Point(region.box.x + region.box.width / 2,
				region.box.y + region.box.height / 2);
	}

	public void testRightClickOnAnEmptyPileTellsTheZone() {
		viewer.setInput(new ArrayList<>(Arrays.asList(card(1, Zone.HAND))));
		org.eclipse.swt.graphics.Point p = middleOf(Zone.EXILE);
		click(3, p.x, p.y);
		assertEquals(Zone.EXILE, viewer.getCanvas().getContextZone());
		assertTrue("nothing selected", viewer.getSelection().isEmpty());
	}

	public void testClickOnAGraveyardCardSelectsIt() {
		MagicCardGame a = card(1, Zone.GRAVEYARD);
		MagicCardGame b = card(2, Zone.GRAVEYARD);
		viewer.setInput(new ArrayList<>(Arrays.asList(a, b)));
		org.eclipse.swt.graphics.Point p = middleOf(Zone.GRAVEYARD);
		click(3, p.x, p.y - 20);
		assertEquals(Zone.GRAVEYARD, viewer.getCanvas().getContextZone());
		assertEquals("a card of the pile is selected", 1, ((IStructuredSelection) viewer.getSelection()).size());
	}

	public void testFindItemOfTheDefaultAction() {
		org.eclipse.swt.widgets.Menu menu = new org.eclipse.swt.widgets.Menu(viewer.getControl());
		try {
			for (String text : new String[] { "Hand", "&Battlefield\tB", "Battlefield (tapped)" })
				new org.eclipse.swt.widgets.MenuItem(menu, org.eclipse.swt.SWT.PUSH).setText(text);
			assertSame(menu.getItem(0), TableTopViewer.findItem(menu, "Hand"));
			assertSame("mnemonic and shortcut ignored", menu.getItem(1), TableTopViewer.findItem(menu, "Battlefield"));
			assertSame(menu.getItem(2), TableTopViewer.findItem(menu, "Battlefield (&tapped)"));
			assertNull(TableTopViewer.findItem(menu, "Exile"));
			assertNull(TableTopViewer.findItem(menu, null));
		} finally {
			menu.dispose();
		}
	}

	public void testDefaultActionIsBoldInTheMenu() {
		// SWT on GTK: Menu.setDefaultItem() does nothing and getDefaultItem() is always null
		if ("gtk".equals(org.eclipse.swt.SWT.getPlatform()))
			return;
		org.eclipse.jface.action.MenuManager mm = new org.eclipse.jface.action.MenuManager();
		mm.add(new org.eclipse.jface.action.Action("Hand") {
		});
		mm.add(new org.eclipse.jface.action.Action("Battlefield") {
		});
		assertTrue(viewer.hookContextMenu(mm));
		viewer.setDefaultActionText(() -> "Battlefield");
		org.eclipse.swt.widgets.Menu menu = viewer.getControl().getMenu();
		menu.notifyListeners(org.eclipse.swt.SWT.Show, new org.eclipse.swt.widgets.Event());
		assertNotNull(menu.getDefaultItem());
		assertEquals("Battlefield", menu.getDefaultItem().getText());
		viewer.setDefaultActionText(() -> null);
		menu.notifyListeners(org.eclipse.swt.SWT.Show, new org.eclipse.swt.widgets.Event());
		assertNull(menu.getDefaultItem());
		mm.dispose();
	}

	public void testDisposeDisposesTheControl() {
		viewer.dispose();
		assertTrue(viewer.getControl().isDisposed());
	}

	private void press(char c, int stateMask) {
		org.eclipse.swt.widgets.Event e = new org.eclipse.swt.widgets.Event();
		e.character = c;
		e.keyCode = c;
		e.stateMask = stateMask;
		viewer.getCanvas().notifyListeners(org.eclipse.swt.SWT.KeyDown, e);
	}

	public void testLocalKeysRunTheirActionOnlyWhenPressedAlone() {
		List<String> done = new ArrayList<>();
		viewer.getCanvas().setShortcut('p', () -> done.add("play"));
		viewer.getCanvas().setShortcut('\r', () -> done.add("enter"));
		press('p', 0);
		press('P', org.eclipse.swt.SWT.SHIFT);
		press('\r', 0);
		press('p', org.eclipse.swt.SWT.CTRL); // a command of the workbench, not ours
		press('p', org.eclipse.swt.SWT.ALT);
		press('x', 0); // no action
		assertEquals(Arrays.asList("play", "play", "enter"), done);
	}

	public void testShortcutKeyIgnoresControlCharacters() {
		assertEquals(Character.valueOf('p'), TableTopCanvas.shortcutKey('P', 0));
		assertNull(TableTopCanvas.shortcutKey((char) 0, 0));
		assertNull(TableTopCanvas.shortcutKey('\u0010', 0)); // Ctrl+P arrives as a control character
		assertEquals(Character.valueOf('\r'), TableTopCanvas.shortcutKey('\r', 0));
	}

	private static MagicCardGame typedCard(int id, Zone zone, String type) {
		MagicCard c = new MagicCard();
		c.setType(type);
		MagicCardGame g = new MagicCardGame(c);
		g.setDrawId(id);
		g.setZone(zone);
		return g;
	}

	public void testBothTablesOfADuelPaintInEveryArrangement() {
		List<MagicCardGame> cards = new ArrayList<>(Arrays.asList(typedCard(1, Zone.BATTLEFIELD, "Basic Land - Forest"),
				typedCard(2, Zone.BATTLEFIELD, "Creature - Elf"), typedCard(3, Zone.BATTLEFIELD, "Land"),
				typedCard(4, Zone.HAND, "Instant"), typedCard(5, Zone.LIBRARY, "Land"),
				typedCard(6, Zone.GRAVEYARD, "Creature - Bear")));
		viewer.setExpandedZones(EnumSet.of(Zone.GRAVEYARD));
		viewer.setInput(cards);
		TableTopCanvas canvas = viewer.getCanvas();
		canvas.setOpponentName("The other deck");
		for (boolean left : new boolean[] { false, true }) {
			for (boolean top : new boolean[] { false, true }) {
				canvas.setPilesLeft(left);
				canvas.setHandOnTop(top);
				flush();
				canvas.redraw();
				flush();
			}
		}
		canvas.setOpponentName(null);
		canvas.setPilesLeft(false);
		canvas.setHandOnTop(false);
		flush();
		assertFalse(canvas.isDisposed());
	}

	public void testSelectionSurvivesTheMirroring() {
		MagicCardGame land = typedCard(1, Zone.BATTLEFIELD, "Land");
		MagicCardGame elf = typedCard(2, Zone.BATTLEFIELD, "Creature - Elf");
		viewer.setInput(new ArrayList<>(Arrays.asList(land, elf)));
		viewer.setSelection(new StructuredSelection(land));
		viewer.getCanvas().setHandOnTop(true);
		viewer.getCanvas().setPilesLeft(true);
		flush();
		assertSame(land, ((IStructuredSelection) viewer.getSelection()).getFirstElement());
	}

	public void testAShortcutRegisteredAgainReplacesTheFirstOne() {
		List<String> done = new ArrayList<>();
		viewer.getCanvas().setShortcut('g', () -> done.add("first"));
		viewer.getCanvas().setShortcut('G', () -> done.add("second")); // the same key: letters are not case sensitive
		press('g', 0);
		assertEquals(Arrays.asList("second"), done);
	}

	public void testKeysDoNothingWhenNoActionIsBound() {
		press('z', 0);
		press('\t', 0);
		press((char) 0, 0);
		assertFalse(viewer.getCanvas().isDisposed());
	}

	public void testOpponentTitleCanBeSetAndRemovedWhilePainting() {
		viewer.setInput(new ArrayList<>(Arrays.asList(card(1, Zone.BATTLEFIELD), card(2, Zone.HAND))));
		for (String name : new String[] { "Deck A", "", null, "A very long name of a deck that does not fit in the title" }) {
			viewer.getCanvas().setOpponentName(name);
			flush();
		}
		assertFalse(viewer.getCanvas().isDisposed());
	}

	public void testSettingTheSameMirroringTwiceDoesNotRedrawAgainOrFail() {
		viewer.getCanvas().setPilesLeft(true);
		viewer.getCanvas().setPilesLeft(true);
		viewer.getCanvas().setHandOnTop(true);
		viewer.getCanvas().setHandOnTop(true);
		flush();
		viewer.getCanvas().dispose();
		viewer.getCanvas().setPilesLeft(false); // a disposed table is left alone
		viewer.getCanvas().setHandOnTop(false);
	}
}
