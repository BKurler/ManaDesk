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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.ui.dnd.CopySupport;
import com.reflexit.magiccards.ui.views.nav.CardsNavigatorView;

/**
 * The options of the Export wizard: the check boxes (header row, sideboard, extra, combine, append) with the live
 * preview, writing over or appending to an existing file, and exporting several decks into one file. Files are
 * written in a temporary folder only. Runs as a JUnit Plug-in Test (SwtBotTests.launch), in the
 * {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class ExportOptionsTest extends AbstractSwtBotTest {
	private static final String[] OPTIONS = { "Generate header row", "Include sideboard", "Include extra",
			"Combine in one file", "Append to the existing file" };
	private File outDir;

	@Before
	public void importDecks() throws IOException {
		outDir = Files.createTempDirectory("manadesk-export-options").toFile();
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet("2 Grixis Sojourners\n4 Swamp\n")));
		importDeckFromClipboard("optDeckA");
		syncExec(() -> CopySupport.runCopy(withSet("1 Jund Hackblade\n3 Forest\n")));
		importDeckFromClipboard("optDeckB");
	}

	@After
	public void cleanUp() {
		closeStrayDialogs();
		removeAllDecks();
		File[] files = outDir.listFiles();
		if (files != null)
			for (File f : files)
				f.delete();
		outDir.delete();
	}

	private SWTBotShell openExport(String... decks) {
		SWTBotView nav = bot.viewById(CardsNavigatorView.ID);
		SWTBotTreeItem first = navigatorNode("Decks", decks[0]);
		if (decks.length == 1)
			return openFromNavigatorMenu(first, "Export...", "Export");
		SWTBotTree tree = nav.bot().tree();
		SWTBotTreeItem[] items = new SWTBotTreeItem[decks.length];
		for (int i = 0; i < decks.length; i++)
			items[i] = navigatorNode("Decks", decks[i]);
		tree.select(items);
		tree.contextMenu("Export...").click();
		SWTBotShell shell = bot.shell("Export");
		shell.activate();
		return shell;
	}

	private SWTBotText fileField(SWTBotShell wizard) {
		return textAfter(wizard.bot().label("Select output file").widget);
	}

	private String preview(SWTBotShell wizard) {
		return wizard.bot().textInGroup("Preview").getText();
	}

	private void noExternalProgram(SWTBotShell wizard) {
		SWTBotCheckBox open = wizard.bot().checkBox("Automatically open the generated file(s)");
		if (open.isChecked())
			open.click();
	}

	/** Finish, answering "Yes" when the wizard asks to replace an existing file. */
	private void finish(SWTBotShell wizard) {
		wizard.bot().button("Finish").click();
		long end = System.currentTimeMillis() + 15000;
		while (wizard.isOpen() && System.currentTimeMillis() < end) {
			for (SWTBotShell sh : bot.shells()) {
				if (sh.isOpen() && "Question".equals(sh.getText())) {
					sh.activate();
					sh.bot().button("Yes").click();
				}
			}
			bot.sleep(200);
		}
		assertTrue("the wizard closed after Finish", !wizard.isOpen());
	}

	private static String read(File f) throws IOException {
		return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
	}

	/** Every option can be switched on and off; the preview follows and no error comes out of it. */
	@Test
	public void testOptionsAndPreview() {
		SWTBotShell wizard = openExport("optDeckA");
		try {
			SWTBotCheckBox header = wizard.bot().checkBox("Generate header row");
			if (!header.isChecked())
				header.click();
			bot.sleep(300);
			String withHeader = preview(wizard);
			assertNotNull(withHeader);
			assertTrue("the preview lists the deck: " + withHeader, withHeader.contains("Grixis Sojourners"));
			header.click();
			bot.sleep(300);
			String withoutHeader = preview(wizard);
			assertTrue("the header row is gone from the preview", withoutHeader.length() < withHeader.length());
			for (String label : OPTIONS) {
				SWTBotCheckBox box = wizard.bot().checkBox(label);
				if (!box.isEnabled())
					continue;
				box.click();
				bot.sleep(200);
				box.click();
				bot.sleep(200);
				assertNull("no error dialog switching '" + label + "'", errorDialogOpen());
			}
			assertTrue("Finish still depends on the file name", wizard.bot().button("Cancel").isEnabled());
		} finally {
			if (wizard.isOpen())
				wizard.bot().button("Cancel").click();
		}
	}

	/** Exporting twice to the same file replaces it; with "Append" the second export is added to the first. */
	@Test
	public void testOverwriteThenAppend() throws IOException {
		File target = new File(outDir, "optExport.csv");
		SWTBotShell wizard = openExport("optDeckA");
		noExternalProgram(wizard);
		fileField(wizard).setText(target.getAbsolutePath());
		bot.sleep(200);
		finish(wizard);
		assertTrue("the file was written", target.isFile() && target.length() > 0);
		long first = target.length();

		// again, without Append: replaced, the same size
		wizard = openExport("optDeckA");
		noExternalProgram(wizard);
		fileField(wizard).setText(target.getAbsolutePath());
		bot.sleep(200);
		SWTBotCheckBox append = wizard.bot().checkBox("Append to the existing file");
		if (append.isChecked())
			append.click();
		finish(wizard);
		assertEquals("replacing the file keeps its size", first, target.length());

		// a third time with Append: the file grows
		wizard = openExport("optDeckA");
		noExternalProgram(wizard);
		fileField(wizard).setText(target.getAbsolutePath());
		bot.sleep(200);
		append = wizard.bot().checkBox("Append to the existing file");
		if (append.isEnabled() && !append.isChecked())
			append.click();
		finish(wizard);
		assertTrue("appending makes the file bigger (" + first + " -> " + target.length() + ")",
				target.length() > first);
	}

	/** Two decks selected in the navigator go into one file when "Combine in one file" is checked. */
	@Test
	public void testSeveralDecksInOneFile() throws IOException {
		File target = new File(outDir, "optCombined.csv");
		SWTBotShell wizard = openExport("optDeckA", "optDeckB");
		try {
			noExternalProgram(wizard);
			SWTBotCheckBox combine = wizard.bot().checkBox("Combine in one file");
			if (!combine.isChecked())
				combine.click();
			fileField(wizard).setText(target.getAbsolutePath());
			bot.sleep(300);
			String text = preview(wizard);
			assertNotNull(text);
			finish(wizard);
		} finally {
			if (wizard.isOpen())
				wizard.bot().button("Cancel").click();
		}
		assertTrue("the combined file was written", target.isFile());
		String content = read(target);
		assertTrue("deck A is in the file: " + content, content.contains("Grixis Sojourners"));
		assertTrue("deck B is in the file: " + content, content.contains("Jund Hackblade"));
	}
}
