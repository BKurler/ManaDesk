/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotMenu;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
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
import com.reflexit.magiccards.ui.dnd.CopySupport;

/**
 * Add, Copy, Move and Split &amp; move of cards between two decks, from the right-click menus. Runs as a JUnit
 * Plug-in Test (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class MoveCopySplitTest extends AbstractSwtBotTest {
	private static final String DECK_TEXT = "2 Grixis Sojourners\n1 Jund Hackblade\n";
	private static final String CARD = "Grixis Sojourners"; // 2 copies in the source deck

	private CardCollection from;
	private CardCollection to;

	@Before
	public void twoDecks() {
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("moveFrom"); // 2 + 1 cards
		createDeck("moveTo"); // empty, and the active deck
		from = DataManager.getInstance().getModelRoot().findCardCollectionById("moveFrom");
		to = DataManager.getInstance().getModelRoot().findCardCollectionById("moveTo");
		assertNotNull(from);
		assertNotNull(to);
	}

	@After
	public void cleanUp() {
		removeAllDecks();
	}

	private static int countOf(CardCollection deck, String name) {
		int total = 0;
		for (IMagicCard card : deck.getStore())
			if (card instanceof MagicCardPhysical && name.equals(card.getName()))
				total += ((MagicCardPhysical) card).getCount();
		return total;
	}

	/** The label of a deck in the "Move to" / "Copy to" menus, as the view builds it. */
	/** Clicks the entry of {@code to}; the last used destination of the menu carries a " (last used)" suffix. */
	private static void clickDestination(SWTBotMenu menu, CardCollection to) {
		String label = menuLabel(to);
		for (String item : menu.menuItems()) {
			if (item.equals(label) || item.equals(label + " (last used)")) {
				menu.menu(item).click();
				return;
			}
		}
		menu.menu(label).click(); // not found: fails with the usual message
	}

	private static String menuLabel(CardCollection deck) {
		boolean active = DataManager.getCardHandler().getActiveStore() == deck.getStore();
		String tags = deck.isVirtual() ? " (virtual)" : "";
		return "Deck - " + deck.getName() + (active ? " (Active)" : "") + tags;
	}

	/** The row of the table holding the card with this name; selected. */
	private static SWTBotTableItem rowOf(SWTBotTable table, String name) {
		for (int r = 0; r < table.rowCount(); r++)
			if (name.equals(cellByHeader(table, r, "Name"))) {
				table.select(r);
				return table.getTableItem(r);
			}
		throw new AssertionError("no row '" + name + "' in the deck");
	}

	@Test
	public void testAddFromTheCardDatabase() {
		SWTBotMagicView db = bot.db();
		SWTBotTableItem row = selectFirstRowInViewT(db);
		String name = itemText(row, "Name");
		assertEquals(0, countOf(to, name));
		clickDestination(row.contextMenu("Add to"), to);
		bot.sleep(500);
		assertEquals("the card was added to the deck", 1, countOf(to, name));
	}

	@Test
	public void testCopyToAnotherDeck() {
		SWTBotMagicView deckView = bot.deck("moveFrom");
		deckView.show();
		SWTBotTableItem row = rowOf(deckView.bot().table(), CARD);
		clickDestination(row.contextMenu("Copy to"), to);
		bot.sleep(500);
		assertEquals("the source keeps its copies", 2, countOf(from, CARD));
		assertEquals("the destination has them", 2, countOf(to, CARD));
	}

	@Test
	public void testMoveToAnotherDeck() {
		SWTBotMagicView deckView = bot.deck("moveFrom");
		deckView.show();
		SWTBotTableItem row = rowOf(deckView.bot().table(), CARD);
		clickDestination(row.contextMenu("Move to"), to);
		bot.sleep(500);
		assertEquals("gone from the source", 0, countOf(from, CARD));
		assertEquals("in the destination", 2, countOf(to, CARD));
	}

	@Test
	public void testSplitAndMove() {
		SWTBotMagicView deckView = bot.deck("moveFrom");
		deckView.show();
		SWTBotTableItem row = rowOf(deckView.bot().table(), CARD);
		clickDestination(row.contextMenu("Split & move to"), to);
		SWTBotShell dialog = bot.shell("Split & Move");
		dialog.activate();
		dialog.bot().radio("Move 1").click();
		dialog.bot().button("OK").click();
		bot.waitUntil(Conditions.shellCloses(dialog), 5000);
		assertEquals("one copy stays", 1, countOf(from, CARD));
		assertEquals("one copy moved", 1, countOf(to, CARD));
	}
}
