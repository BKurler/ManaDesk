/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *    Rémi Dutil (2026) - tokens, emblems and player markers made during a game
 *    Rémi Dutil (2026) - the library is ordered by draw id: toLibraryTop / toLibraryBottom (a card put back after a scry goes where asked)
 *    Rémi Dutil (2026) - play against: two games linked (newMatch restarts both)
 *    Rémi Dutil (2026) - active player / end of turn, the stack shared by two linked games
 *    Rémi Dutil (2026) - no game until one is started (attach), the stack zone, upkeep (untap, no draw)
 *    Rémi Dutil (2026) - played alone, ending the turn starts the next one (untap, draw)
 *     Rémi Dutil (2026) - removed commented-out code
 *******************************************************************************/
package com.reflexit.magiccards.core.model.storage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.reflexit.magiccards.core.MagicException;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardFilter;
import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.MagicCardGame.MagicCardGameField;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.core.model.PlayerMarkers;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardCountable;

/**
 * @author Alena
 *
 */
public class PlayingDeck extends AbstractFilteredCardStore<MagicCardGame> {
	ICardStore<IMagicCard> original;
	private int turn;
	/** false until a game is started: a deck that is attached but not played yet has no cards on the table */
	private boolean started = true;
	/** whose turn it is, when played against another deck (alone: always this one) */
	private boolean active = true;
	/** 1 for the first deck of a game against another, 2 for the other: the colour of its cards on the shared stack */
	private int playerNumber = 1;
	/** orders the cards of the stack of both decks: the last one cast is on top */
	private static int stackSequence;
	/** the game played against (a play test of two decks), or null */
	private PlayingDeck opponent;
	/** What the player has (monarch, energy...): kind -> number (1 for the ones that are had or not). */
	private final Map<String, Integer> markers = new LinkedHashMap<>();
	/** The card that shows each marker (the Energy Reserve card for energy...), when the deck has one. */
	private final Map<String, IMagicCard> markerCards = new LinkedHashMap<>();

	public class ZonedFilter extends MagicCardFilter {
		HashSet<Zone> hideZones = new HashSet<MagicCardGame.Zone>();

		public ZonedFilter() {
			setNoSort();
		}

		@Override
		public boolean equals(Object obj) {
			if (this == obj)
				return true;
			if (!super.equals(obj))
				return false;
			if (!(obj instanceof ZonedFilter))
				return false;
			ZonedFilter other = (ZonedFilter) obj;
			if (this.hideZones.equals(other.hideZones))
				return true;
			return false;
		}

		@SuppressWarnings("unchecked")
		@Override
		public Object clone() {
			ZonedFilter other = (ZonedFilter) super.clone();
			other.hideZones = ((HashSet<Zone>) this.hideZones.clone());
			return other;
		}

		@Override
		public boolean isFiltered(Object o) {
			boolean f = super.isFiltered(o);
			if (f)
				return f;
			if (o instanceof MagicCardGame) {
				MagicCardGame mg = (MagicCardGame) o;
				if (hideZones.contains(mg.getZone()))
					return true;
			}
			return false;
		}

		void show(Zone zone, boolean show) {
			if (show)
				hideZones.remove(zone);
			else
				hideZones.add(zone);
		}

		@Override
		public void setNoSort() {
			super.setNoSort();
			setSortField(MagicCardGameField.DRAWID, true);
		}
	}

	static class SingletonDeck<T extends ICard> extends MemoryCardStore<T> {
		@Override
		public int getCount() {
			return size();
		}
	}

	public ZonedFilter getZonedFilter() {
		return (ZonedFilter) super.getFilter();
	}

	public PlayingDeck(ICardStore<IMagicCard> store) {
		super(new SingletonDeck<MagicCardGame>());
		this.filter = new ZonedFilter();
		getZonedFilter().show(Zone.LIBRARY, false);
		getZonedFilter().show(Zone.GRAVEYARD, false);
		getZonedFilter().show(Zone.EXILE, false);
		setStore(store);
	}

	public void setStore(ICardStore<IMagicCard> store) {
		if (this.original != store) {
			this.original = store;
			newGame();
		}
	}

	/**
	 * Attaches a deck without starting a game: the table is empty until {@link #newGame()} (or a match) is started.
	 */
	public void attach(ICardStore<IMagicCard> deck) {
		this.original = deck;
		((SingletonDeck<MagicCardGame>) store).clear();
		turn = 1;
		markers.clear();
		markerCards.clear();
		started = false;
	}

	/** @return whether this deck is the one attached (or set) now */
	public boolean isAttached(ICardStore<IMagicCard> deck) {
		return this.original == deck;
	}

	/** @return whether a game was started (false after {@link #attach}, until {@link #newGame()}) */
	public boolean isStarted() {
		return started;
	}

	/** The cards of the library, the top one first: the library is ordered by the draw id, the lowest is the top. */
	public List<MagicCardGame> getLibrary() {
		List<MagicCardGame> res = getListInZone(Zone.LIBRARY);
		return res;
	}

	public void draw(int cards) {
		int i = 0;
		for (MagicCardGame card : getLibrary()) {
			if (i >= cards)
				break;
			card.setZone(MagicCardGame.Zone.HAND);
			i++;
		}
		if (i != cards)
			throw new MagicException("No more cards in the library");
	}

	public void scry(int cards) {
		int i = 0;
		for (MagicCardGame card : getLibrary()) {
			if (i >= cards)
				break;
			card.setZone(MagicCardGame.Zone.SCRY);
			i++;
		}
	}

	public void newGame() {
		restart();
		started = true;
		draw(Math.min(7, store.size()));
	}

	/** The game this one is played against, or null. */
	public PlayingDeck getOpponent() {
		return opponent;
	}

	/** Links two games: they share their counters, tokens and markers and restart together. Replaces any earlier link. */
	public static void link(PlayingDeck a, PlayingDeck b) {
		if (a == b)
			throw new IllegalArgumentException("A game cannot be played against itself");
		a.unlink();
		b.unlink();
		a.opponent = b;
		b.opponent = a;
		a.playerNumber = 1;
		b.playerNumber = 2;
		a.active = true;
		b.active = false;
	}

	/** Ends the link with the opponent (the opponent too). */
	public void unlink() {
		if (opponent != null && opponent.opponent == this)
			opponent.opponent = null;
		opponent = null;
	}

	/** Whether it is this deck's turn (always, when played alone). */
	public boolean isActive() {
		return opponent == null || active;
	}

	public int getPlayerNumber() {
		return opponent == null ? 1 : playerNumber;
	}

	/** Makes this deck the active one (and the other one not). */
	public void setActive(boolean value) {
		active = value;
		if (opponent != null)
			opponent.active = !value;
	}

	/** Whether nothing is on the shared stack (of either deck). */
	public boolean isStackEmpty() {
		return countInZone(Zone.STACK) == 0 && (opponent == null || opponent.countInZone(Zone.STACK) == 0);
	}

	/**
	 * The end of the turn: the other deck becomes the active one. Played alone, the next turn of this deck starts: the
	 * turn counts, the permanents untap and a card is drawn (none when the library is empty). Only the active player
	 * can end the turn, and not while the stack is not empty (what is on it resolves first).
	 *
	 * @return whether the turn passed
	 */
	public boolean endTurn() {
		if (!isActive() || !isStackEmpty())
			return false;
		if (opponent != null)
			setActive(!active);
		else if (countInZone(Zone.LIBRARY) > 0)
			newTurn();
		else
			upkeep();
		return true;
	}

	/** @return whether this card is one of this game (not of the opponent's) */
	public boolean owns(MagicCardGame card) {
		for (Iterator<MagicCardGame> it = store.iterator(); it.hasNext();)
			if (it.next() == card)
				return true;
		return false;
	}

	/** @return the game the card belongs to: this one, or the opponent's */
	public PlayingDeck ownerOf(MagicCardGame card) {
		if (opponent != null && !owns(card) && opponent.owns(card))
			return opponent;
		return this;
	}

	/**
	 * The cards shown on the table of this game. The stack is shared by both decks and shown on the table of the
	 * active one only: this table gets the cards the opponent put on the stack, the other one shows none of its own.
	 */
	public List<MagicCardGame> getTableCards() {
		List<MagicCardGame> res = new ArrayList<>(getList());
		if (opponent == null)
			return res;
		if (active) {
			for (MagicCardGame c : opponent.getList())
				if (c.getZone() == Zone.STACK)
					res.add(c);
		} else {
			res.removeIf(c -> c.getZone() == Zone.STACK);
		}
		return res;
	}

	/** A new game for this deck and, when played against another, for the opponent too. */
	public PlayingDeck newMatch() {
		return newMatch(new Random());
	}

	/**
	 * A new game for this deck and, when played against another, for the opponent too; the one who plays first is chosen
	 * at random.
	 *
	 * @return the game that plays first: this one when it is played alone
	 */
	public PlayingDeck newMatch(Random random) {
		newGame();
		if (opponent == null)
			return this;
		opponent.newGame();
		PlayingDeck first = random.nextBoolean() ? this : opponent;
		first.setActive(true);
		return first;
	}

	/**
	 * A mulligan is only possible just after the game started: first turn, the opening hand in the hand, everything
	 * else in the library (nothing was played, drawn, scried or moved), no token, no marker. Against another deck, it
	 * is so for both: once a card is played on either side, nobody can mulligan.
	 */
	public boolean canMulligan() {
		return started && atTheStart() && (opponent == null || opponent.atTheStart());
	}

	private boolean atTheStart() {
		if (original == null || turn != 1 || !markers.isEmpty())
			return false;
		int hand = 0;
		for (Iterator<MagicCardGame> it = store.iterator(); it.hasNext();) {
			MagicCardGame mg = it.next();
			if (mg.isToken())
				return false;
			if (mg.getZone() == Zone.HAND)
				hand++;
			else if (mg.getZone() != Zone.LIBRARY)
				return false;
		}
		return hand == Math.min(7, store.size());
	}

	/**
	 * A mulligan: all the cards of the deck are shuffled together and 7 are drawn. The game goes on (turn, markers): the
	 * player does the rest by hand.
	 */
	public void mulligan() {
		if (!canMulligan())
			throw new MagicException("A mulligan is only possible at the start of the game");

		((SingletonDeck<MagicCardGame>) store).clear();
		if (original != null)
			addAndNumber(randomize(pullIn(original)));
		draw(Math.min(7, store.size()));
	}

	/**
	 *
	 */
	public void restart() {
		((SingletonDeck<MagicCardGame>) store).clear();
		if (original != null) {
			Collection<MagicCardGame> randomize = randomize(pullIn(original));
			addAndNumber(randomize);
		}
		turn = 1;
		markers.clear();
		markerCards.clear();
	}

	private void addAndNumber(Collection<MagicCardGame> list) {
		int count = store.size();
		IStorage<MagicCardGame> storage = store.getStorage();
		boolean before = storage.isAutoCommit();
		storage.setAutoCommit(false);
		try {
			for (MagicCardGame mg : list) {
				mg.setDrawId(count);
				count++;
				store.add(mg);
			}
		} finally {
			storage.setAutoCommit(before);
		}
	}

	public void shuffleLibrary() {
		ArrayList<MagicCardGame> mg = new ArrayList<MagicCardGame>();
		for (Iterator<MagicCardGame> iterator = store.iterator(); iterator.hasNext();) {
			MagicCardGame card = iterator.next();
			if (card.getZone() == Zone.LIBRARY) {
				mg.add(card);
				store.remove(card);
			}
		}
		Collection<MagicCardGame> randomize = randomize(mg);
		addAndNumber(randomize);
	}

	public static Collection<MagicCardGame> randomize(List<MagicCardGame> list) {
		ArrayList<MagicCardGame> newList = new ArrayList<MagicCardGame>(list.size());
		Random r = new Random(System.currentTimeMillis() * list.hashCode());
		while (list.size() > 0) {
			int index = r.nextInt(list.size());
			newList.add(list.get(index));
			list.remove(index);
		}
		return newList;
	}

	private static ArrayList<MagicCardGame> pullIn(ICardStore<IMagicCard> store) {
		ArrayList<MagicCardGame> list = new ArrayList<MagicCardGame>();
		for (Iterator<IMagicCard> iterator = store.iterator(); iterator.hasNext();) {
			IMagicCard elem = iterator.next();
			int count = 1;
			if (elem instanceof ICardCountable) {
				ICardCountable card = (ICardCountable) elem;
				count = card.getCount();
				for (int i = 0; i < count; i++) {
					MagicCardGame nc = new MagicCardGame(elem);
					list.add(nc);
				}
			} else {
				list.add(new MagicCardGame(elem));
			}
		}
		return list;
	}

	@Override
	public void setLocation(Location location) {
		throw new UnsupportedOperationException();
	}

	@Override
	public Location getLocation() {
		return original.getLocation();
	}

	@Override
	public void clear() {
		this.original = null;
	}

	public void toZone(List<? extends IMagicCard> cardSelection, Zone zone) {
		for (Iterator<? extends IMagicCard> iterator = cardSelection.iterator(); iterator.hasNext();) {
			MagicCardGame card = (MagicCardGame) iterator.next();
			toZone(card, zone);
		}
	}

	public void toZone(MagicCardGame mg, Zone zone) {
		PlayingDeck owner = ownerOf(mg);
		if (owner != this) { // a card of the other deck on the shared stack: it moves in its own game
			owner.toZone(mg, zone);
			return;
		}
		if (zone == Zone.STACK && (mg.isToken() || mg.isLand() || mg.getZone() == Zone.BATTLEFIELD))
			return; // a land is played, it does not use the stack; a card on the battlefield was cast already
		if (mg.isToken() && zone != Zone.BATTLEFIELD) {
			store.remove(mg); // a token that leaves the battlefield ceases to exist
			return;
		}
		mg.setZone(zone);
		if (zone == Zone.STACK) { // one order for the cards of both decks: the last cast is on top
			mg.setArrival(++stackSequence);
		} else if (zone == Zone.GRAVEYARD || zone == Zone.EXILE) { // the last one to arrive is on top of the pile
			int max = 0;
			for (Iterator<MagicCardGame> it = store.iterator(); it.hasNext();)
				max = Math.max(max, it.next().getArrival());
			mg.setArrival(max + 1);
		}
	}

	/**
	 * Puts a token (or an emblem) on the battlefield, after the cards that are there. It is not a card of the deck:
	 * it is gone when it leaves the battlefield, and at the next game.
	 *
	 * @param card
	 *            what the token looks like (a token card of the database)
	 */
	public MagicCardGame addToken(IMagicCard card, boolean emblem) {
		MagicCardGame mg = new MagicCardGame(card);
		mg.setToken(emblem);
		mg.setZone(Zone.BATTLEFIELD);
		int max = -1;
		for (Iterator<MagicCardGame> it = store.iterator(); it.hasNext();)
			max = Math.max(max, it.next().getDrawId());
		mg.setDrawId(max + 1);
		store.add(mg);
		return mg;
	}

	/** @return what the player has: kind of marker -> number, in the order they were got */
	public Map<String, Integer> getMarkers() {
		return Collections.unmodifiableMap(markers);
	}

	/** Sets the card that shows a marker. */
	public void setMarkerCard(String kind, IMagicCard card) {
		if (kind != null && card != null)
			markerCards.put(kind, card);
	}

	public Map<String, IMagicCard> getMarkerCards() {
		return Collections.unmodifiableMap(markerCards);
	}

	public int getMarker(String kind) {
		Integer n = markers.get(kind);
		return n == null ? 0 : n;
	}

	/** Sets a marker: a number for energy, experience and poison (0 removes it), 1 or 0 for the others. */
	public void setMarker(String kind, int count) {
		if (kind == null || kind.isEmpty())
			return;
		int n = PlayerMarkers.isNumeric(kind) ? Math.max(0, count) : Math.max(0, Math.min(1, count));
		if (n == 0)
			markers.remove(kind);
		else
			markers.put(kind, n);
	}

	public void addMarker(String kind, int delta) {
		setMarker(kind, getMarker(kind) + delta);
	}

	public void showZone(Zone zone, boolean show) {
		getZonedFilter().show(zone, show);
	}

	public boolean canZone(List<IMagicCard> cardSelection, Zone zone) {
		if (cardSelection.size() == 0)
			return false;
		for (Iterator<IMagicCard> iterator = cardSelection.iterator(); iterator.hasNext();) {
			MagicCardGame card = (MagicCardGame) iterator.next();
			if (card.getZone() == zone)
				return false;
			if (zone == Zone.STACK && (card.isToken() || card.isLand() || card.getZone() == Zone.BATTLEFIELD))
				return false;
		}
		return true;
	}

	/** Puts these cards at the bottom of the library, in this order (they must be in the library). */
	public void pushback(List<? extends IMagicCard> cardSelection) {
		int max = Integer.MIN_VALUE;
		for (MagicCardGame card : getLibrary()) {
			if (!cardSelection.contains(card))
				max = Math.max(max, card.getDrawId());
		}
		int next = max == Integer.MIN_VALUE ? 0 : max + 1;
		for (IMagicCard card : cardSelection)
			((MagicCardGame) card).setDrawId(next++);
	}

	/** Moves these cards to the library, on the bottom of it, in this order (the last one is the last of the library). */
	public void toLibraryBottom(List<? extends IMagicCard> cardSelection) {
		if (opponent != null && cardSelection.stream().anyMatch(c -> ownerOf((MagicCardGame) c) != this)) {
			for (IMagicCard c : cardSelection)
				ownerOf((MagicCardGame) c).toLibraryBottom(java.util.Collections.singletonList(c));
			return;
		}
		toZone(cardSelection, Zone.LIBRARY);
		pushback(cardSelection);
	}

	/** Moves these cards to the library, on the top of it: the first one of the list becomes the top card. */
	public void toLibraryTop(List<? extends IMagicCard> cardSelection) {
		if (opponent != null && cardSelection.stream().anyMatch(c -> ownerOf((MagicCardGame) c) != this)) {
			for (IMagicCard c : cardSelection)
				ownerOf((MagicCardGame) c).toLibraryTop(java.util.Collections.singletonList(c));
			return;
		}
		toZone(cardSelection, Zone.LIBRARY);
		int min = Integer.MAX_VALUE;
		for (MagicCardGame card : getLibrary()) {
			if (!cardSelection.contains(card))
				min = Math.min(min, card.getDrawId());
		}
		int next = (min == Integer.MAX_VALUE ? 0 : min) - cardSelection.size();
		for (IMagicCard card : cardSelection)
			((MagicCardGame) card).setDrawId(next++);
	}

	public void newTurn() {
		turn++;
		untap();
		draw(1);
	}

	/** The upkeep of a new turn: the turn counts and the permanents untap. Nothing is drawn (see {@link #draw}). */
	public void upkeep() {
		turn++;
		untap();
	}

	public int getTurn() {
		return turn;
	}

	public void tap(List<IMagicCard> cardSelection) {
		for (Iterator<IMagicCard> iterator = cardSelection.iterator(); iterator.hasNext();) {
			MagicCardGame card = (MagicCardGame) iterator.next();
			if (card.getZone() == Zone.BATTLEFIELD) {
				card.setTapped(!card.isTapped());
			}
		}
	}

	public void untap() {
		for (Iterator<MagicCardGame> iterator = store.iterator(); iterator.hasNext();) {
			MagicCardGame card = iterator.next();
			if (card.getZone() == Zone.BATTLEFIELD) {
				card.setTapped(false);
			}
		}
	}

	public int countInZone(Zone zone) {
		int count = 0;
		for (Iterator<MagicCardGame> iterator = store.iterator(); iterator.hasNext();) {
			MagicCardGame card = iterator.next();
			if (card.getZone() == zone && !card.isEmblem()) {
				count++;
			}
		}
		return count;
	}

	public int countDrawn() {
		int count = 0;
		for (Iterator<MagicCardGame> iterator = store.iterator(); iterator.hasNext();) {
			MagicCardGame card = iterator.next();
			if (card.getZone() == Zone.LIBRARY || card.getZone() == Zone.SIDEBOARD) {
				continue;
			}
			count++;
		}
		return count;
	}

	public List<MagicCardGame> getList() {
		return ((SingletonDeck<MagicCardGame>) store).getList();
	}

	/** The cards of a zone, by draw id (for the library: the top first). */
	public List<MagicCardGame> getListInZone(Zone zone) {
		List<MagicCardGame> res = new ArrayList<>();
		for (Iterator<MagicCardGame> iterator = store.iterator(); iterator.hasNext();) {
			MagicCardGame card = iterator.next();
			if (card.getZone() == zone) {
				res.add(card);
			}
		}
		Collections.sort(res, (a, b) -> Integer.compare(a.getDrawId(), b.getDrawId()));
		return res;
	}
}
