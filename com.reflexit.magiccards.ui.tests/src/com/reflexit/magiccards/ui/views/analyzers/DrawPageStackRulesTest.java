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
package com.reflexit.magiccards.ui.views.analyzers;

import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;

import junit.framework.TestCase;

/**
 * Where a double click (or Enter) sends a card of the Draw table: the hand goes to the stack (a land is played), the
 * stack resolves to the battlefield or the graveyard. Plain JUnit, in AllTests.
 */
public class DrawPageStackRulesTest extends TestCase {
	private static MagicCardGame card(Zone zone, String type) {
		MagicCard mc = new MagicCard();
		mc.setType(type);
		MagicCardGame g = new MagicCardGame(mc);
		g.setZone(zone);
		return g;
	}

	public void testASpellOfTheHandGoesOnTheStack() {
		assertEquals(Zone.STACK, DrawPage.quickTarget(card(Zone.HAND, "Creature - Elf")));
		assertEquals(Zone.STACK, DrawPage.quickTarget(card(Zone.HAND, "Instant")));
		assertEquals(Zone.STACK, DrawPage.quickTarget(card(Zone.HAND, "Sorcery")));
		assertEquals(Zone.STACK, DrawPage.quickTarget(card(Zone.HAND, "Enchantment - Aura")));
		assertEquals(Zone.STACK, DrawPage.quickTarget(card(Zone.HAND, null)));
	}

	public void testALandOfTheHandIsPlayed() {
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(card(Zone.HAND, "Basic Land - Forest")));
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(card(Zone.HAND, "Land Creature - Forest Dryad")));
	}

	public void testAPermanentOnTheStackResolvesToTheBattlefield() {
		for (String type : new String[] { "Creature - Elf", "Artifact", "Enchantment", "Planeswalker - Jace" })
			assertEquals(type, Zone.BATTLEFIELD, DrawPage.quickTarget(card(Zone.STACK, type)));
	}

	public void testAnInstantOrSorceryOnTheStackGoesToTheGraveyard() {
		for (String type : new String[] { "Instant", "Sorcery", "Kindred Instant - Goblin", "Tribal Sorcery - Elf" })
			assertEquals(type, Zone.GRAVEYARD, DrawPage.quickTarget(card(Zone.STACK, type)));
	}

	public void testTheOtherZonesKeepTheirOldRule() {
		assertEquals(Zone.HAND, DrawPage.quickTarget(card(Zone.LIBRARY, "Creature")));
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(card(Zone.BATTLEFIELD, "Creature")));
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(card(Zone.GRAVEYARD, "Instant")));
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(card(Zone.EXILE, "Creature")));
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(card(Zone.SCRY, "Creature")));
	}

	public void testTheOldRuleByZoneIsUnchanged() {
		assertEquals(Zone.HAND, DrawPage.quickTarget(Zone.LIBRARY));
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(Zone.HAND));
		assertEquals(Zone.BATTLEFIELD, DrawPage.quickTarget(Zone.STACK));
	}
}
