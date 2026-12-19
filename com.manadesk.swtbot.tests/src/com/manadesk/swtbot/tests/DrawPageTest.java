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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.exceptions.WidgetNotFoundException;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.ui.dnd.CopySupport;

/**
 * The Draw tab of a deck (the goldfish test hand): New Game shuffles and draws seven cards, then New Turn, the
 * zone toggles (library, graveyard, exile) can be used without an error. New Game asks for a
 * confirmation first. Runs as a JUnit
 * Plug-in Test (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class DrawPageTest extends AbstractSwtBotTest {
	private static final String DECK_TEXT = "2 Grixis Sojourners\n2 Jund Hackblade\n1 Firewild Borderpost\n"
			+ "1 Bant Sureblade\n10 Swamp\n10 Forest\n";

	@Before
	public void importDeck() {
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("drawDeck");
	}

	@After
	public void cleanUp() {
		closeStrayDialogs();
		removeAllDecks();
	}

	/** Presses the toolbar button of the view with one of these tooltips; false when the view has none of them. */
	private boolean press(SWTBotView view, String... tooltips) {
		for (String tooltip : tooltips) {
			try {
				view.toolbarButton(tooltip).click();
				bot.sleep(300);
				assertEquals("no error dialog after '" + tooltip + "'", null, errorDialogOpen());
				return true;
			} catch (WidgetNotFoundException e) {
				// maybe a toggle button (the zones)
			}
			try {
				view.toolbarToggleButton(tooltip).click();
				bot.sleep(300);
				assertEquals("no error dialog after '" + tooltip + "'", null, errorDialogOpen());
				return true;
			} catch (WidgetNotFoundException e) {
				trace("no toolbar button '" + tooltip + "'");
			}
		}
		return false;
	}

	/** New Game asks what to play (alone, or against another deck): plays alone. */
	private void newGame(SWTBotView view) {
		view.toolbarButton("New Game: alone, or against another deck. Shuffle and Draw 7").click();
		bot.shell("New Game").bot().button("Start").click();
		bot.sleep(300);
		assertEquals("no error dialog after 'New Game'", null, errorDialogOpen());
	}

	private static final String UNTAP = "Untap / Upkeep: untap everything (any player)";

	/** The game type is asked when the Draw tab opens: plays alone. */
	private void startFirstGame() {
		bot.waitUntil(Conditions.shellIsActive("New Game"), 10000);
		bot.shell("New Game").bot().button("Start").click();
		bot.sleep(300);
		assertEquals("no error dialog after 'New Game'", null, errorDialogOpen());
	}

	@Test
	public void testPlayAGame() {
		SWTBotView view = bot.viewByTitle("drawDeck");
		view.show();
		view.bot().cTabItem("Draw").activate();
		bot.sleep(500);
		startFirstGame();
		assertTrue("Untap / Upkeep is on the toolbar", press(view, UNTAP));
		// show and hide the zones: the buttons have the name of the zone as tooltip (or no tooltip: the name)
		for (String zone : new String[] { "Show Library", "Show Graveyard", "Show Exile" }) {
			press(view, zone);
			press(view, zone);
		}
		// the list version of the tab is hidden: there is no toggle any more
		// a new game after all that works too
		newGame(view);
	}

	private static final String MULLIGAN = "Mulligan: shuffle all the cards of the deck and draw 7. The game goes on.";

	/** The Mulligan button works just after a game started, and is off once the game went on. */
	@Test
	public void testMulliganOnlyAtTheStart() {
		SWTBotView view = bot.viewByTitle("drawDeck");
		view.show();
		view.bot().cTabItem("Draw").activate();
		bot.sleep(500);
		startFirstGame();
		assertTrue("Mulligan is offered at the start", view.toolbarButton(MULLIGAN).isEnabled());
		assertTrue("Mulligan again is possible", press(view, MULLIGAN));
		assertTrue("still at the start", view.toolbarButton(MULLIGAN).isEnabled());
		assertTrue(press(view, UNTAP));
		assertFalse("no mulligan once the game went on", view.toolbarButton(MULLIGAN).isEnabled());
		newGame(view);
		assertTrue("a new game: Mulligan is back", view.toolbarButton(MULLIGAN).isEnabled());
	}
}
