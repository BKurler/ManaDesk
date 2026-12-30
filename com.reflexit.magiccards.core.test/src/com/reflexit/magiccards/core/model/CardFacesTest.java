/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the other faces are always left out; face ids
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

	public void testTheFilterLeavesOutEveryOtherFace() {
		MagicCardFilter filter = new MagicCardFilter();
		filter.setHideBackFaces(true);
		assertTrue(filter.isFiltered(card("51b", "front")));
		assertTrue("even with a copy of it", filter.isFiltered(
				new MagicCardPhysical(card("51b", "front"), Location.NO_WHERE)));
	}

	private static String shown(String name, String id, int side, int faces) {
		MagicCard card = card("7", id == null ? null : "other");
		card.setName(name);
		if (id != null)
			card.setCardId(id);
		if (side > 0)
			card.set(MagicCardField.SIDE, side);
		int[] part = CardFaces.shownNamePart(card, faces);
		return name.substring(part[0], part[1]);
	}

	public void testTheShownFaceNamePart() {
		assertEquals("Grizzly Bears", shown("Grizzly Bears", null, 0, 1));
		assertEquals("Who", shown("Who // What // When", "abc", 0, 3));
		assertEquals("What", shown("Who // What // When (split)", "-abc", 1, 3));
		assertEquals("When", shown("Who // What // When (split)", "-3-abc", 2, 3));
		assertEquals("one name for every face: all of it", "Kessig Wolf", shown("Kessig Wolf (flip)", "-abc", 1, 2));
		assertEquals("a first face keeps its own parentheses", "Erase (Not That One)",
				shown("Erase (Not That One)", null, 0, 1));
		// art series: each face is named by both halves
		assertEquals("Room // Realm", shown("Room // Realm // Room // Realm", "abc", 0, 2));
		assertEquals("Room // Realm", shown("Room // Realm // Room // Realm", "-abc", 1, 2));
		// a reversible card: one side is the two-part card, the other one part
		assertEquals("Regent // Claim", shown("Regent // Claim // Regent", "abc", 0, 2));
		assertEquals("Regent", shown("Regent // Claim // Regent", "-abc", 1, 2));
	}

	public void testFaceIds() {
		assertEquals("abc", CardFaces.faceId("abc", 0));
		assertEquals("-abc", CardFaces.faceId("abc", 1));
		assertEquals("-3-abc", CardFaces.faceId("abc", 2));
	}

	public void testAScryfallFirstFaceWithALetterNumberIsNotABackFace() {
		MagicCard front = card("12b", "other");
		front.setCardId("0a1b2c3d-1111-2222-3333-444455556666");
		assertFalse(CardFaces.isBackFace(front));
		MagicCard back = card("12", "other");
		back.setCardId("-0a1b2c3d-1111-2222-3333-444455556666");
		assertTrue(CardFaces.isBackFace(back));
	}

	public void testTheFilterKeepsTheOtherCards() {
		MagicCardFilter filter = new MagicCardFilter();
		filter.setHideBackFaces(true);
		assertFalse(filter.isFiltered(card("51", "back")));
		assertFalse(filter.isFiltered(card("1b", null)));
	}
}
