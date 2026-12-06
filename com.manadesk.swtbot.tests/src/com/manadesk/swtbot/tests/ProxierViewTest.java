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

import java.util.ArrayList;
import java.util.List;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotToolbarButton;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.ui.dnd.CopySupport;

/**
 * The Proxier view with a deck that needs cards: its toolbar toggles and refresh work without an error. Runs
 * as a JUnit Plug-in Test (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class ProxierViewTest extends AbstractSwtBotTest {
	private static final String DECK_TEXT = "2 Grixis Sojourners\n1 Jund Hackblade\n";

	@Before
	public void importDeck() {
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(DECK_TEXT)));
		importDeckFromClipboard("proxDeck");
	}

	@After
	public void cleanUp() {
		removeAllDecks();
	}

	@Test
	public void testToolbarActionsWork() {
		SWTBotView proxier = bot.viewByTitle("Proxier");
		proxier.show();
		bot.sleep(500);
		List<String> labels = new ArrayList<String>();
		int clicked = 0;
		for (SWTBotToolbarButton button : proxier.getToolbarButtons()) {
			String label = button.getToolTipText() != null ? button.getToolTipText() : button.getText();
			labels.add(label);
			// the tooltips: exact printing (Exact Match), "To Print" is not 0 (Only To Print), Reload the deck list
			// (Refresh) - not "Create a new collection", which makes a collection of the cards to print
			if (label != null && (label.contains("exact printing") || label.contains("is not 0")
					|| label.contains("Reload the deck list"))) {
				button.click();
				bot.sleep(300);
				clicked++;
				assertEquals("no error dialog after '" + label + "'", null, errorDialogOpen());
			}
		}
		assertEquals("the Exact Match, Only To Print and Refresh buttons are in the toolbar: " + labels, 3, clicked);
	}
}
