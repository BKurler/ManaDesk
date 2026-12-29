/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the copies a protected (read-only) virtual deck needs cannot be taken
 *     Rémi Dutil (2026) - a token never stands for the card of the same name
 *******************************************************************************/
package com.reflexit.magiccards.core.model.nav;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator;
import com.reflexit.magiccards.core.MagicException;
import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.model.CardFinish;
import com.reflexit.magiccards.core.model.DigitalRules;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.OwnershipRules;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IStorage;
import com.reflexit.magiccards.core.model.storage.IStorageContainer;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;

/**
 * Turns a boxed virtual deck (with its sideboard and extra list) into an owned deck: every card it lists is replaced
 * by owned copies of the same card - its own printing and finish or any other one, genuine or proxy - taken out of
 * the collections and owned decks they are in now. One line of the deck can be filled from several of them.
 * <p>
 * {@link #plan} finds what the deck needs and the copies that can fill it; the user chooses the copies on the
 * {@link Plan}; {@link #apply} moves them in. Nothing changes before {@code apply}, and {@code apply} refuses a plan
 * that does not cover every card.
 */
public final class DeckMaterializer {
	/** Trace flag: what {@link #apply} moves, and from where. */
	static boolean TRACE_MATERIALIZE = false;

	private DeckMaterializer() {
	}

	/** How a copy compares to the printing the deck lists, best first. */
	public enum Match {
		SAME_PRINT, OTHER_FINISH, OTHER_PRINT
	}

	/** An owned pile elsewhere; every line of the deck for that card shares it. */
	private static final class Stock {
		final MagicCardPhysical pile;
		final CardCollection list;
		final int available;
		/** Copies of the pile a protected deck needs: they cannot be taken. */
		int held;
		final List<Source> uses = new ArrayList<>();

		Stock(MagicCardPhysical pile, CardCollection list) {
			this.pile = pile;
			this.list = list;
			this.available = pile.getCount();
		}

		int taken() {
			int n = 0;
			for (Source s : uses)
				n += s.chosen;
			return n;
		}
	}

	/** One owned pile as a way to fill one {@link Requirement}. */
	public static final class Source {
		private final Stock stock;
		/** The pile in its list. */
		public final MagicCardPhysical pile;
		/** The list it is in: a collection, or an owned deck (its sideboard, extra list). */
		public final CardCollection list;
		/** Copies of the pile that can be taken: those a protected deck needs are not counted. */
		public final int available;
		public final Match match;
		private int chosen;

		private Source(Stock stock, Match match) {
			this.stock = stock;
			this.pile = stock.pile;
			this.list = stock.list;
			this.available = stock.available - stock.held;
			this.match = match;
			stock.uses.add(this);
		}

		/** Copies the user takes from this pile for this card of the deck. */
		public int getChosen() {
			return chosen;
		}

		/** Copies of the pile that no line of the deck takes yet. */
		public int getFree() {
			return available - stock.taken();
		}
	}

	/** One line of the deck: a pile of one of its lists that needs owned copies. */
	public static final class Slot {
		public final MagicCardPhysical pile;
		/** The deck list it is in: main, sideboard or extra. */
		public final Location location;
		public final int count;

		Slot(MagicCardPhysical pile) {
			this.pile = pile;
			this.location = pile.getLocation();
			this.count = pile.getCount();
		}
	}

	/** One printing and finish the deck lists, over its three lists, and the copies that can fill it. */
	public static final class Requirement {
		/** A card of the deck with this printing and finish. */
		public final MagicCardPhysical card;
		public final CardFinish finish;
		private final List<Slot> slots = new ArrayList<>();
		private final List<Source> sources = new ArrayList<>();
		private int needed;
		private int readOnlyCopies;
		private int protectedCopies;

		Requirement(MagicCardPhysical card) {
			this.card = card;
			this.finish = card.getFinish();
		}

		public List<Slot> getSlots() {
			return Collections.unmodifiableList(slots);
		}

		/** Every owned pile of this card, the listed printing first, genuine before proxy. */
		public List<Source> getSources() {
			return Collections.unmodifiableList(sources);
		}

		public int getNeeded() {
			return needed;
		}

		/** Copies in every pile of this card (other lines of the deck may share them). */
		public int getAvailable() {
			int n = 0;
			for (Source s : sources)
				n += s.available;
			return n;
		}

		/** Owned copies that cannot be taken because their list is read only. */
		public int getReadOnlyCopies() {
			return readOnlyCopies;
		}

		/** Owned copies that cannot be taken because a protected deck needs them. */
		public int getProtectedCopies() {
			return protectedCopies;
		}

		public int getChosen() {
			int n = 0;
			for (Source s : sources)
				n += s.chosen;
			return n;
		}

		/** Proxies among the chosen copies. */
		public int getChosenProxies() {
			int n = 0;
			for (Source s : sources)
				if (s.pile.isProxy())
					n += s.chosen;
			return n;
		}

		/** Copies that cannot be chosen with what is still free: none left in your collections. */
		public int getMissing() {
			int free = 0;
			for (Source s : sources)
				free += s.getFree();
			return Math.max(0, needed - getChosen() - free);
		}

		public boolean isComplete() {
			return getChosen() == needed;
		}

		/**
		 * Takes {@code count} copies from {@code source}, limited to what this line still needs and to what the
		 * pile has left.
		 */
		public void choose(Source source, int count) {
			if (!sources.contains(source))
				throw new IllegalArgumentException("Not a source of this card");
			int others = getChosen() - source.chosen;
			int left = source.getFree() + source.chosen;
			source.chosen = Math.max(0, Math.min(count, Math.min(left, needed - others)));
		}

		/** Fills what is left from the sources of that kind, in their listed order. */
		private void fill(Match match) {
			for (Source s : sources)
				if (s.match == match)
					choose(s, s.available);
		}
	}

	/** What a deck needs to become owned. */
	public static final class Plan {
		public final CardCollection deck;
		private final List<Requirement> requirements;
		/** The requirements by card: those of one card share the same piles. */
		private final Collection<List<Requirement>> byCard;

		private Plan(CardCollection deck, List<Requirement> requirements, Collection<List<Requirement>> byCard) {
			this.deck = deck;
			this.requirements = requirements;
			this.byCard = byCard;
		}

		public List<Requirement> getRequirements() {
			return Collections.unmodifiableList(requirements);
		}

		/** True when every card of the deck, its sideboard and extra list has its copies chosen. */
		public boolean isComplete() {
			for (Requirement r : requirements)
				if (!r.isComplete())
					return false;
			return true;
		}

		/**
		 * Chooses the copies where there is nothing to decide: every copy of a card is needed, a single pile holds
		 * it, or the listed printing can only come from one place. A card with a real choice is left to the user.
		 */
		public void chooseObvious() {
			for (List<Requirement> card : byCard) {
				int piles = card.get(0).sources.size();
				if (piles == 1 || card.get(0).getAvailable() <= card.stream().mapToInt(Requirement::getNeeded).sum()) {
					fill(card);
					continue;
				}
				for (Requirement r : card) {
					List<Source> exact = r.sources.stream().filter(s -> s.match == Match.SAME_PRINT).toList();
					if (exact.size() == 1 || exact.stream().mapToInt(s -> s.available).sum() <= r.needed)
						r.fill(Match.SAME_PRINT);
				}
			}
		}

		/** Fills every card still open, keeping what is already chosen. */
		public void chooseRemaining() {
			fill(requirements);
		}

		/** The listed printings first, for every line, so one line does not take the copies another one lists. */
		private static void fill(List<Requirement> lines) {
			for (Match match : Match.values())
				for (Requirement r : lines)
					r.fill(match);
		}

		/** Forgets every choice. */
		public void clearChoices() {
			for (Requirement r : requirements)
				for (Source s : r.sources)
					s.chosen = 0;
		}

		/** Copies the deck needs, and how many of them are chosen. */
		public int getNeeded() {
			return requirements.stream().mapToInt(Requirement::getNeeded).sum();
		}

		public int getChosen() {
			return requirements.stream().mapToInt(Requirement::getChosen).sum();
		}

		public int getChosenProxies() {
			return requirements.stream().mapToInt(Requirement::getChosenProxies).sum();
		}

		/** Copies your collections do not hold at all, whatever the choices. */
		public int getMissing() {
			int missing = 0;
			for (List<Requirement> card : byCard) {
				int needed = card.stream().mapToInt(Requirement::getNeeded).sum();
				missing += Math.max(0, needed - card.get(0).getAvailable());
			}
			return missing;
		}
	}

	/** True for the decks Materialize is offered on: the main list of a boxed virtual deck. */
	public static boolean isOffered(CardCollection deck) {
		if (deck == null || !deck.isDeck() || !deck.isVirtual() || !deck.isBoxed())
			return false;
		Location loc = deck.getLocation();
		return !loc.isSideboard() && !loc.isExtra();
	}

	/** Why {@code deck} cannot be materialized, or {@code null}. */
	public static String veto(CardCollection deck) {
		if (!isOffered(deck))
			return "only a boxed virtual deck can be materialized";
		if (hasReadOnlyList(deck))
			return "the deck, its sideboard or its extra list is read only (unlock it first)";
		return null;
	}

	/** True when {@code deck}, its sideboard or its extra list is read only. */
	public static boolean hasReadOnlyList(CardCollection deck) {
		for (ICardStore<IMagicCard> store : familyStores(deck)) {
			IStorageInfo info = OwnershipRules.getStorageInfo(store);
			if (info != null && info.isReadOnly())
				return true;
		}
		return false;
	}

	/** The main list of {@code deck}, then its sideboard and extra list when it has them. */
	private static List<ICardStore<IMagicCard>> familyStores(CardCollection deck) {
		DataManager dm = DataManager.getInstance();
		List<ICardStore<IMagicCard>> res = new ArrayList<>(3);
		res.add(deck.getStore());
		Location main = deck.getLocation();
		for (Location loc : new Location[] { main.toSideboard(), main.toExtra() }) {
			ICardStore<IMagicCard> store = dm.getCardStore(loc);
			if (store != null)
				res.add(store);
		}
		return res;
	}

	/** What {@code deck} needs and which owned copies can fill it; nothing is chosen yet. */
	public static Plan plan(CardCollection deck) {
		Map<String, Requirement> requirements = new LinkedHashMap<>();
		Map<String, List<Requirement>> byCard = new LinkedHashMap<>();
		for (ICardStore<IMagicCard> store : familyStores(deck)) {
			for (IMagicCard c : store) {
				if (!(c instanceof MagicCardPhysical))
					continue;
				MagicCardPhysical pile = (MagicCardPhysical) c;
				// a count-0 entry needs nothing; a card already Own (old data) stays as it is
				if (pile.getCount() <= 0 || pile.isOwn())
					continue;
				Requirement r = requirements.computeIfAbsent(pile.getCardId() + '|' + pile.getFinish(), k -> {
					Requirement added = new Requirement(pile);
					byCard.computeIfAbsent(cardKey(pile), x -> new ArrayList<>()).add(added);
					return added;
				});
				r.slots.add(new Slot(pile));
				r.needed += pile.getCount();
			}
		}
		findSources(deck, byCard);
		List<Requirement> sorted = new ArrayList<>(requirements.values());
		sorted.sort(Comparator.<Requirement, String> comparing(r -> r.card.getName(), String.CASE_INSENSITIVE_ORDER)
				.thenComparing(r -> String.valueOf(r.card.getSet())));
		return new Plan(deck, sorted, byCard.values());
	}

	/** What makes two printings the same card: the name, and power / toughness (tokens share names), token or not. */
	private static String cardKey(MagicCardPhysical card) {
		return (card.getEnglishName() + '|' + card.getPower() + '|' + card.getToughness() + '|'
				+ DeckAccessoriesPopulator.isToken(card))
				.toLowerCase(java.util.Locale.ROOT);
	}

	private static void findSources(CardCollection deck, Map<String, List<Requirement>> byCard) {
		Location main = deck.getLocation();
		boolean digital = deck.isDigital();
		Map<String, List<Stock>> stocks = new LinkedHashMap<>(); // by card, the piles that can be taken
		Map<String, Integer> locked = new LinkedHashMap<>(); // by card, real copies in read-only collections
		for (CardCollection list : DataManager.getInstance().getModelRoot().getMyCardsContainer().getAllElements()) {
			if (list.getLocation().toMainDeck().equals(main))
				continue; // the deck itself
			ICardStore<IMagicCard> store = list.getStore();
			// only owned lists of the same kind: a paper card does not fill a digital deck, nor the reverse
			if (store == null || store.isVirtual() || DigitalRules.isDigital(store) != digital)
				continue;
			boolean readOnly = list.isReadOnly();
			for (IMagicCard c : store) {
				if (!(c instanceof MagicCardPhysical))
					continue;
				MagicCardPhysical pile = (MagicCardPhysical) c;
				if (!pile.isOwn() || pile.getCount() <= 0 || !pile.isMigrated())
					continue;
				List<Requirement> lines = byCard.get(cardKey(pile));
				if (lines == null)
					continue;
				if (readOnly) {
					for (Requirement r : lines)
						r.readOnlyCopies += pile.getCount();
					if (!list.isDeck() && !pile.isProxy())
						locked.merge(cardKey(pile), pile.getCount(), Integer::sum);
				} else {
					stocks.computeIfAbsent(cardKey(pile), k -> new ArrayList<>()).add(new Stock(pile, list));
				}
			}
		}
		if (!digital)
			holdProtected(ProtectedCopies.cards(main), stocks, locked);
		for (Map.Entry<String, List<Stock>> e : stocks.entrySet())
			for (Stock stock : e.getValue())
				for (Requirement r : byCard.get(e.getKey())) {
					r.protectedCopies += stock.held;
					if (stock.held == stock.available)
						continue;
					MagicCardPhysical pile = stock.pile;
					Match match = !pile.getCardId().equals(r.card.getCardId()) ? Match.OTHER_PRINT
							: pile.getFinish() != r.finish ? Match.OTHER_FINISH : Match.SAME_PRINT;
					r.sources.add(new Source(stock, match));
				}
		// the listed printing first, genuine before proxy, collections before owned decks
		for (List<Requirement> lines : byCard.values())
			for (Requirement r : lines)
				r.sources.sort(Comparator.<Source, Match> comparing(s -> s.match)
						.thenComparing(s -> s.pile.isProxy())
						.thenComparing(s -> s.list.isDeck())
						.thenComparing(s -> s.list.getLocation().toString(), String.CASE_INSENSITIVE_ORDER));
	}

	/**
	 * Holds back the real copies the protected virtual decks list: they are physically in those decks, but recorded
	 * in your collections. Copies in a read-only collection count first, then the printing and finish the deck lists.
	 * Proxies are never held, and the cards of an owned deck are already out of reach (it is read only).
	 */
	private static void holdProtected(List<MagicCardPhysical> protectedCards, Map<String, List<Stock>> stocks,
			Map<String, Integer> locked) {
		for (MagicCardPhysical line : protectedCards) {
			if (line.isOwn() || line.isProxy() || line.getCount() <= 0)
				continue;
			String key = cardKey(line);
			List<Stock> piles = stocks.get(key);
			if (piles == null)
				continue;
			int fromLocked = Math.min(line.getCount(), locked.getOrDefault(key, 0));
			locked.merge(key, -fromLocked, Integer::sum);
			int need = line.getCount() - fromLocked;
			List<Stock> best = new ArrayList<>(piles);
			best.sort(Comparator.<Stock> comparingInt(s -> !s.pile.getCardId().equals(line.getCardId()) ? 2
					: s.pile.getFinish() != line.getFinish() ? 1 : 0).thenComparing(s -> s.list.isDeck()));
			for (Stock stock : best) {
				if (need <= 0)
					break;
				if (stock.pile.isProxy())
					continue;
				int take = Math.min(need, stock.available - stock.held);
				stock.held += take;
				need -= take;
			}
		}
	}

	/**
	 * Moves the chosen copies into the deck and makes it (with its sideboard and extra list) an owned deck that is
	 * no longer boxed. This cannot be undone.
	 *
	 * @throws MagicException when the deck cannot be materialized, the plan is incomplete or the cards changed since
	 *                        it was made; nothing is modified then
	 */
	public static void apply(Plan plan) {
		CardCollection deck = plan.deck;
		String veto = veto(deck);
		if (veto != null)
			throw new MagicException("Cannot materialize: " + veto + ".");
		if (!plan.isComplete())
			throw new MagicException("Cannot materialize: some cards have no owned copy chosen.");
		DataManager dm = DataManager.getInstance();
		List<ICardStore<IMagicCard>> family = familyStores(deck);

		// everything is checked and prepared before the first change
		Map<Location, List<IMagicCard>> incoming = new LinkedHashMap<>(); // by deck list
		Map<Location, List<IMagicCard>> replaced = new LinkedHashMap<>(); // the virtual lines, by deck list
		Map<Stock, Integer> used = new LinkedHashMap<>(); // how many copies from each source pile
		for (Requirement r : plan.requirements) {
			for (Slot slot : r.slots) {
				checkUnchanged(slot.pile, slot.location, slot.count);
				replaced.computeIfAbsent(slot.location, k -> new ArrayList<>()).add(slot.pile);
			}
			List<Source> from = r.sources.stream().filter(s -> s.chosen > 0).toList();
			int s = 0;
			int rest = from.isEmpty() ? 0 : from.get(0).chosen;
			for (Slot slot : r.slots) {
				int need = slot.count;
				while (need > 0) {
					if (rest == 0)
						rest = from.get(++s).chosen;
					int count = Math.min(need, rest);
					MagicCardPhysical copy = new MagicCardPhysical(from.get(s).pile, slot.location);
					copy.setCount(count);
					copy.setOwn(true);
					ICardStore<IMagicCard> dest = dm.getCardStore(slot.location);
					String digitalVeto = DigitalRules.addVeto(copy, dest);
					if (digitalVeto != null)
						throw new MagicException(digitalVeto);
					incoming.computeIfAbsent(slot.location, k -> new ArrayList<>()).add(copy);
					need -= count;
					rest -= count;
				}
			}
			for (Source source : from)
				used.merge(source.stock, source.chosen, Integer::sum);
		}
		for (Stock stock : used.keySet())
			checkUnchanged(stock.pile, stock.list.getLocation(), stock.available);

		// save each file once, at the end
		Map<IStorage<IMagicCard>, Boolean> autoCommit = new IdentityHashMap<>();
		for (ICardStore<IMagicCard> store : family)
			suspendSaving(store, autoCommit);
		for (Stock stock : used.keySet())
			suspendSaving(stock.list.getStore(), autoCommit);
		try {
			for (Map.Entry<Location, List<IMagicCard>> e : replaced.entrySet())
				dm.remove(e.getValue(), dm.getCardStore(e.getKey()));
			// an owned card can only go into a deck that is no longer virtual
			for (ICardStore<IMagicCard> store : family) {
				IStorageInfo info = OwnershipRules.getStorageInfo(store);
				info.setBoxed(false);
				info.setVirtual(false);
			}
			for (Map.Entry<Stock, Integer> e : used.entrySet()) {
				Stock stock = e.getKey();
				int count = e.getValue();
				if (TRACE_MATERIALIZE)
					MagicLogger.log("materialize " + deck.getName() + ": " + count + "/" + stock.available + " of "
							+ stock.pile + (stock.pile.isProxy() ? " (proxy)" : "") + " from "
							+ stock.list.getLocation());
				if (count == stock.available) {
					dm.remove(Collections.singletonList(stock.pile), stock.list.getStore());
				} else {
					stock.pile.setCount(stock.available - count);
					dm.updateMCP(stock.pile, Set.of(MagicCardField.COUNT));
				}
			}
			for (Map.Entry<Location, List<IMagicCard>> e : incoming.entrySet())
				dm.add(e.getValue(), dm.getCardStore(e.getKey()));
			// count-0 entries (the extra list) follow the ownership of their list
			for (ICardStore<IMagicCard> store : family)
				ownEmptyEntries(dm, store);
		} finally {
			for (Map.Entry<IStorage<IMagicCard>, Boolean> e : autoCommit.entrySet())
				e.getKey().setAutoCommit(e.getValue());
		}
	}

	private static void ownEmptyEntries(DataManager dm, ICardStore<IMagicCard> store) {
		List<MagicCardPhysical> empty = new ArrayList<>();
		for (IMagicCard c : store)
			if (c instanceof MagicCardPhysical && ((MagicCardPhysical) c).getCount() == 0
					&& !((MagicCardPhysical) c).isOwn())
				empty.add((MagicCardPhysical) c);
		for (MagicCardPhysical pile : empty) {
			pile.setOwn(true);
			dm.updateMCP(pile, Set.of(MagicCardField.OWNERSHIP));
		}
	}

	/** Refuses to go on when {@code pile} left its list or its count changed since the plan was made. */
	private static void checkUnchanged(MagicCardPhysical pile, Location location, int count) {
		ICardStore<IMagicCard> store = DataManager.getInstance().getCardStore(location);
		Collection<IMagicCard> piles = store == null ? null : store.getCards(pile.getCardId());
		if (piles != null && pile.getCount() == count)
			for (IMagicCard c : piles)
				if (c == pile)
					return;
		throw new MagicException("Cannot materialize: your cards changed in the meantime. Try again.");
	}

	private static void suspendSaving(ICardStore<IMagicCard> store, Map<IStorage<IMagicCard>, Boolean> previous) {
		if (!(store instanceof IStorageContainer))
			return;
		IStorage<IMagicCard> storage = ((IStorageContainer<IMagicCard>) store).getStorage();
		if (!previous.containsKey(storage)) {
			previous.put(storage, storage.isAutoCommit());
			storage.setAutoCommit(false);
		}
	}
}
