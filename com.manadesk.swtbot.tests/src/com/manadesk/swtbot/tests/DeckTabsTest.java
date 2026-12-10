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
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCTabItem;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.ui.dnd.CopySupport;

/**
 * Every page (tab) of a deck view builds and shows without an error dialog: Cards, Info, Draw, Mana, Types,
 * Creatures, Colors, Abilities, Legality, Accessories and Export. Runs as a JUnit Plug-in Test
 * (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class DeckTabsTest extends AbstractSwtBotTest {
	private static final String[] TABS = { "Cards", "Info", "Draw", "Mana", "Types", "Creatures", "Colors", "Abilities",
			"Legality", "Accessories", "Export" };
	private static final String DECK_TEXT = "2 Grixis Sojourners\n2 Jund Hackblade\n1 Firewild Borderpost\n"
			+ "1 Bant Sureblade\n10 Swamp\n10 Forest\n";

	@Before
	public void importDeck() {
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("tabsDeck");
	}

	@After
	public void cleanUp() {
		removeAllDecks();
	}

	/** The title of an error dialog, or null when none is open. */
	private String openErrorDialog() {
		for (SWTBotShell shell : bot.shells()) {
			String text = shell.getText();
			if (shell.isOpen() && ("Error".equals(text) || text.startsWith("Problem Occurred")))
				return text;
		}
		return null;
	}

	@Test
	public void testEveryTabOfADeckOpens() {
		SWTBotView deckView = bot.viewByTitle("tabsDeck");
		deckView.show();
		for (String name : TABS) {
			SWTBotCTabItem tab = deckView.bot().cTabItem(name);
			tab.activate();
			bot.sleep(300);
			assertTrue("the '" + name + "' tab is the active one", tab.isActive());
			assertEquals("no error dialog after opening the '" + name + "' tab", null, openErrorDialog());
		}
	}

	/** Going back to the cards list after the analysers still shows the deck's cards. */
	@Test
	public void testBackToCards() {
		SWTBotView deckView = bot.viewByTitle("tabsDeck");
		deckView.show();
		deckView.bot().cTabItem("Mana").activate();
		deckView.bot().cTabItem("Cards").activate();
		bot.sleep(300);
		assertTrue(deckView.bot().cTabItem("Cards").isActive());
		assertEquals(null, openErrorDialog());
	}
}
