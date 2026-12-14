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

import org.junit.Test;

import static org.junit.Assert.*;

/** Plain JUnit: the markers of a player in a game. */
public class PlayerMarkersTest {
	@Test
	public void numericOnesAreEnergyExperiencePoison() {
		assertTrue(PlayerMarkers.isNumeric("energy"));
		assertTrue(PlayerMarkers.isNumeric("poison"));
		assertFalse(PlayerMarkers.isNumeric("monarch"));
	}

	@Test
	public void labelsAndBadgeText() {
		assertEquals("Monarch", PlayerMarkers.label("monarch"));
		assertEquals("City's Blessing", PlayerMarkers.label("citysblessing"));
		assertEquals("Day/Night", PlayerMarkers.label("daynight"));
		assertEquals("Energy \u00d73", PlayerMarkers.badgeText("energy", 3));
		assertEquals("Monarch", PlayerMarkers.badgeText("monarch", 1));
		assertEquals("", PlayerMarkers.label(null));
	}

	@Test
	public void kindOfTheKeyOfAnAccessory() {
		assertEquals("monarch", PlayerMarkers.kindOf("mmonarch"));
		assertEquals("energy", PlayerMarkers.kindOf("cenergy"));
		assertNull(PlayerMarkers.kindOf("tok:x"));
		assertNull(PlayerMarkers.kindOf(null));
	}

	@Test
	public void playerCountersAreNotCountersOfACard() {
		assertFalse(GameCounters.fromText("You get {E}{E}. Put an energy counter on target creature, a poison counter.", "Instant")
				.contains("energy"));
		assertTrue(GameCounters.fromText("Put a charge counter on it.", "Artifact").contains("charge"));
	}
}
