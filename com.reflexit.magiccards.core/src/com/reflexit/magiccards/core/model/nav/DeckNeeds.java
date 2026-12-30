/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the Proxier's pooled "what do these decks need"
 *                         calculation (Owned / Boxed / Available / Needed /
 *                         shortfall, per-list breakdown), extracted from
 *                         ProxierView so the Proxier and the Buyer view share
 *                         one implementation.
 *     Rémi Dutil (2026) - compute(..., byFinish): the finish is part of the row
 *                         (Owned / Boxed counted for that finish only) - the
 *                         Buyer needs foil and non-foil apart; the Proxier
 *                         keeps pooling finishes.
 *     Rémi Dutil (2026) - an owned (non-virtual) deck claims its copies, like a
 *                         boxed deck.
 *     Rémi Dutil (2026) - a digital deck claims no paper copy
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - boxed and owned decks can be planned (their own claim is not
 *                         counted against them); an extra list card at count 0 needs one copy
 *     Rémi Dutil (2026) - a token has its own row, apart from the card of the same name
 *     Rémi Dutil (2026) - shortages(): cards the boxed and owned decks list more of than you own
 *     Rémi Dutil (2026) - Boxed counts every boxed and owned deck, the planned ones too
 *     Rémi Dutil (2026) - stock(): the copies of any cards, in a deck or not
 *******************************************************************************/
package com.reflexit.magiccards.core.model.nav;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.CardFinish;
import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator;
import com.reflexit.magiccards.core.model.DigitalRules;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.storage.ICardStore;

/**
 * What a batch of decks / collections needs, pooled per card: one {@link Row}
 * per card name - a token apart from the card of the same name - (or per exact printing - name + set + collector number - when
 * {@code exact}). Each row has:
 * <ul>
 * <li><b>Owned</b> - genuine + proxy copies owned, whole app (every printing of
 * the name, or that exact printing's own count when {@code exact});</li>
 * <li><b>Boxed</b> - copies claimed by every boxed and owned deck, whatever the sources.
 * Every slot of a boxed deck counts, materialized or still virtual;</li>
 * <li><b>Available</b> - Owned minus Boxed, each bucket floored at 0;</li>
 * <li><b>Wanted</b> - the raw demand across the given sources;</li>
 * <li>{@link Row#shortfall()} - Wanted minus the copies free for the sources (genuine + proxy):
 * slots with no copy at all (the Proxier's "To Print"), and
 * {@link Row#genuineShortfall()} - the same with genuine copies only (what to buy when proxies are
 * to be replaced). A deck being planned does not compete with itself: what it claims is free for
 * it, see {@link Row#freeForSources()}.</li>
 * </ul>
 * A source's Sideboard and Extra piles are included, reported as separate
 * lists in {@link Row#perList}. A card listed at count 0 in an Extra pile (a token
 * or card the deck needs and nobody has yet) counts as one wanted copy.
 */
public final class DeckNeeds {

	private static final String EXTRA_SUFFIX = " (Extra)";

	private DeckNeeds() {
	}

	/**
	 * Whether a deck or collection can be checked in the Proxier / Buyer: any but
	 * a digital one, which needs no paper card. Boxed and owned decks can: their
	 * extra list may still be incomplete.
	 */
	public static boolean isPlannable(CardCollection cc) {
		return !cc.isDigital();
	}

	/** A Genuine/Proxy split - Owned, Boxed and Available all share this shape. */
	public static final class Split {
		public int genuine;
		public int proxy;

		public int total() {
			return genuine + proxy;
		}
	}

	/**
	 * Why a Boxed number of the Proxier or Buyer is flagged, or {@code null}: the decks holding cards list
	 * more copies of this one than you own.
	 */
	public static String overBoxedReason(Split owned, Split boxed) {
		if (boxed.total() <= owned.total() && boxed.genuine <= owned.genuine && boxed.proxy <= owned.proxy)
			return null;
		return "The owned and boxed decks list more copies than you own.\nListed: "
				+ splitText(boxed) + ", owned: " + splitText(owned) + " - total (genuine/proxy)";
	}

	private static String splitText(Split split) {
		return split.total() + " (" + split.genuine + "/" + split.proxy + ")";
	}

	/** One list's (main / Sideboard / Extra) own state for one card - no cross-list math. */
	public static final class ListInfo {
		public int real;
		public int proxy;
		public int needed;
		/** A representative copy from this specific list. */
		public MagicCardPhysical sample;

		public int total() {
			return real + proxy + needed;
		}
	}

	/** A source, qualified by which of its lists: "" (main), " (Sideboard)" or " (Extra)". */
	public static final class ListRef {
		public final CardCollection source;
		public final String suffix;

		ListRef(CardCollection source, String suffix) {
			this.source = source;
			this.suffix = suffix;
		}

		public String label() {
			return source.getName() + suffix;
		}

		@Override
		public boolean equals(Object o) {
			if (!(o instanceof ListRef))
				return false;
			ListRef d = (ListRef) o;
			return source == d.source && suffix.equals(d.suffix);
		}

		@Override
		public int hashCode() {
			return System.identityHashCode(source) * 31 + suffix.hashCode();
		}
	}

	/** One pooled row: a card (or exact printing) and its breakdown by list. */
	public static final class Row {
		public final String cardName;
		/** A real copy taken from one of the sources - its printing (and finish). */
		public MagicCardPhysical sample;
		/** The row's finish when computed {@code byFinish}, else {@code null} (finishes pooled). */
		public CardFinish finish;
		public final Split owned = new Split();
		public final Split boxed = new Split();
		/** The part of {@link #boxed} claimed by the sources themselves. */
		private final Split boxedBySources = new Split();
		/** Raw total demand across the sources. */
		public int wanted;
		public final Map<ListRef, ListInfo> perList = new LinkedHashMap<>();

		Row(String cardName) {
			this.cardName = cardName;
		}

		public boolean isToken() {
			return sample != null && DeckAccessoriesPopulator.isToken(sample);
		}

		/** The card name as shown: a token says so. */
		public String label() {
			return isToken() ? cardName + " (token)" : cardName;
		}

		/** Owned stock not claimed by a boxed deck - each bucket floored at 0. */
		public Split available() {
			Split a = new Split();
			a.genuine = Math.max(0, owned.genuine - boxed.genuine);
			a.proxy = Math.max(0, owned.proxy - boxed.proxy);
			return a;
		}

		/** Owned stock the sources can use: what no other boxed or owned deck claims. */
		public Split freeForSources() {
			Split a = new Split();
			a.genuine = Math.max(0, owned.genuine - (boxed.genuine - boxedBySources.genuine));
			a.proxy = Math.max(0, owned.proxy - (boxed.proxy - boxedBySources.proxy));
			return a;
		}

		/** Slots with no copy at all, real or proxy: max(0, wanted - free for the sources). */
		public int shortfall() {
			return Math.max(0, wanted - freeForSources().total());
		}

		/** Slots without a genuine copy (proxies count as missing): max(0, wanted - free genuine). */
		public int genuineShortfall() {
			return Math.max(0, wanted - freeForSources().genuine);
		}
	}

	/**
	 * Pools every card of {@code sources} (and their Sideboard / Extra piles).
	 *
	 * @return rows sorted by card name, then set
	 */
	public static List<Row> compute(List<CardCollection> sources, boolean exact) {
		return compute(sources, exact, false);
	}

	/**
	 * @param byFinish one row per finish too (non-foil / foil / etched), with
	 *        Owned and Boxed counting only copies of that finish - a non-foil
	 *        copy does not cover a foil one
	 */
	public static List<Row> compute(List<CardCollection> sources, boolean exact, boolean byFinish) {
		Map<String, Row> rows = new LinkedHashMap<>();
		for (CardCollection cc : sources) {
			List<SourcedCard> cards = cardsOfWithSuffix(cc);
			Set<String> coveredExtras = heldExtras(cards);
			for (SourcedCard sc : cards) {
				if (!(sc.card instanceof MagicCardPhysical))
					continue;
				MagicCardPhysical mcp = (MagicCardPhysical) sc.card;
				int count = mcp.getCount();
				// a count-0 extra entry: nobody has it yet, one is needed (unless another entry of
				// the same token is held, or already counted)
				boolean missing = count <= 0 && EXTRA_SUFFIX.equals(sc.suffix)
						&& coveredExtras.add(DeckAccessoriesPopulator.identity(mcp));
				if (missing)
					count = 1;
				if (count <= 0)
					continue;
				String key = rowKeyFor(mcp, exact, byFinish);
				Row row = rows.computeIfAbsent(key, k -> new Row(mcp.getName()));
				if (row.sample == null) {
					row.sample = mcp;
					if (byFinish) {
						row.finish = mcp.getFinish();
						ownedWithFinish(mcp, exact, row.finish, row.owned);
					} else if (exact) {
						// this exact printing's own aggregate - not pooled across other printings
						ownedInPaperLists(mcp, true, row.owned);
					} else {
						ownedInPaperLists(mcp, false, row.owned);
					}
				}
				ListInfo info = row.perList.computeIfAbsent(new ListRef(cc, sc.suffix), k -> new ListInfo());
				if (info.sample == null)
					info.sample = mcp;
				if (missing)
					info.needed += count;
				else if (mcp.isProxy())
					info.proxy += count;
				else if (mcp.isOwn())
					info.real += count;
				else
					info.needed += count;
				row.wanted += count;
			}
		}

		addBoxedCounts(rows, exact, byFinish, sources);

		List<Row> sorted = new ArrayList<>(rows.values());
		sorted.sort(Comparator.<Row, String> comparing(r -> r.cardName, String.CASE_INSENSITIVE_ORDER)
				.thenComparing(Row::isToken)
				.thenComparing(r -> r.sample == null ? "" : String.valueOf(r.sample.getSet()))
				.thenComparing(r -> r.finish == null ? 0 : r.finish.ordinal()));
		return sorted;
	}

	/**
	 * The copies owned and boxed of any cards, over all their printings, as {@link #compute} counts them: one row
	 * per card, by {@link DeckAccessoriesPopulator#identity}. No deck is planned, so nothing is wanted.
	 */
	public static Map<String, Row> stock(Iterable<? extends IMagicCard> cards) {
		Map<String, Row> rows = new LinkedHashMap<>();
		for (IMagicCard card : cards) {
			MagicCardPhysical mcp = card instanceof MagicCardPhysical ? (MagicCardPhysical) card
					: new MagicCardPhysical(card, Location.NO_WHERE);
			rows.computeIfAbsent(rowKeyFor(mcp, false), k -> {
				Row row = new Row(mcp.getName());
				row.sample = mcp;
				ownedInPaperLists(mcp, false, row.owned);
				return row;
			});
		}
		addBoxedCounts(rows, false, false, new ArrayList<>());
		return rows;
	}

	/** The tokens / cards the extra list of a source holds at least one copy of. */
	private static Set<String> heldExtras(List<SourcedCard> cards) {
		Set<String> held = new HashSet<>();
		for (SourcedCard sc : cards)
			if (EXTRA_SUFFIX.equals(sc.suffix) && sc.card instanceof MagicCardPhysical
					&& ((MagicCardPhysical) sc.card).getCount() > 0)
				held.add(DeckAccessoriesPopulator.identity(sc.card));
		return held;
	}

	/**
	 * The row-grouping key: card name alone when {@code exact} is off (every
	 * printing pooled - matches Owned using getOwnTotalAll()); name + set +
	 * collector number when on (matches Owned using the per-printing
	 * getOwnCount()). Boxed counts use the same key so a boxed deck's claim
	 * lands on the right row.
	 */
	public static String rowKeyFor(MagicCardPhysical mcp, boolean exact) {
		if (!exact)
			return DeckAccessoriesPopulator.identity(mcp);
		return mcp.getName() + ' ' + mcp.getSet() + ' ' + mcp.getCard().getCollNumber();
	}

	static String rowKeyFor(MagicCardPhysical mcp, boolean exact, boolean byFinish) {
		String key = rowKeyFor(mcp, exact);
		return byFinish ? key + " |" + mcp.getFinish() : key;
	}

	/**
	 * The copies you own, genuine vs proxy, of {@code mcp}'s exact printing or of every printing of the name - only
	 * those in paper decks and collections: a digital deck or collection holds no card you can put in a box or print.
	 */
	private static void ownedInPaperLists(MagicCardPhysical mcp, boolean exact, Split into) {
		List<MagicCard> printings = new ArrayList<>();
		if (exact) {
			if (mcp.getCard() instanceof MagicCard)
				printings.add(mcp.getCard());
		} else {
			for (IMagicCard c : DataManager.getInstance().getMagicDBStore().getCandidates(mcp.getName()))
				if (c instanceof MagicCard && DeckAccessoriesPopulator.isSameCard(mcp, c))
					printings.add((MagicCard) c);
		}
		for (MagicCard printing : printings)
			for (MagicCardPhysical copy : printing.getAllPhysicalCards()) {
				if (!copy.isOwn() || DigitalRules.isInDigitalList(copy))
					continue;
				if (copy.isProxy())
					into.proxy += copy.getCount();
				else
					into.genuine += copy.getCount();
			}
	}

	/**
	 * Owned copies of {@code finish} only, genuine vs proxy: of {@code mcp}'s
	 * exact printing, or of every printing of the name.
	 */
	private static void ownedWithFinish(MagicCardPhysical mcp, boolean exact, CardFinish finish, Split into) {
		List<MagicCard> printings = new ArrayList<>();
		if (exact) {
			if (mcp.getCard() instanceof MagicCard)
				printings.add(mcp.getCard());
		} else {
			for (IMagicCard c : DataManager.getInstance().getMagicDBStore().getCandidates(mcp.getName()))
				if (c instanceof MagicCard && DeckAccessoriesPopulator.isSameCard(mcp, c))
					printings.add((MagicCard) c);
		}
		for (MagicCard printing : printings)
			for (MagicCardPhysical copy : printing.getAllPhysicalCards()) {
				if (!copy.isOwn() || copy.getFinish() != finish || DigitalRules.isInDigitalList(copy))
					continue;
				if (copy.isProxy())
					into.proxy += copy.getCount();
				else
					into.genuine += copy.getCount();
			}
	}

	/**
	 * Adds to each row the copies claimed by boxed and owned decks, genuine vs proxy, noting which
	 * of them the {@code planned} decks claim. One pass over every such deck app-wide.
	 */
	private static void addBoxedCounts(Map<String, Row> rows, boolean exact, boolean byFinish,
			List<CardCollection> planned) {
		Set<Location> plannedDecks = new HashSet<>();
		for (CardCollection cc : planned)
			plannedDecks.add(cc.getLocation().toMainDeck());
		for (CardCollection cc : DataManager.getInstance().getModelRoot().getDeckContainer().getAllElements()) {
			if (!claimsCopies(cc))
				continue;
			boolean isPlanned = plannedDecks.contains(cc.getLocation().toMainDeck());
			for (SourcedCard sc : cardsOfWithSuffix(cc)) {
				if (!(sc.card instanceof MagicCardPhysical))
					continue;
				MagicCardPhysical mcp = (MagicCardPhysical) sc.card;
				int count = mcp.getCount();
				if (count <= 0)
					continue;
				Row row = rows.get(rowKeyFor(mcp, exact, byFinish));
				if (row == null)
					continue;
				add(row.boxed, mcp.isProxy(), count);
				if (isPlanned)
					add(row.boxedBySources, mcp.isProxy(), count);
			}
		}
	}

	private static void add(Split split, boolean proxy, int count) {
		if (proxy)
			split.proxy += count;
		else
			split.genuine += count;
	}

	/** A boxed deck, or a deck of owned cards (its copies are not free either); never a digital one. */
	private static boolean claimsCopies(CardCollection cc) {
		if (!cc.isDeck() || cc.isDigital()) // a digital deck claims no paper copy
			return false;
		if (cc.isBoxed())
			return true;
		Location loc = cc.getLocation();
		// its sideboard / extra are read together with the main deck
		return cc.isOwnedDeck() && !(loc != null && (loc.isSideboard() || loc.isExtra()));
	}

	/** A card the boxed and owned decks together list more genuine copies of than you own. */
	public static final class Shortage {
		public final String cardName;
		/** Genuine copies the boxed and owned decks list. */
		public int listed;
		/** Genuine copies you own, any printing. */
		public int owned;

		public Shortage(String cardName) {
			this.cardName = cardName;
		}
	}

	/**
	 * Which of {@code cards} the boxed and owned decks (sideboard and extra list included) list more
	 * genuine copies of than you own, any printing: those decks cannot all be complete. Proxies are not
	 * counted.
	 *
	 * @return by {@link DeckAccessoriesPopulator#identity}
	 */
	public static Map<String, Shortage> shortages(Iterable<? extends IMagicCard> cards) {
		Map<String, MagicCardPhysical> wanted = new LinkedHashMap<>();
		for (IMagicCard c : cards)
			if (c instanceof MagicCardPhysical && isGenuineLine((MagicCardPhysical) c))
				wanted.putIfAbsent(DeckAccessoriesPopulator.identity(c), (MagicCardPhysical) c);
		Map<String, Shortage> res = new LinkedHashMap<>();
		if (wanted.isEmpty())
			return res;
		for (Map.Entry<String, MagicCardPhysical> e : wanted.entrySet())
			res.put(e.getKey(), new Shortage(e.getValue().getName()));
		Set<Location> seen = new HashSet<>();
		for (CardCollection cc : DataManager.getInstance().getModelRoot().getDeckContainer().getAllElements()) {
			if (!claimsCopies(cc) || !seen.add(cc.getLocation().toMainDeck()))
				continue;
			for (SourcedCard sc : cardsOfWithSuffix(cc)) {
				if (!(sc.card instanceof MagicCardPhysical) || !isGenuineLine((MagicCardPhysical) sc.card))
					continue;
				Shortage s = res.get(DeckAccessoriesPopulator.identity(sc.card));
				if (s != null) {
					s.listed += ((MagicCardPhysical) sc.card).getCount();
				}
			}
		}
		for (Map.Entry<String, MagicCardPhysical> e : wanted.entrySet()) {
			Shortage s = res.get(e.getKey());
			Split owned = new Split();
			ownedInPaperLists(e.getValue(), false, owned);
			s.owned = owned.genuine;
			if (s.listed <= s.owned)
				res.remove(e.getKey());
		}
		return res;
	}

	private static boolean isGenuineLine(MagicCardPhysical c) {
		return c.getCount() > 0 && !c.isProxy();
	}

	/** One card paired with which of a source's lists it came from. */
	private static final class SourcedCard {
		final String suffix;
		final IMagicCard card;

		SourcedCard(String suffix, IMagicCard card) {
			this.suffix = suffix;
			this.card = card;
		}
	}

	/**
	 * A source's own cards plus its Sideboard and Extra piles, if it has them,
	 * each tagged with its list ("", " (Sideboard)", " (Extra)"). Resolved
	 * directly by {@link Location} via {@code DataManager.getCardStore}, checking
	 * the returned store for null - not via {@code CardElement.getRelatedElements()},
	 * which depends on the piles already being loaded in the navigator tree.
	 */
	private static List<SourcedCard> cardsOfWithSuffix(CardCollection source) {
		List<SourcedCard> all = new ArrayList<>();
		for (IMagicCard c : source.getStore().getCards())
			all.add(new SourcedCard("", c));
		Location main = source.getLocation().toMainDeck();
		addSuffixed(all, main.toSideboard(), " (Sideboard)");
		addSuffixed(all, main.toExtra(), EXTRA_SUFFIX);
		return all;
	}

	private static void addSuffixed(List<SourcedCard> all, Location loc, String suffix) {
		try {
			ICardStore<IMagicCard> store = DataManager.getInstance().getCardStore(loc);
			if (store != null)
				for (IMagicCard c : store.getCards())
					all.add(new SourcedCard(suffix, c));
		} catch (RuntimeException e) {
			// no sideboard/extra for this source
		}
	}
}
