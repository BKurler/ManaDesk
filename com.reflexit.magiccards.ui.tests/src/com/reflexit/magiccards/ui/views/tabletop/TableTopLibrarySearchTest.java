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
package com.reflexit.magiccards.ui.views.tabletop;

import junit.framework.TestCase;

/** The search of the library strip: pure text matching. Plain JUnit, also run in AllTests. */
public class TableTopLibrarySearchTest extends TestCase {
	public void testEmptySearchMatchesEverything() {
		assertTrue(TableTopCanvas.matchesFilter("", "Forest", "Basic Land - Forest", null));
		assertTrue(TableTopCanvas.matchesFilter(null, "Forest", "Basic Land - Forest", null));
		assertTrue(TableTopCanvas.matchesFilter("   ", "Forest", null, null));
	}

	public void testFindsLandsByTheirType() {
		assertTrue(TableTopCanvas.matchesFilter("land", "Forest", "Basic Land - Forest", null));
		assertFalse(TableTopCanvas.matchesFilter("land", "Llanowar Elves", "Creature - Elf Druid", null));
	}

	public void testFindsByNameAnyCase() {
		assertTrue(TableTopCanvas.matchesFilter("LLANO", "Llanowar Elves", "Creature - Elf Druid", null));
		assertFalse(TableTopCanvas.matchesFilter("bolt", "Llanowar Elves", "Creature - Elf Druid", null));
	}

	public void testAllWordsMustMatchNameOrType() {
		assertTrue(TableTopCanvas.matchesFilter("elf llano", "Llanowar Elves", "Creature - Elf Druid", null));
		assertFalse(TableTopCanvas.matchesFilter("elf bolt", "Llanowar Elves", "Creature - Elf Druid", null));
		assertTrue(TableTopCanvas.matchesFilter("legendary creature", "Ob Nixilis", "Legendary Creature - Demon", null));
	}

	public void testRulesTextOnlyWithTheOPrefix() {
		String text = "Search your library for a basic land card.";
		assertTrue(TableTopCanvas.matchesFilter("o:basic", "Rampant Growth", "Sorcery", text));
		assertFalse("without o: the text is not searched", TableTopCanvas.matchesFilter("basic", "Rampant Growth", "Sorcery", text));
		assertFalse(TableTopCanvas.matchesFilter("o:flying", "Rampant Growth", "Sorcery", text));
		assertTrue("a lone o: asks nothing", TableTopCanvas.matchesFilter("o:", "Rampant Growth", "Sorcery", text));
	}

	public void testMissingFieldsDoNotFail() {
		assertFalse(TableTopCanvas.matchesFilter("land", null, null, null));
		assertTrue(TableTopCanvas.matchesFilter("land", null, "Land", null));
	}
}
