/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTableItem;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;
import com.reflexit.magiccards.ui.views.MagicDbView;
import com.reflexit.magiccards.ui.views.Presentation;
import com.reflexit.magiccards.ui.views.nav.CardsNavigatorView;

import static org.junit.Assert.assertEquals;

@RunWith(SWTBotJunit4ClassRunner.class)
public class RenameDeck extends AbstractSwtBotTest {
	@Test
	public void testRenameDeck() throws Exception {
		// create a deck
		createDeck("bbb");
		// drag a drop card in the new deck

		SWTBotView dbView = bot.viewById(MagicDbView.ID);
		SWTBotTableItem row = selectFirstRowInViewT(dbView);
		SWTBotPreferences.KEYBOARD_LAYOUT = "EN_US";
		String name = itemText(row, "Name");
		String type = itemText(row, "Type");
		runCommand(CMD_INCREASE_COUNT);
		// new DndUtil(bot.getDisplay()).dragAndDrop(row, deckView);
		bot.sleep(200);
		SWTBotMagicView deckView = bot.deck();
		deckView.switchPresentation(Presentation.TREE);
		assertEquals(name, treeCell(getFirstRowInViewTree(deckView), "Name"));
		String ntype = treeCell(getFirstRowInViewTree(deckView), "Type");
		assertEquals(type, ntype);
		// rename
		SWTBotView navView = bot.viewById(CardsNavigatorView.ID);
		navView.setFocus();
		SWTBotTree tree = navView.bot().tree();
		tree.getTreeItem("My Cards").expand();
		SWTBotTreeItem decks = tree.getTreeItem("My Cards").getNode("Decks");
		decks.expand();
		decks.getNode("bbb (Active)").select();
		// F2 is a real OS key event (needs the keyboard focus): run the rename command it triggers
		runCommandAsync("org.eclipse.ui.edit.rename");
		SWTBotShell sshell = bot.shell("Rename");
		sshell.activate();
		bot.text().setText("ccc");
		bot.button("OK").click();
		bot.waitUntil(Conditions.shellCloses(sshell), 1000);
		decks.getNode("ccc (Active)").select();
		deckView = bot.deck();
		deckView.switchPresentation(Presentation.TREE);
		assertEquals(name, treeCell(getFirstRowInViewTree(deckView), "Name"));
		assertEquals(type, treeCell(getFirstRowInViewTree(deckView), "Type"));
	}
}