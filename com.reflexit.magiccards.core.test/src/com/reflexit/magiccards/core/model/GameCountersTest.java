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
import com.reflexit.unittesting.CardGenerator;

import static org.junit.Assert.*;

/** Plain JUnit: counters on a card in play. */
public class GameCountersTest {
	private MagicCardGame card;

	@Before
	public void setUp() {
		card = new MagicCardGame(CardGenerator.generatePhysicalCardWithValues());
		card.setZone(Zone.BATTLEFIELD);
	}

	@Test
	public void addAndRemove() {
		assertFalse(card.hasCounters());
		card.addCounter("time", 3);
		card.addCounter("time", -1);
		card.addCounter("+1/+1", 2);
		assertEquals(2, card.getCounter("time"));
		assertEquals(2, card.getCounter("+1/+1"));
		assertEquals(Arrays.asList("time", "+1/+1"), Arrays.asList(card.getCounters().keySet().toArray()));
	}

	@Test
	public void neverUnderZeroAndEmptyKindIsDropped() {
		card.addCounter("time", 1);
		card.addCounter("time", -5);
		assertEquals(0, card.getCounter("time"));
		assertFalse(card.hasCounters());
		card.addCounter("", 1);
		card.addCounter(null, 1);
		assertFalse(card.hasCounters());
	}

	@Test
	public void removeOneKindAndClear() {
		card.addCounter("time", 4);
		card.addCounter("stun", 1);
		card.removeCounters("time");
		assertEquals(0, card.getCounter("time"));
		assertEquals(1, card.getCounter("stun"));
		card.clearCounters();
		assertFalse(card.hasCounters());
	}

	@Test
	public void setCounterReplacesTheNumber() {
		card.addCounter("time", 3);
		card.setCounter("time", 5);
		assertEquals(5, card.getCounter("time"));
		card.setCounter("time", 1);
		assertEquals(1, card.getCounter("time"));
		card.setCounter("time", 0);
		assertFalse(card.hasCounters());
		card.setCounter("lore", -2);
		assertFalse(card.hasCounters());
	}

	@Test
	public void leavingTheZoneLosesTheCounters() {
		card.addCounter("+1/+1", 2);
		card.setZone(Zone.BATTLEFIELD); // same place: kept
		assertEquals(2, card.getCounter("+1/+1"));
		card.setZone(Zone.GRAVEYARD);
		assertFalse(card.hasCounters());
		card.setZone(Zone.EXILE);
		card.addCounter("time", 3);
		card.setZone(Zone.HAND);
		assertFalse(card.hasCounters());
	}

	@Test
	public void suggestedFromRulesText() {
		assertTrue(GameCounters.fromText("Suspend 4 - {R}. (Rather than cast this card from your hand, you may pay {R} "
				+ "and exile it with four time counters on it.)", "Sorcery").contains("time"));
		assertTrue(GameCounters.fromText("", "Legendary Planeswalker - Jace").contains("loyalty"));
		assertTrue(GameCounters.fromText("Put a +1/+1 counter on target creature.", "Instant").contains("+1/+1"));
		assertTrue(GameCounters.fromText(null, null).isEmpty());
	}

	@Test
	public void exileTakesOnlyTimeCounters() {
		assertTrue(GameCounters.allows(Zone.BATTLEFIELD, "+1/+1"));
		assertTrue(GameCounters.allows(Zone.BATTLEFIELD, "time"));
		assertTrue(GameCounters.allows(Zone.EXILE, "time"));
		assertFalse(GameCounters.allows(Zone.EXILE, "+1/+1"));
		assertFalse(GameCounters.allows(Zone.HAND, "time"));
		assertFalse(GameCounters.allows(Zone.GRAVEYARD, "time"));
	}

	@Test
	public void zonesThatCanHoldCounters() {
		assertTrue(GameCounters.canHold(Zone.BATTLEFIELD));
		assertTrue(GameCounters.canHold(Zone.EXILE));
		assertFalse(GameCounters.canHold(Zone.HAND));
		assertFalse(GameCounters.canHold(Zone.LIBRARY));
		assertFalse(GameCounters.canHold(Zone.GRAVEYARD));
	}
}
