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
import java.util.Currency;
import java.util.stream.Collectors;

import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardFilter;
import com.reflexit.magiccards.core.seller.PriceSources;

import junit.framework.TestCase;

/** What search_cards asks of ManaDesk's filter. */
public class SearchCardsToolTest extends TestCase {
	private static MagicCard card(String name, String type, String cost, String text) {
		MagicCard card = new MagicCard();
		card.setName(name);
		card.setType(type);
		card.setCost(cost);
		card.setOracleText(text);
		return card;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject arguments(Object... pairs) {
		JSONObject res = new JSONObject();
		for (int i = 0; i < pairs.length; i += 2)
			res.put(pairs[i], pairs[i + 1]);
		return res;
	}

	private static boolean found(MagicCard card, Object... pairs) {
		MagicCardFilter filter = SearchCardsTool.filter(arguments(pairs));
		return !filter.isFiltered(card);
	}

	public void testLegalityStatus() {
		MagicCard banned = card("Ponder", "Sorcery", "{U}", "Draw a card.");
		banned.setLegalityMap(com.reflexit.magiccards.core.model.LegalityMap.valueOf("Modern!"));
		com.reflexit.magiccards.core.legality.Format modern = CreateListTool.format("Modern");
		assertTrue(SearchCardsTool.hasLegality(banned, modern, "banned"));
		assertFalse(SearchCardsTool.hasLegality(banned, modern, "legal"));
		assertFalse(SearchCardsTool.hasLegality(banned, modern, "restricted"));
	}

	public void testRanges() {
		assertEquals("3:3", SearchCardsTool.range("3"));
		assertEquals(":3", SearchCardsTool.range("<= 3"));
		assertEquals("2:", SearchCardsTool.range(">=2"));
		assertEquals("2:4", SearchCardsTool.range("2-4"));
		assertNull(SearchCardsTool.range(null));
		try {
			SearchCardsTool.range("cheap");
			fail("not a number");
		} catch (IllegalArgumentException expected) {
			// refused
		}
	}

	public void testNothingAskedFindsEveryCard() {
		assertTrue(found(card("Bolt", "Instant", "{R}", "Deals 3 damage.")));
	}

	public void testNameTypeAndText() {
		MagicCard bolt = card("Lightning Bolt", "Instant", "{R}", "Lightning Bolt deals 3 damage to any target.");
		assertTrue(found(bolt, "name", "Light*"));
		assertFalse(found(bolt, "name", "Shock"));
		assertTrue(found(bolt, "type", "Instant"));
		assertFalse(found(bolt, "type", "Creature"));
		assertTrue(found(bolt, "text", "damage target"));
		assertTrue(found(bolt, "text", "\"any target\""));
		assertFalse(found(bolt, "text", "draw"));
	}

	public void testColors() {
		MagicCard bolt = card("Bolt", "Instant", "{R}", "");
		assertTrue(found(bolt, "colors", Arrays.asList("R")));
		assertTrue(found(bolt, "colors", Arrays.asList("r", "U")));
		assertFalse(found(bolt, "colors", Arrays.asList("U")));
		assertFalse(found(bolt, "colors", Arrays.asList("R", "U"), "colorMatch", "all"));
		try {
			SearchCardsTool.filter(arguments("colors", Arrays.asList("red")));
			fail("not a letter");
		} catch (IllegalArgumentException expected) {
			// refused
		}
	}

	private static MagicCard priced(String name, float price) {
		MagicCard card = new MagicCard() {
			@Override
			public float getDbPrice() {
				return price;
			}
		};
		card.setName(name);
		return card;
	}

	private static String sorted(String sort, boolean descending, MagicCard... cards) {
		return Arrays.stream(cards).map(IMagicCard.class::cast).sorted(SearchCardsTool.order(sort, descending))
				.map(IMagicCard::getName).collect(Collectors.joining(","));
	}

	public void testSortByName() {
		MagicCard[] cards = { card("Bolt", "Instant", "{R}", ""), card("abrade", "Instant", "{1}{R}", "") };
		assertEquals("abrade,Bolt", sorted("name", false, cards));
		assertEquals("Bolt,abrade", sorted("name", true, cards));
	}

	public void testSortByManaValueKeepsNamesAToZ() {
		MagicCard[] cards = { card("Cut", "Instant", "{R}", ""), card("Bolt", "Instant", "{R}", ""),
				card("Abrade", "Instant", "{1}{R}", "") };
		assertEquals("Bolt,Cut,Abrade", sorted("manaValue", false, cards));
		assertEquals("Abrade,Bolt,Cut", sorted("manaValue", true, cards));
	}

	public void testSortByPriceKeepsUnpricedCardsLast() {
		MagicCard[] cards = { priced("Unpriced", 0), priced("Cheap", 1), priced("Dear", 50) };
		assertEquals("Cheap,Dear,Unpriced", sorted("price", false, cards));
		assertEquals("Dear,Cheap,Unpriced", sorted("price", true, cards));
	}

	public void testThePrintingGivenByPrice() {
		IMagicCard none = priced("Dragon", 0);
		IMagicCard cheap = priced("Dragon", 1);
		IMagicCard dear = priced("Dragon", 2875);
		assertSame(cheap, SearchCardsTool.byPrice(Arrays.asList(none, dear, cheap), false));
		assertSame(dear, SearchCardsTool.byPrice(Arrays.asList(none, cheap, dear), true));
		assertNull(SearchCardsTool.byPrice(Arrays.asList(none), true));
	}

	public void testPriceSourceAndCurrency() {
		JSONObject answer = new JSONObject();
		CardInfo.putPriceSource(answer, PriceSources.TCGPLAYER, Currency.getInstance("USD"));
		assertEquals("TCGplayer", answer.get("priceSource"));
		assertEquals("USD", answer.get("currency"));
		CardInfo.putPriceSource(answer, PriceSources.CARDMARKET, Currency.getInstance("EUR"));
		assertEquals("Cardmarket", answer.get("priceSource"));
		assertEquals("EUR", answer.get("currency"));
	}

	public void testCardNamesAreLimited() {
		assertEquals(1, GetCardsTool.names(Arrays.asList(" Bolt ", "")).size());
		for (Object bad : new Object[] { null, "Bolt", Arrays.asList(), Arrays.asList(new Object[21]) }) {
			try {
				GetCardsTool.names(bad);
				fail(String.valueOf(bad));
			} catch (IllegalArgumentException expected) {
				// refused
			}
		}
	}
}
