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
import static org.junit.Assert.assertNotNull;

import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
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
		bot.sleep(300);
		assertEquals("one copy added", 1, countOf(deck, name));
		selectFirstRowInViewT(dbView);
		runCommand(CMD_INCREASE_COUNT);
		bot.sleep(300);
		assertEquals("two copies", 2, countOf(deck, name));

		// back in the deck, one fewer
		SWTBotMagicView deckView = bot.deck("cmdDeck");
		selectFirstRowInViewT(deckView);
		runCommand(CMD_DECREASE_COUNT);
		bot.sleep(300);
		assertEquals("one copy removed", 1, countOf(deck, name));
	}
}
