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
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;

import com.reflexit.magiccards.core.model.CardFinish;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;

import junit.framework.TestCase;

/** What create_deck and create_collection accept, and which printing they take. */
public class CreateListToolTest extends TestCase {
	private static IMagicCard card(String set, String number, String language) {
		MagicCard card = new MagicCard();
		card.setName("Bolt");
		card.setSet(set);
		card.set(MagicCardField.COLLNUM, number);
		card.setLanguage(language);
		return card;
	}

	private static List<CreateListTool.Wanted> wanted(String json) {
		return CreateListTool.wanted(JSONValue.parse(json), "cards");
	}

	private static void refused(String json) {
		try {
			wanted(json);
			fail(json);
		} catch (IllegalArgumentException expected) {
			// refused
		}
	}

	public void testNames() {
		assertNull(CreateListTool.nameProblem("Goblins 2 (copy)"));
		for (String bad : new String[] { "", "a/b", "a\\b", "what?", ".hidden", "end.", "Goblins-sideboard",
				"Goblins-EXTRA", "nul" })
			assertNotNull(bad, CreateListTool.nameProblem(bad));
	}

	public void testDescription() {
		assertEquals("A budget copy of Goblins", CreateListTool.description("  A budget copy of Goblins "));
		assertNull(CreateListTool.description(null));
		assertNull(CreateListTool.description("   "));
		assertNull(CreateListTool.description(Integer.valueOf(3)));
		String longText = new String(new char[CreateListTool.MAX_DESCRIPTION + 1]).replace('\0', 'a');
		assertEquals(CreateListTool.MAX_DESCRIPTION, CreateListTool.description(longText).length());
	}

	public void testADescriptionCanBeGiven() {
		for (boolean deck : new boolean[] { true, false }) {
			JSONObject schema = new CreateListTool(null, deck).inputSchema();
			assertTrue(((JSONObject) schema.get("properties")).containsKey("description"));
		}
	}

	public void testTheDetailsOfALineAreKept() {
		CreateListTool.Wanted want = wanted("[{\"name\":\"Bolt\",\"proxy\":true,\"finish\":\"Foil\","
				+ "\"comment\":\"PROXY\",\"tags\":\"signed\"}]").get(0);
		MagicCardPhysical line = new MagicCardPhysical(card("M10", "146", null), Location.NO_WHERE, true);
		CreateListTool.details(line, want, false);
		assertTrue(line.isProxy());
		assertEquals(CardFinish.FOIL, line.getRawFinish());
		assertEquals("PROXY", line.getComment());
		assertEquals("signed", line.getSpecial());
		assertFalse(line.isOwn());

		MagicCardPhysical digital = new MagicCardPhysical(card("M10", "146", null), Location.NO_WHERE, true);
		CreateListTool.details(digital, want, true);
		assertFalse(digital.isProxy()); // no proxy of a digital card
		refused("[{\"name\":\"Bolt\",\"finish\":\"shiny\"}]");
	}

	public void testOnlyADeckTakesAnExtraList() {
		JSONObject deck = (JSONObject) new CreateListTool(null, true).inputSchema().get("properties");
		assertTrue(deck.containsKey("extra"));
		JSONObject collection = (JSONObject) new CreateListTool(null, false).inputSchema().get("properties");
		assertFalse(collection.containsKey("extra"));
		JSONObject check = (JSONObject) new CheckDeckTool(null).inputSchema().get("properties");
		assertFalse(check.containsKey("extra"));
	}

	public void testCardLines() {
		List<CreateListTool.Wanted> cards = wanted(
				"[{\"name\":\"Bolt\"},{\"name\":\"Shock\",\"count\":4,\"set\":\"M21\",\"collectorNumber\":\"159\"}]");
		assertEquals(1, cards.get(0).count);
		assertNull(cards.get(0).set);
		assertEquals(4, cards.get(1).count);
		assertEquals("159", cards.get(1).number);
		assertTrue(CreateListTool.wanted(null, "sideboard").isEmpty());
	}

	public void testBadCardLines() {
		refused("\"Bolt\"");
		refused("[\"Bolt\"]");
		refused("[{\"count\":1}]");
		refused("[{\"name\":\"Bolt\",\"count\":0}]");
		refused("[{\"name\":\"Bolt\",\"count\":1.5}]");
		refused("[{\"name\":\"Bolt\",\"count\":1000}]");
	}

	public void testThePrintingAskedFor() {
		IMagicCard french = card("Alpha", "1", "French");
		IMagicCard alpha = card("Alpha", "1", null);
		IMagicCard beta = card("Beta", "2", null);
		List<IMagicCard> all = Arrays.asList(french, alpha, beta);
		assertSame(beta, CreateListTool.pick(all, "beta", "2", null));
		assertSame(alpha, CreateListTool.pick(all, "Alpha", null, null));
		assertSame(beta, CreateListTool.pick(all, null, null, beta));
		assertSame(french, CreateListTool.pick(Collections.singletonList(french), null, null, null));
		assertNull("never another set", CreateListTool.pick(all, "Gamma", null, alpha));
		assertNull("never another number", CreateListTool.pick(all, "Alpha", "7", alpha));
	}

	public void testTheLanguageAskedFor() {
		IMagicCard french = card("Alpha", "1", "French");
		IMagicCard english = card("Alpha", "1", null);
		List<IMagicCard> all = Arrays.asList(french, english);
		assertEquals(Collections.singletonList(french), CreateListTool.inLanguage(all, "french"));
		assertEquals(Collections.singletonList(english), CreateListTool.inLanguage(all, "English"));
		assertEquals(all, CreateListTool.inLanguage(all, null));
		assertEquals("German", wanted("[{\"name\":\"Bolt\",\"language\":\"German\"}]").get(0).language);
	}

	public void testNothingRunsForAWrongRequest() throws Exception {
		JSONObject arguments = new JSONObject();
		try {
			new CreateListTool(null, true).call(arguments);
			fail("no name");
		} catch (IllegalArgumentException expected) {
			// refused before the runner is used
		}
		arguments.put("name", "New");
		arguments.put("cards", new JSONArray());
		try {
			new CreateListTool(null, false).call(arguments);
			fail("no cards");
		} catch (IllegalArgumentException expected) {
			// refused before the runner is used
		}
	}

	public void testAWishlistHasNoSideboard() {
		assertEquals("create_deck", new CreateListTool(null, true).name());
		assertEquals("create_collection", new CreateListTool(null, false).name());
		assertTrue(new CreateListTool(null, true).inputSchema().toJSONString().contains("sideboard"));
		assertFalse(new CreateListTool(null, false).inputSchema().toJSONString().contains("sideboard"));
	}
}
