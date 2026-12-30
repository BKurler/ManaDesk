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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Legality;
import com.reflexit.magiccards.core.model.LegalityMap;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;

import junit.framework.TestCase;

public class GetDeckToolTest extends TestCase {
	public void testTheCopiesAsManaDeskCountsThem() {
		GetDeckTool.Usage usage = new GetDeckTool.Usage();
		usage.genuineOwned = 4;
		usage.proxyOwned = 2;
		usage.genuineAvailable = 1;
		usage.genuineFree = 3;
		JSONObject deck = GetDeckTool.toJson(Arrays.asList(line("Bolt", 4, Legality.LEGAL)), Collections.emptyList(),
				null, null, card -> 9, card -> usage);
		JSONObject bolt = (JSONObject) ((JSONArray) deck.get("mainDeck")).get(0);
		assertEquals(Integer.valueOf(4), bolt.get("genuineCopiesOwned"));
		assertEquals(Integer.valueOf(2), bolt.get("proxyCopiesOwned"));
		assertEquals(Integer.valueOf(1), bolt.get("genuineCopiesAvailable"));
		assertEquals(Integer.valueOf(0), bolt.get("proxyCopiesAvailable"));
		assertEquals(Integer.valueOf(3), bolt.get("genuineCopiesFreeForThisDeck"));
	}

	private static IMagicCard line(String name, int count, Legality legality) {
		MagicCard base = new MagicCard();
		base.setName(name);
		base.setType("Instant");
		base.setCost("{R}");
		base.setProperty(MagicCardField.LEGALITY, LegalityMap.EMPTY.put(Format.MODERN, legality));
		MagicCardPhysical card = new MagicCardPhysical(base, Location.NO_WHERE);
		card.setCount(count);
		return card;
	}

	private static JSONObject deck(List<IMagicCard> main, String illegal) {
		return GetDeckTool.toJson(main, Collections.emptyList(), Format.MODERN, illegal, card -> 3);
	}

	public void testCardsOfOneNameAreOneLine() {
		JSONObject deck = deck(Arrays.asList(line("Bolt", 2, Legality.LEGAL), line("Bolt", 1, Legality.LEGAL)), null);
		JSONArray main = (JSONArray) deck.get("mainDeck");
		assertEquals(1, main.size());
		JSONObject bolt = (JSONObject) main.get(0);
		assertEquals(Integer.valueOf(3), bolt.get("count"));
		assertEquals("{R}", bolt.get("manaCost"));
		assertEquals(Integer.valueOf(3), bolt.get("genuineCopiesOwned"));
		assertEquals(Boolean.TRUE, deck.get("legal"));
		assertFalse(deck.containsKey("problems"));
	}

	public void testEveryProblemIsListed() {
		JSONObject deck = deck(Arrays.asList(line("Bolt", 5, Legality.LEGAL), line("Lotus", 1, Legality.BANNED)),
				"not legal");
		assertEquals(Boolean.FALSE, deck.get("legal"));
		String problems = deck.get("problems").toString();
		assertTrue(problems, problems.contains("expected >= 60"));
		assertTrue(problems, problems.contains("Lotus: Banned for Modern"));
		assertTrue(problems, problems.contains("Bolt: Card count is 5"));
	}

	public void testNoFormatNoLegality() {
		JSONObject deck = GetDeckTool.toJson(Collections.emptyList(), Collections.emptyList(), null, null, card -> 0);
		assertFalse(deck.containsKey("legal"));
	}

	public void testNameIsRequired() {
		try {
			new GetDeckTool(null).call(new JSONObject());
			fail("no name");
		} catch (Exception expected) {
			assertTrue(expected instanceof IllegalArgumentException);
		}
	}
}
