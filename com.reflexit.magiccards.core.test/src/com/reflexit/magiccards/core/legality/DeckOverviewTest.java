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
package com.reflexit.magiccards.core.legality;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import com.reflexit.magiccards.core.model.DeckProxies;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;

import junit.framework.TestCase;

/** The totals over several decks, without any store. Works as plain JUnit. */
public class DeckOverviewTest extends TestCase {

	private static MagicCardPhysical card(String name, int count, boolean proxy) {
		MagicCard base = new MagicCard();
		base.setName(name);
		MagicCardPhysical p = new MagicCardPhysical(base, Location.NO_WHERE);
		p.setCount(count);
		p.setProxy(proxy);
		return p;
	}

	private static DeckOverview deckWithProxies(int proxies) {
		DeckOverview deck = new DeckOverview();
		deck.proxies = DeckProxies.of(Collections.singletonList(card("Shock", proxies, true)), null, c -> 1,
				name -> 1, c -> 3.0, false);
		return deck;
	}

	public void testAnOwnedCopyReplacesOnlyOneProxyAmongAllDecks() {
		DeckOverview a = deckWithProxies(1);
		DeckOverview b = deckWithProxies(1);
		// each deck alone needs nothing
		assertEquals(0, a.proxies.toBuy());
		assertEquals(0, b.proxies.toBuy());
		DeckOverview.Report report = DeckOverview.total(Arrays.asList(a, b), Collections.singletonMap("Shock", 1));
		assertEquals(2, report.proxies);
		assertEquals(2, report.decksWithProxies);
		assertEquals(1, report.toBuyForAll);
		assertEquals(3.0, report.costForAll, 0.001);
		assertEquals(2, report.noFormat);
	}

	public void testADigitalDeckAddsNoProxies() {
		DeckOverview.Report report = DeckOverview.total(Arrays.asList(new DeckOverview()), Collections.emptyMap());
		assertEquals(0, report.proxies);
		assertEquals(1, report.decks.size());
	}

	public void testValueCountsCopiesAndSkipsUnknownPrices() {
		IMagicCard priced = card("Shock", 3, false);
		IMagicCard unknown = card("Duress", 2, false);
		assertEquals(4.5, DeckOverview.value(Arrays.asList(priced, unknown), c -> c == priced ? 1.5 : -0.0001),
				0.001);
	}

	public void testTheCardsOfABoxedDeckAreNotFree() {
		MagicCardPhysical owned = card("Dismember", 2, false);
		owned.setOwn(true);
		// a boxed virtual deck: its entries are virtual, the copies stay in the collection
		Map<String, Integer> free = DeckOverview.freeCopies(Arrays.asList(owned),
				Arrays.asList(card("Dismember", 2, false)));
		assertEquals(Integer.valueOf(0), free.get("Dismember"));
		DeckProxies silver = DeckProxies.of(Collections.singletonList(card("Dismember", 1, true)), null, c -> 2,
				name -> free.getOrDefault(name, 0), c -> 3.0, false);
		assertEquals(0, silver.fromCollections());
		assertEquals(1, silver.fromDecks());
		assertEquals("its proxies use no real copy", Integer.valueOf(2),
				DeckOverview.freeCopies(Arrays.asList(owned), Arrays.asList(card("Dismember", 1, true))).get("Dismember"));
	}

	public void testColorsWithoutBraces() {
		assertEquals("WU", DeckOverview.plainColors("{W}{U}"));
		assertEquals("", DeckOverview.plainColors(""));
	}
}
