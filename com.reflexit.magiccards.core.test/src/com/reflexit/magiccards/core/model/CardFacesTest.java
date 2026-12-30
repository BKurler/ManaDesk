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

import junit.framework.TestCase;

/** A two-faced card is one card to collect. */
public class CardFacesTest extends TestCase {
	private static MagicCard card(String number, String flipId) {
		MagicCard card = new MagicCard();
		card.setName("Delver " + number);
		card.set(MagicCardField.COLLNUM, number);
		if (flipId != null)
			card.set(MagicCardField.FLIPID, flipId);
		return card;
	}

	public void testBackFace() {
		assertFalse(CardFaces.isBackFace(card("51", "back")));
		assertTrue(CardFaces.isBackFace(card("51b", "front")));
		assertFalse(CardFaces.isBackFace(card("1b", null))); // an art variant
		assertFalse(CardFaces.isBackFace(card("51", null)));
	}

	public void testHiddenUnlessACopyIsOnIt() {
		MagicCard back = card("51b", "front");
		assertTrue(CardFaces.isHiddenFace(back, c -> false));
		assertFalse(CardFaces.isHiddenFace(back, c -> true));
		assertFalse(CardFaces.isHiddenFace(card("51", "back"), c -> false));
	}

	public void testTheFilterKeepsTheOtherCards() {
		MagicCardFilter filter = new MagicCardFilter();
		filter.setHideBackFaces(true);
		assertFalse(filter.isFiltered(card("51", "back")));
		assertFalse(filter.isFiltered(card("1b", null)));
	}
}
