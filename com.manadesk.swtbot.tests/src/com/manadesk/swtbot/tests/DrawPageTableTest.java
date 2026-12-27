/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - End Turn also works when playing alone
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.exceptions.WidgetNotFoundException;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.ui.dnd.CopySupport;

/**
 * The Draw tab flow: the type of game is asked when the tab opens (nothing is dealt before), alone or against another
 * deck; Untap / Upkeep and Draw are always there, End Turn for the active player (alone, always). Runs as a JUnit Plug-in Test
 * (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class DrawPageTableTest extends AbstractSwtBotTest {
	private static final String DECK_TEXT = "2 Grixis Sojourners\n2 Jund Hackblade\n1 Firewild Borderpost\n"
			+ "1 Bant Sureblade\n10 Swamp\n10 Forest\n";
	private static final String NEW_GAME = "New Game: alone, or against another deck. Shuffle and Draw 7";
	private static final String MULLIGAN = "Mulligan: shuffle all the cards of the deck and draw 7. The game goes on.";
	private static final String UNTAP = "Untap / Upkeep: untap everything (any player)";
	private static final String DRAW = "Draw One";
	private static final String END_TURN = "End Turn: the other player becomes the active player. Alone: next turn, untap and draw (the stack must be empty)";
	private static final String AGAINST = "Play against another deck (its counters, tokens and markers are shared)";

	@Before
	public void importDecks() {
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("tableDeck");
	}

	@After
	public void cleanUp() {
		closeStrayDialogs();
		removeAllDecks();
	}

	private SWTBotView openDrawTab(String title) {
		SWTBotView view = bot.viewByTitle(title);
		view.show();
		view.bot().cTabItem("Draw").activate();
		bot.sleep(500);
		return view;
	}

	private boolean enabled(SWTBotView view, String tooltip) {
		try {
			return view.toolbarButton(tooltip).isEnabled();
		} catch (WidgetNotFoundException e) {
			return view.toolbarToggleButton(tooltip).isEnabled();
		}
	}

	private void press(SWTBotView view, String tooltip) {
		view.toolbarButton(tooltip).click();
		bot.sleep(300);
		assertEquals("no error dialog after '" + tooltip + "'", null, errorDialogOpen());
	}

	/** The game type dialog that opens with the tab. */
	private SWTBotShell gameTypeDialog() {
		bot.waitUntil(Conditions.shellIsActive("New Game"), 10000);
		SWTBotShell dialog = bot.shell("New Game");
		dialog.activate();
		return dialog;
	}

	/** The row of a deck in the list of the dialog: its name, followed by its format in brackets when it has one; -1 if none. */
	private int rowOf(SWTBotTable table, String deck) {
		for (int i = 0; i < table.rowCount(); i++) {
			String text = table.cell(i, 0);
			if (text.equals(deck) || text.startsWith(deck + " ("))
				return i;
		}
		return -1;
	}

	private void closeDialog(SWTBotShell dialog, String button) {
		dialog.bot().button(button).click();
		bot.waitUntil(Conditions.shellCloses(dialog), 10000);
	}

	/** Nothing is dealt before the player chose: cancelling leaves an empty table. */
	@Test
	public void testTheGameTypeIsAskedAndCancellingDealsNothing() {
		SWTBotView view = openDrawTab("tableDeck");
		SWTBotShell dialog = gameTypeDialog();
		assertTrue("playing alone is the default", dialog.bot().radio("Play alone").isSelected());
		closeDialog(dialog, "Cancel");
		assertFalse("no mulligan: no game started", enabled(view, MULLIGAN));
		assertFalse("nothing to draw from", enabled(view, DRAW));
		assertEquals(null, errorDialogOpen());
	}

	/** New Game on the toolbar starts the game later, after a cancel. */
	@Test
	public void testStartingTheGameAfterCancelling() {
		SWTBotView view = openDrawTab("tableDeck");
		closeDialog(gameTypeDialog(), "Cancel");
		view.toolbarButton(NEW_GAME).click();
		closeDialog(gameTypeDialog(), "Start");
		bot.sleep(300);
		assertTrue("the hand is dealt: mulligan is offered", enabled(view, MULLIGAN));
		assertTrue("the library has cards", enabled(view, DRAW));
		assertEquals(null, errorDialogOpen());
	}

	/** Starting alone from the first dialog deals the hand; End Turn then starts the next turn of the same player. */
	@Test
	public void testPlayingAloneCanEndTheTurn() {
		SWTBotView view = openDrawTab("tableDeck");
		closeDialog(gameTypeDialog(), "Start");
		bot.sleep(300);
		assertTrue(enabled(view, MULLIGAN));
		assertTrue(enabled(view, UNTAP));
		assertTrue(enabled(view, DRAW));
		assertTrue("End Turn is there when playing alone", enabled(view, END_TURN));
		press(view, END_TURN);
		assertTrue("still the only player: the next turn can be ended too", enabled(view, END_TURN));
	}

	/** Untap / Upkeep and Draw work (and end the mulligan: the game went on). */
	@Test
	public void testUntapAndDrawAreAlwaysAvailable() {
		SWTBotView view = openDrawTab("tableDeck");
		closeDialog(gameTypeDialog(), "Start");
		bot.sleep(300);
		press(view, DRAW);
		assertFalse("a card was drawn: no mulligan any more", enabled(view, MULLIGAN));
		press(view, UNTAP);
		press(view, DRAW);
		assertTrue("still something to draw", enabled(view, DRAW));
		assertTrue(enabled(view, END_TURN));
	}

	/** The other decks are listed for a game against one of them. */
	@Test
	public void testTheOtherDecksAreOfferedToPlayAgainst() {
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("tableDeck2");
		openDrawTab("tableDeck");
		SWTBotShell dialog = gameTypeDialog();
		dialog.bot().radio(AGAINST).click();
		assertTrue("the other deck is in the list", rowOf(dialog.bot().table(), "tableDeck2") >= 0);
		assertEquals("not the deck itself", -1, rowOf(dialog.bot().table(), "tableDeck"));
		closeDialog(dialog, "Cancel");
	}

	/** Against another deck, only the active player can end the turn, and passing it switches who can. */
	@Test
	public void testOnlyTheActivePlayerCanEndTheTurn() {
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("tableDeck2");
		SWTBotView first = openDrawTab("tableDeck");
		SWTBotShell dialog = gameTypeDialog();
		dialog.bot().radio(AGAINST).click();
		dialog.bot().table().select(rowOf(dialog.bot().table(), "tableDeck2"));
		dialog.bot().button("Start").click();
		// "<deck> plays first (chosen at random)", once the other deck is loaded
		bot.waitUntil(Conditions.shellIsActive("New Game"), 15000);
		SWTBotShell info = bot.shell("New Game");
		info.activate();
		info.bot().button("OK").click();
		bot.waitUntil(Conditions.shellCloses(info), 10000);
		bot.sleep(500);
		SWTBotView second = bot.viewByTitle("tableDeck2");
		boolean firstCan = enabled(first, END_TURN);
		boolean secondCan = enabled(second, END_TURN);
		assertTrue("exactly one player is active: " + firstCan + "/" + secondCan, firstCan ^ secondCan);
		assertTrue("both can draw and untap", enabled(first, DRAW) && enabled(second, DRAW));
		assertTrue(enabled(first, UNTAP) && enabled(second, UNTAP));
		SWTBotView active = firstCan ? first : second;
		SWTBotView other = firstCan ? second : first;
		press(active, END_TURN);
		assertFalse("the turn passed: no more End Turn for this player", enabled(active, END_TURN));
		assertTrue("the other player is active now", enabled(other, END_TURN));
	}
}
