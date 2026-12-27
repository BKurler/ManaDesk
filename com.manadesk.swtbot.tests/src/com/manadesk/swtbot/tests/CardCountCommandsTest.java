/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - waits for the card count, in the deck and in the status line, instead of a fixed time
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTableItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;
import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;

/**
 * The card count commands on the active deck: increase (the "=" key) from the card database, decrease (the "-"
 * key) from the deck. Runs as a JUnit Plug-in Test (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class CardCountCommandsTest extends AbstractSwtBotTest {
	private static final String CMD_DECREASE_COUNT = "com.reflexit.magiccards.ui.commands.decreaseCount";

	@Before
	public void cleanDecks() {
		removeAllDecks();
	}

	@After
	public void removeDecks() {
		removeAllDecks();
	}

	private static int countOf(CardCollection deck, String name) {
		int total = 0;
		for (IMagicCard card : deck.getStore())
			if (card instanceof MagicCardPhysical && name.equals(card.getName()))
				total += ((MagicCardPhysical) card).getCount();
		return total;
	}

	/** Waits until the deck holds that many copies of the card. */
	private static void waitForCount(final CardCollection deck, final String name, final int expected) {
		bot.waitUntil(new DefaultCondition() {
			@Override
			public boolean test() throws Exception {
				return countOf(deck, name) == expected;
			}

			@Override
			public String getFailureMessage() {
				return "the deck has " + countOf(deck, name) + " copies of " + name + " instead of " + expected;
			}
		});
	}

	/**
	 * Waits until the status line of the view has this text. The view refreshes after the deck has
	 * changed, and the refresh can drop a row selected too early.
	 */
	private static void waitForStatus(final SWTBotMagicView view, final String expected) {
		bot.waitUntil(new DefaultCondition() {
			@Override
			public boolean test() throws Exception {
				return view.bot().label().getText().contains(expected);
			}

			@Override
			public String getFailureMessage() {
				return "the status line is '" + view.bot().label().getText() + "', without '" + expected + "'";
			}
		});
	}

	@Test
	public void testIncreaseThenDecrease() {
		createDeck("cmdDeck"); // virtual, and the active deck
		CardCollection deck = DataManager.getInstance().getModelRoot().findCardCollectionById("cmdDeck");
		assertNotNull(deck);

		SWTBotMagicView dbView = bot.db();
		SWTBotTableItem dbRow = selectFirstRowInViewT(dbView);
		String name = itemText(dbRow, "Name");
		assertEquals("the deck is empty", 0, countOf(deck, name));

		runCommand(CMD_INCREASE_COUNT);
		waitForCount(deck, name, 1);
		assertEquals("one copy added", 1, countOf(deck, name));
		selectFirstRowInViewT(dbView);
		runCommand(CMD_INCREASE_COUNT);
		waitForCount(deck, name, 2);
		assertEquals("two copies", 2, countOf(deck, name));

		// back in the deck, one fewer
		SWTBotMagicView deckView = bot.deck("cmdDeck");
		deckView.setFocus();
		waitForStatus(deckView, "Total 2 ");
		selectFirstRowInViewT(deckView);
		waitForStatus(deckView, "Selected 2"); // one row, two copies
		runCommand(CMD_DECREASE_COUNT);
		waitForCount(deck, name, 1);
		assertEquals("one copy removed", 1, countOf(deck, name));
	}
}
