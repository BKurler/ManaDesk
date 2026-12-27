/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - Configure..., hardcoded formats opened read only, no more Preview button
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.Arrays;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCombo;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotList;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.core.exports.ExporterSettings;
import com.reflexit.magiccards.core.exports.ImportExportFactory;
import com.reflexit.magiccards.core.exports.ReportType;

/**
 * Window > Preferences > Card Export: the user defines his own export format (New..., Configure..., Remove) with the
 * Exporter editor dialog, its live preview and its validation. Runs as a JUnit Plug-in Test (SwtBotTests.launch),
 * in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class ExporterEditorTest extends AbstractSwtBotTest {
	private static final String NAME = "swtbotFormat";

	@After
	public void cleanUp() {
		closeStrayDialogs();
		// a format saved by a failed test must not stay in the user-visible exporters
		ReportType type = ImportExportFactory.getByLabel(NAME);
		if (type != null && type.isCustom()) {
			try {
				type.delete();
			} catch (IOException e) {
				trace("cannot delete the test exporter: " + e);
			}
		}
	}

	private SWTBotShell newExporterDialog(SWTBotShell prefs) {
		clickAsync(prefs.bot().button("New..."));
		SWTBotShell dialog = bot.shell("New Exporter");
		dialog.activate();
		return dialog;
	}

	private static SWTBotText nameField(SWTBotShell dialog, String label) {
		return textAfterLabel(dialog, label);
	}

	private static SWTBotText textAfterLabel(SWTBotShell dialog, String label) {
		return dialog.bot().textWithLabel(label);
	}

	/** New... defines a format: the preview follows, OK adds it to the list; Configure... opens it; Remove deletes it. */
	@Test
	public void testCreateEditAndRemoveAnExporter() {
		SWTBotShell prefs = openPreferencePage("Card Export");
		try {
			SWTBotList list = prefs.bot().list();
			assertFalse("the format does not exist yet", Arrays.asList(list.getItems()).contains(NAME));

			SWTBotShell dialog = newExporterDialog(prefs);
			nameField(dialog, "Name").setText(NAME);
			// every method of formatting (Java format, printf, separated fields...) shows a preview
			SWTBotCombo method = dialog.bot().comboBox();
			for (String item : method.items()) {
				method.setSelection(item);
				bot.sleep(200);
				String preview = dialog.bot().textInGroup("Preview").getText();
				// a new format has no fields yet, so "Error: ..." is a legitimate preview: only the refresh is checked
				assertNotNull("a preview for the method '" + item + "'", preview);
			}
			dialog.bot().button("OK").click();
			bot.waitUntil(Conditions.shellCloses(dialog), 10000);

			assertTrue("the new format is listed: " + Arrays.asList(list.getItems()),
					Arrays.asList(list.getItems()).contains(NAME));

			// Configure... on a custom format opens the editor with its name
			list.select(NAME);
			bot.sleep(200);
			clickAsync(prefs.bot().button("Configure..."));
			SWTBotShell edit = bot.shell("Configure Exporter");
			edit.activate();
			assertEquals(NAME, nameField(edit, "Name").getText());
			edit.bot().button("Cancel").click();
			bot.waitUntil(Conditions.shellCloses(edit), 10000);

			// Remove deletes it
			list.select(NAME);
			bot.sleep(200);
			prefs.bot().button("Remove").click();
			for (int i = 0; i < 20 && Arrays.asList(list.getItems()).contains(NAME); i++)
				bot.sleep(200);
			assertFalse("the format was removed", Arrays.asList(list.getItems()).contains(NAME));
		} finally {
			if (prefs.isOpen())
				prefs.bot().button("Cancel").click();
		}
	}

	/** A name already used, or an empty file extension, keeps the dialog open with an error message. */
	@Test
	public void testExporterValidation() {
		SWTBotShell prefs = openPreferencePage("Card Export");
		try {
			SWTBotShell dialog = newExporterDialog(prefs);
			String existing = ImportExportFactory.getExportTypes().iterator().next().getLabel();
			nameField(dialog, "Name").setText(existing);
			bot.sleep(200);
			dialog.bot().button("OK").click();
			bot.sleep(500);
			assertTrue("the dialog stays open for a name that already exists ('" + existing + "')", dialog.isOpen());

			nameField(dialog, "Name").setText(NAME);
			nameField(dialog, "File Extension").setText("");
			bot.sleep(200);
			dialog.bot().button("OK").click();
			bot.sleep(500);
			assertTrue("the dialog stays open for an empty file extension", dialog.isOpen());
			assertEquals("nothing was saved", null, ImportExportFactory.getByLabel(NAME));
			dialog.bot().button("Cancel").click();
			bot.waitUntil(Conditions.shellCloses(dialog), 10000);
		} finally {
			if (prefs.isOpen())
				prefs.bot().button("Cancel").click();
		}
	}

	/** A hardcoded format is shown read only and cannot be removed. */
	@Test
	public void testBuiltInExporterIsProtected() {
		SWTBotShell prefs = openPreferencePage("Card Export");
		try {
			SWTBotList list = prefs.bot().list();
			String builtIn = null;
			for (ReportType type : ImportExportFactory.getExportTypes())
				if (!type.isCustom() && builtIn == null)
					builtIn = ExporterSettings.listLabel(type);
			list.select(builtIn);
			bot.sleep(300);
			assertTrue("Configure... is enabled for '" + builtIn + "'", prefs.bot().button("Configure...").isEnabled());
			assertFalse("Remove is disabled for '" + builtIn + "'", prefs.bot().button("Remove").isEnabled());
			assertTrue("an example of the output is shown", prefs.bot().textInGroup("Example").getText().length() > 0);

			clickAsync(prefs.bot().button("Configure..."));
			SWTBotShell dialog = bot.shell("Configure Exporter");
			dialog.activate();
			assertFalse("the settings cannot be changed", dialog.bot().comboBox().isEnabled());
			dialog.bot().button("Cancel").click();
			bot.waitUntil(Conditions.shellCloses(dialog), 10000);
		} finally {
			if (prefs.isOpen())
				prefs.bot().button("Cancel").click();
		}
	}
}
