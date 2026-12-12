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

import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Box;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Region;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Slot;

import junit.framework.TestCase;

/**
 * The geometry of the table-top Draw view ({@link TableTopLayout}) and the choice of the top card of a pile. Pure
 * logic: runs as a plain JUnit test and in the UI plug-in tests (AllTests, AllUiTests.launch).
 */
public class TableTopLayoutTest extends TestCase {
	private static final int W = 1200;
	private static final int H = 800;

	private static boolean inside(Box inner, Box outer) {
		return inner.x >= outer.x && inner.y >= outer.y && inner.x + inner.width <= outer.x + outer.width
				&& inner.y + inner.height <= outer.y + outer.height;
	}

	public void testRegionsDoNotOverlapAndStayInTheCanvas() {
		for (EnumSet<Zone> shown : Arrays.asList(EnumSet.noneOf(Zone.class), EnumSet.of(Zone.SCRY),
				EnumSet.allOf(Zone.class))) {
			List<Region> regions = TableTopLayout.regions(W, H, shown);
			Box canvas = new Box(0, 0, W, H);
			for (Region r : regions)
				assertTrue(r + " in canvas", inside(r.box, canvas));
			for (int i = 0; i < regions.size(); i++)
				for (int j = i + 1; j < regions.size(); j++)
					assertFalse(regions.get(i) + " overlaps " + regions.get(j),
							regions.get(i).box.intersects(regions.get(j).box));
		}
	}

	public void testBasicZones() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		assertEquals(5, regions.size()); // battlefield, hand, 3 piles
		Region battle = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		Region hand = TableTopLayout.find(regions, Zone.HAND, false);
		assertTrue("the hand is under the battlefield", hand.box.y >= battle.box.y + battle.box.height);
		assertEquals(H, hand.box.y + hand.box.height);
		for (Zone z : new Zone[] { Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE }) {
			Region pile = TableTopLayout.find(regions, z, true);
			assertNotNull(z + " pile", pile);
			assertTrue(z + " pile is on the right", pile.box.x >= battle.box.width);
			assertNull(z + " has no strip", TableTopLayout.find(regions, z, false));
		}
	}

	public void testExpandedZonesAddAStripAndShrinkTheBattlefield() {
		Region plain = TableTopLayout.find(TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class)), Zone.BATTLEFIELD,
				false);
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.of(Zone.GRAVEYARD, Zone.SCRY));
		assertNotNull(TableTopLayout.find(regions, Zone.GRAVEYARD, false));
		assertNotNull(TableTopLayout.find(regions, Zone.SCRY, false));
		assertNotNull("the pile stays", TableTopLayout.find(regions, Zone.GRAVEYARD, true));
		Region battle = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		assertTrue(battle.box.height < plain.box.height);
		assertTrue("the battlefield keeps a good part of the screen", battle.box.height >= H * 0.24);
	}

	public void testAllStripsStillLeaveRoomForTheBattlefield() {
		List<Region> regions = TableTopLayout.regions(W, H,
				EnumSet.of(Zone.SCRY, Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE));
		Region battle = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		assertTrue(battle.box.height >= H * 0.25);
	}

	public void testRegionAt() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		Region hand = TableTopLayout.find(regions, Zone.HAND, false);
		assertSame(hand, TableTopLayout.regionAt(regions, 10, H - 5));
		assertNull(TableTopLayout.regionAt(regions, -1, 5));
	}

	public void testNoCards() {
		assertTrue(TableTopLayout.slots(new Box(0, 0, 500, 200), new boolean[0]).isEmpty());
	}

	public void testFewCardsFitInOneRowInOrder() {
		Box area = new Box(0, 0, 900, 120);
		List<Slot> slots = TableTopLayout.slots(area, new boolean[7]);
		assertEquals(7, slots.size());
		for (int i = 0; i < slots.size(); i++) {
			assertEquals(i, slots.get(i).index);
			assertTrue("in area", inside(slots.get(i).box, area));
			if (i > 0) {
				assertTrue("left to right", slots.get(i).box.x >= slots.get(i - 1).box.x + slots.get(i - 1).box.width);
				assertEquals("same row", slots.get(0).box.y, slots.get(i).box.y);
			}
		}
	}

	public void testCardsKeepTheirAspect() {
		List<Slot> slots = TableTopLayout.slots(new Box(0, 0, 900, 300), new boolean[3]);
		Box b = slots.get(0).box;
		assertEquals(TableTopLayout.ASPECT, (double) b.width / b.height, 0.02);
	}

	public void testManyCardsStayInsideTheArea() {
		for (int n : new int[] { 12, 30, 60, 100 }) {
			Box area = new Box(10, 20, 700, 300);
			List<Slot> slots = TableTopLayout.slots(area, new boolean[n]);
			assertEquals(n, slots.size());
			for (Slot s : slots)
				assertTrue(n + " cards: " + s + " in " + area, inside(s.box, area));
		}
	}

	public void testManyCardsUseRowsBeforeShrinkingTooMuch() {
		Box area = new Box(0, 0, 900, 400);
		int one = TableTopLayout.cardHeight(area, new boolean[3]);
		int many = TableTopLayout.cardHeight(area, new boolean[14]);
		assertTrue(many <= one);
		assertTrue("never less than half the size of a single row", many >= one / 2);
		assertTrue(many >= TableTopLayout.MIN_CARD_HEIGHT);
		assertTrue("cards stay big: overlap rather than tiny rows", many >= 400 * 0.3);
		assertTrue("a hand of 12 keeps big cards", TableTopLayout.cardHeight(new Box(0, 0, 700, 200), new boolean[12], 1) >= 150);
	}

	public void testOnlyTheBattlefieldWraps() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.of(Zone.GRAVEYARD));
		assertTrue(TableTopLayout.find(regions, Zone.BATTLEFIELD, false).maxRows() > 1);
		assertEquals(1, TableTopLayout.find(regions, Zone.HAND, false).maxRows());
		assertEquals(1, TableTopLayout.find(regions, Zone.GRAVEYARD, false).maxRows());
	}

	public void testBattlefieldCardsAreNeverBiggerThanTheHandCards() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		int handH = TableTopLayout.singleRowCardHeight(TableTopLayout.find(regions, Zone.HAND, false));
		Region battle = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		assertTrue("the battlefield could hold bigger cards", battle.content().height > handH + 20);
		for (int n : new int[] { 1, 5, 40 }) {
			for (Slot s : TableTopLayout.slots(battle.content(), new boolean[n], battle.maxRows(), handH))
				assertTrue(n + " cards: " + s, s.box.height <= handH);
		}
		// many cards still shrink below the cap
		int many = TableTopLayout.slots(battle.content(), new boolean[40], battle.maxRows(), handH).get(0).box.height;
		assertTrue(many <= handH);
	}

	public void testTappedCardIsSideways() {
		boolean[] tapped = { false, true, false };
		List<Slot> slots = TableTopLayout.slots(new Box(0, 0, 900, 200), tapped);
		assertTrue(slots.get(1).tapped);
		assertTrue("sideways: wider than tall", slots.get(1).box.width > slots.get(1).box.height);
		assertTrue(slots.get(0).box.width < slots.get(0).box.height);
		assertTrue("a tapped card does not hide its neighbour",
				slots.get(2).box.x >= slots.get(1).box.x + slots.get(1).box.width);
	}

	public void testHitFindsTheFrontMostCard() {
		// 100 cards in a small area overlap: the later card is on top
		Box area = new Box(0, 0, 400, 150);
		List<Slot> slots = TableTopLayout.slots(area, new boolean[40]);
		Slot first = slots.get(0);
		Slot second = slots.get(1);
		assertTrue("they overlap", first.box.intersects(second.box));
		int x = second.box.x + 1;
		int y = second.box.y + 1;
		assertTrue("front-most", TableTopLayout.hit(slots, x, y) >= 1);
		assertEquals(-1, TableTopLayout.hit(slots, -50, -50));
	}

	public void testPilesAreStackedInTheirColumn() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		Box canvas = new Box(0, 0, W, H);
		Region lib = TableTopLayout.find(regions, Zone.LIBRARY, true);
		Region grave = TableTopLayout.find(regions, Zone.GRAVEYARD, true);
		Region exile = TableTopLayout.find(regions, Zone.EXILE, true);
		assertTrue(lib.box.y < grave.box.y && grave.box.y < exile.box.y);
		assertEquals("the piles fill the column", H, exile.box.y + exile.box.height);
		assertTrue("the exile is the smallest", exile.box.height < grave.box.height);
		Box libCard = TableTopLayout.pileCard(lib);
		assertTrue("the library card is big", libCard.height > H / 3);
		assertEquals(TableTopLayout.ASPECT, (double) libCard.width / libCard.height, 0.03);
		for (Region pile : new Region[] { lib, grave, exile }) {
			Box card = TableTopLayout.pileCard(pile);
			assertTrue(pile + " card in the column",
					card.x >= pile.box.x && card.x + card.width <= pile.box.x + pile.box.width);
			assertTrue(pile + " card starts under the title", card.y >= pile.box.y + TableTopLayout.HEADER);
			assertTrue(pile + " card starts in the canvas", canvas.contains(card.x, card.y));
		}
		assertTrue("the library card is inside its zone", inside(libCard, lib.box));
	}

	public void testGraveyardCardsAreStackedShowingTheirTop() {
		Region grave = TableTopLayout.find(TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class)), Zone.GRAVEYARD,
				true);
		assertTrue(TableTopLayout.pileSlots(grave, 0).isEmpty());
		assertEquals(TableTopLayout.pileCard(grave), TableTopLayout.pileSlots(grave, 1).get(0).box);
		for (int n : new int[] { 2, 5, 30, 200 }) {
			List<Slot> slots = TableTopLayout.pileSlots(grave, n);
			assertEquals(n, slots.size());
			for (int i = 1; i < n; i++)
				assertTrue("each card is under the one before", slots.get(i).box.y >= slots.get(i - 1).box.y);
			Slot last = slots.get(n - 1);
			assertTrue(n + " cards: the top of the last one is still in the zone",
					last.box.y < grave.box.y + grave.box.height - TableTopLayout.GAP);
			if (n <= 5)
				assertTrue("few cards show a good part of their top", slots.get(1).box.y - slots.get(0).box.y >= 12);
		}
	}

	public void testFeaturedCardIsShownInFullInsideTheCanvas() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		for (Zone z : new Zone[] { Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE }) {
			Box card = TableTopLayout.featuredCard(TableTopLayout.find(regions, z, true));
			assertTrue(z + " featured card in the canvas " + card, inside(card, new Box(0, 0, W, H)));
		}
	}

	// ---- the top card of a pile, and the cards of the input

	private static MagicCardGame card(int drawId) {
		MagicCardGame g = new MagicCardGame(new MagicCard());
		g.setDrawId(drawId);
		return g;
	}

	public void testTopOfPile() {
		List<MagicCardGame> cards = new ArrayList<>(Arrays.asList(card(1), card(2), card(3)));
		assertNull(TableTopCanvas.topOf(Zone.GRAVEYARD, new ArrayList<MagicCardGame>()));
		assertSame("the library is drawn from the front", cards.get(0), TableTopCanvas.topOf(Zone.LIBRARY, cards));
		assertSame("the last in the graveyard is on top", cards.get(2), TableTopCanvas.topOf(Zone.GRAVEYARD, cards));
		assertSame(cards.get(2), TableTopCanvas.topOf(Zone.EXILE, cards));
	}

	public void testViewerTakesGameCardsOnly() {
		MagicCardGame a = card(1);
		List<Object> input = new ArrayList<>();
		input.add(a);
		input.add("not a card");
		List<MagicCardGame> cards = TableTopViewer.cardsOf(input);
		assertEquals(1, cards.size());
		assertSame(a, cards.get(0));
		assertTrue(TableTopViewer.cardsOf(null).isEmpty());
	}
}
