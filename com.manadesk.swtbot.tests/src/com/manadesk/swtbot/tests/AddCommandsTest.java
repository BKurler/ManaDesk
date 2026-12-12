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
import static org.junit.Assert.assertNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTableItem;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;
import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.ui.views.collector.CollectorView;

/**
 * Adding cards: Insert (add to the Main collection) from the card database and from My Cards (an owned card),
 * and "Add to Active Collection" from the Collector. Runs as a JUnit Plug-in Test (SwtBotTests.launch), in the
 * {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class AddCommandsTest extends AbstractSwtBotTest {
	private static final String CMD_ADD_TO_LIB = "com.reflexit.magiccards.ui.commands.addToLib";

	private ICardStore<IMagicCard> main;
	private final Set<IMagicCard> before = Collections.newSetFromMap(new IdentityHashMap<IMagicCard, Boolean>());

	@Before
	public void remember() {
		removeAllDecks();
		main = DataManager.getInstance().getModelRoot().getDefaultLib().getStore();
		before.clear();
		for (IMagicCard card : main)
			before.add(card);
	}

	@After
	public void clean() {
		// the Main collection is shared by all the tests: take out what this test added
		List<IMagicCard> added = new ArrayList<IMagicCard>();
		for (IMagicCard card : main)
			if (!before.contains(card))
				added.add(card);
		if (!added.isEmpty())
			DataManager.getInstance().remove(added, main);
		removeAllDecks();
	}

	private static int countOf(Iterable<IMagicCard> store, String name) {
		int total = 0;
		for (IMagicCard card : store)
			if (card instanceof MagicCardPhysical && name.equals(card.getName()))
				total += ((MagicCardPhysical) card).getCount();
		return total;
	}

	@Test
	public void testInsertFromDatabaseAddsToMain() {
		SWTBotMagicView dbView = bot.db();
		SWTBotTableItem row = selectFirstRowInViewT(dbView);
		String name = itemText(row, "Name");
		int was = countOf(main, name);
		runCommand(CMD_ADD_TO_LIB);
		bot.sleep(300);
		assertNull("no error dialog", errorDialogOpen());
		assertEquals("one copy added to Main", was + 1, countOf(main, name));
	}

	/** Insert is "add", not "copy": on an owned copy of My Cards it adds one more copy instead of an error. */
	@Test
	public void testInsertOnOwnedCardAddsAnotherCopy() {
		SWTBotMagicView dbView = bot.db();
		SWTBotTableItem dbRow = selectFirstRowInViewT(dbView);
		String name = itemText(dbRow, "Name");
		runCommand(CMD_ADD_TO_LIB);
		bot.sleep(300);
		int afterFirst = countOf(main, name);
		assertEquals("the card is in Main", true, afterFirst >= 1);

		SWTBotMagicView myCards = bot.viewByTitle("My Cards");
		myCards.show();
		bot.sleep(300);
		selectFirstRowInViewT(myCards);
		runCommand(CMD_ADD_TO_LIB);
		bot.sleep(300);
		assertNull("no 'Owned cards cannot be copied...' error", errorDialogOpen());
		int total = 0;
		for (IMagicCard card : main)
			if (card instanceof MagicCardPhysical && !before.contains(card))
				total += ((MagicCardPhysical) card).getCount();
		// the first row of My Cards is not necessarily our card (a pile of 2 gives 3): at least one more copy
		org.junit.Assert.assertTrue("another copy was added to Main (total " + total + ")", total >= 2);
	}

	/** The Collector lists database cards: "Add to Active Collection" adds the selected card to the active deck. */
	@Test
	public void testAddToActiveFromCollector() {
		createDeck("collectorAdd"); // virtual, and the active deck
		CardCollection deck = DataManager.getInstance().getModelRoot().findCardCollectionById("collectorAdd");
		assertNotNull(deck);
		assertEquals("the deck is empty", 0, deck.getStore().size());

		SWTBotMagicView collector = bot.viewById(CollectorView.ID);
		collector.show();
		bot.sleep(500);
		SWTBotTreeItem item = selectFirstRowInView(collector);
		while (item.getItems().length > 0) { // groups (set, language, rarity...): go down to a card
			item.expand();
			item = item.getItems()[0];
		}
		item.select();
		runCommand(CMD_INCREASE_COUNT);
		bot.sleep(500);
		assertNull("no error dialog", errorDialogOpen());
		Collection<IMagicCard> cards = new ArrayList<IMagicCard>();
		for (IMagicCard card : deck.getStore())
			cards.add(card);
		assertEquals("one card added to the active deck", 1, cards.size());
	}
}
