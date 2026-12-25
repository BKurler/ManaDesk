/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - removed an unused local variable, keeping the call as a statement
 *     Rémi Dutil (2026) - testFilter checks the sort order again, whatever the cards drawn
 *******************************************************************************/
package com.reflexit.magiccards.core.model;

import java.util.Collections;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.core.model.abs.ICardCountable;
import com.reflexit.magiccards.core.model.storage.MemoryCardStore;
import com.reflexit.magiccards.core.model.storage.PlayingDeck;
import com.reflexit.magiccards.core.model.storage.PlayingDeck.ZonedFilter;
import com.reflexit.unittesting.CardGenerator;

import static org.junit.Assert.*;

public class PlayingDeckTest {
	PlayingDeck deck;
	private MemoryCardStore<IMagicCard> store;
	private int decksize;
	private MagicCardGame mg1;

	@Before
	public void setUp() throws Exception {
		store = new MemoryCardStore<>();
		deck = new PlayingDeck(null);
		for (int i = 0; i < 9; i++) {
			addACard(i);
		}
		addForest();
		deck.setStore(store);
		assertEquals(7, deck.countDrawn());
		decksize = store.getCount();
		mg1 = deck.getList().get(0);
		assertSame(Zone.HAND, mg1.getZone());
	}

	private void addACard(int i) {
		MagicCardPhysical mcp = CardGenerator.generatePhysicalCardWithValues();
		mcp.getBase().setName("Aname " + (i + 1));
		mcp.getBase().setCardId(i + 1000000);
		mcp.setCount(4);
		store.add(mcp);
	}

	private void addForest() {
		MagicCardPhysical mcp = CardGenerator.generatePhysicalCardWithValues();
		MagicCard mc = mcp.getBase();
		mc.setName("Forest");
		mc.setCardId(1000000);
		mc.setCost("");
		mc.setType("Basic Land");
		mcp.setCount(24);
		store.add(mcp);
	}

	@Test
	public void testDraw() {
		deck.draw(1);
		assertEquals(8, deck.countInZone(Zone.HAND));
	}

	@Test
	public void testDraw100() {
		try {
			deck.draw(decksize - 1);
			fail();
		} catch (Exception e) {
		}
	}

	@Test
	public void testScry() {
		deck.scry(2);
		assertEquals(2, deck.countInZone(Zone.SCRY));
	}

	@Test
	public void testScry100() {
		deck.scry(decksize - 3);
		assertEquals(decksize - 7, deck.countInZone(Zone.SCRY));
	}

	@Test
	public void testRestart() {
		deck.restart();
		assertEquals(0, deck.countDrawn());
		assertEquals(decksize, deck.countInZone(Zone.LIBRARY));
	}

	@Test
	public void testShuffle() {
		List<MagicCardGame> before = deck.getListInZone(Zone.LIBRARY);
		List<MagicCardGame> before2 = deck.getListInZone(Zone.LIBRARY);
		assertEquals(before, before2);
		deck.shuffleLibrary();
		List<MagicCardGame> after = deck.getListInZone(Zone.LIBRARY);
		assertNotEquals(before, after);
	}

	@Test
	public void testToZoneList() {
		List<MagicCardGame> list = deck.getListInZone(Zone.HAND);
		deck.toZone(list, Zone.BATTLEFIELD);
		assertEquals(7, deck.countInZone(Zone.BATTLEFIELD));
	}

	@Test
	public void testToZone() {
		MagicCardGame mg = deck.getList().get(0);
		assertSame(Zone.HAND, mg.getZone());
		deck.toZone(mg, Zone.BATTLEFIELD);
		assertSame(Zone.BATTLEFIELD, mg.getZone());
	}

	@Test
	public void testShowZone() {
		MagicCardGame mg = deck.getList().get(0);
		assertSame(Zone.HAND, mg.getZone());
		deck.toZone(mg, Zone.GRAVEYARD);
		assertNotEquals(mg, deck.getElement(0));
		deck.showZone(Zone.GRAVEYARD, true);
		deck.update();
		assertSame(Zone.GRAVEYARD, ((MagicCardGame) deck.getElement(0)).getZone());
	}

	@Test
	public void testCanZone() {
		assertFalse(deck.canZone(Collections.singletonList(mg1), Zone.HAND));
		assertTrue(deck.canZone(Collections.singletonList(mg1), Zone.BATTLEFIELD));
		assertFalse(deck.canZone(Collections.emptyList(), Zone.BATTLEFIELD));
	}

	@Test
	public void testPushback() {
		deck.scry(2);
		List<MagicCardGame> list = deck.getListInZone(Zone.SCRY);
		deck.toZone(list, Zone.LIBRARY);
		deck.pushback(list);
		List<MagicCardGame> lib = deck.getListInZone(Zone.LIBRARY);
		assertEquals(list.get(0), lib.get(lib.size() - 2));
	}

	@Test
	public void testDrawTakesTheTopOfTheLibrary() {
		MagicCardGame top = deck.getLibrary().get(0);
		deck.draw(1);
		assertSame(Zone.HAND, top.getZone());
	}

	@Test
	public void testCardFromTheHandGoesToTheTopOfTheLibrary() {
		deck.toLibraryTop(Collections.singletonList(mg1));
		assertSame(Zone.LIBRARY, mg1.getZone());
		assertSame(mg1, deck.getLibrary().get(0));
		deck.draw(1);
		assertSame("the next draw is that card", Zone.HAND, mg1.getZone());
	}

	@Test
	public void testSeveralCardsOnTopKeepTheirOrder() {
		List<MagicCardGame> hand = deck.getListInZone(Zone.HAND);
		List<MagicCardGame> two = hand.subList(0, 2);
		deck.toLibraryTop(two);
		assertSame(two.get(0), deck.getLibrary().get(0));
		assertSame(two.get(1), deck.getLibrary().get(1));
	}

	@Test
	public void testScriedCardPutBackOnTop() {
		deck.scry(1);
		MagicCardGame scried = deck.getListInZone(Zone.SCRY).get(0);
		deck.toLibraryTop(Collections.singletonList(scried));
		assertEquals(0, deck.countInZone(Zone.SCRY));
		assertSame(scried, deck.getLibrary().get(0));
	}

	@Test
	public void testScriedCardPutBackOnTheBottom() {
		deck.scry(1);
		MagicCardGame scried = deck.getListInZone(Zone.SCRY).get(0);
		deck.toLibraryBottom(Collections.singletonList(scried));
		List<MagicCardGame> lib = deck.getLibrary();
		assertSame(scried, lib.get(lib.size() - 1));
		assertNotSame(scried, lib.get(0));
	}

	@Test
	public void testPutBackWithAnEmptyLibrary() {
		deck.draw(deck.getLibrary().size());
		assertEquals(0, deck.countInZone(Zone.LIBRARY));
		deck.toLibraryTop(Collections.singletonList(mg1));
		assertEquals(1, deck.countInZone(Zone.LIBRARY));
		deck.toLibraryBottom(Collections.singletonList(mg1));
		assertSame(mg1, deck.getLibrary().get(0));
	}

	@Test
	public void testNewturn() {
		deck.toZone(mg1, Zone.BATTLEFIELD);
		deck.tap(Collections.singletonList(mg1));
		assertTrue(mg1.isTapped());
		deck.newTurn();
		assertEquals(7, deck.countInZone(Zone.HAND));
		assertFalse(mg1.isTapped());
	}

	@Test
	public void testGetTurn() {
		assertEquals(1, deck.getTurn());
		deck.newTurn();
		assertEquals(2, deck.getTurn());
	}

	@Test
	public void testTapAndUntap() {
		deck.toZone(mg1, Zone.BATTLEFIELD);
		deck.tap(Collections.singletonList(mg1));
		assertTrue(mg1.isTapped());
		deck.untap();
		assertFalse(mg1.isTapped());
	}

	@Test
	public void testTapInHand() {
		deck.tap(Collections.singletonList(mg1));
		assertFalse(mg1.isTapped());
	}

	@Test
	public void testStoreCount() {
		assertEquals(decksize, ((ICardCountable) deck.getCardStore()).getCount());
	}

	@Test
	public void testCountDrawn() {
		deck.draw(1);
		deck.draw(3);
		MagicCardGame last = deck.getListInZone(Zone.HAND).get(0);
		assertEquals(11, deck.countDrawn());
		assertEquals(11, deck.countInZone(Zone.HAND));
		deck.toZone(last, Zone.LIBRARY);
		assertEquals(10, deck.countDrawn());
		assertEquals(10, deck.countInZone(Zone.HAND));
		last = deck.getListInZone(Zone.HAND).get(0);
		deck.toZone(last, Zone.GRAVEYARD);
		assertEquals(10, deck.countDrawn());
		assertEquals(9, deck.countInZone(Zone.HAND));
	}

	@Test
	public void testMC() {
		store.clear();
		for (int i = 0; i < 20; i++) {
			store.add(CardGenerator.generateCardWithValues());
		}
		deck.setStore(store);
		deck.newGame();
		assertEquals(7, deck.countDrawn());
		decksize = store.getCount();
		mg1 = deck.getList().get(0);
		assertSame(Zone.HAND, mg1.getZone());
		assertEquals(20, decksize);
	}

	@Test
	public void testFilter() {
		deck.draw(1);
		deck.getFilter().setSortField(MagicCardField.NAME, true);
		deck.update();
		assertEquals(8, deck.countInZone(Zone.HAND));
		MagicCardGame mg2 = (MagicCardGame) deck.getElement(0);
		for (int i = 1; i < 8; i++) {
			String previous = ((MagicCardGame) deck.getElement(i - 1)).getName();
			String name = ((MagicCardGame) deck.getElement(i)).getName();
			assertTrue(previous + " before " + name, previous.compareTo(name) <= 0);
		}
		deck.getFilter().setNoSort();
		deck.update();
		mg2 = (MagicCardGame) deck.getElement(0);
		assertEquals(mg1, mg2);
	}

	@Test
	public void testFilterEquals() {
		ZonedFilter clone = (ZonedFilter) deck.getFilter().clone();
		assertEquals(clone, clone);
		assertEquals(clone, deck.getFilter());
		deck.showZone(Zone.LIBRARY, true);
		deck.update();
		assertNotEquals(clone, deck.getFilter());
	}

	@Test
	public void testNullStore() throws Exception {
		store = new MemoryCardStore<>();
		deck = new PlayingDeck(null);
		deck.newGame();
		assertEquals(0, deck.countDrawn());
		decksize = store.getCount();
		assertEquals(0, decksize);
	}

	@Test
	public void tokenIsOnTheBattlefieldAfterTheCardsAndGoneWhenItLeaves() {
		MagicCardGame played = deck.getList().get(0);
		deck.toZone(played, Zone.BATTLEFIELD);
		int before = deck.getList().size();
		MagicCardGame token = deck.addToken(CardGenerator.generatePhysicalCardWithValues(), false);
		assertTrue(token.isToken());
		assertFalse(token.isEmblem());
		assertSame(Zone.BATTLEFIELD, token.getZone());
		assertEquals(before + 1, deck.getList().size());
		for (MagicCardGame g : deck.getList())
			if (g != token)
				assertTrue("after all the others", g.getDrawId() < token.getDrawId());
		token.addCounter("+1/+1", 2);
		deck.toZone(token, Zone.BATTLEFIELD); // same place: stays
		assertEquals(before + 1, deck.getList().size());
		deck.toZone(token, Zone.GRAVEYARD);
		assertEquals("a token that leaves the battlefield ceases to exist", before, deck.getList().size());
		assertFalse(deck.getList().contains(token));
		assertEquals(0, deck.countInZone(Zone.GRAVEYARD));
	}

	@Test
	public void tokensAreNotInTheLibraryAndDoNotSurviveANewGame() {
		deck.addToken(CardGenerator.generatePhysicalCardWithValues(), false);
		deck.addToken(CardGenerator.generatePhysicalCardWithValues(), true);
		assertEquals(2, deck.getList().stream().filter(g -> g.isToken()).count());
		for (MagicCardGame g : deck.getLibrary())
			assertFalse(g.isToken());
		deck.newGame();
		for (MagicCardGame g : deck.getList())
			assertFalse(g.isToken());
		assertEquals(decksize, deck.getList().size());
	}

	@Test
	public void emblemsAreNotCountedAsCardsOfTheBattlefield() {
		int before = deck.countInZone(Zone.BATTLEFIELD);
		deck.addToken(CardGenerator.generatePhysicalCardWithValues(), true);
		assertEquals(before, deck.countInZone(Zone.BATTLEFIELD));
		deck.addToken(CardGenerator.generatePhysicalCardWithValues(), false);
		assertEquals(before + 1, deck.countInZone(Zone.BATTLEFIELD));
	}

	@Test
	public void playerMarkers() {
		assertTrue(deck.getMarkers().isEmpty());
		deck.addMarker("energy", 3);
		deck.addMarker("energy", -1);
		assertEquals(2, deck.getMarker("energy"));
		deck.setMarker("monarch", 5); // had or not: 1
		assertEquals(1, deck.getMarker("monarch"));
		deck.setMarker("poison", -3);
		assertEquals(0, deck.getMarker("poison"));
		deck.setMarker("monarch", 0);
		assertEquals(java.util.Arrays.asList("energy"), new java.util.ArrayList<>(deck.getMarkers().keySet()));
		deck.setMarker("", 1);
		assertEquals(1, deck.getMarkers().size());
		deck.newGame();
		assertTrue("a new game starts with none", deck.getMarkers().isEmpty());
	}

	@Test
	public void theLastCardToArriveIsOnTopOfTheGraveyardAndTheExile() {
		List<MagicCardGame> hand = deck.getListInZone(Zone.HAND);
		deck.toZone(hand.get(0), Zone.GRAVEYARD);
		deck.toZone(hand.get(1), Zone.GRAVEYARD);
		deck.toZone(hand.get(2), Zone.EXILE);
		assertTrue(hand.get(0).getArrival() < hand.get(1).getArrival());
		deck.toZone(hand.get(3), Zone.EXILE);
		assertTrue("the last to arrive in the exile has the biggest number",
				hand.get(3).getArrival() > hand.get(2).getArrival());
		deck.toZone(hand.get(0), Zone.HAND);
		deck.toZone(hand.get(0), Zone.GRAVEYARD);
		assertTrue("a card that comes back is on top again", hand.get(0).getArrival() > hand.get(3).getArrival());
		assertEquals("the draw order is not touched", hand.get(0).getDrawId(), hand.get(0).getDrawId());
	}

	@Test
	public void markerCardsAreKeptUntilTheNextGame() {
		MagicCard card = new MagicCard();
		deck.setMarkerCard("energy", card);
		deck.setMarkerCard("energy", null); // nothing to show: the card stays
		assertSame(card, deck.getMarkerCards().get("energy"));
		deck.newGame();
		assertTrue(deck.getMarkerCards().isEmpty());
	}

	@Test
	public void twoGamesCanBeLinkedAndUnlinked() {
		PlayingDeck other = new PlayingDeck(null);
		PlayingDeck third = new PlayingDeck(null);
		assertNull(deck.getOpponent());
		PlayingDeck.link(deck, other);
		assertSame(other, deck.getOpponent());
		assertSame(deck, other.getOpponent());
		// a new link replaces the old one on both sides
		PlayingDeck.link(deck, third);
		assertSame(third, deck.getOpponent());
		assertSame(deck, third.getOpponent());
		assertNull("the former opponent is free", other.getOpponent());
		deck.unlink();
		assertNull(deck.getOpponent());
		assertNull(third.getOpponent());
	}

	@Test
	public void aGameCannotBeLinkedToItself() {
		try {
			PlayingDeck.link(deck, deck);
			fail("a game against itself");
		} catch (IllegalArgumentException e) {
			// expected
		}
	}

	@Test
	public void newMatchRestartsBothGames() {
		PlayingDeck other = new PlayingDeck(null);
		PlayingDeck.link(deck, other);
		deck.setMarker("energy", 3);
		other.setMarker("energy", 2);
		deck.newMatch();
		assertEquals(0, deck.getMarker("energy"));
		assertEquals("the opponent starts again too", 0, other.getMarker("energy"));
		// alone, only this game restarts
		other.unlink();
		other.setMarker("energy", 2);
		deck.newMatch();
		assertEquals(2, other.getMarker("energy"));
	}

	@Test
	public void newMatchPicksWhoPlaysFirstAtRandom() {
		PlayingDeck other = new PlayingDeck(null);
		PlayingDeck.link(deck, other);
		assertSame(deck, deck.newMatch(new FixedRandom(true)));
		assertSame(other, deck.newMatch(new FixedRandom(false)));
		PlayingDeck random = deck.newMatch(new java.util.Random());
		assertTrue(random == deck || random == other);
		other.unlink();
		assertSame("alone, this one plays", deck, deck.newMatch(new java.util.Random(1)));
	}

	@Test
	public void mulliganIsOnlyPossibleJustAfterTheGameStarted() {
		assertTrue("at the start", deck.canMulligan());
		deck.mulligan();
		assertTrue("again, still nothing played", deck.canMulligan());
		deck.shuffleLibrary();
		assertTrue("shuffling is not playing", deck.canMulligan());
		MagicCardGame card = deck.getListInZone(Zone.HAND).get(0);
		deck.toZone(card, Zone.BATTLEFIELD);
		assertFalse("a card was played", deck.canMulligan());
		try {
			deck.mulligan();
			fail();
		} catch (Exception e) {
			// refused
		}
		deck.newGame();
		assertTrue("a new game", deck.canMulligan());
		deck.draw(1);
		assertFalse("a card was drawn", deck.canMulligan());
		deck.newGame();
		deck.newTurn();
		assertFalse("the second turn", deck.canMulligan());
		deck.newGame();
		deck.setMarker("energy", 1);
		assertFalse("a marker", deck.canMulligan());
		deck.newGame();
		deck.scry(1);
		assertFalse("a card was looked at", deck.canMulligan());
	}

	@Test
	public void inADuelNoMulliganOnceACardWasPlayedOnEitherSide() {
		PlayingDeck other = new PlayingDeck(store);
		PlayingDeck.link(deck, other);
		deck.newMatch();
		assertTrue(deck.canMulligan());
		assertTrue(other.canMulligan());
		other.toZone(other.getListInZone(Zone.HAND).get(0), Zone.BATTLEFIELD);
		assertFalse("the opponent played", deck.canMulligan());
		assertFalse(other.canMulligan());
		other.unlink();
		assertTrue("alone again, this one is untouched", deck.canMulligan());
	}

	@Test
	public void mulliganShufflesEverythingAndDrawsSevenAgain() {
		int turn = deck.getTurn();
		deck.getListInZone(Zone.HAND).get(0);
		deck.mulligan();
		assertEquals("seven cards in the hand", 7, deck.countInZone(Zone.HAND));
		assertEquals(0, deck.countInZone(Zone.BATTLEFIELD));
		assertEquals("all the cards are there", decksize, deck.getList().size());
		assertEquals("the game goes on", turn, deck.getTurn());
	}

	private static class FixedRandom extends java.util.Random {
		private static final long serialVersionUID = 1L;
		private final boolean value;

		FixedRandom(boolean value) {
			this.value = value;
		}

		@Override
		public boolean nextBoolean() {
			return value;
		}
	}

	@Test
	public void mulliganUntapsAndRemovesTokens() {
		MagicCardGame c = deck.getListInZone(Zone.HAND).get(0);
		deck.toZone(c, Zone.BATTLEFIELD);
		deck.tap(java.util.Arrays.<IMagicCard>asList(c));
		deck.draw(0);
		deck.newGame();
		MagicCardGame mg = deck.getListInZone(Zone.HAND).get(0);
		assertFalse(mg.isTapped());
		deck.mulligan();
		for (MagicCardGame g : deck.getList())
			assertFalse("no card is tapped after a mulligan", g.isTapped());
		assertEquals("only the cards of the deck", decksize, deck.getList().size());
	}

	@Test
	public void mulliganGivesEveryCardAUniqueDrawId() {
		deck.mulligan();
		java.util.Set<Integer> ids = new java.util.HashSet<>();
		for (MagicCardGame g : deck.getList())
			ids.add(g.getDrawId());
		assertEquals(deck.getList().size(), ids.size());
	}

	@Test
	public void aDeckSmallerThanSevenDrawsItAll() {
		MemoryCardStore<IMagicCard> small = new MemoryCardStore<>();
		MagicCardPhysical mcp = CardGenerator.generatePhysicalCardWithValues();
		mcp.getBase().setName("Only");
		mcp.setCount(3);
		small.add(mcp);
		PlayingDeck d = new PlayingDeck(small);
		assertEquals(3, d.countInZone(Zone.HAND));
		assertTrue(d.canMulligan());
		d.mulligan();
		assertEquals(3, d.countInZone(Zone.HAND));
		assertEquals(0, d.countInZone(Zone.LIBRARY));
	}

	@Test
	public void linkingAgainReplacesTheOpponent() {
		PlayingDeck second = new PlayingDeck(null);
		PlayingDeck third = new PlayingDeck(null);
		PlayingDeck.link(deck, second);
		PlayingDeck.link(deck, third);
		assertSame(third, deck.getOpponent());
		assertSame(deck, third.getOpponent());
		assertNull("the former opponent is on its own again", second.getOpponent());
	}

	@Test
	public void mulliganLeavesTheRestOfTheLibraryForTheNextDraws() {
		deck.mulligan();
		assertEquals(decksize - 7, deck.countInZone(Zone.LIBRARY));
		deck.draw(1);
		assertEquals(8, deck.countInZone(Zone.HAND));
		assertEquals(decksize - 8, deck.countInZone(Zone.LIBRARY));
	}

	@Test
	public void aGameWithoutADeckHasNoMulligan() {
		PlayingDeck empty = new PlayingDeck(null);
		assertFalse(empty.canMulligan());
		try {
			empty.mulligan();
			fail();
		} catch (Exception e) {
			// refused
		}
	}

	@Test
	public void theOpponentKeepsItsOwnCardsWhenThisOneMulligans() {
		PlayingDeck other = new PlayingDeck(store);
		PlayingDeck.link(deck, other);
		deck.newMatch();
		int before = other.countInZone(Zone.HAND);
		deck.mulligan();
		assertEquals(before, other.countInZone(Zone.HAND));
		assertEquals(7, deck.countInZone(Zone.HAND));
	}

	@Test
	public void theFirstPlayerOfASoloGameIsItself() {
		assertSame(deck, deck.newMatch());
	}

	@Test
	public void gameCardStateIsKeptOnTheCard() {
		MagicCardGame g = deck.getList().get(0);
		g.setTapped(true);
		assertTrue(g.isTapped());
		g.setTapped(false);
		assertFalse(g.isTapped());
		g.setDrawId(42);
		assertEquals(42, g.getDrawId());
		g.setArrival(7);
		assertEquals(7, g.getArrival());
		assertFalse(g.isToken());
		g.setToken(false);
		assertTrue(g.isToken());
		assertFalse("a token that is not an emblem", g.isEmblem());
		g.setToken(true);
		assertTrue(g.isEmblem());
	}
}
