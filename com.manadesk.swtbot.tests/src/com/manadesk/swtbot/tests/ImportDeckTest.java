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

import static org.junit.Assert.assertEquals;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;

import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;
import com.reflexit.magiccards.core.FileUtils;
import com.reflexit.magiccards.ui.dnd.CopySupport;
import com.reflexit.magiccards.ui.views.Presentation;

@RunWith(SWTBotJunit4ClassRunner.class)
public class ImportDeckTest extends AbstractSwtBotTest {
	private LinkedHashMap<String, Integer> deck = new LinkedHashMap<>();
	public @Rule TemporaryFolder folder = new TemporaryFolder();

	@Before
	public void deck() {
		deck.clear();
		add("Grixis Sojourners", 2);
		add("Jund Hackblade", 2);
		add("Firewild Borderpost", 1);
		add("Bant Sureblade", 1);
		add("Swamp", 10);
		add("Forest", 10);
		removeAllDecks();
	}

	private void add(String string, int count) {
		deck.put(string, count);
	}

	protected static String getImportData() {
		ImportDeckTest test = new ImportDeckTest();
		test.deck();
		String res = "";
		for (String string : test.deck.keySet()) {
			res += test.deck.get(string) + " " + string + "\n";
		}
		return res;
	}

	@Test
	public void testImportFromClipboard() {
		syncExec(() -> CopySupport.runCopy(withSet(getImportData())));
		importDeckFromClipboard("imported");
		SWTBotMagicView deckView = bot.deck("imported");
		deckView.switchPresentation(Presentation.TREE);
		assertEquals("Grixis Sojourners", treeCell(getFirstRowInViewTree(deckView), "Name"));
	}

	@Test
	public void testImportFromFile() throws IOException {
		File newFile = folder.newFile("im1.txt");
		FileUtils.saveString(withSet(getImportData()), newFile);
		importDeckFromFile("im1", newFile.getPath());
		SWTBotMagicView deckView = bot.deck("im1");
		deckView.switchPresentation(Presentation.TREE);
		assertEquals("Grixis Sojourners", treeCell(getFirstRowInViewTree(deckView), "Name"));
	}
}
