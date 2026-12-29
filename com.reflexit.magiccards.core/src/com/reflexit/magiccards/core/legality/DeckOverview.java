/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the cards of protected decks cannot replace other decks' proxies
 *     Rémi Dutil (2026) - a token is not counted with the card of the same name
 *******************************************************************************/
package com.reflexit.magiccards.core.legality;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.model.CardGroup;
import com.reflexit.magiccards.core.model.DeckProxies;
import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator;
import com.reflexit.magiccards.core.model.DigitalRules;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.OwnershipRules;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.ProtectedCopies;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.magiccards.core.model.utils.CardStoreUtils;

/**
 * The facts of one deck as the Deck Overview view lists them: legality and
 * readiness in its Default Format, its proxies and what replacing them takes,
 * its value, and what the Deck Info tab shows. The sideboard is counted with its
 * main deck; a deck has one row.
 */
public final class DeckOverview {

	/** Legality in the deck's Default Format. */
	public enum Status {
		LEGAL, NOT_LEGAL, NO_FORMAT
	}

	public String name;
	/** The deck in the navigator tree, {@code null} only in tests. */
	public CardCollection element;
	public Location location;
	/** The folders under Decks that hold it, as "Folder\\Subfolder"; empty directly under Decks. */
	public String folder = "";
	/** The Default Format, or {@code null} when none is set. */
	public String format;
	/** Legality and readiness, or {@code null} without a format. */
	public DeckReadiness readiness;
	public boolean virtual;
	public boolean boxed;
	public boolean readOnly;
	public boolean digital;
	public String description = "";

	public int cards;
	public int sideboard;
	public String colors = "";
	public String sideboardColors = "";
	/** Average mana cost of the main deck's spells, negative when it has none. */
	public float averageCost = -1;
	public int spells;
	public String rarity = "";
	public int maxRepeats;
	public int gameChangers;
	public String gameChangerNames = "";
	public String manaSources = "";

	/** {@code null} for a digital deck: it has nothing to replace. */
	public DeckProxies proxies;
	/** Market value (Online Price), 0 when unknown or for a digital deck. */
	public double price;
	/** Copies, by card name, with no Online Price: {@link #price} does not include them. */
	public Map<String, Integer> unpriced = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
	/** Value from your own User Price entries. */
	public double userPrice;

	public Status status() {
		return readiness == null ? Status.NO_FORMAT : readiness.isLegal() ? Status.LEGAL : Status.NOT_LEGAL;
	}

	/** The whole overview: every main deck, plus what all their proxies take together. */
	public static final class Report {
		public final List<DeckOverview> decks = new ArrayList<>();
		public int legal;
		public int notLegal;
		public int noFormat;
		public int proxies;
		/** Decks with at least one proxy. */
		public int decksWithProxies;
		/** Copies to buy to replace every proxy of every deck at once. */
		public int toBuyForAll;
		public double costForAll;
	}

	/** Reads every deck of the Decks folder. */
	public static Report report() {
		DataManager dm = DataManager.getInstance();
		Map<String, Integer> free = freeCopies(dm);
		List<DeckOverview> rows = new ArrayList<>();
		for (CardCollection element : new ArrayList<>(dm.getModelRoot().getDeckContainer().getAllElements())) {
			try {
				Location loc = element.getLocation();
				if (loc.isSideboard() || loc.isExtra() || !element.isDeck())
					continue;
				DeckOverview row = of(element, free);
				if (row != null)
					rows.add(row);
			} catch (RuntimeException e) {
				MagicLogger.log(e); // one broken deck must not empty the whole view
			}
		}
		return total(rows, free);
	}

	/** Sums the rows. A free real copy can only replace one proxy among all the decks. */
	public static Report total(List<DeckOverview> rows, Map<String, Integer> free) {
		Report res = new Report();
		Map<String, Integer> needed = new HashMap<>();
		Map<String, Double> unit = new HashMap<>();
		for (DeckOverview row : rows) {
			res.decks.add(row);
			switch (row.status()) {
			case LEGAL:
				res.legal++;
				break;
			case NOT_LEGAL:
				res.notLegal++;
				break;
			default:
				res.noFormat++;
			}
			if (row.proxies == null || row.proxies.proxies() == 0)
				continue;
			res.decksWithProxies++;
			res.proxies += row.proxies.proxies();
			for (DeckProxies.Need need : row.proxies.needs()) {
				needed.merge(need.name, need.proxies, Integer::sum);
				unit.putIfAbsent(need.name, need.unitPrice);
			}
		}
		for (Map.Entry<String, Integer> e : needed.entrySet()) {
			int buy = Math.max(0, e.getValue() - free.getOrDefault(e.getKey(), 0));
			res.toBuyForAll += buy;
			res.costForAll += buy * unit.get(e.getKey());
		}
		return res;
	}

	/**
	 * The real copies of each card name that no deck is using. A boxed or owned deck uses its cards, as in the
	 * Proxier and the Buyer: the copies of a boxed virtual deck are still recorded in your collections.
	 */
	private static Map<String, Integer> freeCopies(DataManager dm) {
		List<IMagicCard> inUse = new ArrayList<>();
		for (CardCollection element : new ArrayList<>(dm.getModelRoot().getDeckContainer().getAllElements())) {
			try {
				Location loc = element.getLocation();
				// a digital deck uses no paper copy
				if (loc.isSideboard() || loc.isExtra() || !element.isDeck() || element.isDigital()
						|| !(element.isBoxed() || element.isOwnedDeck()))
					continue;
				for (Location list : new Location[] { loc, loc.toSideboard(), loc.toExtra() }) {
					ICardStore<IMagicCard> store = dm.getCardStore(list);
					if (store != null)
						for (IMagicCard card : store)
							inUse.add(card);
				}
			} catch (RuntimeException e) {
				MagicLogger.log(e);
			}
		}
		return freeCopies(dm.getLibraryCardStore(), inUse);
	}

	/**
	 * @param library every card of every list
	 * @param inUse   the cards of the boxed and owned decks
	 * @return the owned genuine copies, less those the decks use, by card name
	 */
	static Map<String, Integer> freeCopies(Iterable<? extends IMagicCard> library,
			Iterable<? extends IMagicCard> inUse) {
		Map<String, Integer> res = new HashMap<>();
		for (IMagicCard card : library) {
			if (!(card instanceof MagicCardPhysical))
				continue;
			MagicCardPhysical mcp = (MagicCardPhysical) card;
			if (mcp.isOwn() && !mcp.isProxy() && mcp.getCount() > 0 && !DigitalRules.isInDigitalList(mcp))
				res.merge(DeckAccessoriesPopulator.identity(mcp), mcp.getCount(), Integer::sum);
		}
		for (IMagicCard card : inUse) {
			if (!(card instanceof MagicCardPhysical))
				continue;
			MagicCardPhysical mcp = (MagicCardPhysical) card;
			if (!mcp.isProxy() && mcp.getCount() > 0)
				res.computeIfPresent(DeckAccessoriesPopulator.identity(mcp), (name, n) -> Math.max(0, n - mcp.getCount()));
		}
		return res;
	}

	private static IStorageInfo storageInfo(ICardStore<IMagicCard> store) {
		return store == null ? null : OwnershipRules.getStorageInfo(store);
	}

	static DeckOverview of(CardCollection deck, Map<String, Integer> free) {
		DataManager dm = DataManager.getInstance();
		Location mainLoc = deck.getLocation();
		ICardStore<IMagicCard> main = dm.getCardStore(mainLoc);
		IStorageInfo info = storageInfo(main);
		if (info == null)
			return null;
		ICardStore<IMagicCard> side = dm.getCardStore(mainLoc.toSideboard());

		DeckOverview row = new DeckOverview();
		row.name = deck.getName();
		row.element = deck;
		row.location = mainLoc;
		row.folder = folderPath(deck, dm.getModelRoot().getDeckContainer());
		row.virtual = info.isVirtual();
		row.boxed = info.isBoxed();
		row.readOnly = info.isReadOnly();
		row.digital = info.isDigital();
		row.description = info.getComment() == null ? "" : info.getComment().trim();

		String format = deck.getDefaultFormat();
		if (format != null && !format.trim().isEmpty()) {
			try {
				row.readiness = DeckReadiness.of(mainLoc, Format.valueOf(format));
				row.format = format;
			} catch (RuntimeException e) {
				MagicLogger.log(e); // a format this version does not know
			}
		}

		row.cards = CardStoreUtils.getCount(main);
		row.sideboard = CardStoreUtils.getCount(side);
		row.colors = plainColors(CardStoreUtils.buildColors(main));
		row.sideboardColors = plainColors(CardStoreUtils.buildColors(side));
		row.fillStats(main);
		List<IMagicCard> all = new ArrayList<>();
		for (IMagicCard card : main)
			all.add(card);
		if (side != null)
			for (IMagicCard card : side)
				all.add(card);
		row.maxRepeats = CardStoreUtils.getMaxRepeats(all);
		row.fillFacts(main);

		if (!row.digital) {
			// the copies of the other protected decks cannot be taken
			Map<String, Integer> locked = ProtectedCopies.byName(mainLoc);
			row.proxies = DeckProxies.of(main, side, card -> card.getBase().getGenuineOwnTotalAll(),
					name -> free.getOrDefault(name, 0), card -> card.getDbPrice(), DeckProxies.usesItsCopies(row.virtual, row.boxed),
					name -> locked.getOrDefault(name, 0));
			row.price = value(all, IMagicCard::getDbPrice);
			countUnpriced(all, IMagicCard::getDbPrice, row.unpriced);
			row.userPrice = value(all,
					card -> card instanceof MagicCardPhysical ? ((MagicCardPhysical) card).getPrice() : 0);
		}
		return row;
	}

	/** The names of the folders between {@code root} and {@code element}, outermost first. */
	static String folderPath(CardElement element, CardElement root) {
		StringBuilder res = new StringBuilder();
		for (CardElement folder = element.getParent(); folder != null && folder != root; folder = folder.getParent()) {
			if (res.length() > 0)
				res.insert(0, '\\');
			res.insert(0, folder.getName());
		}
		return res.toString();
	}

	/** "Folder\\Deck", or the name alone for a deck directly under Decks. */
	public String path() {
		return folder.isEmpty() ? name : folder + '\\' + name;
	}

	/** Price of one copy times the count, summed; a card with no price counts as 0. */
	static double value(Iterable<? extends IMagicCard> cards, ToDoubleFunction<IMagicCard> unitPrice) {
		double sum = 0;
		for (IMagicCard card : cards) {
			double unit = unitPrice.applyAsDouble(card);
			if (unit > 0)
				sum += unit * (card instanceof MagicCardPhysical ? ((MagicCardPhysical) card).getCount() : 1);
		}
		return sum;
	}

	/** Adds to {@code into} the copies of each card name that have no price. */
	static void countUnpriced(Iterable<? extends IMagicCard> cards, ToDoubleFunction<IMagicCard> unitPrice,
			Map<String, Integer> into) {
		for (IMagicCard card : cards) {
			int count = card instanceof MagicCardPhysical ? ((MagicCardPhysical) card).getCount() : 1;
			if (count > 0 && unitPrice.applyAsDouble(card) <= 0)
				into.merge(card.getName(), count, Integer::sum);
		}
	}

	/** "{W}{U}" as "WU". */
	static String plainColors(String tags) {
		return tags.replace("{", "").replace("}", "");
	}

	/** Average mana cost and rarity of the main deck, as the Info tab computes them. */
	private void fillStats(ICardStore<IMagicCard> main) {
		CardGroup types = CardStoreUtils.buildTypeGroups(main);
		CardGroup top = (CardGroup) types.getChildAtIndex(0);
		CardGroup noncreatures = (CardGroup) top.getChildAtIndex(1);
		CardGroup creatures = (CardGroup) top.getChildAtIndex(2);
		if (noncreatures == null || creatures == null)
			return;
		String r1 = noncreatures.getRarity();
		String r2 = creatures.getRarity();
		rarity = r1 != null && r1.equals(r2) ? r1 : "*";
		spells = noncreatures.getCount() + creatures.getCount();
		if (spells > 0)
			averageCost = (CardStoreUtils.getManaCost(creatures.expand())
					+ CardStoreUtils.getManaCost(noncreatures.expand())) / (float) spells;
	}

	/** Game Changers and mana sources of the main deck. */
	private void fillFacts(ICardStore<IMagicCard> main) {
		StringBuilder names = new StringBuilder();
		for (Map.Entry<String, Integer> e : CardStoreUtils.buildGameChangers(main).entrySet()) {
			gameChangers += e.getValue();
			if (names.length() > 0)
				names.append(", ");
			names.append(e.getValue() > 1 ? e.getValue() + "x " + e.getKey() : e.getKey());
		}
		gameChangerNames = names.toString();
		StringBuilder sources = new StringBuilder();
		for (Map.Entry<String, Integer> e : CardStoreUtils.buildManaSources(main).entrySet()) {
			if (e.getValue() == 0)
				continue;
			if (sources.length() > 0)
				sources.append("   ");
			sources.append(e.getKey()).append(' ').append(e.getValue());
		}
		manaSources = sources.toString();
	}
}
