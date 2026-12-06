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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.exceptions.WidgetNotFoundException;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.ui.dnd.CopySupport;
import com.reflexit.magiccards.ui.views.nav.CardsNavigatorView;

/**
 * The New Deck wizard for an owned (non virtual) deck, and "Import into..." an existing deck from the
 * navigator. Runs as a JUnit Plug-in Test (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class NewAndImportDeckTest extends AbstractSwtBotTest {
	/** 2 + 2 + 1 + 1 + 10 + 10 cards, all in the seeded database. */
	private static final String DECK_TEXT = "2 Grixis Sojourners\n2 Jund Hackblade\n1 Firewild Borderpost\n"
			+ "1 Bant Sureblade\n10 Swamp\n10 Forest\n";
	private static final int DECK_TOTAL = 26;

	@Before
	public void cleanDecks() {
		removeAllDecks();
	}

	@After
	public void removeDecks() {
		removeAllDecks();
	}

	private static CardCollection findDeck(String id) {
		return DataManager.getInstance().getModelRoot().findCardCollectionById(id);
	}

	private static int totalCount(CardCollection deck) {
		int total = 0;
		for (IMagicCard card : deck.getStore())
			if (card instanceof MagicCardPhysical)
				total += ((MagicCardPhysical) card).getCount();
		return total;
	}

	/** An owned deck is created empty: cards are moved into it, so the import choices are greyed out. */
	@Test
	public void testOwnedDeckIsCreatedEmpty() {
		SWTBotShell wizard = openNewDeckWizard("ownedDeck", false);
		assertFalse("no import into an owned deck (clipboard)", wizard.bot().radio("Import from Clipboard").isEnabled());
		assertFalse("no import into an owned deck (file)", wizard.bot().radio("Import from File").isEnabled());
		wizard.bot().button("Finish").click();
		bot.waitUntil(Conditions.shellCloses(wizard), 5000);
		CardCollection deck = findDeck("ownedDeck");
		assertNotNull("the deck exists", deck);
		assertFalse("the deck is owned, not virtual", deck.isVirtual());
		assertEquals("it starts empty", 0, deck.getStore().size());
	}

	/** A virtual deck keeps the import choices available. */
	@Test
	public void testVirtualDeckOffersImport() {
		SWTBotShell wizard = openNewDeckWizard("virtualDeck", true);
		assertTrue(wizard.bot().radio("Import from Clipboard").isEnabled());
		assertTrue(wizard.bot().radio("Import from File").isEnabled());
		wizard.bot().button("Finish").click();
		bot.waitUntil(Conditions.shellCloses(wizard), 5000);
		CardCollection deck = findDeck("virtualDeck");
		assertNotNull(deck);
		assertTrue(deck.isVirtual());
	}

	/** Right-click a deck in the navigator, Import into..., from the clipboard. */
	@Test
	public void testImportIntoExistingDeck() {
		// the import looks the cards up by name in the card database: each of them must be there exactly once
		for (String name : new String[] { "Grixis Sojourners", "Jund Hackblade", "Swamp", "Forest" }) {
			int found = 0;
			for (IMagicCard card : DataManager.getInstance().getMagicDBStore())
				if (name.equals(card.getName()))
					found++;
			assertEquals("'" + name + "' is in the card database once", 1, found);
		}
		createDeck("importTarget"); // an empty virtual deck
		assertEquals(0, totalCount(findDeck("importTarget")));
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));

		SWTBotView navView = bot.viewById(CardsNavigatorView.ID);
		navView.setFocus();
		SWTBotTree tree = navView.bot().tree();
		SWTBotTreeItem myCards = tree.getTreeItem("My Cards");
		myCards.expand();
		SWTBotTreeItem decks = myCards.getNode("Decks");
		decks.expand();
		SWTBotTreeItem node = findChildStartingWith(decks, "importTarget");
		node.select();
		node.contextMenu("Import into \u2018importTarget\u2019\u2026").click();

		SWTBotShell wizard = bot.shell("Import into Deck");
		wizard.activate();
		wizard.bot().radio("Clipboard").click();
		chooseImportFormat(wizard);
		wizard.bot().button("Next >").click();
		wizard.bot().button("Finish").click();
		waitWizardClosed(wizard, 10000);

		assertEquals("every card of the list is in the deck", DECK_TOTAL, totalCount(findDeck("importTarget")));
	}

	/** The deck's navigator label may carry a suffix such as " (Active)". */
	private static SWTBotTreeItem findChildStartingWith(SWTBotTreeItem parent, String prefix) {
		for (String name : parent.getNodes())
			if (name.startsWith(prefix))
				return parent.getNode(name);
		throw new WidgetNotFoundException("No node starting with '" + prefix + "' in " + parent.getNodes());
	}
}
