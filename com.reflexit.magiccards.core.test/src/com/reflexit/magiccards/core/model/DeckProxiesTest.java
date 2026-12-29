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
package com.reflexit.magiccards.core.model;

import java.util.Collections;
import java.util.Arrays;
import java.util.List;

import junit.framework.TestCase;

/** What replacing a deck's proxies takes, without any store. Works as plain JUnit. */
public class DeckProxiesTest extends TestCase {

	private static MagicCardPhysical card(String name, int count, boolean proxy, boolean own) {
		MagicCard base = new MagicCard();
		base.setName(name);
		MagicCardPhysical p = new MagicCardPhysical(base, Location.NO_WHERE);
		p.setCount(count);
		p.setProxy(proxy);
		p.setOwn(own);
		return p;
	}

	private static DeckProxies of(List<IMagicCard> main, List<IMagicCard> side, int ownedAnywhere,
			int inCollections) {
		return DeckProxies.of(main, side, c -> ownedAnywhere, name -> inCollections, c -> 2.0, false);
	}

	public void testNoProxies() {
		DeckProxies p = of(Arrays.asList(card("Shock", 4, false, true)), null, 4, 0);
		assertEquals(0, p.proxies());
		assertEquals(0, p.toBuy());
		assertTrue(p.needs().isEmpty());
	}

	public void testCollectionsAreUsedBeforeOtherDecks() {
		// 4 proxies, 3 real copies owned elsewhere, 2 of them in collections
		DeckProxies p = of(Arrays.asList(card("Shock", 4, true, false)), null, 3, 2);
		assertEquals(4, p.proxies());
		assertEquals(3, p.owned());
		assertEquals(2, p.fromCollections());
		assertEquals(1, p.fromDecks());
		assertEquals(1, p.toBuy());
		assertEquals(2.0, p.cost(), 0.001);
	}

	public void testRealCopiesOfThisDeckDoNotCoverItsProxies() {
		// 2 of the 3 owned copies are already in the deck, main deck and sideboard together
		DeckProxies p = of(Arrays.asList(card("Shock", 1, false, true), card("Shock", 2, true, false)),
				Arrays.asList(card("Shock", 1, false, true), card("Shock", 1, true, false)), 3, 3);
		assertEquals(3, p.proxies());
		assertEquals(1, p.owned());
		assertEquals(1, p.fromCollections());
		assertEquals(2, p.toBuy());
		assertEquals(4.0, p.cost(), 0.001);
	}

	public void testTheVirtualCardsOfABoxedDeckUseRealCopies() {
		// boxed virtual deck: 2 virtual genuine slots and 2 proxies, 2 copies owned
		List<IMagicCard> main = Arrays.asList(card("Shock", 2, false, false), card("Shock", 2, true, false));
		assertEquals(2, DeckProxies.of(main, null, c -> 2, name -> 0, c -> 2.0, true).toBuy());
		assertEquals("not boxed: the copies are not in this deck", 0,
				DeckProxies.of(main, null, c -> 2, name -> 0, c -> 2.0, false).toBuy());
	}

	public void testCardsAreCountedByName() {
		DeckProxies p = of(Arrays.asList(card("Shock", 2, true, false), card("Duress", 1, true, false)),
				Arrays.asList(card("Shock", 1, true, false)), 0, 0);
		assertEquals(2, p.needs().size());
		assertEquals(3, p.needs().get(0).proxies);
		assertEquals(4, p.toBuy());
	}

	public void testBoxedAndOwnedDecksUseTheirCopies() {
		assertTrue(DeckProxies.usesItsCopies(false, false));
		assertTrue(DeckProxies.usesItsCopies(true, true));
		assertFalse(DeckProxies.usesItsCopies(true, false));
	}

	public void testCopiesHeldByReadOnlyDecksAreCountedApart() {
		MagicCard base = new MagicCard();
		base.setName("Shock");
		MagicCardPhysical card = new MagicCardPhysical(base, Location.NO_WHERE);
		card.setCount(3);
		card.setProxy(true);
		// 2 owned, 1 of them held: 1 can be taken, 2 to buy of which 1 exists
		DeckProxies res = DeckProxies.of(Collections.singletonList(card), null, c -> 2, n -> 1, c -> 1, false, n -> 1);
		assertEquals(1, res.owned());
		assertEquals(2, res.toBuy());
		assertEquals(1, res.inReadOnly());
		// a deck listing more than you own does not make cards exist
		assertEquals(0, DeckProxies.of(Collections.singletonList(card), null, c -> 0, n -> 0, c -> 1, false, n -> 4)
				.inReadOnly());
	}
}
