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

import java.text.ParseException;
import java.util.Arrays;
import java.util.Collections;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.model.Edition;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;

import junit.framework.TestCase;

/** The sets, a collection's pages, the mana curve and what the tools require. */
public class MoreToolsTest extends TestCase {
	private static MagicCardPhysical card(String name, String type, String cost, int count) {
		MagicCard base = new MagicCard();
		base.setName(name);
		base.setType(type);
		base.setCost(cost);
		MagicCardPhysical card = new MagicCardPhysical(base, Location.NO_WHERE);
		card.setCount(count);
		return card;
	}

	public void testSetsNewestFirst() throws ParseException {
		Edition old = new Edition("Alpha", "LEA");
		old.setReleaseDate("August 1993");
		Edition recent = new Edition("Later Set", "LTS");
		recent.setReleaseDate("May 2020");
		JSONObject result = ListSetsTool.toJson(Arrays.asList(old, recent), "", 1);
		assertEquals(Integer.valueOf(2), result.get("total"));
		JSONArray sets = (JSONArray) result.get("sets");
		assertEquals(1, sets.size());
		assertEquals("Later Set", ((JSONObject) sets.get(0)).get("name"));
		assertEquals(Integer.valueOf(1), ListSetsTool.toJson(Arrays.asList(old, recent), "lea", 9).get("total"));
	}

	public void testCollectionPages() {
		IMagicCard[] cards = new IMagicCard[CollectionTool.PAGE + 1];
		for (int i = 0; i < cards.length; i++)
			cards[i] = card("Card " + (1000 + i), "Instant", "{R}", 2);
		JSONObject first = CollectionTool.page(Arrays.asList(cards), 0);
		assertEquals(Integer.valueOf(cards.length), first.get("totalLines"));
		assertEquals(CollectionTool.PAGE, ((JSONArray) first.get("cards")).size());
		assertEquals(1, ((JSONArray) CollectionTool.page(Arrays.asList(cards), CollectionTool.PAGE).get("cards")).size());
		assertEquals(0, ((JSONArray) CollectionTool.page(Collections.emptyList(), 5).get("cards")).size());
	}

	public void testManaCurveSetsLandsApart() {
		JSONObject curve = CheckDeckTool.curve(Arrays.asList(card("Bolt", "Instant", "{R}", 4),
				card("Shock", "Instant", "{R}", 2), card("Mountain", "Basic Land - Mountain", "", 20)));
		assertEquals(Integer.valueOf(20), curve.get("lands"));
		assertEquals(Integer.valueOf(6), ((JSONObject) curve.get("spellsByManaValue")).get("1"));
	}

	public void testCheckDeckTakesNoName() {
		JSONObject schema = new CheckDeckTool(null).inputSchema();
		assertFalse(((JSONObject) schema.get("properties")).containsKey("name"));
		assertEquals(Collections.singletonList("cards"), schema.get("required"));
	}

	public void testDeckNamesAreRequired() {
		try {
			GetNeedsTool.names(Collections.emptyList());
			fail("no deck");
		} catch (IllegalArgumentException expected) {
			// refused
		}
	}
}
