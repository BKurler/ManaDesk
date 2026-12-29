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

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

import com.reflexit.magiccards.core.legality.DeckOverview;
import com.reflexit.magiccards.core.model.DeckProxies;
import com.reflexit.magiccards.core.sync.CurrencyConvertor;

/** The columns of the Deck Overview view, in the order they are offered. */
enum DeckColumn {
	DECK("deck", "Deck", 26, true, false),
	OWNERSHIP("ownership", "Ownership", 7, true, false),
	BOXED("boxed", "Boxed", 3, true, false),
	FORMAT("format", "Format", 10, true, false),
	LEGAL("legal", "Legality", 10, true, false),
	PLAYABILITY("playability", "Playability", 4, true, false),
	PROXIES("proxies", "Proxies", 4, true, true),
	OWNED("owned", "You own", 4, false, true),
	FROM_COLLECTIONS("fromCollections", "In collection", 4, true, true),
	FROM_DECKS("fromDecks", "In other decks", 4, true, true),
	IN_READ_ONLY("inReadOnly", "In r-o decks", 4, true, true),
	TO_BUY("toBuy", "To buy", 4, true, true),
	COST("cost", "Cost to buy", 11, true, true),
	PRICE("price", "Price", 11, true, true),
	USER_PRICE("userPrice", "User price", 11, false, true),
	PROTECTION("protection", "Protection", 9, false, false),
	DIGITAL("digital", "Digital", 3, false, false),
	CARDS("cards", "Cards", 4, false, true),
	SIDEBOARD("sideboard", "Sideboard", 4, false, true),
	COLORS("colors", "Colors", 5, false, false),
	SIDEBOARD_COLORS("sideboardColors", "Sideboard colors", 5, false, false),
	AVERAGE_COST("averageCost", "Avg. mana cost", 4, false, true),
	RARITY("rarity", "Rarity", 10, false, false),
	MAX_REPEATS("maxRepeats", "Max repeats", 3, false, true),
	GAME_CHANGERS("gameChangers", "Game Changers", 3, false, true),
	MANA_SOURCES("manaSources", "Mana sources", 24, false, false),
	FOLDER("folder", "Folder", 12, false, false),
	LOCATION("location", "Location", 24, false, false),
	DESCRIPTION("description", "Description", 30, false, false);

	/** Kept in the preferences: never change one. */
	final String id;
	final String title;
	/** The usual width of a cell, in characters; the column is also never narrower than its title. */
	final int chars;
	final boolean defaultVisible;
	final boolean numeric;

	DeckColumn(String id, String title, int chars, boolean defaultVisible, boolean numeric) {
		this.id = id;
		this.title = title;
		this.chars = chars;
		this.defaultVisible = defaultVisible;
		this.numeric = numeric;
	}

	static DeckColumn byId(String id) {
		for (DeckColumn c : values())
			if (c.id.equals(id))
				return c;
		return null;
	}

	String text(DeckOverview d) {
		switch (this) {
		case DECK:
			return d.path();
		case FOLDER:
			return d.folder;
		case FORMAT:
			return d.format == null ? "" : d.format;
		case LEGAL:
			switch (d.status()) {
			case LEGAL:
				return "\u2713 Legal";
			case NOT_LEGAL:
				return "\u2717 Not legal";
			default:
				return "";
			}
		case PLAYABILITY:
			return d.readiness == null ? "" : d.readiness.marks();
		case PROXIES:
			return proxyCount(d, DeckProxies::proxies);
		case OWNED:
			return proxyCount(d, DeckProxies::owned);
		case FROM_COLLECTIONS:
			return proxyCount(d, DeckProxies::fromCollections);
		case FROM_DECKS:
			return proxyCount(d, DeckProxies::fromDecks);
		case IN_READ_ONLY:
			return proxyCount(d, DeckProxies::inReadOnly);
		case TO_BUY:
			return proxyCount(d, DeckProxies::toBuy);
		case COST:
			if (!hasProxies(d))
				return "";
			// "+": some cards to buy have no price, the real cost is higher
			return money(d.proxies.cost()) + (unpriced(d.proxies) > 0 ? "+" : "");
		case PRICE:
			// "+" as in the cost to buy: some cards have no price, the deck is worth more
			if (!d.unpriced.isEmpty())
				return money(d.price) + "+";
			return d.price > 0 ? money(d.price) : "";
		case USER_PRICE:
			return d.userPrice > 0 ? money(d.userPrice) : "";
		case OWNERSHIP:
			return d.virtual ? "Virtual" : "Owned";
		case BOXED:
			return d.boxed ? "Yes" : "No";
		case PROTECTION:
			return d.readOnly ? "Read Only" : "Writable";
		case DIGITAL:
			return d.digital ? "Yes" : "No";
		case CARDS:
			return String.valueOf(d.cards);
		case SIDEBOARD:
			return String.valueOf(d.sideboard);
		case COLORS:
			return d.colors;
		case SIDEBOARD_COLORS:
			return d.sideboardColors;
		case AVERAGE_COST:
			return d.averageCost < 0 ? "" : String.format("%.2f", d.averageCost);
		case RARITY:
			return d.rarity;
		case MAX_REPEATS:
			return String.valueOf(d.maxRepeats);
		case GAME_CHANGERS:
			return String.valueOf(d.gameChangers);
		case MANA_SOURCES:
			return d.manaSources;
		case LOCATION:
			return d.location == null ? "" : d.location.toString();
		case DESCRIPTION:
			return d.description.replaceAll("\\s+", " ");
		default:
			return "";
		}
	}

	/** More about one cell, or {@code null}. */
	String tooltip(DeckOverview d) {
		switch (this) {
		case LEGAL:
		case PLAYABILITY:
		case FORMAT:
			return d.readiness == null ? "No Default Format: set one in the deck's properties" : d.readiness.tooltip();
		case PROXIES:
			return cardList(d, n -> n.proxies);
		case OWNED:
			return cardList(d, DeckProxies.Need::owned);
		case FROM_COLLECTIONS:
			return cardList(d, n -> n.fromCollections);
		case FROM_DECKS:
			return cardList(d, n -> n.fromDecks);
		case IN_READ_ONLY:
			return cardList(d, n -> n.inReadOnly);
		case TO_BUY:
			return cardList(d, n -> n.toBuy);
		case COST: {
			String list = cardList(d, n -> n.toBuy, DEAREST_FIRST,
					n -> " - " + (n.unitPrice > 0 ? money(n.unitPrice) + " each" : "no price"));
			int unpriced = hasProxies(d) ? unpriced(d.proxies) : 0;
			return unpriced == 0 ? list : list + "\n+ " + unpriced + " without a price";
		}
		case PRICE:
			return unpricedList(d);
		case GAME_CHANGERS:
			return d.gameChangerNames.isEmpty() ? null : d.gameChangerNames;
		case DESCRIPTION:
			return d.description.isEmpty() ? null : d.description;
		default:
			return null;
		}
	}

	/** The cards the deck price leaves out, or {@code null}. */
	private static String unpricedList(DeckOverview d) {
		if (d.unpriced.isEmpty())
			return null;
		StringBuilder res = new StringBuilder("Without a price:");
		int lines = 0;
		for (Map.Entry<String, Integer> e : d.unpriced.entrySet())
			if (++lines <= TOOLTIP_CARDS)
				res.append('\n').append(e.getValue()).append("x ").append(e.getKey());
		if (lines > TOOLTIP_CARDS)
			res.append("\n... and ").append(lines - TOOLTIP_CARDS).append(" more");
		return res.toString();
	}

	/** Ascending order; rows with the same value stay by deck name. */
	Comparator<DeckOverview> comparator() {
		Comparator<DeckOverview> byName = Comparator.comparing(d -> d.name, String.CASE_INSENSITIVE_ORDER);
		ToDoubleFunction<DeckOverview> number = number();
		if (number != null)
			return Comparator.comparingDouble(number).thenComparing(byName);
		Function<DeckOverview, String> text = this::text;
		return Comparator.comparing(text, String.CASE_INSENSITIVE_ORDER).thenComparing(byName);
	}

	private ToDoubleFunction<DeckOverview> number() {
		switch (this) {
		case PROXIES:
			return d -> hasProxies(d) ? d.proxies.proxies() : 0;
		case OWNED:
			return d -> hasProxies(d) ? d.proxies.owned() : 0;
		case FROM_COLLECTIONS:
			return d -> hasProxies(d) ? d.proxies.fromCollections() : 0;
		case FROM_DECKS:
			return d -> hasProxies(d) ? d.proxies.fromDecks() : 0;
		case IN_READ_ONLY:
			return d -> hasProxies(d) ? d.proxies.inReadOnly() : 0;
		case TO_BUY:
			return d -> hasProxies(d) ? d.proxies.toBuy() : 0;
		case COST:
			return d -> hasProxies(d) ? d.proxies.cost() : 0;
		case PRICE:
			return d -> d.price;
		case USER_PRICE:
			return d -> d.userPrice;
		case CARDS:
			return d -> d.cards;
		case SIDEBOARD:
			return d -> d.sideboard;
		case AVERAGE_COST:
			return d -> d.averageCost;
		case MAX_REPEATS:
			return d -> d.maxRepeats;
		case GAME_CHANGERS:
			return d -> d.gameChangers;
		default:
			return null;
		}
	}

	static String money(double value) {
		return CurrencyConvertor.getCurrency().getSymbol() + " " + new DecimalFormat("#0.00").format(value);
	}

	private static boolean hasProxies(DeckOverview d) {
		return d.proxies != null && d.proxies.proxies() > 0;
	}

	/** Blank for a deck without proxies, so the ones that have some stand out. */
	private static String proxyCount(DeckOverview d, ToIntFunction<DeckProxies> count) {
		return hasProxies(d) ? String.valueOf(count.applyAsInt(d.proxies)) : "";
	}

	private static int unpriced(DeckProxies proxies) {
		int res = 0;
		for (DeckProxies.Need need : proxies.needs())
			if (need.unitPrice <= 0)
				res += need.toBuy;
		return res;
	}

	private static final int TOOLTIP_CARDS = 30;

	private static final Comparator<DeckProxies.Need> BY_CARD_NAME = Comparator.comparing(n -> n.name,
			String.CASE_INSENSITIVE_ORDER);

	/**
	 * By what all the copies to buy cost. Cards without a price come first: they are often the expensive ones, and
	 * must not disappear in the "more" line.
	 */
	private static final Comparator<DeckProxies.Need> DEAREST_FIRST = Comparator
			.<DeckProxies.Need> comparingDouble(
					n -> n.unitPrice > 0 ? -n.toBuy * n.unitPrice : Double.NEGATIVE_INFINITY)
			.thenComparing(BY_CARD_NAME);

	/** "2x Name" lines, by name, for the cards with a count above 0, or {@code null}. */
	private static String cardList(DeckOverview d, ToIntFunction<DeckProxies.Need> count) {
		return cardList(d, count, BY_CARD_NAME, n -> "");
	}

	private static String cardList(DeckOverview d, ToIntFunction<DeckProxies.Need> count,
			Comparator<DeckProxies.Need> order, Function<DeckProxies.Need, String> suffix) {
		if (!hasProxies(d))
			return null;
		StringBuilder res = new StringBuilder();
		int lines = 0;
		List<DeckProxies.Need> needs = new ArrayList<>(d.proxies.needs());
		needs.sort(order);
		for (DeckProxies.Need need : needs) {
			int n = count.applyAsInt(need);
			if (n <= 0)
				continue;
			if (++lines > TOOLTIP_CARDS)
				continue;
			if (res.length() > 0)
				res.append('\n');
			res.append(n).append("x ").append(need.name).append(suffix.apply(need));
		}
		if (lines > TOOLTIP_CARDS)
			res.append("\n... and ").append(lines - TOOLTIP_CARDS).append(" more");
		return res.length() == 0 ? null : res.toString();
	}
}
