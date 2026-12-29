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
package com.reflexit.magiccards.ui.views.overview;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.reflexit.magiccards.core.legality.DeckOverview;
import com.reflexit.magiccards.core.model.DeckProxies;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.ui.utils.TabOrder;

import junit.framework.TestCase;

/** The Deck Overview's columns, saved column layout, summary line and tab place. Works as plain JUnit. */
public class DeckOverviewColumnsTest extends TestCase {

	private static DeckOverview deck(String name, int proxies, double unitPrice) {
		DeckOverview deck = new DeckOverview();
		deck.name = name;
		MagicCard base = new MagicCard();
		base.setName("Shock");
		MagicCardPhysical card = new MagicCardPhysical(base, Location.NO_WHERE);
		card.setCount(proxies);
		card.setProxy(true);
		deck.proxies = DeckProxies.of(Collections.singletonList(card), null, c -> 0, n -> 0, c -> unitPrice, false);
		return deck;
	}

	public void testProxyColumnsAreBlankWithoutProxies() {
		DeckOverview none = deck("A", 0, 1);
		assertEquals("", DeckColumn.PROXIES.text(none));
		assertEquals("", DeckColumn.TO_BUY.text(none));
		assertEquals("", DeckColumn.COST.text(none));
		assertNull(DeckColumn.TO_BUY.tooltip(none));
	}

	public void testProxyColumns() {
		DeckOverview d = deck("A", 3, 2);
		assertEquals("3", DeckColumn.PROXIES.text(d));
		assertEquals("0", DeckColumn.FROM_COLLECTIONS.text(d));
		assertEquals("3", DeckColumn.TO_BUY.text(d));
		assertEquals("3x Shock", DeckColumn.TO_BUY.tooltip(d));
		assertTrue(DeckColumn.COST.text(d).endsWith("6.00") || DeckColumn.COST.text(d).endsWith("6,00"));
	}

	public void testACardWithoutAPriceMarksTheCost() {
		assertTrue(DeckColumn.COST.text(deck("A", 1, 0)).endsWith("+"));
	}

	public void testTheCostTooltipGivesTheUnitPrice() {
		String priced = DeckColumn.COST.tooltip(deck("A", 3, 2));
		assertTrue(priced, priced.startsWith("3x Shock - ") && (priced.endsWith("2.00 each") || priced.endsWith("2,00 each")));
		assertEquals("1x Shock - no price\n+ 1 without a price", DeckColumn.COST.tooltip(deck("B", 1, 0)));
	}

	public void testTheCardOrderInTheTooltips() {
		List<IMagicCard> cards = new ArrayList<>();
		for (String name : new String[] { "Cheap", "Unknown", "Dear", "Another" }) {
			MagicCard base = new MagicCard();
			base.setName(name);
			MagicCardPhysical card = new MagicCardPhysical(base, Location.NO_WHERE);
			card.setCount(1);
			card.setProxy(true);
			cards.add(card);
		}
		DeckOverview d = deck("A", 1, 1);
		d.proxies = DeckProxies.of(cards, null, c -> 0, n -> 0,
				c -> "Dear".equals(c.getName()) ? 50 : "Unknown".equals(c.getName()) ? 0 : 1, false);
		assertEquals("1x Another\n1x Cheap\n1x Dear\n1x Unknown", DeckColumn.TO_BUY.tooltip(d));
		String cost = DeckColumn.COST.tooltip(d);
		assertTrue(cost, cost.indexOf("Unknown") < cost.indexOf("Dear"));
		assertTrue(cost, cost.indexOf("Dear") < cost.indexOf("Another"));
		assertTrue(cost, cost.indexOf("Another") < cost.indexOf("Cheap"));
	}

	public void testACardWithoutAPriceMarksTheDeckPrice() {
		DeckOverview d = deck("A", 1, 1);
		d.price = 6;
		assertFalse(DeckColumn.PRICE.text(d).endsWith("+"));
		assertNull(DeckColumn.PRICE.tooltip(d));
		d.unpriced.put("Bayou", 2);
		assertTrue(DeckColumn.PRICE.text(d).endsWith("+"));
		assertEquals("Without a price:\n2x Bayou", DeckColumn.PRICE.tooltip(d));
	}

	public void testNumbersSortAsNumbers() {
		List<DeckOverview> decks = new ArrayList<>(Arrays.asList(deck("b", 10, 1), deck("a", 9, 1)));
		decks.sort(DeckColumn.PROXIES.comparator());
		assertEquals("a", decks.get(0).name);
		decks.sort(DeckColumn.DECK.comparator().reversed());
		assertEquals("b", decks.get(0).name);
	}

	public void testColumnIdsAreUnique() {
		for (DeckColumn c : DeckColumn.values())
			assertSame(c, DeckColumn.byId(c.id));
	}

	private static String shown(DeckOverviewColumnCollection columns, String layout) {
		StringBuilder res = new StringBuilder();
		for (DeckOverviewColumnCollection.Column c : columns.visible(layout))
			res.append(c.column.id).append(':').append(c.getUserWidth()).append(' ');
		return res.toString().trim();
	}

	public void testTheDefaultColumns() {
		assertEquals("deck:0 ownership:0 boxed:0 format:0 legal:0 playability:0 proxies:0 fromCollections:0 "
				+ "fromDecks:0 inReadOnly:0 toBuy:0 cost:0 price:0",
				shown(new DeckOverviewColumnCollection(), DeckOverviewColumnCollection.defaultLayout()));
	}

	public void testMovingAColumnKeepsTheHiddenOnesInPlace() {
		DeckOverviewColumnCollection columns = new DeckOverviewColumnCollection();
		String layout = columns.rearranged("Deck,-Folder,Boxed,Price",
				Arrays.asList(DeckColumn.PRICE, DeckColumn.DECK, DeckColumn.BOXED), Arrays.asList(80, 120, 40));
		assertTrue(layout, layout.startsWith("Price:80,-Folder:0,Deck:120,Boxed:40,"));
		assertEquals("price:80 deck:120 boxed:40", shown(new DeckOverviewColumnCollection(), layout));
	}

	public void testTheDeckColumnShowsTheFolders() {
		DeckOverview d = new DeckOverview();
		d.name = "Elves";
		assertEquals("Elves", DeckColumn.DECK.text(d));
		d.folder = "Modern\\Old";
		assertEquals("Modern\\Old\\Elves", DeckColumn.DECK.text(d));
	}

	public void testOwnershipAndBoxed() {
		DeckOverview d = new DeckOverview();
		assertEquals("Owned", DeckColumn.OWNERSHIP.text(d));
		assertEquals("No", DeckColumn.BOXED.text(d));
		d.virtual = true;
		d.boxed = true;
		assertEquals("Virtual", DeckColumn.OWNERSHIP.text(d));
		assertEquals("Yes", DeckColumn.BOXED.text(d));
	}

	public void testSummary() {
		DeckOverview.Report report = DeckOverview.total(Collections.emptyList(), Collections.emptyMap());
		assertEquals("No decks yet.", DeckOverviewView.summary(report));
		report = DeckOverview.total(Arrays.asList(deck("A", 0, 1)), Collections.emptyMap());
		assertEquals("1 deck: 0 legal, 0 not legal, 1 without a format.  No proxies.",
				DeckOverviewView.summary(report));
		report = DeckOverview.total(Arrays.asList(deck("A", 1, 1)), Collections.singletonMap("Shock", 1));
		assertTrue(DeckOverviewView.summary(report),
				DeckOverviewView.summary(report).endsWith("You own enough real cards to replace them all at once."));
	}

	public void testANewTabFollowsTheDefaultOrder() {
		List<String> order = Arrays.asList("db", "mine", "overview", "collector");
		assertEquals(2, TabOrder.insertionIndex(order, Arrays.asList("db", "mine", "collector"), "overview"));
		assertEquals("after the database", 1,
				TabOrder.insertionIndex(order, Arrays.asList("db", "collector"), "overview"));
		assertEquals("before the Collector", 1,
				TabOrder.insertionIndex(order, Arrays.asList("browser", "collector"), "overview"));
		assertEquals(1, TabOrder.insertionIndex(order, Arrays.asList("browser"), "overview"));
	}
}
