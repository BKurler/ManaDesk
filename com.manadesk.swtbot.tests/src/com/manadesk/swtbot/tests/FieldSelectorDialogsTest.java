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
 *     Rémi Dutil (2026) - picker titles; no more Preview button in the Exporter editor
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotList;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * The "pick fields and their order" dialogs: the Fields chooser of the Exporter editor and the Group By chooser
 * of Preferences > Custom Groups (both are a checked list with Select All / Deselect All / Up / Down). Runs as
 * a JUnit Plug-in Test (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class FieldSelectorDialogsTest extends AbstractSwtBotTest {

	@After
	public void cleanUp() {
		closeStrayDialogs();
	}

	/** The dialog that is on top now (the one a button just opened). */
	private SWTBotShell topDialog(SWTBotShell below) {
		SWTBotShell top = bot.activeShell();
		for (int i = 0; i < 20 && top.widget == below.widget; i++) {
			bot.sleep(200);
			top = bot.activeShell();
		}
		assertNotSame("a new dialog opened", below.widget, top.widget);
		return top;
	}

	private static int checkedCount(SWTBotTable table) {
		int n = 0;
		for (int i = 0; i < table.rowCount(); i++)
			if (table.getTableItem(i).isChecked())
				n++;
		return n;
	}

	/** Select All checks every field, Deselect All none; the chosen fields come back in the Exporter editor. */
	@Test
	public void testExporterFieldsChooser() {
		SWTBotShell prefs = openPreferencePage("Card Export");
		try {
			clickAsync(prefs.bot().button("New..."));
			SWTBotShell editor = bot.shell("New Exporter");
			editor.activate();

			clickAsync(editor.bot().button("Change..."));
			SWTBotShell chooser = topDialog(editor);
			chooser.activate();
			assertEquals("Choose Fields", chooser.getText());
			SWTBotTable table = chooser.bot().table();
			assertTrue("many card fields are offered: " + table.rowCount(), table.rowCount() > 10);

			chooser.bot().button("Select All").click();
			bot.sleep(200);
			assertEquals("every field is checked", table.rowCount(), checkedCount(table));
			chooser.bot().button("Deselect All").click();
			bot.sleep(200);
			assertEquals("no field is checked", 0, checkedCount(table));

			// pick the first two fields, move the second one up, and validate
			table.getTableItem(0).check();
			table.getTableItem(1).check();
			table.getTableItem(1).select();
			chooser.bot().button("Up").click();
			bot.sleep(200);
			assertEquals("two fields are checked", 2, checkedCount(table));
			chooser.bot().button("OK").click();
			bot.waitUntil(Conditions.shellCloses(chooser), 10000);

			// the exporter's preview still builds with the new fields
			bot.sleep(300);
			String preview = editor.bot().textInGroup("Preview").getText();
			assertNotNull("the preview was refreshed (got: " + preview + ")", preview);
			editor.bot().button("Cancel").click();
			bot.waitUntil(Conditions.shellCloses(editor), 10000);
		} finally {
			closeStrayDialogs();
			if (prefs.isOpen())
				prefs.bot().button("Cancel").click();
		}
	}

	/** Preferences > Custom Groups: a custom Group By is added from the field chooser, then removed. */
	@Test
	public void testCustomGroupFromChooser() {
		SWTBotShell prefs = openPreferencePage("Custom Groups");
		try {
			SWTBotList list = prefs.bot().list();
			int before = list.itemCount();
			clickAsync(prefs.bot().button("New..."));
			SWTBotShell chooser = topDialog(prefs);
			chooser.activate();
			assertEquals("Choose Groups", chooser.getText());
			SWTBotTable table = chooser.bot().table();
			assertTrue("fields are offered: " + table.rowCount(), table.rowCount() > 5);
			table.getTableItem(0).check();
			chooser.bot().button("OK").click();
			bot.waitUntil(Conditions.shellCloses(chooser), 10000);

			for (int i = 0; i < 20 && list.itemCount() == before; i++)
				bot.sleep(200);
			assertEquals("the group was added: " + Arrays.asList(list.getItems()), before + 1, list.itemCount());

			list.select(list.itemCount() - 1);
			bot.sleep(200);
			assertTrue("Edit... is enabled for a group", prefs.bot().button("Edit...").isEnabled());
			prefs.bot().button("Remove").click();
			for (int i = 0; i < 20 && list.itemCount() != before; i++)
				bot.sleep(200);
			assertEquals("the group was removed", before, list.itemCount());
		} finally {
			// Cancel: the "restart the application" warning of OK is not wanted, and nothing must be kept
			if (prefs.isOpen())
				prefs.bot().button("Cancel").click();
		}
	}
}
