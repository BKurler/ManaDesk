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
package com.reflexit.magiccards.core.model.nav;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.OwnershipRules;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;

/**
 * The cards of the protected decks - read only, and boxed or owned - which no other deck can take: they are not
 * offered as replacements for proxies elsewhere, nor to Materialize, and cannot be moved from a collection into a
 * deck, deleted from the collections or marked as a proxy.
 */
public final class ProtectedCopies {

	private ProtectedCopies() {
	}

	/** True for the main list of a read-only deck that holds real cards: it is boxed or owned. */
	public static boolean isProtected(CardCollection deck) {
		if (deck == null || !deck.isDeck() || deck.isDigital() || !deck.isReadOnly()
				|| !(deck.isBoxed() || deck.isOwnedDeck()))
			return false;
		Location loc = deck.getLocation();
		return !loc.isSideboard() && !loc.isExtra();
	}

	/** The cards of every protected deck (sideboard and extra list included), but the one at {@code except}. */
	public static List<MagicCardPhysical> cards(Location except) {
		DataManager dm = DataManager.getInstance();
		Location skip = except == null ? null : except.toMainDeck();
		List<MagicCardPhysical> res = new ArrayList<>();
		for (CardCollection deck : new ArrayList<>(dm.getModelRoot().getDeckContainer().getAllElements())) {
			if (!isProtected(deck) || deck.getLocation().equals(skip))
				continue;
			Location main = deck.getLocation();
			for (Location list : new Location[] { main, main.toSideboard(), main.toExtra() }) {
				ICardStore<IMagicCard> store = dm.getCardStore(list);
				if (store != null)
					for (IMagicCard card : store)
						if (card instanceof MagicCardPhysical)
							res.add((MagicCardPhysical) card);
			}
		}
		return res;
	}

	/** The real copies the protected decks other than {@code except} hold, by card name. */
	public static Map<String, Integer> byName(Location except) {
		return byName(cards(except));
	}

	/**
	 * Why {@code cards} cannot be moved into {@code dest}, or {@code null}: a move from a collection into a deck must
	 * leave in your collections the copies the protected virtual decks list. Moves between collections are free.
	 */
	public static String moveVeto(Collection<? extends IMagicCard> cards, ICardStore<?> dest) {
		return isDeckList(dest) ? lossVeto(cards, MagicCardPhysical::getCount) : null;
	}

	/** {@link #moveVeto(Collection, ICardStore)} for {@code count} copies split off {@code pile}. */
	public static String moveVeto(MagicCardPhysical pile, int count, ICardStore<?> dest) {
		return isDeckList(dest) ? lossVeto(List.of(pile), card -> count) : null;
	}

	private static boolean isDeckList(ICardStore<?> store) {
		IStorageInfo info = OwnershipRules.getStorageInfo(store);
		return info != null && IStorageInfo.DECK_TYPE.equals(info.getType());
	}

	/**
	 * Why {@code cards} cannot stop being real copies of your collections - deleted, or marked as proxies - or
	 * {@code null}.
	 */
	public static String removeVeto(Collection<? extends IMagicCard> cards) {
		return lossVeto(cards, MagicCardPhysical::getCount);
	}

	/** Why the count of each of {@code cards} cannot become {@code newCount}, or {@code null}. */
	public static String countVeto(Collection<MagicCardPhysical> cards, int newCount) {
		return lossVeto(cards, card -> Math.max(0, card.getCount() - newCount));
	}

	/**
	 * Why the collections cannot lose {@code lost} copies of each of {@code cards}, or {@code null}. Only their real
	 * copies count: proxies, and the cards of decks, can always go.
	 */
	private static String lossVeto(Collection<? extends IMagicCard> cards, ToIntFunction<MagicCardPhysical> lost) {
		// the lines of the protected virtual decks: their real copies are recorded in collections
		List<MagicCardPhysical> lines = new ArrayList<>(cards(null));
		lines.removeIf(MagicCardPhysical::isOwn);
		Map<String, Integer> need = byName(lines);
		if (need.isEmpty())
			return null;

		Set<Location> collections = new HashSet<>();
		Map<String, Integer> have = new HashMap<>();
		for (CardCollection list : DataManager.getInstance().getModelRoot().getMyCardsContainer().getAllElements()) {
			ICardStore<IMagicCard> store = list.getStore();
			if (list.isDeck() || list.isDigital() || store == null || store.isVirtual())
				continue;
			collections.add(list.getLocation());
			for (IMagicCard card : store)
				if (card instanceof MagicCardPhysical && isRealCopy((MagicCardPhysical) card))
					have.merge(DeckAccessoriesPopulator.identity(card), ((MagicCardPhysical) card).getCount(), Integer::sum);
		}
		Map<String, Integer> removed = new HashMap<>();
		Map<String, String> names = new HashMap<>();
		for (IMagicCard card : cards)
			if (card instanceof MagicCardPhysical && isRealCopy((MagicCardPhysical) card)
					&& collections.contains(((MagicCardPhysical) card).getLocation()))
			{
				names.put(DeckAccessoriesPopulator.identity(card), card.getName());
				removed.merge(DeckAccessoriesPopulator.identity(card), lost.applyAsInt((MagicCardPhysical) card),
						Integer::sum);
			}
		for (Map.Entry<String, Integer> e : removed.entrySet()) {
			String key = e.getKey();
			if (e.getValue() > 0 && need.containsKey(key) && have.getOrDefault(key, 0) - e.getValue() < need.get(key))
				return names.get(key) + " is needed by " + decksListing(key) + " (read only). Unlock the deck first.";
		}
		return null;
	}

	private static boolean isRealCopy(MagicCardPhysical card) {
		return card.isOwn() && !card.isProxy() && card.getCount() > 0;
	}

	private static String decksListing(String key) {
		List<String> names = new ArrayList<>();
		for (CardCollection deck : new ArrayList<>(DataManager.getInstance().getModelRoot().getDeckContainer()
				.getAllElements())) {
			if (!isProtected(deck) || !deck.isVirtual())
				continue;
			Location main = deck.getLocation();
			for (Location list : new Location[] { main, main.toSideboard(), main.toExtra() }) {
				ICardStore<IMagicCard> store = DataManager.getInstance().getCardStore(list);
				if (store != null && !names.contains(deck.getName()))
					for (IMagicCard card : store)
						if (key.equals(DeckAccessoriesPopulator.identity(card))) {
							names.add(deck.getName());
							break;
						}
			}
		}
		return "the deck " + String.join(", ", names);
	}

	static Map<String, Integer> byName(Iterable<MagicCardPhysical> cards) {
		Map<String, Integer> res = new HashMap<>();
		for (MagicCardPhysical card : cards)
			if (!card.isProxy() && card.getCount() > 0)
				res.merge(DeckAccessoriesPopulator.identity(card), card.getCount(), Integer::sum);
		return res;
	}
}
