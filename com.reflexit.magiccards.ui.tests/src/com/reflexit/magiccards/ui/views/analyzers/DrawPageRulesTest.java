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
package com.reflexit.magiccards.ui.views.analyzers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;

import junit.framework.TestCase;

/**
 * What the Draw tab offers: tap only for a card of the battlefield, shuffle only when the library is not on the
 * screen, Show / Hide wording. Pure logic: runs as a plain JUnit test and in the UI plug-in tests (AllTests).
 */
public class DrawPageRulesTest extends TestCase {
	private static MagicCardGame card(Zone zone) {
		MagicCardGame g = new MagicCardGame(new MagicCard());
		g.setZone(zone);
		return g;
	}

	public void testTapNeedsACardOnTheBattlefield() {
		assertFalse(DrawPage.canTap(Collections.<IMagicCard>emptyList()));
		assertFalse(DrawPage.canTap(Arrays.<IMagicCard>asList(card(Zone.HAND), card(Zone.GRAVEYARD))));
		assertTrue(DrawPage.canTap(Arrays.<IMagicCard>asList(card(Zone.HAND), card(Zone.BATTLEFIELD))));
	}

	public void testShuffleOnlyWhenTheLibraryIsNotShown() {
		assertTrue(DrawPage.canShuffle(30, false));
		assertFalse("the library is on the screen", DrawPage.canShuffle(30, true));
		assertFalse("nothing to mix", DrawPage.canShuffle(1, false));
		assertFalse(DrawPage.canShuffle(0, false));
	}

	public void testShuffleIsOfferedWhenTheLibraryIsHidden() {
		assertTrue(DrawPage.shouldOfferShuffle(true, false, 30));
		assertFalse("it was not shown", DrawPage.shouldOfferShuffle(false, false, 30));
		assertFalse("still shown", DrawPage.shouldOfferShuffle(true, true, 30));
		assertFalse("nothing to mix", DrawPage.shouldOfferShuffle(true, false, 1));
	}

	public void testShowBecomesHideWhenShown() {
		assertEquals("Show Library", DrawPage.showHideLabel(Zone.LIBRARY, false));
		assertEquals("Hide Library", DrawPage.showHideLabel(Zone.LIBRARY, true));
		assertEquals("Hide Graveyard", DrawPage.showHideLabel(Zone.GRAVEYARD, true));
		assertEquals("Show Exile", DrawPage.showHideLabel(Zone.EXILE, false));
	}

	public void testZoneMoveIsNotOfferedWhenAlreadyThere() {
		// the rule of the Battlefield / Hand / Graveyard / Exile menu items (PlayingDeck.canZone)
		List<IMagicCard> onBattlefield = new ArrayList<>();
		onBattlefield.add(card(Zone.BATTLEFIELD));
		com.reflexit.magiccards.core.model.storage.PlayingDeck deck = new com.reflexit.magiccards.core.model.storage.PlayingDeck(
				null);
		assertFalse(deck.canZone(onBattlefield, Zone.BATTLEFIELD));
		assertTrue(deck.canZone(onBattlefield, Zone.HAND));
		assertFalse("nothing selected", deck.canZone(new ArrayList<IMagicCard>(), Zone.HAND));
	}

	public void testCountersOnlyForBattlefieldAndExile() {
		MagicCardGame bf = card(Zone.BATTLEFIELD);
		MagicCardGame ex = card(Zone.EXILE);
		List<MagicCardGame> holders = DrawPage.counterHolders(
				Arrays.<IMagicCard>asList(card(Zone.HAND), bf, card(Zone.GRAVEYARD), ex, card(Zone.LIBRARY)));
		assertEquals(Arrays.asList(bf, ex), holders);
		assertTrue(DrawPage.counterHolders(Arrays.<IMagicCard>asList(card(Zone.HAND))).isEmpty());
	}

	public void testCounterKindsAreTheCardsOwnThenThoseAlreadyThere() {
		MagicCardGame g = card(Zone.BATTLEFIELD);
		MagicCard mc = g.getBase();
		mc.setOracleText("Suspend 4 - {R}. (Exile it with four time counters on it.)");
		g.addCounter("stun", 1);
		MagicCardGame other = card(Zone.LIBRARY);
		other.getBase().setOracleText("Put a +1/+1 counter on target creature.");
		List<String> kinds = DrawPage.counterKinds(Arrays.asList(g), Arrays.asList(other));
		assertEquals("time", kinds.get(0));
		assertTrue(kinds.contains("stun"));
		assertTrue("the deck's other cards add theirs", kinds.contains("+1/+1"));
		assertFalse("nothing the deck cannot use", kinds.contains("charge"));
	}

	public void testCountersOfTheOpponentsCardsAreOffered() {
		MagicCardGame mine = card(Zone.BATTLEFIELD);
		mine.getBase().setOracleText("Draw a card.");
		MagicCardGame theirs = card(Zone.LIBRARY);
		theirs.getBase().setOracleText("Put a charge counter on it.");
		assertFalse(DrawPage.counterKinds(Arrays.asList(mine), Arrays.asList(mine)).contains("charge"));
		// the pool of the two decks, as when playing against
		assertTrue(DrawPage.counterKinds(Arrays.asList(mine), Arrays.asList(mine, theirs)).contains("charge"));
	}

	public void testTableArrangementIsRememberedByName() {
		DrawTableLayout.Arrangement d = DrawTableLayout.Arrangement.SIDE_BY_SIDE;
		assertEquals(DrawTableLayout.Arrangement.TOP_BOTTOM,
				DrawTableLayout.Arrangement.parse("TOP_BOTTOM", d));
		assertEquals("unknown or empty: the default", d, DrawTableLayout.Arrangement.parse("", d));
		assertEquals(d, DrawTableLayout.Arrangement.parse(null, d));
		assertEquals(DrawTableLayout.Arrangement.values().length, DrawTableLayout.Arrangement.labels().length);
		// nothing is moved when the user leaves the tabs as they are
		assertFalse(DrawTableLayout.arrange(null, null, DrawTableLayout.Arrangement.LEAVE));
	}

	public void testParseCount() {
		assertEquals(3, DrawPage.parseCount(" 3 "));
		assertEquals(0, DrawPage.parseCount("0"));
		assertEquals(0, DrawPage.parseCount("100"));
		assertEquals(0, DrawPage.parseCount("abc"));
	}

	public void testParseCountOrZero() {
		assertEquals(0, DrawPage.parseCountOrZero("0"));
		assertEquals(12, DrawPage.parseCountOrZero(" 12 "));
		assertEquals(-1, DrawPage.parseCountOrZero("100"));
		assertEquals(-1, DrawPage.parseCountOrZero("-1"));
		assertEquals(-1, DrawPage.parseCountOrZero("x"));
	}

	public void testDialogStaysInsideTheScreen() {
		org.eclipse.swt.graphics.Rectangle screen = new org.eclipse.swt.graphics.Rectangle(0, 0, 1000, 800);
		org.eclipse.swt.graphics.Point size = new org.eclipse.swt.graphics.Point(300, 150);
		assertEquals(new org.eclipse.swt.graphics.Point(100, 200),
				DrawPage.dialogLocation(screen, new org.eclipse.swt.graphics.Point(100, 200), size));
		assertEquals(new org.eclipse.swt.graphics.Point(700, 650),
				DrawPage.dialogLocation(screen, new org.eclipse.swt.graphics.Point(900, 790), size));
		assertEquals(new org.eclipse.swt.graphics.Point(0, 0),
				DrawPage.dialogLocation(screen, new org.eclipse.swt.graphics.Point(-5, -5), size));
	}

	public void testTokenLabel() {
		assertEquals("Soldier 1/1", DrawPage.tokenLabel("Soldier", "1", "1"));
		assertEquals("Treasure", DrawPage.tokenLabel("Treasure", "", ""));
		assertEquals("Treasure", DrawPage.tokenLabel("Treasure", null, null));
	}

	public void testExiledCardsOnlyTakeTimeCounters() {
		MagicCardGame exiled = card(Zone.EXILE);
		exiled.getBase().setOracleText("Put a +1/+1 counter on target creature. Suspend 3 - {R}. (time counters)");
		MagicCardGame other = card(Zone.LIBRARY);
		other.getBase().setOracleText("Put a charge counter on it.");
		assertEquals(Arrays.asList("time"), DrawPage.counterKinds(Arrays.asList(exiled), Arrays.asList(exiled, other)));
		// with a card of the battlefield too, the others are offered, for that card only
		MagicCardGame bf = card(Zone.BATTLEFIELD);
		List<String> kinds = DrawPage.counterKinds(Arrays.asList(exiled, bf), Arrays.asList(exiled, other));
		assertTrue(kinds.contains("time"));
		assertTrue(kinds.contains("charge"));
		assertTrue(kinds.contains("+1/+1"));
	}

	public void testDoubleClickSendsALibraryCardToTheHand() {
		assertEquals(Zone.HAND, DrawPage.quickTarget(Zone.LIBRARY));
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(Zone.HAND));
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(Zone.SCRY));
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(Zone.GRAVEYARD));
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(Zone.EXILE));
	}

	public void testOnlyOtherDecksCanBePlayedAgainst() {
		com.reflexit.magiccards.core.model.Location deck = com.reflexit.magiccards.core.model.Location.createLocation("Decks/Mine");
		assertTrue(DrawPage.isPlayableOpponent(deck, true, "a", "b"));
		assertTrue("no deck open: any deck", DrawPage.isPlayableOpponent(deck, true, "a", null));
		assertFalse("not this one", DrawPage.isPlayableOpponent(deck, true, "a", "a"));
		assertFalse("not a collection", DrawPage.isPlayableOpponent(deck, false, "a", "b"));
		assertFalse("not its sideboard", DrawPage.isPlayableOpponent(deck.toSideboard(), true, "a", "b"));
		assertFalse("not its extra list", DrawPage.isPlayableOpponent(deck.toExtra(), true, "a", "b"));
		assertFalse("no location", DrawPage.isPlayableOpponent(null, true, "a", "b"));
	}
}
