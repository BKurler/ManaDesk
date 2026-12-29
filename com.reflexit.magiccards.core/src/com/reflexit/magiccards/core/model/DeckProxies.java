/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - a token is not counted with the card of the same name
 *******************************************************************************/
package com.reflexit.magiccards.core.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * What it takes to replace the proxies of a deck (main deck and sideboard) with
 * real cards: how many you already own somewhere (any printing), and what the
 * rest would cost. The Deck Info tab and the Deck Overview view both use it.
 */
public final class DeckProxies {

	/** The proxies of one card name. */
	public static final class Need {
		public final String name;
		/** Proxy copies in the deck. */
		public int proxies;
		/** Of those, the ones a real copy no deck is using can replace. */
		public int fromCollections;
		/** Of those, the ones only a real copy that another boxed or owned deck is using can replace. */
		public int fromDecks;
		/** Of those, the ones you own no real card you can take for. */
		public int toBuy;
		/** Of those to buy, the ones you own a real card for, but a protected (read-only) deck holds it. */
		public int inReadOnly;
		/** Market price of one copy, 0 when unknown. */
		public double unitPrice;

		Need(String name) {
			this.name = name;
		}

		/** Real copies you own that can replace a proxy of this card. */
		public int owned() {
			return fromCollections + fromDecks;
		}
	}

	private final List<Need> needs = new ArrayList<>();
	private int proxies;
	private int owned;
	private int fromCollections;
	private int fromDecks;
	private int toBuy;
	private int inReadOnly;
	private double cost;

	/** Whether a deck holds on to its real copies: it is boxed, or owned. */
	public static boolean usesItsCopies(boolean virtual, boolean boxed) {
		return boxed || !virtual;
	}

	/**
	 * @param main          the main deck
	 * @param sideboard     the sideboard, or {@code null}
	 * @param ownedAnywhere the real copies of a card owned in any list, any printing
	 * @param free          the real copies of a card name that no boxed or owned deck is using
	 * @param unitPrice     the market price of one copy
	 * @param inUse         this deck is boxed or owned: its cards that are not proxies use real copies,
	 *                      even the virtual ones
	 */
	public static DeckProxies of(Iterable<? extends IMagicCard> main, Iterable<? extends IMagicCard> sideboard,
			ToIntFunction<MagicCardPhysical> ownedAnywhere, ToIntFunction<String> free,
			ToDoubleFunction<MagicCardPhysical> unitPrice, boolean inUse) {
		return of(main, sideboard, ownedAnywhere, free, unitPrice, inUse, name -> 0);
	}

	/**
	 * @param locked the real copies of a card name that the other protected (read-only) decks hold: they cannot be
	 *               taken. The rest as in {@link #of(Iterable, Iterable, ToIntFunction, ToIntFunction,
	 *               ToDoubleFunction, boolean)}.
	 */
	public static DeckProxies of(Iterable<? extends IMagicCard> main, Iterable<? extends IMagicCard> sideboard,
			ToIntFunction<MagicCardPhysical> ownedAnywhere, ToIntFunction<String> free,
			ToDoubleFunction<MagicCardPhysical> unitPrice, boolean inUse, ToIntFunction<String> locked) {
		Map<String, Integer> proxyQty = new LinkedHashMap<>();
		Map<String, MagicCardPhysical> rep = new LinkedHashMap<>();
		// the real copies already sitting in this deck cannot replace its proxies
		Map<String, Integer> realInDeck = new LinkedHashMap<>();
		collect(main, proxyQty, rep, realInDeck, inUse);
		collect(sideboard, proxyQty, rep, realInDeck, inUse);

		DeckProxies res = new DeckProxies();
		for (Map.Entry<String, Integer> e : proxyQty.entrySet()) {
			String name = e.getKey(); // the card name, told apart for a token
			MagicCardPhysical card = rep.get(name);
			Need need = new Need(card.getName());
			need.proxies = e.getValue();
			// what exists outside this deck, and what of it can be taken
			int elsewhere = Math.max(0, ownedAnywhere.applyAsInt(card) - realInDeck.getOrDefault(name, 0));
			int spare = Math.max(0, elsewhere - locked.applyAsInt(name));
			int covered = Math.min(need.proxies, spare);
			need.fromCollections = Math.min(covered, free.applyAsInt(name));
			need.fromDecks = covered - need.fromCollections;
			need.toBuy = need.proxies - covered;
			need.inReadOnly = Math.min(need.toBuy, elsewhere - spare);
			need.unitPrice = Math.max(0, unitPrice.applyAsDouble(card));
			res.needs.add(need);
			res.proxies += need.proxies;
			res.owned += covered;
			res.fromCollections += need.fromCollections;
			res.fromDecks += need.fromDecks;
			res.toBuy += need.toBuy;
			res.inReadOnly += need.inReadOnly;
			res.cost += need.toBuy * need.unitPrice;
		}
		return res;
	}

	private static void collect(Iterable<? extends IMagicCard> cards, Map<String, Integer> proxyQty,
			Map<String, MagicCardPhysical> rep, Map<String, Integer> realInDeck, boolean inUse) {
		if (cards == null)
			return;
		for (IMagicCard card : cards) {
			if (!(card instanceof MagicCardPhysical))
				continue;
			MagicCardPhysical mcp = (MagicCardPhysical) card;
			if (mcp.isProxy()) {
				if (mcp.getCount() > 0) {
					proxyQty.merge(DeckAccessoriesPopulator.identity(mcp), mcp.getCount(), Integer::sum);
					rep.putIfAbsent(DeckAccessoriesPopulator.identity(mcp), mcp);
				}
			} else if (inUse || mcp.isOwn()) {
				realInDeck.merge(DeckAccessoriesPopulator.identity(mcp), mcp.getCount(), Integer::sum);
			}
		}
	}

	/** One entry per card name that has a proxy. */
	public List<Need> needs() {
		return needs;
	}

	public int proxies() {
		return proxies;
	}

	/** Proxies you can replace with real copies you own. */
	public int owned() {
		return owned;
	}

	public int fromCollections() {
		return fromCollections;
	}

	public int fromDecks() {
		return fromDecks;
	}

	public int toBuy() {
		return toBuy;
	}

	/** Of the copies to buy, those you own but a protected (read-only) deck holds. */
	public int inReadOnly() {
		return inReadOnly;
	}

	/** Market value of the copies to buy (cards without a price count as 0). */
	public double cost() {
		return cost;
	}
}
