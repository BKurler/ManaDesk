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

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.exceptions.WidgetNotFoundException;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.ui.dnd.CopySupport;

/**
 * The Delete command of the Cards Navigator (the removal confirmation: refusing keeps the deck, accepting
 * removes it) and the Backup command. Runs as a JUnit Plug-in Test (SwtBotTests.launch), in the
 * {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class DeleteAndBackupTest extends AbstractSwtBotTest {
	private static final String DECK_TEXT = "2 Grixis Sojourners\n1 Jund Hackblade\n";

	@Before
	public void importDeck() {
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("delDeck");
	}

	@After
	public void cleanUp() {
		closeStrayDialogs();
		removeAllDecks();
	}

	private static CardCollection deck() {
		return DataManager.getInstance().getModelRoot().findCardCollectionById("delDeck");
	}

	/** Clicks the first of these buttons that the dialog has (a question: No / Yes; a warning: Cancel / Delete). */
	private static void click(SWTBotShell dialog, String... labels) {
		for (String label : labels) {
			try {
				dialog.bot().button(label).click();
				return;
			} catch (WidgetNotFoundException e) {
				// the other kind of dialog
			}
		}
		throw new AssertionError("none of the buttons " + java.util.Arrays.toString(labels) + " in the dialog");
	}

	private SWTBotShell askToDelete() {
		SWTBotTreeItem node = navigatorNode("Decks", "delDeck");
		node.select();
		runCommandAsync("org.eclipse.ui.edit.delete");
		SWTBotShell dialog = bot.shell("Removal Confirmation");
		dialog.activate();
		return dialog;
	}

	/** Refusing the confirmation keeps the deck. */
	@Test
	public void testDeleteRefusedKeepsTheDeck() {
		assertNotNull(deck());
		SWTBotShell dialog = askToDelete();
		click(dialog, "No", "Cancel");
		bot.waitUntil(Conditions.shellCloses(dialog), 5000);
		assertNotNull("the deck is still there", deck());
	}

	/** Accepting it removes the deck. */
	@Test
	public void testDeleteAcceptedRemovesTheDeck() {
		assertNotNull(deck());
		SWTBotShell dialog = askToDelete();
		click(dialog, "Yes", "Delete");
		bot.waitUntil(Conditions.shellCloses(dialog), 10000);
		for (int i = 0; i < 20 && deck() != null; i++)
			bot.sleep(250);
		assertNull("the deck was removed", deck());
	}

	/** Backup zips the workspace in the background, then says where the backup was saved. */
	@Test
	public void testBackupReportsItsFile() {
		runCommandAsync("com.manadesk.command.backup");
		SWTBotShell info = waitForDialogWithButton("OK", 120000);
		info.bot().button("OK").click();
		bot.waitUntil(Conditions.shellCloses(info), 5000);
	}
}
