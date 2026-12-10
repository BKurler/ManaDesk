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
import static org.junit.Assert.assertTrue;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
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
 * Edit Card... with several cards selected: the dialog edits them together (fields that differ show as
 * unchanged), and what is set is applied to every selected card. Runs as a JUnit Plug-in Test
 * (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class EditSeveralCardsTest extends AbstractSwtBotTest {
	private static final String DECK_TEXT = "2 Grixis Sojourners\n1 Jund Hackblade\n4 Swamp\n";
	private static final String COMMENT = "swtbot comment";

	@Before
	public void importDeck() {
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("multiDeck");
	}

	@After
	public void cleanUp() {
		closeStrayDialogs();
		removeAllDecks();
	}

	private static CardCollection deck() {
		return DataManager.getInstance().getModelRoot().findCardCollectionById("multiDeck");
	}

	private interface Check {
		boolean ok(MagicCardPhysical card);
	}

	/** How many cards of the deck satisfy the check, and how many there are. */
	private static int[] count(Check check) {
		int ok = 0, all = 0;
		for (IMagicCard card : deck().getStore()) {
			if (!(card instanceof MagicCardPhysical))
				continue;
			all++;
			if (check.ok((MagicCardPhysical) card))
				ok++;
		}
		return new int[] { ok, all };
	}

	private SWTBotShell openEditForAllRows() {
		SWTBotView deckView = bot.viewByTitle("multiDeck");
		deckView.show();
		deckView.bot().cTabItem("Cards").activate();
		selectFirstRowInViewT(deckView);
		SWTBotTable table = deckView.bot().table();
		int rows = table.rowCount();
		assertTrue("several rows to edit together: " + rows, rows >= 2);
		int[] all = new int[rows];
		for (int i = 0; i < rows; i++)
			all[i] = i;
		table.select(all);
		table.contextMenu("Edit Card...").click();
		SWTBotShell dialog = bot.shell("Edit Card Properties");
		dialog.activate();
		return dialog;
	}

	private void waitFor(Check check) {
		for (int i = 0; i < 40; i++) {
			int[] r = count(check);
			if (r[0] == r[1] && r[1] > 0)
				return;
			bot.sleep(250);
		}
	}

	/** The dialog says several cards are edited; a Condition and a Comment are applied to all of them. */
	@Test
	public void testEditConditionAndCommentOfAllCards() {
		int[] before = count(c -> c.getCondition() == CardCondition.LIGHTLY_PLAYED);
		assertEquals("no card is graded yet", 0, before[0]);
		SWTBotShell dialog = openEditForAllRows();
		try {
			assertNotNull("the dialog has a Condition to set", dialog.bot().comboBoxWithLabel("Condition"));
			dialog.bot().comboBoxWithLabel("Condition").setSelection(CardCondition.LIGHTLY_PLAYED.getAbbr());
			textAfter(dialog.bot().label("Comment").widget).setText(COMMENT);
			dialog.bot().button("OK").click();
			bot.waitUntil(Conditions.shellCloses(dialog), 10000);
		} finally {
			if (dialog.isOpen())
				dialog.bot().button("Cancel").click();
		}
		waitFor(c -> c.getCondition() == CardCondition.LIGHTLY_PLAYED && COMMENT.equals(c.getComment()));
		int[] graded = count(c -> c.getCondition() == CardCondition.LIGHTLY_PLAYED);
		int[] commented = count(c -> COMMENT.equals(c.getComment()));
		assertEquals("every card is Lightly Played", graded[1], graded[0]);
		assertEquals("every card has the comment", commented[1], commented[0]);
	}

	/** Cancel applies nothing. */
	@Test
	public void testCancelChangesNothing() {
		SWTBotShell dialog = openEditForAllRows();
		dialog.bot().comboBoxWithLabel("Condition").setSelection(CardCondition.DAMAGED.getAbbr());
		textAfter(dialog.bot().label("Comment").widget).setText(COMMENT);
		dialog.bot().button("Cancel").click();
		bot.waitUntil(Conditions.shellCloses(dialog), 10000);
		bot.sleep(1000);
		assertEquals("no card was graded", 0, count(c -> c.getCondition() == CardCondition.DAMAGED)[0]);
		assertEquals("no card was commented", 0, count(c -> COMMENT.equals(c.getComment()))[0]);
	}
}
