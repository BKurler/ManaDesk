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
}
