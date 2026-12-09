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

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotList;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Preferences > Web Favorites: add a favorite website (Name + URL dialog), edit it, remove it. Nothing is saved:
 * the Preferences dialog is always cancelled. Runs as a JUnit Plug-in Test (SwtBotTests.launch), in the
 * {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class WebFavoritesPreferenceTest extends AbstractSwtBotTest {
	private static final String NAME = "swtbot site";
	private static final String URL = "https://example.org/swtbot";

	@After
	public void cleanUp() {
		closeStrayDialogs();
	}

	private static int indexOfFavorite(SWTBotList list) {
		String[] items = list.getItems();
		for (int i = 0; i < items.length; i++)
			if (items[i].contains(NAME))
				return i;
		return -1;
	}

	@Test
	public void testAddEditAndRemoveAFavorite() {
		SWTBotShell prefs = openPreferencePage("Web Favorites");
		try {
			SWTBotList list = prefs.bot().list();
			assertEquals("the favorite does not exist yet", -1, indexOfFavorite(list));

			clickAsync(prefs.bot().button("New..."));
			SWTBotShell add = bot.shell("Add Favorite");
			add.activate();
			textAfter(add.bot().label("Name:").widget).setText(NAME);
			textAfter(add.bot().label("URL:").widget).setText(URL);
			add.bot().button("OK").click();
			bot.waitUntil(Conditions.shellCloses(add), 10000);
			for (int i = 0; i < 20 && indexOfFavorite(list) < 0; i++)
				bot.sleep(200);
			assertTrue("the favorite is listed", indexOfFavorite(list) >= 0);

			// Edit... shows its name and address
			list.select(indexOfFavorite(list));
			bot.sleep(200);
			assertTrue("Edit... is enabled for a favorite the user added", prefs.bot().button("Edit...").isEnabled());
			clickAsync(prefs.bot().button("Edit..."));
			SWTBotShell edit = bot.shell("Edit Favorite");
			edit.activate();
			assertEquals(NAME, textAfter(edit.bot().label("Name:").widget).getText());
			assertEquals(URL, textAfter(edit.bot().label("URL:").widget).getText());
			edit.bot().button("Cancel").click();
			bot.waitUntil(Conditions.shellCloses(edit), 10000);

			// Remove
			list.select(indexOfFavorite(list));
			bot.sleep(200);
			prefs.bot().button("Remove").click();
			for (int i = 0; i < 20 && indexOfFavorite(list) >= 0; i++)
				bot.sleep(200);
			assertFalse("the favorite was removed", indexOfFavorite(list) >= 0);
		} finally {
			if (prefs.isOpen())
				prefs.bot().button("Cancel").click();
		}
	}

	/** A favorite without an address is not added. */
	@Test
	public void testFavoriteWithoutUrlIsIgnored() {
		SWTBotShell prefs = openPreferencePage("Web Favorites");
		try {
			SWTBotList list = prefs.bot().list();
			int before = list.itemCount();
			clickAsync(prefs.bot().button("New..."));
			SWTBotShell add = bot.shell("Add Favorite");
			add.activate();
			textAfter(add.bot().label("Name:").widget).setText(NAME);
			add.bot().button("OK").click();
			bot.waitUntil(Conditions.shellCloses(add), 10000);
			bot.sleep(500);
			assertEquals("nothing was added", before, list.itemCount());
		} finally {
			if (prefs.isOpen())
				prefs.bot().button("Cancel").click();
		}
	}
}
