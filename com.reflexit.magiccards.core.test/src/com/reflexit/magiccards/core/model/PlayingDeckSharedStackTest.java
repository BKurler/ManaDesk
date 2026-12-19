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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import org.junit.Before;
import org.junit.Test;

import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.core.model.storage.MemoryCardStore;
import com.reflexit.magiccards.core.model.storage.PlayingDeck;
import com.reflexit.unittesting.CardGenerator;

/**
 * Two games played against each other: whose turn it is, the stack they share, what each player may do out of turn.
 * Plain JUnit (needs the model classes initialised, as the other PlayingDeck tests): in AllLocalTests, run by
 * AllCoreTests.launch.
 */
public class PlayingDeckSharedStackTest {
	private PlayingDeck a;
	private PlayingDeck b;

	/** A deck of 20 single cards: every 5th one is a land, the others are creatures. */
	private static PlayingDeck deckOf(String prefix, int idBase) {
		MemoryCardStore<IMagicCard> store = new MemoryCardStore<>();
		for (int i = 0; i < 20; i++) {
			MagicCardPhysical mcp = CardGenerator.generatePhysicalCardWithValues();
			mcp.getBase().setName(prefix + " " + i);
			mcp.getBase().setCardId(idBase + i);
			mcp.getBase().setType(i % 5 == 0 ? "Basic Land - Forest" : "Creature - Elf");
			mcp.setCount(1);
			store.add(mcp);
		}
		PlayingDeck d = new PlayingDeck(null);
		d.setStore(store);
		return d;
	}

	private static MagicCardGame spellOf(PlayingDeck d) {
		for (MagicCardGame c : d.getListInZone(Zone.HAND))
			if (!c.isLand())
				return c;
		throw new AssertionError("no spell in the hand");
	}

	@Before
	public void setUp() {
		a = deckOf("A", 4000000);
		b = deckOf("B", 5000000);
		PlayingDeck.link(a, b);
		a.newMatch(new Random(3));
		a.setActive(true);
	}

	@Test
	public void testLinkMakesTheFirstDeckActive() {
		PlayingDeck x = deckOf("X", 6000000);
		PlayingDeck y = deckOf("Y", 7000000);
		PlayingDeck.link(x, y);
		assertTrue(x.isActive());
		assertFalse(y.isActive());
		assertEquals(1, x.getPlayerNumber());
		assertEquals(2, y.getPlayerNumber());
	}

	@Test
	public void testUnlinkMakesEveryoneActiveAgain() {
		b.unlink();
		assertTrue(a.isActive());
		assertTrue(b.isActive());
		assertEquals(1, b.getPlayerNumber());
		assertTrue("alone, the stack is only its own", b.isStackEmpty());
	}

	@Test
	public void testNewMatchChoosesAnActivePlayerAmongTwo() {
		for (long seed = 0; seed < 20; seed++) {
			PlayingDeck first = a.newMatch(new Random(seed));
			assertTrue("the first player is active", first.isActive());
			assertFalse("the other is not", (first == a ? b : a).isActive());
			assertEquals(7, a.countInZone(Zone.HAND));
			assertEquals(7, b.countInZone(Zone.HAND));
		}
	}

	@Test
	public void testAloneTheTableIsAllTheCards() {
		PlayingDeck alone = deckOf("S", 8000000);
		assertEquals(alone.getList().size(), alone.getTableCards().size());
		assertTrue(alone.isActive());
		assertEquals(1, alone.getPlayerNumber());
	}

	@Test
	public void testStackOrderIsOneOrderForBothDecks() {
		MagicCardGame first = spellOf(a);
		MagicCardGame second = spellOf(b);
		a.toZone(Arrays.asList(first), Zone.STACK);
		b.toZone(Arrays.asList(second), Zone.STACK);
		MagicCardGame third = a.getListInZone(Zone.HAND).stream().filter(c -> !c.isLand()).findFirst().get();
		a.toZone(Arrays.asList(third), Zone.STACK);
		assertTrue(first.getArrival() < second.getArrival());
		assertTrue(second.getArrival() < third.getArrival());
	}

	@Test
	public void testInactiveTableShowsNoStackAndActiveShowsBoth() {
		MagicCardGame mine = spellOf(a);
		MagicCardGame theirs = spellOf(b);
		a.toZone(Arrays.asList(mine), Zone.STACK);
		b.toZone(Arrays.asList(theirs), Zone.STACK);
		List<MagicCardGame> active = a.getTableCards();
		assertTrue(active.contains(mine));
		assertTrue(active.contains(theirs));
		assertEquals("the hand and the rest of the active deck are all there", a.getList().size() + 1, active.size());
		List<MagicCardGame> other = b.getTableCards();
		assertFalse(other.contains(mine));
		assertFalse(other.contains(theirs));
		assertEquals(b.getList().size() - 1, other.size());
		a.endTurn(); // not possible: the stack is not empty
		assertTrue(a.isActive());
	}

	@Test
	public void testTheStackFollowsTheActivePlayerAfterTheTurnPasses() {
		MagicCardGame mine = spellOf(a);
		a.toZone(Arrays.asList(mine), Zone.STACK);
		a.toZone(Arrays.asList(mine), Zone.GRAVEYARD); // resolved
		assertTrue(a.endTurn());
		MagicCardGame theirs = spellOf(b);
		b.toZone(Arrays.asList(theirs), Zone.STACK);
		assertTrue("b is active now: its table shows its stack", b.getTableCards().contains(theirs));
		assertFalse("a is not: no stack on its table", a.getTableCards().contains(theirs));
	}

	@Test
	public void testOwnerOf() {
		MagicCardGame mine = spellOf(a);
		MagicCardGame theirs = spellOf(b);
		assertTrue(a.owns(mine));
		assertFalse(a.owns(theirs));
		assertSame(a, a.ownerOf(mine));
		assertSame(b, a.ownerOf(theirs));
		assertSame(a, b.ownerOf(mine));
	}

	@Test
	public void testResolvingTheCardOfTheOtherDeckMovesItInItsOwnGame() {
		MagicCardGame theirs = spellOf(b);
		b.toZone(Arrays.asList(theirs), Zone.STACK);
		a.toZone(Arrays.asList(theirs), Zone.BATTLEFIELD); // a resolves it, from a's table
		assertEquals(Zone.BATTLEFIELD, theirs.getZone());
		assertEquals(1, b.countInZone(Zone.BATTLEFIELD));
		assertEquals(0, a.countInZone(Zone.BATTLEFIELD));
		assertTrue(b.isStackEmpty());
	}

	@Test
	public void testGraveyardOrderOfTheOtherDeckUsesItsOwnArrivals() {
		MagicCardGame mine = spellOf(a);
		a.toZone(Arrays.asList(mine), Zone.GRAVEYARD);
		a.toZone(Arrays.asList(a.getListInZone(Zone.HAND).get(0)), Zone.GRAVEYARD);
		MagicCardGame theirs = spellOf(b);
		b.toZone(Arrays.asList(theirs), Zone.STACK);
		a.toZone(Arrays.asList(theirs), Zone.GRAVEYARD);
		assertEquals(1, b.countInZone(Zone.GRAVEYARD));
		assertEquals(2, a.countInZone(Zone.GRAVEYARD));
	}

	@Test
	public void testTheCardOfTheOtherDeckGoesBackOnTopOfItsLibrary() {
		MagicCardGame theirs = spellOf(b);
		b.toZone(Arrays.asList(theirs), Zone.STACK);
		a.toLibraryTop(Arrays.asList(theirs));
		assertEquals(Zone.LIBRARY, theirs.getZone());
		assertSame("on top of b's library", theirs, b.getLibrary().get(0));
		assertFalse(a.getLibrary().contains(theirs));
	}

	@Test
	public void testTheCardOfTheOtherDeckGoesToTheBottomOfItsLibrary() {
		MagicCardGame theirs = spellOf(b);
		b.toZone(Arrays.asList(theirs), Zone.STACK);
		a.toLibraryBottom(Arrays.asList(theirs));
		List<MagicCardGame> library = b.getLibrary();
		assertSame(theirs, library.get(library.size() - 1));
	}

	@Test
	public void testLandsAndTokensStayOffTheStack() {
		MagicCardGame land = null;
		for (MagicCardGame c : a.getList())
			if (c.isLand()) {
				land = c;
				break;
			}
		assertFalse(a.canZone(new ArrayList<IMagicCard>(Arrays.asList(land)), Zone.STACK));
		Zone before = land.getZone();
		a.toZone(Arrays.asList(land), Zone.STACK);
		assertEquals(before, land.getZone());
		MagicCardGame token = a.addToken(land, false);
		assertFalse(a.canZone(new ArrayList<IMagicCard>(Arrays.asList(token)), Zone.STACK));
		a.toZone(Arrays.asList(token), Zone.STACK);
		assertEquals("a token is still on the battlefield", Zone.BATTLEFIELD, token.getZone());
	}

	@Test
	public void testACardOnTheBattlefieldCannotGoBackOnTheStack() {
		MagicCardGame spell = spellOf(a);
		a.toZone(Arrays.asList(spell), Zone.BATTLEFIELD);
		assertFalse(a.canZone(new ArrayList<IMagicCard>(Arrays.asList(spell)), Zone.STACK));
		a.toZone(Arrays.asList(spell), Zone.STACK);
		assertEquals(Zone.BATTLEFIELD, spell.getZone());
		a.toZone(Arrays.asList(spell), Zone.HAND); // from the hand it can be cast
		assertTrue(a.canZone(new ArrayList<IMagicCard>(Arrays.asList(spell)), Zone.STACK));
	}

	@Test
	public void testANewGameEmptiesTheStack() {
		a.toZone(Arrays.asList(spellOf(a)), Zone.STACK);
		b.toZone(Arrays.asList(spellOf(b)), Zone.STACK);
		assertFalse(a.isStackEmpty());
		a.newMatch(new Random(1));
		assertTrue(a.isStackEmpty());
		assertTrue(b.isStackEmpty());
	}

	@Test
	public void testAnyPlayerCanDrawAndUntapOutOfTurn() {
		PlayingDeck inactive = a.isActive() ? b : a;
		int hand = inactive.countInZone(Zone.HAND);
		inactive.draw(1);
		assertEquals(hand + 1, inactive.countInZone(Zone.HAND));
		MagicCardGame land = null;
		for (MagicCardGame c : inactive.getListInZone(Zone.HAND))
			if (c.isLand()) {
				land = c;
				break;
			}
		if (land != null) {
			inactive.toZone(Arrays.asList(land), Zone.BATTLEFIELD);
			land.setTapped(true);
			inactive.untap();
			assertFalse(land.isTapped());
		}
		int turn = inactive.getTurn();
		inactive.upkeep();
		assertEquals(turn + 1, inactive.getTurn());
		assertFalse("drawing does not give the turn", inactive.isActive());
	}

	@Test
	public void testOnlyTheActivePlayerEndsTheTurnAndOnlyWithAnEmptyStack() {
		PlayingDeck inactive = a.isActive() ? b : a;
		assertFalse(inactive.endTurn());
		MagicCardGame spell = spellOf(a);
		a.toZone(Arrays.asList(spell), Zone.STACK);
		assertFalse("not with a card on the stack", a.endTurn());
		a.toZone(Arrays.asList(spell), Zone.BATTLEFIELD);
		assertTrue(a.endTurn());
		assertTrue(b.isActive());
		assertFalse(a.isActive());
	}

	@Test
	public void testTurnsPassBackAndForth() {
		for (int i = 0; i < 5; i++) {
			PlayingDeck active = a.isActive() ? a : b;
			assertTrue(active.endTurn());
			assertTrue((active == a ? b : a).isActive());
		}
	}

	@Test
	public void testAttachEmptiesTheTableAndResetsTheTurn() {
		MemoryCardStore<IMagicCard> store = new MemoryCardStore<>();
		MagicCardPhysical mcp = CardGenerator.generatePhysicalCardWithValues();
		mcp.getBase().setCardId(9000001);
		mcp.setCount(3);
		store.add(mcp);
		a.upkeep();
		a.attach(store);
		assertFalse(a.isStarted());
		assertEquals(1, a.getTurn());
		assertEquals(0, a.getList().size());
		assertTrue(a.getMarkers().isEmpty());
		assertTrue(a.isAttached(store));
		a.newGame();
		assertTrue(a.isStarted());
		assertEquals(3, a.getList().size());
	}
}
