/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - removed commented-out code
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertNotNull;

import java.util.LinkedHashMap;

import org.eclipse.jface.bindings.keys.ParseException;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;
import com.reflexit.magiccards.ui.views.Presentation;
import com.reflexit.magiccards.ui.views.collector.CollectorView;
import com.reflexit.magiccards.ui.views.nav.CardsNavigatorView;

@RunWith(SWTBotJunit4ClassRunner.class)
public class EnterDeck extends AbstractSwtBotTest {
	private LinkedHashMap<String, Integer> deck = new LinkedHashMap<>();
	private SWTBotMagicView dbView;
	private SWTBotMagicView collView;

	@Before
	public void init() {
		SWTBotPreferences.KEYBOARD_LAYOUT = "EN_US";
		dbView = bot.db();
		collView = bot.viewById(CollectorView.ID);
	}

	@Before
	public void deck() {
		deck.clear();
		add("Grixis Sojourners", 2);
		add("Jund Hackblade", 2);
		add("Firewild Borderpost", 1);
		add("Bant Sureblade", 1);
		add("Swamp", 10);
		add("Forest", 10);
	}

	private void add(String string, int count) {
		deck.put(string, count);
	}

	@Test
	public void enterCollec() throws ParseException {
		// open main
		SWTBotView navView = bot.viewById(CardsNavigatorView.ID);
		navView.setFocus();
		SWTBotTreeItem myCards = navView.bot().tree().getTreeItem("My Cards");
		myCards.expand();
		SWTBotTreeItem decks = myCards.getNode("Collections");
		decks.expand();
		try {
			decks.getNode("Main").doubleClick();
		} catch (Exception e) {
			decks.getNode("Main (Active)").doubleClick();
		}
		dbView.setFocus();
		dbView.clickToolbarDropDownButtonMenu("Group By", "None");
		dbView.show();
		dbView.bot().comboBox().setText("");
		SWTBotMagicView deckView = bot.deck();
		deckView.switchPresentation(Presentation.TABLE);
		for (String name : deck.keySet()) {
			dbView.bot().text().setFocus();
			dbView.bot().text().setText(name);
			bot.sleep(400);
			dbView.bot().table().setFocus();
			selectFirstRowInViewT(dbView);
			bot.sleep(100);
			runCommand(CMD_INCREASE_COUNT);
			bot.sleep(100);
			dbView.bot().text().setText("");
			assertNotNull(selectFirstRowInViewT(deckView));
		}
		collView.setFocus();
		bot.sleep(500);
	}
}
