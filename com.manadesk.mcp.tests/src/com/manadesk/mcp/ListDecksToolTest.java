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
package com.manadesk.mcp;

import java.util.Collections;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.legality.DeckOverview;

import junit.framework.TestCase;

public class ListDecksToolTest extends TestCase {
	private static JSONObject first(DeckOverview deck) {
		return (JSONObject) ((JSONArray) ListDecksTool.toJson(Collections.singletonList(deck)).get("decks")).get(0);
	}

	public void testDeckWithoutFormat() {
		DeckOverview deck = new DeckOverview();
		deck.name = "Elves";
		deck.cards = 60;
		JSONObject o = first(deck);
		assertEquals("Elves", o.get("name"));
		assertEquals(Integer.valueOf(60), o.get("cards"));
		assertFalse(o.containsKey("format"));
		assertFalse(o.containsKey("legal"));
		assertFalse(o.containsKey("averageManaCost"));
		assertFalse(o.containsKey("description"));
	}

	public void testDetails() {
		DeckOverview deck = new DeckOverview();
		deck.name = "Goblins";
		deck.folder = "Old";
		deck.format = "Modern";
		deck.averageCost = 2.3456f;
		deck.description = "Fast";
		JSONObject o = first(deck);
		assertEquals("Old", o.get("folder"));
		assertEquals("Modern", o.get("format"));
		assertEquals(Boolean.FALSE, o.get("legal"));
		assertEquals(Double.valueOf(2.35), o.get("averageManaCost"));
		assertEquals("Fast", o.get("description"));
	}
}
