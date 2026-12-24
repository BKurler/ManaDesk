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
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.CollectionType;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.nav.CollectionsContainer;
import com.reflexit.magiccards.core.model.nav.ModelRoot;
import com.reflexit.magiccards.ui.dnd.CopySupport;

/**
 * The wizards and dialogs of the Cards Navigator: New Collection (every type), New Folder, Edit Deck
 * Properties (sideboard / extra list) and Export. Runs as a JUnit Plug-in Test (SwtBotTests.launch), in the
 * {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class NavigatorWizardsTest extends AbstractSwtBotTest {
	private static final String ELLIPSIS = "\u2026";
	private static final String DECK_TEXT = "2 Grixis Sojourners\n2 Jund Hackblade\n10 Swamp\n";

	private final List<String> collections = new ArrayList<String>();
	private final List<File> files = new ArrayList<File>();

	@Before
	public void cleanDecks() {
		removeAllDecks();
	}

	@After
	public void cleanUp() {
		removeAllDecks();
		ModelRoot root = DataManager.getInstance().getModelRoot();
		for (String id : collections) {
			CardCollection c = root.findCardCollectionById(id);
			if (c != null)
				c.remove();
		}
		collections.clear();
		for (File f : files)
			f.delete();
		files.clear();
	}

	private static ModelRoot root() {
		return DataManager.getInstance().getModelRoot();
	}

	/** Every collection type has its own flags: Wishlist/To Print is virtual and cannot be Unsorted. */
	@Test
	public void testNewCollectionOfEachType() {
		for (CollectionType type : CollectionType.values()) {
			String name = "swtbotCol" + type.ordinal();
			collections.add(name);
			SWTBotShell wizard = openFromNavigatorMenu(navigatorNode("Collections"), "New Collection" + ELLIPSIS,
					"New Collection");
			wizard.bot().textWithLabel("Name:").setText(name);
			wizard.bot().radio(type.getLabel()).click();
			SWTBotCheckBox unsorted = wizard.bot()
					.checkBox("Unsorted - keep the manual card order and do not merge identical cards");
			assertEquals("Unsorted is only offered for a collection that holds cards you own: " + type,
					!type.isVirtual(), unsorted.isEnabled());
			wizard.bot().button("Finish").click();
			bot.waitUntil(Conditions.shellCloses(wizard), 5000);
			CardCollection created = root().findCardCollectionById(name);
			assertNotNull("collection created: " + type, created);
			assertEquals("virtual flag of " + type, type.isVirtual(), created.isVirtual());
		}
	}

	/** A folder can be made in the Collections root. */
	@Test
	public void testNewFolder() {
		SWTBotShell wizard = openFromNavigatorMenu(navigatorNode("Collections"), "New Folder" + ELLIPSIS, "New");
		wizard.bot().textWithLabel("Name:").setText("swtbotFolder");
		wizard.bot().button("Finish").click();
		bot.waitUntil(Conditions.shellCloses(wizard), 5000);
		// the folder shows in the navigator
		assertTrue("the folder is listed under Collections: " + navigatorNode("Collections").getNodes(),
				navigatorNode("Collections").getNodes().contains("swtbotFolder"));
		CollectionsContainer top = root().getCollectionsContainer();
		CardElement folder = top.findElement("swtbotFolder");
		if (folder == null)
			folder = top.findElement("swtbotFolder.xml");
		assertNotNull("the folder is in the model", folder);
		assertTrue(folder instanceof CollectionsContainer);
		folder.remove();
	}

	/** Edit Properties on a deck can create its Sideboard and its Extra list. */
	@Test
	public void testEditDeckPropertiesCreatesSideboardAndExtra() {
		createDeck("propDeck");
		CardCollection deck = root().findCardCollectionById("propDeck");
		assertNotNull(deck);
		CollectionsContainer parent = (CollectionsContainer) deck.getParent();
		Location loc = deck.getLocation();
		assertFalse("no sideboard yet", parent.contains(loc.toSideboard()));
		assertFalse("no extra list yet", parent.contains(loc.toExtra()));

		SWTBotShell dialog = openFromNavigatorMenu(navigatorNode("Decks", "propDeck"), "Edit Properties...",
				"Edit Deck");
		dialog.bot().checkBox("Also create a Sideboard").click();
		dialog.bot().checkBox("Also create an Extra list (tokens, emblems, markers)").click();
		dialog.bot().button("OK").click();
		bot.waitUntil(Conditions.shellCloses(dialog), 5000);

		assertTrue("the sideboard was created", parent.contains(loc.toSideboard()));
		assertTrue("the extra list was created", parent.contains(loc.toExtra()));
	}

	/** Export a deck to a CSV file: the file holds the deck's cards. */
	@Test
	public void testExportDeckToCsv() throws IOException {
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("exportSrc");
		File out = new File(System.getProperty("java.io.tmpdir"), "manadesk-swtbot-export-" + System.nanoTime() + ".csv");
		files.add(out);

		SWTBotShell wizard = openFromNavigatorMenu(navigatorNode("Decks", "exportSrc"), "Export...", "Export");
		textAfter(wizard.bot().label("Select output file").widget).setText(out.getPath());
		SWTBotCheckBox open = wizard.bot().checkBox("Automatically open the generated file(s)");
		if (open.isChecked())
			open.click();
		wizard.bot().button("Finish").click();
		bot.waitUntil(Conditions.shellCloses(wizard), 10000);

		assertTrue("the file was written", out.exists());
		String text = new String(Files.readAllBytes(out.toPath()), StandardCharsets.UTF_8);
		assertTrue("the file lists a card of the deck: " + text, text.contains("Grixis Sojourners"));
		assertTrue("the file lists another card of the deck: " + text, text.contains("Swamp"));
	}
}
