/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - refresh(): brings the list up to date with the deck -
 *                         adds what is missing (count 0) and removes the count-0
 *                         entries the deck no longer needs; counts above 0 are
 *                         never touched
 *     Rémi Dutil (2026) - entries are matched by token (name + power/toughness),
 *                         not by exact printing: 2 Beast tokens of another set
 *                         already cover a needed Beast - no duplicate line
 *     Rémi Dutil (2026) - plan(): the add/remove decision split from the stores, so it can be tested
 *     Rémi Dutil (2026) - whether the extra list holds everything the deck needs (sanctioned play readiness)
 *     Rémi Dutil (2026) - replacedBy(): a card coming into an extra list takes the place of the count-0
 *                         entries of the same token
 *     Rémi Dutil (2026) - coverage(): what the extra list misses or only has as a proxy (readiness marks)
 *     Rémi Dutil (2026) - coverage() also lists the cards the deck does not need
 *     Rémi Dutil (2026) - a token is not the card of the same name: isToken(), isSameCard(), identity()
 *******************************************************************************/
package com.reflexit.magiccards.core.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.abs.ICardCountable;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;

/**
 * Fills a deck's accessories list (the {@code -extra} sibling) with every
 * token / emblem / player-marker card the deck needs at the table, so the user
 * has a ready-made list to adjust instead of a blank page.
 *
 * <p>
 * Only real cards are added - counters, dice and status markers are not cards and
 * stay derived live by the Accessories view. New entries are added at
 * <b>count&nbsp;0</b>; entries already in the list and any count the user has
 * set are never touched, so this is safe to re-run after the deck changes.
 */
public final class DeckAccessoriesPopulator {

	private DeckAccessoriesPopulator() {
	}

	/**
	 * @param deckLoc any list of the deck (main, sideboard or accessories) - it is
	 *                normalised to the main deck
	 * @return the number of card entries added
	 */
	public static int populate(Location deckLoc) {
		return update(deckLoc, false)[0];
	}

	/**
	 * Brings the accessories list up to date with the deck: adds every needed
	 * card that is missing (at count 0) and removes the count-0 entries the deck
	 * no longer needs. An entry with a count above 0 is never touched - the
	 * user has it, whatever the deck says.
	 *
	 * @param deckLoc any list of the deck (main, sideboard or accessories)
	 * @return {added, removed}
	 */
	public static int[] refresh(Location deckLoc) {
		return update(deckLoc, true);
	}

	private static int[] update(Location deckLoc, boolean removeUnneeded) {
		int[] res = { 0, 0 };
		if (deckLoc == null)
			return res;
		DataManager dm = DataManager.getInstance();
		Location mainLoc = deckLoc.toMainDeck();
		Location accLoc = mainLoc.toExtra();
		ICardStore<IMagicCard> accStore = dm.getCardStore(accLoc);
		if (accStore == null)
			return res;
		Map<String, IMagicCard> needed = neededCards(dm, mainLoc);

		Plan plan = plan(accStore.getCards(), needed, removeUnneeded);
		List<IMagicCard> toRemove = plan.remove;
		boolean virtual = accStore.isVirtual();
		List<MagicCardPhysical> toAdd = new ArrayList<>();
		for (IMagicCard card : plan.add) {
			MagicCardPhysical phi = new MagicCardPhysical(card, accLoc, virtual);
			phi.setCount(0);
			toAdd.add(phi);
		}
		if (!toRemove.isEmpty())
			dm.remove(toRemove, accStore);
		if (!toAdd.isEmpty()) {
			accStore.setMergeOnAdd(false);
			dm.add(toAdd, accStore);
			accStore.setMergeOnAdd(!accStore.isUnsorted());
		}
		res[0] = toAdd.size();
		res[1] = toRemove.size();
		return res;
	}

	/** What the extra list lacks: the needed cards it does not have, and those it has only as proxies. */
	public static final class Coverage {
		public final List<String> missing = new ArrayList<>();
		public final List<String> proxyOnly = new ArrayList<>();
		/** The copies listed for the {@link #proxyOnly} cards. */
		public int proxies;
		/** The cards listed (count above 0) that the deck does not need. */
		public final List<String> unneeded = new ArrayList<>();
		/** How many different cards the deck needs. */
		public int needed;
	}

	/**
	 * What the extra list lacks of the tokens, emblems and player markers the deck
	 * needs. Any printing with a count above 0 will do.
	 */
	public static Coverage coverage(Location deckLoc) {
		DataManager dm = DataManager.getInstance();
		Location mainLoc = deckLoc.toMainDeck();
		ICardStore<IMagicCard> extra = dm.getCardStore(mainLoc.toExtra());
		return coverage(extra == null ? null : extra.getCards(), neededCards(dm, mainLoc));
	}

	static Coverage coverage(Collection<? extends IMagicCard> listed, Map<String, IMagicCard> needed) {
		Set<String> present = new HashSet<>();
		Set<String> genuine = new HashSet<>();
		Map<String, String> useless = new LinkedHashMap<>();
		if (listed != null) {
			for (IMagicCard c : listed) {
				if (c instanceof ICardCountable && ((ICardCountable) c).getCount() <= 0)
					continue;
				String key = listedKey(c, needed);
				present.add(key);
				if (!needed.containsKey(key))
					useless.put(key, displayName(c));
				if (!(c instanceof MagicCardPhysical) || !((MagicCardPhysical) c).isProxy())
					genuine.add(key);
			}
		}
		Coverage res = new Coverage();
		res.unneeded.addAll(useless.values());
		res.needed = needed.size();
		for (Map.Entry<String, IMagicCard> e : needed.entrySet()) {
			if (!present.contains(e.getKey()))
				res.missing.add(displayName(e.getValue()));
			else if (!genuine.contains(e.getKey())) {
				res.proxyOnly.add(displayName(e.getValue()));
				res.proxies += copies(listed, e.getKey(), needed);
			}
		}
		return res;
	}

	private static int copies(Collection<? extends IMagicCard> listed, String key, Map<String, IMagicCard> needed) {
		int count = 0;
		for (IMagicCard c : listed) {
			if (key.equals(listedKey(c, needed)))
				count += c instanceof ICardCountable ? ((ICardCountable) c).getCount() : 1;
		}
		return count;
	}

	/** "Beast 3/3", or the name alone for a card without power and toughness. */
	private static String displayName(IMagicCard c) {
		String p = c.getPower() == null ? "" : c.getPower().trim();
		String t = c.getToughness() == null ? "" : c.getToughness().trim();
		return p.isEmpty() && t.isEmpty() ? c.getName() : c.getName() + " " + p + "/" + t;
	}

	/** What a refresh does to the list: the entries to remove and the needed cards to add (at count 0). */
	static final class Plan {
		final List<IMagicCard> remove = new ArrayList<>();
		final List<IMagicCard> add = new ArrayList<>();
	}

	/**
	 * The decision of {@link #refresh} / {@link #populate}, without the stores: which entries of the
	 * list go and which needed cards are added.
	 *
	 * @param listed         the entries of the accessories list now
	 * @param needed         the cards the deck needs, by {@link #key}
	 * @param removeUnneeded {@code false} for populate (never removes)
	 */
	static Plan plan(Collection<? extends IMagicCard> listed, Map<String, IMagicCard> needed, boolean removeUnneeded) {
		Plan plan = new Plan();
		// entries with a count above 0 first: they are never touched and they
		// cover their token
		Set<String> present = new HashSet<>();
		List<IMagicCard> zero = new ArrayList<>();
		for (IMagicCard c : listed) {
			int count = c instanceof ICardCountable ? ((ICardCountable) c).getCount() : 1;
			if (count > 0)
				present.add(listedKey(c, needed));
			else
				zero.add(c);
		}
		// a count-0 entry goes when the deck no longer needs it, or when the same
		// token is already listed (e.g. a count-0 line next to your 2 copies)
		for (IMagicCard c : zero) {
			String key = listedKey(c, needed);
			if (removeUnneeded && (!needed.containsKey(key) || present.contains(key)))
				plan.remove.add(c);
			else
				present.add(key);
		}
		for (Map.Entry<String, IMagicCard> e : needed.entrySet()) {
			if (present.add(e.getKey()))
				plan.add.add(e.getValue());
		}
		return plan;
	}

	/**
	 * The entries of an accessories list that give their place to the cards coming in: those at count 0 for
	 * the same token ({@link #key}), whatever the printing.
	 *
	 * @param listed   the entries of the list now
	 * @param incoming the cards about to be added to it
	 * @param keep     cards that must stay (the ones being moved, when they come from this very list)
	 */
	public static List<IMagicCard> replacedBy(Collection<? extends IMagicCard> listed,
			Collection<? extends IMagicCard> incoming, Collection<? extends IMagicCard> keep) {
		Set<String> keys = new HashSet<>();
		for (IMagicCard c : incoming)
			keys.add(identityKey(c));
		Map<IMagicCard, Boolean> kept = new IdentityHashMap<>();
		for (IMagicCard c : keep)
			kept.put(c, Boolean.TRUE);
		List<IMagicCard> res = new ArrayList<>();
		for (IMagicCard c : listed) {
			if (c instanceof ICardCountable && ((ICardCountable) c).getCount() == 0 && !kept.containsKey(c)
					&& keys.contains(identityKey(c)))
				res.add(c);
		}
		return res;
	}

	private static String identityKey(IMagicCard c) {
		return isToken(c) ? "token|" + key(c) : key(c);
	}

	/**
	 * What makes two entries "the same accessory": the token's name and its
	 * power / toughness - any printing will do (a Beast 3/3 from another set
	 * covers a needed Beast 3/3, a Beast 4/4 does not).
	 */
	static String key(IMagicCard c) {
		String name = c.getName() == null ? "" : c.getName().trim().toLowerCase(java.util.Locale.ROOT);
		String p = c.getPower() == null ? "" : c.getPower().trim();
		String t = c.getToughness() == null ? "" : c.getToughness().trim();
		return name + "|" + p + "/" + t;
	}

	/** A token or an emblem: it shares its name with cards, but is not one of them. */
	public static boolean isToken(IMagicCard c) {
		String type = c.getType();
		if (type == null)
			return false;
		String t = type.toLowerCase(java.util.Locale.ROOT);
		return t.contains("token") || t.contains("emblem");
	}

	/** Whether two cards of the same name are the same card: a token is only the same as a token of its size. */
	public static boolean isSameCard(IMagicCard a, IMagicCard b) {
		return isToken(a) == isToken(b) && (!isToken(a) || key(a).equals(key(b)));
	}

	/**
	 * The printings to choose from when only a name (and maybe a number) is known: the cards, not the
	 * tokens of the same name - or the tokens when {@code wantToken}. All of them when none is of that
	 * kind.
	 */
	public static <T extends IMagicCard> List<T> ofKind(Collection<T> printings, boolean wantToken) {
		List<T> res = new ArrayList<>();
		for (T c : printings)
			if (isToken(c) == wantToken)
				res.add(c);
		return res.isEmpty() ? new ArrayList<>(printings) : res;
	}

	/** What copies are counted under: the card name, told apart for a token. */
	public static String identity(IMagicCard c) {
		return isToken(c) ? c.getName() + "|token|" + key(c) : c.getName();
	}

	/** {@link #key} of a listed entry, marked when it is a real card listed where a token is needed. */
	private static String listedKey(IMagicCard c, Map<String, IMagicCard> needed) {
		String key = key(c);
		IMagicCard need = needed.get(key);
		boolean card = c.getType() != null && !c.getType().trim().isEmpty() && !isToken(c);
		return need != null && isToken(need) && card ? "card|" + key : key;
	}

	/** The token / emblem / player-marker cards the deck (main + sideboard) needs, by {@link #key}. */
	private static Map<String, IMagicCard> neededCards(DataManager dm, Location mainLoc) {
		IDbCardStore<IMagicCard> db = dm.getMagicDBStore();
		List<IMagicCard> deck = new ArrayList<>();
		ICardStore<IMagicCard> main = dm.getCardStore(mainLoc);
		if (main != null)
			deck.addAll(main.getCards());
		ICardStore<IMagicCard> side = dm.getCardStore(mainLoc.toSideboard());
		if (side != null)
			deck.addAll(side.getCards());

		DeckAccessories.Result r = DeckAccessories.compute(deck, db);
		List<DeckAccessories.Need> needs = new ArrayList<>();
		needs.addAll(r.tokens);
		needs.addAll(r.emblems);
		needs.addAll(r.playerMarkers);
		Map<String, IMagicCard> needed = new LinkedHashMap<>();
		for (DeckAccessories.Need n : needs) {
			if (n.card == null)
				continue;
			needed.putIfAbsent(key(n.card), n.card);
		}
		return needed;
	}
}
