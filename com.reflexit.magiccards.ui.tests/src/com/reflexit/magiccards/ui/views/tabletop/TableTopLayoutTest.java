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

	public void testPilesColumnCanBeAtTheLeft() {
		List<Region> right = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		List<Region> left = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class), true);
		Region lib = TableTopLayout.find(left, Zone.LIBRARY, true);
		Region bf = TableTopLayout.find(left, Zone.BATTLEFIELD, false);
		assertEquals("the piles start at the left", 0, lib.box.x);
		assertEquals("the table starts after the piles", lib.box.width, bf.box.x);
		assertEquals("the table reaches the right side", W, bf.box.x + bf.box.width);
		// same sizes, only mirrored
		Region lib2 = TableTopLayout.find(right, Zone.LIBRARY, true);
		assertEquals(lib2.box.width, lib.box.width);
		assertEquals(TableTopLayout.pileCard(lib2).width, TableTopLayout.pileCard(lib).width);
		// the Next Turn button still fits at the right of the library card, inside the piles column
		TableTopLayout.Box button = TableTopLayout.nextTurnButton(lib);
		assertNotNull(button);
		assertTrue(button.x + button.width <= lib.box.x + lib.box.width);
	}

	public void testHandOnTopPutsTheBattlefieldBelowTheHand() {
		List<Region> top = TableTopLayout.regions(W, H, EnumSet.of(Zone.GRAVEYARD), false, true);
		Region hand = TableTopLayout.find(top, Zone.HAND, false);
		Region strip = TableTopLayout.find(top, Zone.GRAVEYARD, false);
		Region bf = TableTopLayout.find(top, Zone.BATTLEFIELD, false);
		assertEquals(0, hand.box.y);
		assertEquals(hand.box.y + hand.box.height, strip.box.y);
		assertEquals(strip.box.y + strip.box.height, bf.box.y);
		assertEquals("the battlefield reaches the bottom", H, bf.box.y + bf.box.height);
		List<Region> normal = TableTopLayout.regions(W, H, EnumSet.of(Zone.GRAVEYARD), false, false);
		assertEquals(TableTopLayout.find(normal, Zone.BATTLEFIELD, false).box.height, bf.box.height);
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
		Box libCard = TableTopLayout.pileCard(lib);
		assertTrue("the library card is big", libCard.height > H / 4);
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
			assertTrue(n + " cards: the last one is shown entirely in the zone",
					last.box.y + last.box.height <= grave.box.y + grave.box.height - TableTopLayout.GAP);
			if (n <= 2)
				assertTrue("few cards show a good part of their top", slots.get(1).box.y - slots.get(0).box.y >= 12);
		}
	}

	public void testPilesHaveTheSameCardTheExileLyingDownAndAllEntirelyVisible() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		Box lib = TableTopLayout.pileCard(TableTopLayout.find(regions, Zone.GRAVEYARD, true)); // the reference card
		assertTrue("upright: higher than wide", lib.height > lib.width);
		for (Zone z : new Zone[] { Zone.GRAVEYARD, Zone.EXILE }) {
			Region region = TableTopLayout.find(regions, z, true);
			Box c = TableTopLayout.pileCard(region);
			boolean lying = z == Zone.EXILE;
			if (lying) {
				assertEquals("the same card, lying down", lib.height, c.width);
				assertEquals(TableTopLayout.ASPECT, (double) c.height / c.width, 0.03);
			} else {
				assertEquals(lib.width, c.width);
				assertEquals(lib.height, c.height);
			}
			for (int n : new int[] { 1, 3, 40 }) {
				for (Slot s : TableTopLayout.pileSlots(region, n)) {
					assertEquals(z + " lying down only for the exile", lying, s.tapped);
					assertTrue(z + " " + n + " cards: entirely in its zone " + s + " " + region, inside(s.box, region.box));
				}
			}
			// read in full, a card is upright and of the size of the library card
			assertEquals(lib.height, TableTopLayout.featuredCard(region).height);
		}
	}

	public void testThePilesColumnIsFilled() {
		for (int[] size : new int[][] { { 1200, 800 }, { 1100, 900 }, { 1600, 600 } }) {
			String what = size[0] + "x" + size[1];
			List<Region> regions = TableTopLayout.regions(size[0], size[1], EnumSet.noneOf(Zone.class));
			Region lib = TableTopLayout.find(regions, Zone.LIBRARY, true);
			Region grave = TableTopLayout.find(regions, Zone.GRAVEYARD, true);
			Region exile = TableTopLayout.find(regions, Zone.EXILE, true);
			assertEquals(what, size[1], exile.box.y + exile.box.height);
			// the same margin under the exile card as under the cards of the hand
			Box ec = TableTopLayout.pileCard(exile);
			int margin = exile.box.y + exile.box.height - ec.y - ec.height;
			assertTrue(what + ": margin under the exile card " + margin,
					margin >= 2 * TableTopLayout.GAP && margin <= 2 * TableTopLayout.GAP + TableTopLayout.STACK_DY + 6);
			// the library and the graveyard: same zone, same card; the little room under it is the same
			Box lc = TableTopLayout.pileCard(lib);
			Box gc = TableTopLayout.pileCard(grave);
			assertEquals(what, lib.box.height, grave.box.height);
			assertTrue(what + ": the library card, not stacked, is a bit bigger", lc.height > gc.height);
			assertEquals(what, TableTopLayout.ASPECT, (double) lc.width / lc.height, 0.03);
			assertEquals(what + ": centered in the column", lib.box.x + (lib.box.width - lc.width) / 2, lc.x, 1);
			assertTrue(what + ": inside its zone", inside(lc, lib.box));
			assertEquals(what, exile.box.y, lib.box.height + grave.box.height);
			int under = grave.box.y + grave.box.height - gc.y - gc.height;
			assertTrue(what + ": room under the card " + under, under >= 0 && under < gc.height * 0.25);
			// the exile card is that same card lying down
			assertEquals(what, gc.height, ec.width);
		}
	}

	public void testStackedCardsGoToTheRightAndDown() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		for (Zone z : new Zone[] { Zone.GRAVEYARD, Zone.EXILE }) {
			Region region = TableTopLayout.find(regions, z, true);
			for (int n : new int[] { 2, 5, 40 }) {
				List<Slot> slots = TableTopLayout.pileSlots(region, n);
				for (int i = 1; i < n; i++) {
					assertTrue(z + " " + n + ": to the right", slots.get(i).box.x >= slots.get(i - 1).box.x);
					assertTrue(z + " " + n + ": down", slots.get(i).box.y >= slots.get(i - 1).box.y);
				}
				Slot last = slots.get(n - 1);
				assertTrue(z + " " + n + ": the last one is in the zone", inside(last.box, region.box));
				if (n == 2) {
					assertTrue(z + ": the second card is moved right", slots.get(1).box.x > slots.get(0).box.x);
					assertTrue(z + ": and down", slots.get(1).box.y > slots.get(0).box.y);
				}
			}
		}
	}

	public void testOnlyTheThreeLastCardsOfAStackAreMovedAndTheirNamesCanBeRead() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		for (Zone z : new Zone[] { Zone.GRAVEYARD, Zone.EXILE }) {
			Region region = TableTopLayout.find(regions, z, true);
			List<Slot> slots = TableTopLayout.pileSlots(region, 10);
			for (int i = 0; i <= 7; i++)
				assertEquals(z + ": the older cards are all under the third", slots.get(7).box, slots.get(i).box);
			Box third = slots.get(7).box;
			Box second = slots.get(8).box;
			Box top = slots.get(9).box;
			if (z == Zone.GRAVEYARD) {
				// the name is at the top edge of an upright card: a band of it shows above the card over it
				assertTrue("a band of the name of the card under", second.y - third.y >= 18);
				assertTrue(top.y - second.y >= 18);
			} else {
				// the top edge of the lying cards is on the left: a band of it shows on the left of the card over it
				assertTrue("a band of the name of the card under", second.x - third.x >= 18);
				assertTrue(top.x - second.x >= 18);
			}
			assertTrue(inside(top, region.box));
			assertEquals("one card: not moved", TableTopLayout.pileCard(region), TableTopLayout.pileSlots(region, 1).get(0).box);
		}
	}

	public void testNextTurnButtonIsAtTheRightOfTheLibraryCard() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		Region lib = TableTopLayout.find(regions, Zone.LIBRARY, true);
		Box card = TableTopLayout.pileCard(lib);
		Box button = TableTopLayout.nextTurnButton(lib);
		assertNotNull(button);
		assertTrue("at the right of the card, not over it", button.x >= card.x + card.width);
		assertTrue("inside its zone", inside(button, lib.box));
		assertTrue(button.width >= TableTopLayout.MIN_BUTTON_WIDTH);
		assertTrue("in the middle of the height of the card", Math.abs(button.y + button.height / 2 - (card.y + card.height / 2)) <= 1);
		// it does not change the cards: the same card as without it (the layout does not depend on the button)
		assertEquals(card, TableTopLayout.pileCard(TableTopLayout.find(TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class)), Zone.LIBRARY, true)));
		// no room in a very small window
		Region tiny = TableTopLayout.find(TableTopLayout.regions(200, 120, EnumSet.noneOf(Zone.class)), Zone.LIBRARY, true);
		Box tinyButton = TableTopLayout.nextTurnButton(tiny);
		assertTrue(tinyButton == null || inside(tinyButton, tiny.box));
	}

	public void testNextTurnButtonAlsoWhenTheViewIsSmall() {
		for (int[] size : new int[][] { { 300, 400 }, { 400, 500 }, { 500, 600 }, { 600, 450 }, { 800, 700 }, { 1600, 900 } }) {
			List<Region> regions = TableTopLayout.regions(size[0], size[1], EnumSet.noneOf(Zone.class));
			Region lib = TableTopLayout.find(regions, Zone.LIBRARY, true);
			Box card = TableTopLayout.pileCard(lib);
			Box button = TableTopLayout.nextTurnButton(lib);
			String what = size[0] + "x" + size[1];
			assertNotNull(what + ": a button", button);
			assertTrue(what + ": not over the card", button.x >= card.x + card.width);
			assertTrue(what + ": inside the zone " + button + " " + lib, inside(button, lib.box));
			assertTrue(what + ": the card is inside the zone", inside(card, lib.box));
			assertTrue(what + ": big enough to click", button.width >= TableTopLayout.MIN_BUTTON_WIDTH && button.height >= TableTopLayout.MIN_BUTTON_WIDTH);
		}
	}

	public void testBattlefieldCardHeightOfAReducedArea() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		Region battle = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		Region hand = TableTopLayout.find(regions, Zone.HAND, false);
		Box c = battle.content();
		int full = TableTopLayout.battlefieldCardHeight(battle, hand);
		assertEquals(full, TableTopLayout.battlefieldCardHeight(c, hand));
		Box smaller = new Box(c.x, c.y, c.width, c.height - 90);
		assertTrue(TableTopLayout.battlefieldCardHeight(smaller, hand) <= full);
	}

	public void testBattlefieldHasRoomForTwoRows() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.noneOf(Zone.class));
		Region battle = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		Region hand = TableTopLayout.find(regions, Zone.HAND, false);
		int max = TableTopLayout.battlefieldCardHeight(battle, hand);
		assertTrue(max <= TableTopLayout.singleRowCardHeight(hand));
		List<Slot> slots = TableTopLayout.slots(battle.content(), new boolean[40], battle.maxRows(), max);
		java.util.Set<Integer> rows = new java.util.TreeSet<>();
		for (Slot s : slots)
			rows.add(s.box.y);
		assertTrue("two rows at least: " + rows, rows.size() >= 2);
		assertTrue(slots.get(0).box.height <= max);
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

	public void testLandsHaveTheirOwnSecondRow() {
		TableTopLayout.Box area = new TableTopLayout.Box(0, 0, 800, 400);
		boolean[] tapped = new boolean[4];
		boolean[] land = { true, false, true, false };
		java.util.List<TableTopLayout.Slot> slots = TableTopLayout.battlefieldSlots(area, tapped, land, 150, false);
		assertEquals(4, slots.size());
		int landY = -1, otherY = -1;
		for (TableTopLayout.Slot s : slots) {
			if (land[s.index])
				landY = landY < 0 ? s.box.y : Math.min(landY, s.box.y);
			else
				otherY = otherY < 0 ? s.box.y : Math.min(otherY, s.box.y);
		}
		assertTrue("lands in the second row, under the others", landY > otherY);
		// the table whose hand is on top: the lands are in the top row
		slots = TableTopLayout.battlefieldSlots(area, tapped, land, 150, true);
		for (TableTopLayout.Slot s : slots) {
			if (land[s.index])
				landY = s.box.y;
		}
		for (TableTopLayout.Slot s : slots) {
			if (!land[s.index])
				assertTrue("lands above the others", landY < s.box.y);
		}
	}

	public void testWithoutLandsTheCardsAreLaidOutTogether() {
		TableTopLayout.Box area = new TableTopLayout.Box(0, 0, 800, 400);
		java.util.List<TableTopLayout.Slot> slots = TableTopLayout.battlefieldSlots(area, new boolean[3],
				new boolean[3], 150, false);
		assertEquals(3, slots.size());
		assertEquals(TableTopLayout.slots(area, new boolean[3], 3, 150).get(0).box.y, slots.get(0).box.y);
	}

	private static MagicCardGame typed(String type, boolean token) {
		MagicCard c = new MagicCard();
		c.setType(type);
		MagicCardGame g = new MagicCardGame(c);
		if (token)
			g.setToken(false);
		return g;
	}

	public void testLandsAreFoundByTheirType() {
		assertTrue(TableTopCanvas.isLand(typed("Basic Land - Forest", false)));
		assertTrue(TableTopCanvas.isLand(typed("Land", false)));
		assertTrue("a land creature is a land", TableTopCanvas.isLand(typed("Land Creature - Forest Dryad", false)));
		assertFalse(TableTopCanvas.isLand(typed("Creature - Elf", false)));
		assertFalse("no type: not a land", TableTopCanvas.isLand(typed(null, false)));
		assertFalse("a token is never one", TableTopCanvas.isLand(typed("Land", true)));
	}

	public void testEveryMirroringKeepsTheRegionsApartInsideTheCanvas() {
		int[][] sizes = { { 1200, 800 }, { 640, 480 }, { 1900, 520 }, { 900, 900 } };
		for (int[] size : sizes) {
			for (EnumSet<Zone> shown : Arrays.asList(EnumSet.noneOf(Zone.class), EnumSet.of(Zone.SCRY, Zone.GRAVEYARD),
					EnumSet.allOf(Zone.class))) {
				for (boolean left : new boolean[] { false, true }) {
					for (boolean top : new boolean[] { false, true }) {
						List<Region> regions = TableTopLayout.regions(size[0], size[1], shown, left, top);
						Box canvas = new Box(0, 0, size[0], size[1]);
						String what = size[0] + "x" + size[1] + " " + shown + " left=" + left + " top=" + top;
						for (Region r : regions)
							assertTrue(what + ": " + r + " in canvas", inside(r.box, canvas));
						for (int i = 0; i < regions.size(); i++)
							for (int j = i + 1; j < regions.size(); j++)
								assertFalse(what + ": " + regions.get(i) + " overlaps " + regions.get(j),
										regions.get(i).box.intersects(regions.get(j).box));
						assertNotNull(what, TableTopLayout.find(regions, Zone.BATTLEFIELD, false));
						assertNotNull(what, TableTopLayout.find(regions, Zone.HAND, false));
						for (Zone z : shown)
							if (z != Zone.BATTLEFIELD && z != Zone.HAND && z != Zone.SIDEBOARD)
								assertNotNull(what + " strip " + z, TableTopLayout.find(regions, z, false));
					}
				}
			}
		}
	}

	public void testMirroringOnlyMovesTheRegionsNotTheirSizes() {
		List<Region> normal = TableTopLayout.regions(W, H, EnumSet.of(Zone.GRAVEYARD), false, false);
		List<Region> mirrored = TableTopLayout.regions(W, H, EnumSet.of(Zone.GRAVEYARD), true, true);
		for (Zone z : new Zone[] { Zone.BATTLEFIELD, Zone.HAND, Zone.GRAVEYARD }) {
			Box a = TableTopLayout.find(normal, z, false).box;
			Box b = TableTopLayout.find(mirrored, z, false).box;
			assertEquals(z + " width", a.width, b.width);
			assertEquals(z + " height", a.height, b.height);
		}
		for (Zone z : new Zone[] { Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE }) {
			Box a = TableTopLayout.find(normal, z, true).box;
			Box b = TableTopLayout.find(mirrored, z, true).box;
			assertEquals(z + " pile width", a.width, b.width);
			assertEquals(z + " pile height", a.height, b.height);
		}
	}

	public void testHandOnTopKeepsTheStripsBetweenTheHandAndTheBattlefield() {
		List<Region> regions = TableTopLayout.regions(W, H, EnumSet.of(Zone.SCRY, Zone.EXILE), false, true);
		Region hand = TableTopLayout.find(regions, Zone.HAND, false);
		Region scry = TableTopLayout.find(regions, Zone.SCRY, false);
		Region exile = TableTopLayout.find(regions, Zone.EXILE, false);
		Region bf = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		assertTrue(hand.box.y < scry.box.y && hand.box.y < exile.box.y);
		assertTrue(scry.box.y + scry.box.height <= bf.box.y);
		assertTrue(exile.box.y + exile.box.height <= bf.box.y);
	}

	public void testLandsAndOthersStayInsideTheirRowsWhenCrowded() {
		Box area = new Box(10, 20, 700, 330);
		int n = 40;
		boolean[] tapped = new boolean[n];
		boolean[] land = new boolean[n];
		for (int i = 0; i < n; i++) {
			land[i] = i % 3 == 0;
			tapped[i] = i % 5 == 0;
		}
		for (boolean landsOnTop : new boolean[] { false, true }) {
			List<Slot> slots = TableTopLayout.battlefieldSlots(area, tapped, land, 150, landsOnTop);
			assertEquals("every card has a place", n, slots.size());
			boolean[] seen = new boolean[n];
			int landBottom = Integer.MIN_VALUE, landTop = Integer.MAX_VALUE;
			int otherBottom = Integer.MIN_VALUE, otherTop = Integer.MAX_VALUE;
			for (Slot s : slots) {
				assertFalse("card " + s.index + " once", seen[s.index]);
				seen[s.index] = true;
				assertEquals(tapped[s.index], s.tapped);
				assertTrue("card " + s.index + " in the area: " + s.box, inside(s.box, area));
				if (land[s.index]) {
					landTop = Math.min(landTop, s.box.y);
					landBottom = Math.max(landBottom, s.box.y + s.box.height);
				} else {
					otherTop = Math.min(otherTop, s.box.y);
					otherBottom = Math.max(otherBottom, s.box.y + s.box.height);
				}
			}
			if (landsOnTop)
				assertTrue("lands rows above the others", landBottom <= otherTop + TableTopLayout.GAP);
			else
				assertTrue("lands row under the others", otherBottom <= landTop + TableTopLayout.GAP);
		}
	}

	public void testOnlyLandsOrNoLandAtAll() {
		Box area = new Box(0, 0, 800, 400);
		boolean[] all = { true, true, true };
		List<Slot> bottom = TableTopLayout.battlefieldSlots(area, new boolean[3], all, 150, false);
		List<Slot> top = TableTopLayout.battlefieldSlots(area, new boolean[3], all, 150, true);
		assertEquals(3, bottom.size());
		assertEquals(3, top.size());
		assertTrue("lands alone are in the row next to the hand (bottom)", bottom.get(0).box.y >= area.height / 2);
		assertTrue("lands alone are in the row next to the hand (top)", top.get(0).box.y < area.height / 2);
		assertTrue(TableTopLayout.battlefieldSlots(area, new boolean[0], new boolean[0], 150, false).isEmpty());
	}
}
