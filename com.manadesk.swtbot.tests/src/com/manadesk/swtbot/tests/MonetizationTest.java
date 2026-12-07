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

import java.util.ArrayList;
import java.util.List;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotToolbarButton;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCombo;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.ui.dnd.CopySupport;

/**
 * The monetization plug-in: Help &gt; Support ManaDesk... and the Buyer view (sources tree, options and store
 * list). Links are never clicked: they open the web browser. Runs as a JUnit Plug-in Test (SwtBotTests.launch),
 * in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class MonetizationTest extends AbstractSwtBotTest {
	private static final String DECK_TEXT = "2 Grixis Sojourners\n1 Jund Hackblade\n";
	private static final String DECK = "buyerDeck";

	@Before
	public void importDeck() {
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard(DECK);
	}

	@After
	public void cleanUp() {
		removeAllDecks();
	}

	@Test
	public void testSupportDialogOpensAndCloses() {
		menuItem("Help", "Support ManaDesk...").click();
		SWTBotShell dialog = waitForDialogWithButton("Close", 10000);
		dialog.activate();
		dialog.bot().button("Close").click();
		bot.sleep(300);
		assertFalse("Close closes the Support dialog", dialog.isOpen());
		assertEquals("no error dialog", null, errorDialogOpen());
	}

	@Test
	public void testBuyerViewOptionsAndSources() {
		SWTBotView buyer = bot.viewByTitle("Buyer");
		buyer.show();
		bot.sleep(500);
		SWTBotTree sources = buyer.bot().tree();
		SWTBotTreeItem deck = findItem(sources.getAllItems(), DECK);
		assertTrue("the deck '" + DECK + "' is a source of the Buyer: " + names(sources.getAllItems()), deck != null);
		deck.check();
		bot.sleep(500);
		assertEquals("no error dialog after choosing a deck", null, errorDialogOpen());
		// "Combine foil and non-foil" only works with Exact Match (a toolbar toggle), as do the store lists
		for (SWTBotToolbarButton button : buyer.getToolbarButtons()) {
			String tip = button.getToolTipText();
			if (tip != null && tip.contains("exact printing")) {
				button.click();
				bot.sleep(500);
			}
		}
		// every option can be switched, in both directions
		for (String option : new String[] { "Combine foil and non-foil in one list" }) {
			SWTBotCheckBox box = buyer.bot().checkBox(option);
			boolean before = box.isChecked();
			box.click();
			bot.sleep(300);
			assertEquals("'" + option + "' toggled", !before, box.isChecked());
			box.click();
			bot.sleep(300);
			assertEquals("no error dialog after '" + option + "'", null, errorDialogOpen());
		}
		// every store of the "Copy the list for:" combo gives a list without an error
		SWTBotCombo stores = buyer.bot().comboBox();
		String[] items = stores.items();
		assertTrue("the store combo has stores", items.length > 0);
		for (int i = 0; i < items.length; i++) {
			stores.setSelection(i);
			bot.sleep(300);
			assertEquals("no error dialog for the store '" + items[i] + "'", null, errorDialogOpen());
		}
		deck.uncheck();
		bot.sleep(300);
		assertEquals("no error dialog after clearing the deck", null, errorDialogOpen());
	}

	private static SWTBotTreeItem findItem(SWTBotTreeItem[] items, String name) {
		for (SWTBotTreeItem item : items) {
			if (item.getText().startsWith(name))
				return item;
			item.expand();
			SWTBotTreeItem found = findItem(item.getItems(), name);
			if (found != null)
				return found;
		}
		return null;
	}

	private static List<String> names(SWTBotTreeItem[] items) {
		List<String> names = new ArrayList<String>();
		for (SWTBotTreeItem item : items)
			names.add(item.getText());
		return names;
	}
}
