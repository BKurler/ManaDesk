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

/**
 * The image URL of a card: only the one stored on the card (Scryfall); there is no default from the
 * Gatherer web site anymore. Plain JUnit test (no Eclipse runtime).
 */
public class MagicCardImageUrlTest extends TestCase {
	private static final String URL = "https://cards.scryfall.io/normal/front/a/b/ab.jpg";

	public void testNoStoredUrlMeansNoImageUrl() {
		MagicCard card = new MagicCard();
		card.setGathererCardId("12345");
		assertNull(card.getImageUrl());
	}

	public void testStoredUrlIsKept() {
		MagicCard card = new MagicCard();
		card.setGathererCardId("12345");
		card.setImageUrl(URL);
		assertEquals(URL, card.getImageUrl());
	}

	public void testEmptyUrlIsIgnored() {
		MagicCard card = new MagicCard();
		card.setImageUrl("");
		card.setImageUrl(null);
		assertNull(card.getImageUrl());
	}
}
