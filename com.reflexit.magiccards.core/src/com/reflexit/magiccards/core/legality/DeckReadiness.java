/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - isLegal() and marks(), for the Deck Overview view
 *     Rémi Dutil (2026) - no extra mark while the extra list holds a card the deck does not need
 *     Rémi Dutil (2026) - a "?" mark for parts using cards the boxed and owned decks list more of than you own
 *******************************************************************************/
package com.reflexit.magiccards.core.legality;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.OwnershipRules;
import com.reflexit.magiccards.core.model.nav.DeckNeeds;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.magiccards.core.model.storage.MemoryCardStore;
import com.reflexit.magiccards.core.model.utils.CardStoreUtils;

/**
 * How ready a deck is for sanctioned play in a format. Legality comes first: a
 * deck that is not legal gets no further. A legal deck you have physically (an
 * owned deck, or a boxed virtual deck) then gets one mark for each of the main
 * deck, the sideboard and the extra list: ready, or ready but with proxies. The
 * extra list gets no mark while it misses something the deck needs, or holds a
 * card the deck does not need.
 * <p>
 * A part that looks complete gets a "?" instead when it uses a card that the
 * boxed and owned decks together list more genuine copies of than you own: they
 * cannot all be complete.
 */
public final class DeckReadiness {
	public enum Mark {
		/** Complete, with genuine cards only. */
		READY("\u2605"),
		/** Complete, but only thanks to proxies. */
		PROXY("P"),
		/** Looks complete, but you own fewer copies of a card than the boxed and owned decks list. */
		SHORT("?"),
		/** Something is missing. */
		MISSING("");

		private final String symbol;

		Mark(String symbol) {
			this.symbol = symbol;
		}
	}

	/** How many proxies a list has: different cards and copies. */
	static final class Proxies {
		int unique;
		int total;
	}

	private final Format format;
	private final String error;
	private final boolean physical;
	private final Proxies mainProxies;
	private final Proxies sideProxies;
	private final DeckAccessoriesPopulator.Coverage extra;

	/** The cards short of copies each part uses. */
	private List<DeckNeeds.Shortage> mainShort = new ArrayList<>();
	private List<DeckNeeds.Shortage> sideShort = new ArrayList<>();
	private List<DeckNeeds.Shortage> extraShort = new ArrayList<>();

	private DeckReadiness(Format format, String error, boolean physical, Proxies mainProxies,
			Proxies sideProxies,
			DeckAccessoriesPopulator.Coverage extra) {
		this.format = format;
		this.error = error;
		this.physical = physical;
		this.mainProxies = mainProxies;
		this.sideProxies = sideProxies;
		this.extra = extra;
	}

	/**
	 * @param deckLoc any list of the deck (main, sideboard or extra)
	 * @param format  the format to check against
	 * @return the readiness, or {@code null} when there is no format or the list is
	 *         not a deck
	 */
	public static DeckReadiness of(Location deckLoc, Format format) {
		if (deckLoc == null || format == null)
			return null;
		DataManager dm = DataManager.getInstance();
		Location mainLoc = deckLoc.toMainDeck();
		ICardStore<IMagicCard> main = dm.getCardStore(mainLoc);
		IStorageInfo info = main == null ? null : OwnershipRules.getStorageInfo(main);
		if (info == null || !IStorageInfo.DECK_TYPE.equals(info.getType()))
			return null;
		ICardStore<IMagicCard> side = dm.getCardStore(mainLoc.toSideboard());

		// the same check as the Legality tab: main deck and sideboard together
		MemoryCardStore<IMagicCard> all = new MemoryCardStore<>();
		all.addAll(main.getCards());
		if (side != null)
			all.addAll(side.getCards());
		all.setLocation(mainLoc);
		String error = format.validateLegality(all, new CardStoreUtils.CardStats(main));

		boolean physical = !info.isVirtual() || info.isBoxed();
		ICardStore<IMagicCard> extra = dm.getCardStore(mainLoc.toExtra());
		List<IMagicCard> everything = new ArrayList<>(main.getCards());
		if (side != null)
			everything.addAll(side.getCards());
		if (extra != null)
			everything.addAll(extra.getCards());
		boolean digital = info.isDigital();
		return evaluate(format, error, physical, main, side, () -> DeckAccessoriesPopulator.coverage(mainLoc),
				extra, () -> digital ? Collections.emptyMap() : DeckNeeds.shortages(everything));
	}

	/**
	 * The rule itself, without the stores.
	 *
	 * @param error    why the deck is not legal, or {@code null} when it is
	 * @param physical the deck is owned, or virtual and boxed
	 * @param side     the sideboard, or {@code null}
	 * @param extra    asked only for a legal deck you have physically
	 */
	static DeckReadiness evaluate(Format format, String error, boolean physical,
			Iterable<? extends IMagicCard> main, Iterable<? extends IMagicCard> side,
			Supplier<DeckAccessoriesPopulator.Coverage> extra) {
		return evaluate(format, error, physical, main, side, extra, null, Collections::emptyMap);
	}

	/**
	 * @param extraList the extra list, or {@code null}
	 * @param shortages the cards of this deck short of copies, see {@link DeckNeeds#shortages}; asked
	 *                  only for a legal deck you have physically
	 */
	static DeckReadiness evaluate(Format format, String error, boolean physical,
			Iterable<? extends IMagicCard> main, Iterable<? extends IMagicCard> side,
			Supplier<DeckAccessoriesPopulator.Coverage> extra, Iterable<? extends IMagicCard> extraList,
			Supplier<Map<String, DeckNeeds.Shortage>> shortages) {
		if (error != null || !physical)
			return new DeckReadiness(format, error, physical, null, null, null);
		DeckReadiness res = new DeckReadiness(format, null, true, countProxies(main), countProxies(side),
				extra.get());
		Map<String, DeckNeeds.Shortage> shorts = shortages.get();
		res.mainShort = shortOf(main, shorts);
		res.sideShort = shortOf(side, shorts);
		res.extraShort = shortOf(extraList, shorts);
		return res;
	}

	private static List<DeckNeeds.Shortage> shortOf(Iterable<? extends IMagicCard> cards,
			Map<String, DeckNeeds.Shortage> shorts) {
		Set<DeckNeeds.Shortage> res = new LinkedHashSet<>();
		if (cards != null && !shorts.isEmpty())
			for (IMagicCard c : cards)
				if (c instanceof MagicCardPhysical && !((MagicCardPhysical) c).isProxy()
						&& ((MagicCardPhysical) c).getCount() > 0) {
					DeckNeeds.Shortage s = shorts.get(DeckAccessoriesPopulator.identity(c));
					if (s != null)
						res.add(s);
				}
		return new ArrayList<>(res);
	}

	/** Different cards are counted by name: two printings of a card are one. */
	private static Proxies countProxies(Iterable<? extends IMagicCard> cards) {
		Proxies res = new Proxies();
		Set<String> names = new HashSet<>();
		if (cards != null) {
			for (IMagicCard c : cards) {
				if (c instanceof MagicCardPhysical && ((MagicCardPhysical) c).isProxy()
						&& ((MagicCardPhysical) c).getCount() > 0) {
					names.add(c.getName());
					res.total += ((MagicCardPhysical) c).getCount();
				}
			}
		}
		res.unique = names.size();
		return res;
	}

	private boolean tracked() {
		return error == null && physical;
	}

	/** The mark of the main deck, or {@code null} when the deck gets no marks. */
	public Mark main() {
		return !tracked() ? null : mark(mainShort, mainProxies);
	}

	/** The mark of the sideboard, or {@code null} when the deck gets no marks. */
	public Mark side() {
		return !tracked() ? null : mark(sideShort, sideProxies);
	}

	private static Mark mark(List<DeckNeeds.Shortage> shorts, Proxies proxies) {
		return !shorts.isEmpty() ? Mark.SHORT : proxies.total > 0 ? Mark.PROXY : Mark.READY;
	}

	/** The mark of the extra list, or {@code null} when the deck gets no marks. */
	public Mark extra() {
		if (!tracked())
			return null;
		if (!extra.missing.isEmpty() || !extra.unneeded.isEmpty())
			return Mark.MISSING;
		if (!extraShort.isEmpty())
			return Mark.SHORT;
		return extra.proxies == 0 ? Mark.READY : Mark.PROXY;
	}

	/** The short form for the Card Navigator: a check or cross for legality, then a mark per complete part. */
	public String symbol() {
		if (error != null)
			return format.name() + " \u2717";
		String tag = format.name() + " \u2713";
		if (!physical)
			return tag;
		return tag + " " + marks();
	}

	public boolean isLegal() {
		return error == null;
	}

	/** The marks alone (main, side, extra), or "" when the deck gets none. */
	public String marks() {
		return !tracked() ? "" : main().symbol + side().symbol + extra().symbol;
	}

	/** For the Legality tab, or {@code null} when the deck gets no marks. */
	public String readinessText() {
		if (!tracked())
			return null;
		Set<String> names = new LinkedHashSet<>();
		for (DeckNeeds.Shortage s : shortages())
			names.add(s.cardName);
		if (!names.isEmpty())
			return "? Not enough copies of: " + String.join(", ", names);
		String text = extra() == Mark.MISSING ? "Main and Side Ready" : "Main, Side and Extra Ready";
		List<String> proxies = new ArrayList<>();
		if (main() == Mark.PROXY)
			proxies.add("Main");
		if (side() == Mark.PROXY)
			proxies.add("Side");
		if (extra() == Mark.PROXY)
			proxies.add("Extra");
		if (!proxies.isEmpty())
			text += " (proxies: " + String.join(", ", proxies) + ")";
		return text;
	}

	/** The details behind {@link #symbol()}, one line per part. */
	public String tooltip() {
		if (error != null) {
			String head = format.name() + ": not legal";
			// the usual card error only says the same again
			return error.equals("Not legal for " + format) ? head : head + "\n" + error;
		}
		String head = format.name() + ": legal";
		if (!physical)
			return head + "\nVirtual deck, not boxed: no readiness marks";
		StringBuilder res = new StringBuilder(head);
		res.append("\nMain deck: ").append(mainShort.isEmpty() ? partText(mainProxies) : SHORT_TEXT);
		res.append("\nSideboard: ").append(sideShort.isEmpty() ? partText(sideProxies) : SHORT_TEXT);
		if (extra() == Mark.SHORT)
			res.append("\nExtra list: ").append(SHORT_TEXT);
		if (!extra.missing.isEmpty())
			res.append("\nExtra list: missing ").append(extra.missing.size())
					.append(extra.missing.size() == 1 ? " card" : " cards");
		if (!extra.unneeded.isEmpty())
			res.append("\nExtra list: not needed by the deck: ").append(String.join(", ", extra.unneeded));
		if (extra.proxies > 0)
			res.append("\nExtra list: ").append(proxyText(extra.proxyOnly.size(), extra.proxies));
		if (extra() == Mark.READY)
			res.append(extra.needed == 0 ? "\nExtra list: \u2605 nothing needed" : "\nExtra list: \u2605 ready");
		appendShortages(res);
		return res.toString();
	}

	private static final String SHORT_TEXT = "? not enough copies";
	/** The most cards a tooltip lists. */
	private static final int TOOLTIP_CARDS = 10;

	/** Every card short of copies the deck uses, once. */
	private Set<DeckNeeds.Shortage> shortages() {
		Set<DeckNeeds.Shortage> all = new LinkedHashSet<>(mainShort);
		all.addAll(sideShort);
		all.addAll(extraShort);
		return all;
	}

	private void appendShortages(StringBuilder res) {
		Set<DeckNeeds.Shortage> all = shortages();
		if (all.isEmpty())
			return;
		res.append("\n? The boxed and owned decks list more copies than you own:");
		int lines = 0;
		for (DeckNeeds.Shortage s : all) {
			if (lines++ == TOOLTIP_CARDS) {
				res.append("\n  ... and ").append(all.size() - TOOLTIP_CARDS).append(" more cards");
				break;
			}
			res.append("\n  ").append(s.cardName).append(": ").append(s.listed).append(" listed, ").append(s.owned)
					.append(" owned");
		}
	}

	private static String partText(Proxies proxies) {
		return proxies.total == 0 ? "\u2605 ready" : proxyText(proxies.unique, proxies.total);
	}

	private static String proxyText(int unique, int total) {
		return "P " + total + (total == 1 ? " proxy" : " proxies") + " (" + unique + " unique)";
	}
}
