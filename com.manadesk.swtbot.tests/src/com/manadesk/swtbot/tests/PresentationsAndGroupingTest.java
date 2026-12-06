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

import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;
import com.reflexit.magiccards.ui.dnd.CopySupport;
import com.reflexit.magiccards.ui.views.Presentation;

/**
 * The "View As" presentations (Table, Tree, Split Table, Gallery) and the "Group By" choices of a deck: each
 * one builds without an error (the card database has a fixed presentation and no View As). Runs as a JUnit Plug-in Test (SwtBotTests.launch),
 * in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class PresentationsAndGroupingTest extends AbstractSwtBotTest {
	private static final String DECK_TEXT = "2 Grixis Sojourners\n2 Jund Hackblade\n10 Swamp\n";
	private static final String[] GROUPS = { "Color", "Cost", "Type", "Rarity", "Set", "Name", "None" };

	@Before
	public void importDeck() {
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("viewsDeck");
	}

	@After
	public void cleanUp() {
		// back to the defaults: the choice is remembered for the next test
		try {
			bot.deck("viewsDeck").switchPresentation(Presentation.TABLE);
		} catch (RuntimeException e) {
			trace("cannot restore the presentations: " + e);
		}
		removeAllDecks();
	}

	private void everyPresentation(SWTBotMagicView view, String what) {
		for (Presentation presentation : Presentation.values()) {
			view.switchPresentation(presentation);
			bot.sleep(400);
			assertEquals("no error dialog for " + what + " as " + presentation.getLabel(), null, errorDialogOpen());
		}
		view.switchPresentation(Presentation.TABLE);
	}

	@Test
	public void testDeckInEveryPresentation() {
		everyPresentation(bot.deck("viewsDeck"), "the deck");
	}

	@Test
	public void testGroupByEveryChoice() {
		// grouping needs a tree: a table (and the card database, which has a fixed presentation) has none
		SWTBotMagicView deck = bot.deck("viewsDeck");
		deck.switchPresentation(Presentation.TREE);
		for (String group : GROUPS) {
			deck.clickToolbarDropDownButtonMenu("Group By", group);
			bot.sleep(400);
			assertEquals("no error dialog when grouping by " + group, null, errorDialogOpen());
		}
	}
}
