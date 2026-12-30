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
import java.util.HashSet;
import java.util.List;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;

import junit.framework.TestCase;

/** Set completion and the search on the details of a printing. */
public class CompletionAndDetailsTest extends TestCase {
	private static MagicCard card(String name, String number, String language) {
		MagicCard card = new MagicCard() {
			@Override
			public float getDbPrice() {
				return 2;
			}
		};
		card.setName(name);
		card.set(MagicCardField.COLLNUM, number);
		card.setLanguage(language);
		card.setRarity("Common");
		return card;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject arguments(Object... pairs) {
		JSONObject res = new JSONObject();
		for (int i = 0; i < pairs.length; i += 2)
			res.put(pairs[i], pairs[i + 1]);
		return res;
	}

	public void testPrintingsOncePerNumberInOrder() {
		MagicCard french = card("Bolt", "10", "French");
		MagicCard english = card("Bolt", "10", "English");
		MagicCard two = card("Shock", "2", null);
		List<IMagicCard> printings = SetCompletionTool.printings(Arrays.asList(french, english, two));
		assertEquals(Arrays.asList(two, english), printings);
	}

	public void testBackFacesAreNotCards() {
		MagicCard front = card("Delver", "51", null);
		front.set(MagicCardField.FLIPID, "back");
		MagicCard back = card("Delver (transform)", "51b", null);
		back.set(MagicCardField.FLIPID, "front");
		MagicCard variant = card("Thrull", "1b", null); // an art variant is a card of its own
		assertEquals(Arrays.asList(variant, front),
				SetCompletionTool.printings(Arrays.asList(front, back, variant)));
	}

	public void testATextThatIsNotThereIsLeftOut() {
		JSONObject json = new JSONObject();
		CardInfo.putText(json, "playability", null);
		CardInfo.putText(json, "playability", "");
		assertTrue(json.isEmpty());
	}

	public void testTheScryfallDatabaseIsManaDesks() {
		assertTrue(McpService.instructions(new java.io.File("workspace")).contains("it calls the Scryfall Database"));
	}

	private static MagicCardPhysical copy(int count, boolean own, boolean proxy, String type) {
		MagicCard card = card("Card " + type, "1", null);
		card.setType(type);
		MagicCardPhysical copy = new MagicCardPhysical(card, Location.NO_WHERE, !own);
		copy.setCount(count);
		copy.setOwn(own);
		copy.setProxy(proxy);
		return copy;
	}

	public void testCopiesAreAddedUp() {
		List<IMagicCard> found = Arrays.asList(copy(3, true, false, "Instant"), copy(2, true, true, "Instant"),
				copy(5, true, false, "Token Creature - Goblin"), copy(7, false, false, "Instant"));
		JSONObject copies = SearchCardsTool.copies(Arrays.asList(found), c -> 2);
		assertEquals(8, copies.get("genuine"));
		assertEquals(2, copies.get("proxy"));
		assertEquals(5, copies.get("tokensAndEmblemsAmongThem"));
		assertEquals(7, copies.get("listedNotOwned"));
		assertEquals(16.0, copies.get("genuineValue"));
	}

	public void testDigitalCopiesAreCountedApart() {
		MagicCardPhysical paper = new MagicCardPhysical(new MagicCard(), null);
		paper.setOwn(true);
		paper.setCount(4);
		MagicCardPhysical digital = new MagicCardPhysical(new MagicCard(), null);
		digital.setOwn(true);
		digital.setCount(25);
		List<IMagicCard> found = Arrays.asList(paper, digital);
		JSONObject copies = SearchCardsTool.copies(Arrays.asList(found), c -> 2, c -> c == digital);
		assertEquals(4, copies.get("genuine"));
		assertEquals(25, copies.get("digitalCopies"));
		assertEquals(8.0, copies.get("genuineValue"));
		assertFalse(SearchCardsTool.copies(Arrays.asList(found), c -> 2).containsKey("digitalCopies"));
	}

	public void testPrintingsAreThoseOfRealCards() {
		List<IMagicCard> found = new java.util.ArrayList<>();
		for (String id : new String[] { "a", "a", "b", "proxied" }) {
			MagicCard card = new MagicCard();
			card.set(com.reflexit.magiccards.core.model.MagicCardField.ID, id);
			MagicCardPhysical copy = new MagicCardPhysical(card, null);
			copy.setOwn(true);
			copy.setCount(2);
			copy.setProxy(id.equals("proxied"));
			found.add(copy);
		}
		assertEquals(2, SearchCardsTool.copies(Arrays.asList(found), c -> 1).get("genuinePrintings"));
	}

	public void testCompletion() {
		MagicCard owned = card("Bolt", "1", null);
		MagicCard lacking = card("Shock", "2", null);
		JSONObject result = SetCompletionTool.completion(Arrays.asList(owned, lacking),
				new HashSet<>(Arrays.asList(SetCompletionTool.printing(owned))),
				new HashSet<>(Arrays.asList("Shock")), 0, 10);
		assertEquals(1, result.get("owned"));
		assertEquals(2, result.get("total"));
		assertEquals(50.0, result.get("percent"));
		assertEquals(2.0, result.get("costOfMissing"));
		JSONObject missing = (JSONObject) ((JSONArray) result.get("missing")).get(0);
		assertEquals("Shock", missing.get("name"));
		assertEquals(Boolean.TRUE, missing.get("ownedInAnotherPrinting"));
	}

	public void testDetails() {
		MagicCard french = card("Bolt", "12", "French");
		french.set(MagicCardField.PRODUCED_MANA, "{U}{R}");
		assertTrue(SearchCardsTool.details(arguments()).test(french));
		assertTrue(SearchCardsTool.details(arguments("language", "french", "collectorNumber", "10-20")).test(french));
		assertFalse(SearchCardsTool.details(arguments("language", "English")).test(french));
		assertFalse(SearchCardsTool.details(arguments("collectorNumber", "<=11")).test(french));
		assertTrue(SearchCardsTool.details(arguments("produces", Arrays.asList("u", "R"))).test(french));
		assertFalse(SearchCardsTool.details(arguments("produces", Arrays.asList("U", "G"))).test(french));
		assertFalse(SearchCardsTool.details(arguments("comment", "signed")).test(french));
		assertEquals(Arrays.asList("M21"), SearchCardsTool.values("M21"));
		assertEquals(Arrays.asList("a", "b"), SearchCardsTool.values(Arrays.asList("a", " ", "b")));
	}
}
