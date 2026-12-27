/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - removed an unused local variable, keeping the call as a statement
 *     Rémi Dutil (2026) - re-enabled testDandD
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - testDandD retries its mouse drag and Delete key while the window is not in front
 *     Rémi Dutil (2026) - testDandD presses the real Delete key on Linux
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;

import java.awt.event.KeyEvent;

import org.eclipse.core.runtime.Platform;
import org.eclipse.swt.SWT;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.keyboard.KeyboardFactory;
import org.eclipse.swtbot.swt.finder.keyboard.Keystrokes;
import org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTableItem;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;
import com.manadesk.swtbot.utils.DndUtil;
import com.reflexit.magiccards.ui.views.MagicDbView;
import com.reflexit.magiccards.ui.views.Presentation;

@RunWith(SWTBotJunit4ClassRunner.class)
public class CreateDeck extends AbstractSwtBotTest {
	private SWTBotView dbView;
	private SWTBotMagicView deckView;

	@Before
	public void init() {
		SWTBotPreferences.KEYBOARD_LAYOUT = "EN_US";
		dbView = bot.viewById(MagicDbView.ID);
	}

	@Override
	@Before
	public void setUp() {
		bot.resetWorkbench();
		super.setUp();
		editionsFilter("Alara Reborn");
		SWTBotView dbView = bot.viewById(MagicDbView.ID);
		dbView.setFocus();
		((MagicDbView) dbView.getViewReference().getView(false)).reloadData();
		bot.sleep(1000);
	}

	@Override
	public SWTBotView createDeck(String deckName) {
		super.createDeck(deckName);
		deckView = bot.deck(deckName);
		deckView.switchPresentation(Presentation.TREE);
		return deckView;
	}

	@After
	public void deleteDeck() {
		if (deckView != null)
			deckView.close();
		// XXX delete deck
	}

	@Test
	public void testDandD() throws Exception {
		createDeck("deckDnd");
		// drag a drop card in the new deck
		SWTBotTableItem dbRow = selectFirstRowInDb();
		String name = itemText(dbRow, "Name");
		// add card using DND: these are real mouse events, so they go to whatever window is in front. Drag only
		// when this application is the active one, and try again while the deck is empty
		for (int attempt = 1; attempt <= 3 && deckView.bot().tree().rowCount() == 0; attempt++) {
			if (!bringToFront()) {
				trace("attempt " + attempt + ": another application is in front, no drag");
				bot.sleep(2000);
				continue;
			}
			dbRow = selectFirstRowInDb();
			bot.sleep(1000);
			UIThreadRunnable.syncExec(() -> {
				dbView.bot().table().widget.redraw();
			});
			new DndUtil(bot.getDisplay()).dragAndDrop(dbRow, deckView);
			for (int i = 0; i < 10 && deckView.bot().tree().rowCount() == 0; i++)
				bot.sleep(300);
		}
		if (deckView.bot().tree().rowCount() == 0)
			throw new AssertionError("drag and drop did not put the card in the deck: it uses the real mouse, so the"
					+ " test window must stay in front (don't use the mouse or another application while it runs)");
		SWTBotTreeItem row2 = selectFirstRowInView(deckView);
		assertEquals(name, treeCell(row2, "Name"));
		// delete the card using Delete shortcut
		assertEquals("Total 1 cards. Selected 1", bot.label().getText());
		// the app asks before it removes cards; a real key event is lost when the window lost the focus
		for (int attempt = 1; attempt <= 3 && !shellTitles().contains("\"Removal Confirmation\""); attempt++) {
			bringToFront();
			selectFirstRowInView(deckView);
			if (!pressRealKeys(KeyEvent.VK_DELETE))
				KeyboardFactory.getSWTKeyboard().pressShortcut(Keystrokes.DELETE);
			waitForShell("Removal Confirmation", 3000);
		}
		bot.shell("Removal Confirmation").bot().button("Yes").click();
		bot.sleep(500);
		assertEquals(0, deckView.bot().tree().rowCount());
	}

	public SWTBotTableItem selectFirstRowInDb() {
		return selectFirstRowInViewT(dbView);
	}

	@Test
	public void testPlus() throws Exception {
		createDeck("deckPlus");
		// drag a drop card in the new deck
		SWTBotTableItem row = selectFirstRowInDb();
		String name = itemText(row, "Name");
		// add card using + shortcut (well = actually)
		runCommand(CMD_INCREASE_COUNT);
		bot.sleep(500);
		assertEquals(name, treeCell(selectFirstRowInView(deckView), "Name"));
	}

	@Test
	public void testPlusGallery() throws Exception {
		createDeck("deckPlusGal");
		deckView.switchPresentation(Presentation.GALLERY);
		// drag a drop card in the new deck
		SWTBotTableItem row = selectFirstRowInDb();
		itemText(row, "Name");
		// add card using + shortcut (well = actually)
		runCommand(CMD_INCREASE_COUNT);
		bot.sleep(500);
		treeCell(selectFirstRowInView(deckView), "Name");
	}

	@Test
	public void testCutAndPaste() throws Exception {
		createDeck("deckPaste");
		// drag a drop card in the new deck
		String name = itemText(selectFirstRowInDb(), "Name");
		// add card using copy & paste: ManaDesk has no Edit menu, a user presses Ctrl+C / Ctrl+V (Cmd on a
		// Mac). These are real key events: the test window must keep the keyboard focus while it runs
		int modifier = Platform.getOS().toLowerCase().contains("mac") ? SWT.COMMAND : SWT.CTRL;
		// a real key event can be lost (or refused by the operating system: "Could not post keyevent") when the
		// window has not the keyboard focus yet: bring it to the front and retry while the deck is empty
		String lastProblem = null;
		for (int attempt = 0; attempt < 3 && deckView.bot().tree().rowCount() == 0; attempt++) {
			try {
				bot.activeShell().activate();
				selectFirstRowInDb();
				pressShortcut(modifier, 'c');
				bot.sleep(500);
				deckView.setFocus();
				pressShortcut(modifier, 'v');
			} catch (RuntimeException e) {
				StackTraceElement[] st = e.getStackTrace();
				lastProblem = e + " at " + (st.length > 0 ? st[0] : "?") + " <- " + (st.length > 1 ? st[1] : "?")
						+ " <- " + (st.length > 2 ? st[2] : "?");
				trace("attempt " + (attempt + 1) + ": " + lastProblem);
				bot.sleep(1500);
				continue;
			}
			for (int i = 0; i < 10 && deckView.bot().tree().rowCount() == 0; i++)
				bot.sleep(300);
			if (deckView.bot().tree().rowCount() == 0)
				trace("Ctrl+C / Ctrl+V did not add the card, attempt " + (attempt + 1));
		}
		if (deckView.bot().tree().rowCount() == 0)
			throw new AssertionError("Ctrl+C / Ctrl+V did not put the card in the deck" + (lastProblem != null
					? " (the key events were refused: " + lastProblem + "); the test window must be in the foreground,"
							+ " with the screen unlocked"
					: ""));
		assertEquals(name, treeCell(selectFirstRowInView(deckView), "Name"));
	}
}