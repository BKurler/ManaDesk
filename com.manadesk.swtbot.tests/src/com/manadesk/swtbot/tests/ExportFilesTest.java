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
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCombo;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.ui.dnd.CopySupport;

/**
 * The Export wizard goes all the way: for every export type the file is written (in a temporary folder, never in
 * the user's home) and is not empty. Runs as a JUnit Plug-in Test (SwtBotTests.launch), in the
 * {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class ExportFilesTest extends AbstractSwtBotTest {
	private static final String DECK_TEXT = "2 Grixis Sojourners\n1 Jund Hackblade\n4 Swamp\n";
	private File outDir;

	@Before
	public void importDeck() throws IOException {
		outDir = Files.createTempDirectory("manadesk-export-test").toFile();
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("exportDeck");
	}

	@After
	public void cleanUp() {
		removeAllDecks();
		File[] files = outDir.listFiles();
		if (files != null)
			for (File f : files)
				f.delete();
		outDir.delete();
	}

	/** The text field holding the output file path: the one after the "Select output file" label. */
	private SWTBotText fileField(SWTBotShell wizard) {
		return textAfter(wizard.bot().label("Select output file").widget);
	}

	/** Exports the deck as every type offered; returns the types for which no file was written. */
	@Test
	public void testEveryExportTypeWritesAFile() throws IOException {
		SWTBotShell wizard = openFromNavigatorMenu(navigatorNode("Decks", "exportDeck"), "Export...", "Export");
		List<String> problems = new ArrayList<>();
		try {
			SWTBotCombo types = wizard.bot().comboBoxWithLabel("Export Type:");
			List<String> labels = Arrays.asList(types.items());
			for (String label : labels) {
				if (!wizard.isOpen())
					break;
				types.setSelection(label);
				bot.sleep(300);
				// never launch an external program from a test
				SWTBotCheckBox open = wizard.bot().checkBox("Automatically open the generated file(s)");
				if (open.isChecked())
					open.click();
				SWTBotText field = fileField(wizard);
				String proposed = new File(field.getText()).getName();
				File target = new File(outDir, proposed);
				field.setText(target.getAbsolutePath());
				bot.sleep(200);
				if (!wizard.bot().button("Finish").isEnabled()) {
					problems.add(label + ": Finish is disabled");
					continue;
				}
				wizard.bot().button("Finish").click();
				// the wizard closes once the export is done: reopen it for the next type
				try {
					waitWizardClosed(wizard, 15000);
				} catch (AssertionError e) {
					problems.add(label + ": " + e.getMessage());
					closeStrayDialogs();
				}
				if (!target.isFile() || target.length() == 0)
					problems.add(label + ": no file or an empty file (" + target.getName() + ")");
				String error = errorDialogOpen();
				if (error != null)
					problems.add(label + ": error dialog " + error);
				wizard = openFromNavigatorMenu(navigatorNode("Decks", "exportDeck"), "Export...", "Export");
				types = wizard.bot().comboBoxWithLabel("Export Type:");
			}
		} finally {
			if (wizard.isOpen())
				wizard.bot().button("Cancel").click();
		}
		assertEquals("export types that did not produce a file: " + problems, 0, problems.size());
		assertTrue("files were written", outDir.list().length > 0);
	}
}
