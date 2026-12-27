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
package com.reflexit.magiccards.core.model;

import java.util.Arrays;

import org.junit.Before;
import org.junit.Test;

import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.core.model.storage.MemoryCardStore;
import com.reflexit.magiccards.core.model.storage.PlayingDeck;
import com.reflexit.unittesting.CardGenerator;

import static org.junit.Assert.*;

/**
 * A deck attached to a game is not played until a game is started; the stack zone; the upkeep of a turn (untap, no draw).
 * Plain JUnit (no Eclipse runtime): in AllLocalTests, run by AllCoreTests.launch.
 */
public class PlayingDeckStartTest {
	private MemoryCardStore<IMagicCard> store;
	private PlayingDeck deck;

	@Before
	public void setUp() {
		store = new MemoryCardStore<>();
		for (int i = 0; i < 20; i++) {
			MagicCardPhysical mcp = CardGenerator.generatePhysicalCardWithValues();
			mcp.getBase().setName("Card " + i);
			mcp.getBase().setCardId(2000000 + i);
			mcp.setCount(1);
			store.add(mcp);
		}
		deck = new PlayingDeck(null);
	}

	@Test
	public void testAttachStartsNoGame() {
		deck.attach(store);
		assertTrue(deck.isAttached(store));
		assertFalse(deck.isStarted());
		assertEquals("nothing on the table", 0, deck.getList().size());
		assertEquals(0, deck.countDrawn());
		assertFalse("no mulligan before a game", deck.canMulligan());
	}

	@Test
	public void testNewGameAfterAttachDealsTheOpeningHand() {
		deck.attach(store);
		deck.newGame();
		assertTrue(deck.isStarted());
		assertEquals(7, deck.countInZone(Zone.HAND));
		assertEquals(13, deck.countInZone(Zone.LIBRARY));
		assertTrue(deck.canMulligan());
	}

	@Test
	public void testSetStoreStillStartsAGame() {
		deck.setStore(store);
		assertTrue(deck.isStarted());
		assertEquals(7, deck.countInZone(Zone.HAND));
	}

	@Test
	public void testStackZone() {
		deck.setStore(store);
		MagicCardGame spell = deck.getListInZone(Zone.HAND).get(0);
		MagicCardGame second = deck.getListInZone(Zone.HAND).get(1);
		deck.toZone(Arrays.asList(spell), Zone.STACK);
		deck.toZone(Arrays.asList(second), Zone.STACK);
		assertEquals(2, deck.countInZone(Zone.STACK));
		assertEquals("the last one to arrive is on top", spell.getArrival() + 1, second.getArrival());
		assertEquals("Stack", Zone.STACK.getLabel());
		assertFalse("a card of the stack cannot be sent to the stack again", deck.canZone(Arrays.<IMagicCard> asList(spell), Zone.STACK));
		assertFalse("a spell on the stack is not the start of the game", deck.canMulligan());
		deck.toZone(Arrays.asList(spell), Zone.BATTLEFIELD); // it resolves
		assertEquals(1, deck.countInZone(Zone.STACK));
	}

	@Test
	public void testUpkeepUntapsAndDoesNotDraw() {
		deck.setStore(store);
		MagicCardGame land = deck.getListInZone(Zone.HAND).get(0);
		deck.toZone(Arrays.asList(land), Zone.BATTLEFIELD);
		land.setTapped(true);
		int hand = deck.countInZone(Zone.HAND);
		int turn = deck.getTurn();
		deck.upkeep();
		assertFalse(land.isTapped());
		assertEquals(turn + 1, deck.getTurn());
		assertEquals("no card drawn", hand, deck.countInZone(Zone.HAND));
	}

	private PlayingDeck other() {
		MemoryCardStore<IMagicCard> store2 = new MemoryCardStore<>();
		for (int i = 0; i < 20; i++) {
			MagicCardPhysical mcp = CardGenerator.generatePhysicalCardWithValues();
			mcp.getBase().setName("Other " + i);
			mcp.getBase().setCardId(3000000 + i);
			mcp.setCount(1);
			store2.add(mcp);
		}
		PlayingDeck d = new PlayingDeck(null);
		d.setStore(store2);
		return d;
	}

	@Test
	public void testLandsAndTokensCannotBeStacked() {
		deck.setStore(store);
		MagicCardGame land = deck.getListInZone(Zone.HAND).get(0);
		land.getBase().setType("Basic Land - Forest");
		assertTrue(land.isLand());
		assertFalse(deck.canZone(Arrays.<IMagicCard> asList(land), Zone.STACK));
		deck.toZone(Arrays.asList(land), Zone.STACK);
		assertEquals("it stays in the hand", Zone.HAND, land.getZone());
		MagicCardGame spell = deck.getListInZone(Zone.HAND).get(1);
		spell.getBase().setType("Creature - Elf");
		assertTrue(deck.canZone(Arrays.<IMagicCard> asList(spell), Zone.STACK));
	}

	@Test
	public void testPermanentCardsAndSpells() {
		deck.setStore(store);
		MagicCardGame c = deck.getListInZone(Zone.HAND).get(0);
		c.getBase().setType("Creature - Elf");
		assertTrue(c.isPermanentCard());
		c.getBase().setType("Instant");
		assertFalse(c.isPermanentCard());
		c.getBase().setType("Sorcery");
		assertFalse(c.isPermanentCard());
		c.getBase().setType("Enchantment - Aura");
		assertTrue(c.isPermanentCard());
	}

	@Test
	public void testEndTurnSwitchesTheActivePlayer() {
		PlayingDeck a = deck;
		a.setStore(store);
		PlayingDeck b = other();
		PlayingDeck.link(a, b);
		PlayingDeck first = a.newMatch(new java.util.Random(1));
		PlayingDeck second = first == a ? b : a;
		assertTrue(first.isActive());
		assertFalse(second.isActive());
		first.endTurn();
		assertFalse(first.isActive());
		assertTrue(second.isActive());
		assertEquals(1, a.getPlayerNumber());
		assertEquals(2, b.getPlayerNumber());
	}

	@Test
	public void testAloneIsAlwaysActive() {
		deck.setStore(store);
		assertTrue(deck.isActive());
		deck.endTurn();
		assertTrue(deck.isActive());
	}

	@Test
	public void testAloneEndTurnStartsTheNextTurn() {
		deck.setStore(store);
		MagicCardGame land = deck.getListInZone(Zone.HAND).get(0);
		deck.toZone(Arrays.asList(land), Zone.BATTLEFIELD);
		land.setTapped(true);
		int turn = deck.getTurn();
		assertTrue(deck.endTurn());
		assertEquals(turn + 1, deck.getTurn());
		assertFalse(land.isTapped());
		assertEquals("one card drawn", 7, deck.countInZone(Zone.HAND));
		assertEquals(12, deck.countInZone(Zone.LIBRARY));
	}

	@Test
	public void testAloneEndTurnWithAnEmptyLibrary() {
		deck.setStore(store);
		deck.draw(deck.countInZone(Zone.LIBRARY));
		int turn = deck.getTurn();
		assertTrue(deck.endTurn());
		assertEquals(turn + 1, deck.getTurn());
		assertEquals(20, deck.countInZone(Zone.HAND));
	}

	@Test
	public void testAloneNoEndTurnWhileTheStackIsNotEmpty() {
		deck.setStore(store);
		deck.toZone(Arrays.asList(deck.getListInZone(Zone.HAND).get(0)), Zone.STACK);
		int turn = deck.getTurn();
		assertFalse(deck.endTurn());
		assertEquals(turn, deck.getTurn());
	}

	@Test
	public void testTheStackIsSharedAndShownOnTheActiveTable() {
		PlayingDeck a = deck;
		a.setStore(store);
		PlayingDeck b = other();
		PlayingDeck.link(a, b);
		a.newMatch(new java.util.Random(1));
		a.setActive(true);
		MagicCardGame mine = a.getListInZone(Zone.HAND).get(0);
		MagicCardGame theirs = b.getListInZone(Zone.HAND).get(0);
		mine.getBase().setType("Creature - Elf");
		theirs.getBase().setType("Instant");
		a.toZone(Arrays.asList(mine), Zone.STACK);
		b.toZone(Arrays.asList(theirs), Zone.STACK); // cast in answer
		assertTrue(a.getTableCards().contains(mine));
		assertTrue("the active table shows the stack of both decks", a.getTableCards().contains(theirs));
		assertFalse("the other table shows no stack", b.getTableCards().contains(theirs));
		assertFalse(b.getTableCards().contains(mine));
		assertTrue("the last one cast is on top", theirs.getArrival() > mine.getArrival());
		assertSame(b, a.ownerOf(theirs));
		assertSame(a, a.ownerOf(mine));
		// the active player resolves the card of the other deck: it moves in its own game
		a.toZone(Arrays.asList(theirs), Zone.GRAVEYARD);
		assertEquals(Zone.GRAVEYARD, theirs.getZone());
		assertEquals(1, b.countInZone(Zone.GRAVEYARD));
		assertEquals(0, a.countInZone(Zone.GRAVEYARD));
	}

	@Test
	public void testNoEndTurnWhileTheStackIsNotEmpty() {
		PlayingDeck a = deck;
		a.setStore(store);
		PlayingDeck b = other();
		PlayingDeck.link(a, b);
		a.newMatch(new java.util.Random(1));
		a.setActive(true);
		assertTrue(a.isStackEmpty());
		MagicCardGame spell = b.getListInZone(Zone.HAND).get(0);
		spell.getBase().setType("Instant");
		b.toZone(Arrays.asList(spell), Zone.STACK);
		assertFalse("a card of the other deck counts", a.isStackEmpty());
		assertFalse(a.endTurn());
		assertTrue("still the active player", a.isActive());
		a.toZone(Arrays.asList(spell), Zone.GRAVEYARD);
		assertTrue(a.isStackEmpty());
		assertTrue(a.endTurn());
		assertFalse(a.isActive());
	}

	@Test
	public void testOnlyTheActivePlayerCanEndTheTurn() {
		PlayingDeck a = deck;
		a.setStore(store);
		PlayingDeck b = other();
		PlayingDeck.link(a, b);
		a.newMatch(new java.util.Random(1));
		a.setActive(true);
		assertFalse("the other player cannot end my turn", b.endTurn());
		assertTrue(a.isActive());
		assertFalse(b.isActive());
		assertTrue(a.endTurn());
		assertTrue(b.isActive());
		assertFalse("not the active player any more", a.endTurn());
		assertTrue(b.isActive());
	}
}
