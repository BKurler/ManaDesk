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
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.reflexit.magiccards.core.model.MagicCardGame.Zone;

/**
 * What a card of a game is for the table: a land (played, never put on the stack) and a permanent (stays on the
 * battlefield once it resolves) or a spell that goes to the graveyard. Plain JUnit, in AllLocalTests.
 */
public class MagicCardGameRulesTest {
	private static MagicCardGame card(String type) {
		MagicCard mc = new MagicCard();
		mc.setType(type);
		return new MagicCardGame(mc);
	}

	@Test
	public void testLands() {
		assertTrue(card("Basic Land - Forest").isLand());
		assertTrue(card("Land").isLand());
		assertTrue(card("Legendary Land").isLand());
		assertTrue("a land creature is a land card", card("Land Creature - Forest Dryad").isLand());
		assertTrue(card("Artifact Land").isLand());
	}

	@Test
	public void testNotLands() {
		assertFalse(card("Creature - Elf").isLand());
		assertFalse(card("Instant").isLand());
		assertFalse(card("Enchantment - Aura").isLand());
		assertFalse("no type line", card(null).isLand());
		assertFalse("empty type line", card("").isLand());
	}

	@Test
	public void testATokenIsNotALand() {
		MagicCardGame token = card("Land");
		token.setToken(false);
		assertTrue(token.isToken());
		assertFalse(token.isLand());
	}

	@Test
	public void testInstantsAndSorceriesAreNotPermanents() {
		assertFalse(card("Instant").isPermanentCard());
		assertFalse(card("Sorcery").isPermanentCard());
		assertFalse(card("Kindred Instant - Goblin").isPermanentCard());
		assertFalse(card("Tribal Sorcery - Elf").isPermanentCard());
	}

	@Test
	public void testEverythingElseIsAPermanent() {
		for (String type : new String[] { "Creature - Elf", "Artifact", "Enchantment", "Enchantment - Aura", "Planeswalker - Jace",
				"Battle - Siege", "Land", "Artifact Creature - Golem", "Legendary Artifact - Equipment" })
			assertTrue(type, card(type).isPermanentCard());
	}

	@Test
	public void testNoTypeIsAPermanent() {
		assertTrue(card(null).isPermanentCard());
	}

	@Test
	public void testStackZoneLabelAndOrderOfTheEnum() {
		assertEquals("Stack", Zone.STACK.getLabel());
		assertEquals(Zone.STACK, Zone.valueOf("STACK"));
	}
}
