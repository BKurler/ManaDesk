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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCombo;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTableItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.CardCondition;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.ui.dnd.CopySupport;

/**
 * The Edit Card dialog (the Condition of a card of a deck) and the Export wizard's preview for every export
 * type. Runs as a JUnit Plug-in Test (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class EditCardAndExportTypesTest extends AbstractSwtBotTest {
	private static final String DECK_TEXT = "2 Grixis Sojourners\n1 Jund Hackblade\n4 Swamp\n";

	@Before
	public void importDeck() {
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("editDeck");
	}

	@After
	public void cleanUp() {
		removeAllDecks();
	}

	private static int countWithCondition(CardCollection deck, CardCondition condition) {
		int n = 0;
		for (IMagicCard card : deck.getStore())
			if (card instanceof MagicCardPhysical && ((MagicCardPhysical) card).getCondition() == condition)
				n++;
		return n;
	}

	/** Right-click a card, Edit Card..., set its Condition to Lightly Played. */
	@Test
	public void testEditCardCondition() {
		CardCollection deck = DataManager.getInstance().getModelRoot().findCardCollectionById("editDeck");
		assertNotNull(deck);
		assertEquals("no card is graded yet", 0, countWithCondition(deck, CardCondition.LIGHTLY_PLAYED));

		SWTBotView deckView = bot.viewByTitle("editDeck");
		deckView.show();
		deckView.bot().cTabItem("Cards").activate();
		SWTBotTableItem row = selectFirstRowInViewT(deckView);
		row.contextMenu("Edit Card...").click();

		SWTBotShell dialog = bot.shell("Edit Card Properties");
		dialog.activate();
		SWTBotCombo condition = dialog.bot().comboBoxWithLabel("Condition");
		condition.setSelection(CardCondition.LIGHTLY_PLAYED.getAbbr());
		dialog.bot().button("OK").click();
		bot.waitUntil(Conditions.shellCloses(dialog), 5000);

		assertEquals("one card is now Lightly Played", 1, countWithCondition(deck, CardCondition.LIGHTLY_PLAYED));
	}

	/** Every choice of the other fields of the Edit Card dialog (Finish, Proxy, Ownership) can be picked. */
	@Test
	public void testEditCardOtherFields() {
		SWTBotView deckView = bot.viewByTitle("editDeck");
		deckView.show();
		deckView.bot().cTabItem("Cards").activate();
		SWTBotTableItem row = selectFirstRowInViewT(deckView);
		row.contextMenu("Edit Card...").click();
		SWTBotShell dialog = bot.shell("Edit Card Properties");
		dialog.activate();
		try {
			for (String label : new String[] { "Finish", "Proxy", "Ownership" }) {
				SWTBotCombo combo = dialog.bot().comboBoxWithLabel(label);
				if (!combo.isEnabled()) {
					trace("the '" + label + "' combo is disabled for this card");
					continue;
				}
				for (String item : combo.items()) {
					combo.setSelection(item);
					bot.sleep(100);
					assertEquals("no error dialog choosing '" + item + "' for " + label, null, errorDialogOpen());
				}
			}
		} finally {
			if (dialog.isOpen())
				dialog.bot().button("Cancel").click(); // nothing is saved
		}
		assertEquals("no card was graded or changed", 0, countWithCondition(
				DataManager.getInstance().getModelRoot().findCardCollectionById("editDeck"), CardCondition.LIGHTLY_PLAYED));
	}

	/** Every export type builds its preview without an error. */
	@Test
	public void testEveryExportTypeHasAPreview() {
		SWTBotShell wizard = openFromNavigatorMenu(navigatorNode("Decks", "editDeck"), "Export...", "Export");
		try {
			SWTBotCombo types = wizard.bot().comboBoxWithLabel("Export Type:");
			List<String> labels = java.util.Arrays.asList(types.items());
			assertTrue("several export types are offered: " + labels, labels.size() >= 5);
			for (String label : labels) {
				types.setSelection(label);
				bot.sleep(300);
				assertEquals("no error dialog for the export type '" + label + "'", null, errorDialogOpen());
				assertTrue("the Export wizard is still open after '" + label + "'", wizard.isOpen());
			}
		} finally {
			if (wizard.isOpen())
				wizard.bot().button("Cancel").click();
		}
		assertFalse(wizard.isOpen());
	}
}
