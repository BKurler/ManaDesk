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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.nav.CardElement;

/**
 * "Move to..." of the Cards Navigator (the folder picker, {@code LocationPickerDialog} in its "folders only"
 * mode): a deck moves into a folder, cancelling keeps it, a folder cannot move into itself. Runs as a JUnit
 * Plug-in Test (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class NavigatorMoveToTest extends AbstractSwtBotTest {
	private static final String ELLIPSIS = "…";
	private static final String FOLDER = "swtbotMoveFolder";
	private static final String DECK = "mvDeck";

	@Before
	public void prepare() {
		removeAllDecks();
		removeFolder();
		SWTBotShell wizard = openFromNavigatorMenu(navigatorNode("Decks"), "New Folder" + ELLIPSIS, "New");
		wizard.bot().textWithLabel("Name:").setText(FOLDER);
		wizard.bot().button("Finish").click();
		bot.waitUntil(Conditions.shellCloses(wizard), 5000);
		createDeck(DECK);
	}

	@After
	public void cleanUp() {
		closeStrayDialogs();
		removeAllDecks();
		removeFolder();
	}

	private static void removeFolder() {
		CardElement folder = DataManager.getInstance().getModelRoot().getDeckContainer().findElement(FOLDER);
		if (folder == null)
			folder = DataManager.getInstance().getModelRoot().getDeckContainer().findElement(FOLDER + ".xml");
		if (folder != null)
			folder.remove();
	}

	/** Depth-first search of a node by its label, expanding the branches on the way. */
	private static SWTBotTreeItem find(SWTBotTreeItem item, String name, int depth) {
		if (item.getText().startsWith(name))
			return item;
		if (depth == 0)
			return null;
		item.expand();
		for (SWTBotTreeItem child : item.getItems()) {
			SWTBotTreeItem found = find(child, name, depth - 1);
			if (found != null)
				return found;
		}
		return null;
	}

	private static SWTBotTreeItem findInPicker(SWTBotShell picker, String name) {
		for (SWTBotTreeItem top : picker.bot().tree().getAllItems()) {
			SWTBotTreeItem found = find(top, name, 4);
			if (found != null)
				return found;
		}
		return null;
	}

	private boolean folderContainsDeck() {
		return navigatorNode("Decks", FOLDER).getNodes().toString().contains(DECK);
	}

	/** The picker offers the folders; choosing one moves the deck there. */
	@Test
	public void testMoveDeckIntoFolder() {
		assertFalse("the deck is not in the folder yet", folderContainsDeck());
		SWTBotShell picker = openFromNavigatorMenu(navigatorNode("Decks", DECK), "Move to" + ELLIPSIS, "Select a folder");
		SWTBotTreeItem folder = findInPicker(picker, FOLDER);
		assertNotNull("the folder is offered by the picker", folder);
		folder.select();
		picker.bot().button("OK").click();
		bot.waitUntil(Conditions.shellCloses(picker), 10000);
		for (int i = 0; i < 20 && !folderContainsDeck(); i++)
			bot.sleep(250);
		assertTrue("the deck is now in the folder", folderContainsDeck());
	}

	/** Cancel leaves the deck where it was. */
	@Test
	public void testMoveCancelled() {
		SWTBotShell picker = openFromNavigatorMenu(navigatorNode("Decks", DECK), "Move to" + ELLIPSIS, "Select a folder");
		SWTBotTreeItem folder = findInPicker(picker, FOLDER);
		assertNotNull(folder);
		folder.select();
		picker.bot().button("Cancel").click();
		bot.waitUntil(Conditions.shellCloses(picker), 10000);
		assertFalse("the deck did not move", folderContainsDeck());
	}

	/** A folder cannot be moved into itself: an error says so and nothing changes. */
	@Test
	public void testFolderCannotMoveIntoItself() {
		SWTBotShell picker = openFromNavigatorMenu(navigatorNode("Decks", FOLDER), "Move to" + ELLIPSIS, "Select a folder");
		SWTBotTreeItem folder = findInPicker(picker, FOLDER);
		assertNotNull("the folder is offered by the picker", folder);
		folder.select();
		picker.bot().button("OK").click();
		SWTBotShell error = bot.shell("Cannot Move");
		error.activate();
		error.bot().button("OK").click();
		bot.waitUntil(Conditions.shellCloses(error), 5000);
		assertTrue("the folder is still under Decks", navigatorNode("Decks").getNodes().contains(FOLDER));
	}
}
