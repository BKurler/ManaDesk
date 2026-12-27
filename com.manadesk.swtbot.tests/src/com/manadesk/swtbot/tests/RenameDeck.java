/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - the Card Navigator has no "My Cards" level; a deck's label also holds its colors and tags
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
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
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
		SWTBotTreeItem decks = tree.getTreeItem("Decks");
		decks.expand();
		activeDeck(decks, "bbb").select();
		// F2 is a real OS key event (needs the keyboard focus): run the rename command it triggers
		runCommandAsync("org.eclipse.ui.edit.rename");
		SWTBotShell sshell = bot.shell("Rename");
		sshell.activate();
		bot.text().setText("ccc");
		bot.button("OK").click();
		bot.waitUntil(Conditions.shellCloses(sshell), 1000);
		activeDeck(decks, "ccc").select();
		deckView = bot.deck();
		deckView.switchPresentation(Presentation.TREE);
		assertEquals(name, treeCell(getFirstRowInViewTree(deckView), "Name"));
		assertEquals(type, treeCell(getFirstRowInViewTree(deckView), "Type"));
	}

	/**
	 * The node of the active deck of this name, waiting for the tree to show it. Between the name and
	 * "(Active)" the label also leaves room for the color symbols and may hold legality tags.
	 */
	private SWTBotTreeItem activeDeck(SWTBotTreeItem decks, String name) {
		String[] found = new String[1];
		bot.waitUntil(new DefaultCondition() {
			@Override
			public boolean test() {
				for (String node : decks.getNodes())
					if (node.startsWith(name) && node.endsWith("(Active)"))
						found[0] = node;
				return found[0] != null;
			}

			@Override
			public String getFailureMessage() {
				return "No active deck '" + name + "' in " + decks.getNodes();
			}
		});
		return decks.getNode(found[0]);
	}
}