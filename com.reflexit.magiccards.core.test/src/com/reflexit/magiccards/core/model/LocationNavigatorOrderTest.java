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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

/**
 * {@link Location#compareNavigatorOrder}: the order of the Cards Navigator, used when a list is sorted
 * by Location (My Cards, Instances) - alphabetical ignoring case, a deck's sideboard and extra list
 * right after the deck. Plain JUnit.
 */
public class LocationNavigatorOrderTest {
	private static Location loc(String s) {
		return Location.valueOf(s);
	}

	@Test
	public void alphabeticalIgnoringCase() {
		Assert.assertTrue(loc("Decks/alpha").compareNavigatorOrder(loc("Decks/Beta")) < 0);
		Assert.assertTrue(loc("Decks/Beta").compareNavigatorOrder(loc("Decks/alpha")) > 0);
		Assert.assertEquals(0, loc("Decks/Beta").compareNavigatorOrder(loc("Decks/BETA")));
	}

	@Test
	public void sideboardThenExtraRightAfterTheirDeck() {
		Location main = loc("Decks/zoo");
		Assert.assertTrue(main.compareNavigatorOrder(main.toSideboard()) < 0);
		Assert.assertTrue(main.toSideboard().compareNavigatorOrder(main.toExtra()) < 0);
		// plain alphabetical order (Location.compareTo) would put "-extra" before "-sideboard"
		Assert.assertTrue(main.toExtra().compareTo(main.toSideboard()) < 0);
	}

	@Test
	public void aDeckFamilyStaysTogether() {
		Location a = loc("Decks/a");
		Location ab = loc("Decks/a-b"); // another deck whose name starts like a's
		List<Location> l = new ArrayList<>(Arrays.asList(ab, a.toExtra(), a.toSideboard(), a));
		Collections.sort(l, Location::compareNavigatorOrder);
		Assert.assertEquals(Arrays.asList(a, a.toSideboard(), a.toExtra(), ab), l);
	}
}
