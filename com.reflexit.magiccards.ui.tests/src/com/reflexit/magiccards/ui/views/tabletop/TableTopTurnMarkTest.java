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
import java.util.List;

import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.StackSide;

import junit.framework.TestCase;

/**
 * Who plays is clear at a glance (a frame in the colour of the player, the other table darkened) and a card of the
 * library is not revealed by selecting it. Needs a display: runs as a JUnit Plug-in Test (AllUiTests.launch).
 */
public class TableTopTurnMarkTest extends TestCase {
	private Shell shell;
	private TableTopViewer viewer;
	private TableTopCanvas canvas;

	@Override
	protected void setUp() {
		shell = new Shell(Display.getDefault());
		viewer = new TableTopViewer(shell);
		canvas = viewer.getCanvas();
		canvas.setBounds(0, 0, 700, 400);
	}

	@Override
	protected void tearDown() {
		shell.dispose();
	}

	private static MagicCardGame card(int id, Zone zone, String name) {
		MagicCard mc = new MagicCard();
		mc.setName(name);
		mc.setType("Creature");
		MagicCardGame g = new MagicCardGame(mc);
		g.setDrawId(id);
		g.setArrival(id);
		g.setZone(zone);
		return g;
	}

	private RGB pixel(int x, int y) {
		Image img = new Image(Display.getDefault(), 700, 400);
		GC gc = new GC(img);
		try {
			canvas.paintForTest(gc);
		} finally {
			gc.dispose();
		}
		ImageData d = img.getImageData();
		RGB rgb = d.palette.getRGB(d.getPixel(x, y));
		img.dispose();
		return rgb;
	}

	public void testActiveTableHasAFrameInThePlayerColour() {
		canvas.setOpponentName("Other");
		canvas.setPlayer(1, true, StackSide.RIGHT);
		RGB edge = pixel(1, 200);
		assertEquals(60, edge.red);
		assertEquals(130, edge.green);
		assertEquals(220, edge.blue);
		assertEquals(edge, pixel(canvas.getClientArea().width - 2, 200));
		assertEquals(edge, pixel(350, 1));
		assertEquals(edge, pixel(350, canvas.getClientArea().height - 2));
	}

	public void testSecondPlayerHasItsOwnColour() {
		canvas.setOpponentName("Other");
		canvas.setPlayer(2, true, StackSide.RIGHT);
		RGB edge = pixel(1, 200);
		assertEquals(230, edge.red);
		assertEquals(140, edge.green);
		assertEquals(40, edge.blue);
	}

	public void testWaitingTableIsDarkerThanWhenAlone() {
		RGB alone = pixel(1, 200);
		canvas.setOpponentName("Other");
		canvas.setPlayer(1, false, StackSide.RIGHT);
		RGB waiting = pixel(1, 200);
		assertTrue(waiting.red < alone.red || waiting.green < alone.green || waiting.blue < alone.blue);
		assertTrue(waiting.red <= alone.red && waiting.green <= alone.green && waiting.blue <= alone.blue);
	}

	public void testNoMarkWhenPlayingAlone() {
		RGB before = pixel(1, 200);
		canvas.setPlayer(1, true, StackSide.RIGHT); // no opponent
		assertEquals(before, pixel(1, 200));
		canvas.setPlayer(1, false, StackSide.RIGHT);
		assertEquals(before, pixel(1, 200));
	}

	public void testTheMarkFollowsTheTurn() {
		canvas.setOpponentName("Other");
		canvas.setPlayer(1, true, StackSide.RIGHT);
		RGB active = pixel(1, 200);
		canvas.setPlayer(1, false, StackSide.RIGHT);
		assertFalse(active.equals(pixel(1, 200)));
	}

	// ---- the room under the zones for the active player mark; the search of the strips

	public void testNoStripAlone() {
		assertEquals(0, canvas.pillStrip());
	}

	public void testZonesLeaveTheStripFreeAgainstAnotherDeck() {
		canvas.setOpponentName("Other");
		canvas.setPlayer(1, true, StackSide.RIGHT);
		int strip = canvas.pillStrip();
		assertTrue(strip >= TableTopLayout.HEADER);
		for (boolean top : new boolean[] { false, true }) {
			canvas.setHandOnTop(top);
			for (TableTopLayout.Region r : canvas.regionsForTest())
				assertTrue(r + " is over the strip", r.box.y + r.box.height <= canvas.getClientArea().height - strip);
		}
	}

	public void testSideBySideAlsoKeepsTheStrip() {
		canvas.setOpponentName("Other");
		canvas.setPlayer(1, true, StackSide.LEFT);
		int strip = canvas.pillStrip();
		assertTrue(strip > 0);
		for (TableTopLayout.Region r : canvas.regionsForTest())
			assertTrue(r + " is over the strip", r.box.y + r.box.height <= canvas.getClientArea().height - strip);
	}

	public void testTheSearchAlsoFiltersTheGraveyardAndTheExile() {
		MagicCardGame forest = card(1, Zone.GRAVEYARD, "Forest");
		MagicCardGame bolt = card(2, Zone.GRAVEYARD, "Lightning Bolt");
		MagicCardGame exiled = card(3, Zone.EXILE, "Swords");
		MagicCardGame lib = card(4, Zone.LIBRARY, "Island");
		viewer.setInput(new ArrayList<>(Arrays.asList(forest, bolt, exiled, lib)));
		canvas.setLibraryFilter("bolt");
		assertEquals(1, canvas.shownCardsOf(Zone.GRAVEYARD, true).size());
		assertEquals(0, canvas.shownCardsOf(Zone.EXILE, true).size());
		assertEquals(0, canvas.shownCardsOf(Zone.LIBRARY, true).size());
		assertEquals("the pile is not filtered", 2, canvas.shownCardsOf(Zone.GRAVEYARD, false).size());
		canvas.setLibraryFilter("");
		assertEquals(2, canvas.shownCardsOf(Zone.GRAVEYARD, true).size());
	}

	// ---- a card of the library is not revealed

	public void testSelectedLibraryCardIsNotSeenByOtherViews() {
		MagicCardGame top = card(1, Zone.LIBRARY, "Top of the library");
		MagicCardGame inHand = card(2, Zone.HAND, "In hand");
		viewer.setInput(new ArrayList<>(Arrays.asList(top, inHand)));
		canvas.setSelectedCards(Arrays.asList(top));
		assertEquals("the page itself still has it", 1, canvas.getSelectedCards().size());
		assertTrue(canvas.getRevealedSelection().isEmpty());
		assertTrue(viewer.getSelection().isEmpty());
	}

	public void testSelectedHandCardIsSeen() {
		MagicCardGame top = card(1, Zone.LIBRARY, "Top of the library");
		MagicCardGame inHand = card(2, Zone.HAND, "In hand");
		viewer.setInput(new ArrayList<>(Arrays.asList(top, inHand)));
		canvas.setSelectedCards(Arrays.asList(inHand));
		assertEquals(1, canvas.getRevealedSelection().size());
		assertFalse(viewer.getSelection().isEmpty());
	}

	public void testMixedSelectionKeepsOnlyWhatMayBeSeen() {
		MagicCardGame top = card(1, Zone.LIBRARY, "Top of the library");
		MagicCardGame inHand = card(2, Zone.HAND, "In hand");
		viewer.setInput(new ArrayList<>(Arrays.asList(top, inHand)));
		canvas.setSelectedCards(Arrays.asList(top, inHand));
		List<MagicCardGame> seen = canvas.getRevealedSelection();
		assertEquals(1, seen.size());
		assertSame(inHand, seen.get(0));
	}

	public void testLibraryCardIsSeenWhenTheLibraryIsSpreadOut() {
		MagicCardGame top = card(1, Zone.LIBRARY, "Top of the library");
		viewer.setInput(new ArrayList<>(Arrays.asList(top)));
		canvas.setExpandedZones(java.util.EnumSet.of(Zone.LIBRARY));
		canvas.setSelectedCards(Arrays.asList(top));
		assertEquals(1, canvas.getRevealedSelection().size());
	}

	public void testOtherViewsAreToldWhenASelectedLibraryCardIsScried() {
		MagicCardGame top = card(1, Zone.LIBRARY, "Top of the library");
		viewer.setInput(new ArrayList<>(Arrays.asList(top)));
		canvas.setSelectedCards(Arrays.asList(top));
		final int[] told = { 0 };
		canvas.setSelectionListener(new Runnable() {
			@Override
			public void run() {
				told[0]++;
			}
		});
		top.setZone(Zone.SCRY); // looked at: it is not hidden any more
		viewer.setInput(new ArrayList<>(Arrays.asList(top)));
		assertEquals("Card Info and Rulings must update", 1, told[0]);
		assertEquals(1, canvas.getRevealedSelection().size());
		viewer.setInput(new ArrayList<>(Arrays.asList(top)));
		assertEquals("only when it changes", 1, told[0]);
	}

	public void testHiddenRule() {
		MagicCardGame lib = card(1, Zone.LIBRARY, "L");
		assertTrue(TableTopCanvas.isHidden(lib, false));
		assertFalse(TableTopCanvas.isHidden(lib, true));
		assertFalse(TableTopCanvas.isHidden(card(2, Zone.GRAVEYARD, "G"), false));
		assertFalse(TableTopCanvas.isHidden(card(3, Zone.SCRY, "S"), false));
	}
}
