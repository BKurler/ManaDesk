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
import static org.junit.Assert.assertTrue;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.exceptions.WidgetNotFoundException;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * The menus and dialogs of the ManaDesk application itself (the rcp plug-in): Help &gt; What's New, Help &gt;
 * Report a Bug or Request a Feature, Window &gt; Show View and Window &gt; Reset Perspective. Runs as a JUnit
 * Plug-in Test (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class RcpMenusTest extends AbstractSwtBotTest {

	@Test
	public void testWhatsNewOpensAndCloses() {
		menuItem("Help", "What's New...").click();
		SWTBotShell dialog = bot.shell("What's New in ManaDesk");
		dialog.activate();
		assertTrue("the What's New dialog has an OK button", dialog.bot().button("OK").isEnabled());
		dialog.bot().button("OK").click();
		bot.waitUntil(new org.eclipse.swtbot.swt.finder.waits.DefaultCondition() {
			@Override
			public boolean test() {
				return !dialog.isOpen();
			}

			@Override
			public String getFailureMessage() {
				return "the What's New dialog did not close";
			}
		}, 5000);
		assertEquals("no error dialog", null, errorDialogOpen());
	}

	@Test
	public void testReportDialogFillsAndCancels() {
		menuItem("Help", "Report a Bug or Request a Feature...").click();
		SWTBotShell dialog = bot.shell("Report a Bug or Request a Feature");
		dialog.activate();
		// the kind of report, the title and the description are editable
		assertTrue("Bug report is the default kind", dialog.bot().radio("Bug report").isSelected());
		dialog.bot().radio("Feature request").click();
		assertTrue(dialog.bot().radio("Feature request").isSelected());
		assertFalse(dialog.bot().radio("Bug report").isSelected());
		dialog.bot().textWithLabel("Title:").setText("SWTBot check");
		dialog.bot().button("Copy").click(); // puts the report on the clipboard, nothing is sent
		bot.sleep(300);
		assertEquals("no error dialog after Copy", null, errorDialogOpen());
		assertTrue("the dialog is still open", dialog.isOpen());
		dialog.bot().button("Cancel").click();
		bot.sleep(300);
		assertFalse("Cancel closes the dialog", dialog.isOpen());
	}

	@Test
	public void testShowViewMenuListsViewsAndReopensAClosedOne() {
		bot.viewByTitle("Buyer").show();
		bot.viewByTitle("Buyer").close();
		bot.sleep(300);
		// the menu is built each time it opens: Buyer is back in the list, and so it is in the perspective
		menuItem("Window", "Show View", "Buyer").click();
		bot.sleep(500);
		SWTBotView buyer = bot.viewByTitle("Buyer");
		assertTrue("the Buyer view is open again", buyer.isActive() || buyer.getViewReference() != null);
		for (String hidden : new String[] { "Welcome", "Internal Web Browser" }) {
			try {
				menuItem("Window", "Show View", hidden);
				throw new AssertionError("'" + hidden + "' must not be offered in Show View");
			} catch (WidgetNotFoundException expected) {
				// good
			}
		}
		assertEquals("no error dialog", null, errorDialogOpen());
	}

	@Test
	public void testResetPerspectiveBringsBackAClosedView() {
		bot.viewByTitle("Buyer").show();
		bot.viewByTitle("Buyer").close();
		bot.sleep(300);
		menuItem("Window", "Reset Perspective...").click();
		// the platform asks first (unless the user turned the question off)
		for (int i = 0; i < 10; i++) {
			bot.sleep(200);
			for (SWTBotShell shell : bot.shells()) {
				if (shell.isOpen() && shell.getText().startsWith("Reset Perspective")) {
					// the button is "Reset Perspective" (or Yes, on an older platform)
					try {
						shell.bot().button("Reset Perspective").click();
					} catch (WidgetNotFoundException e) {
						shell.bot().button("Yes").click();
					}
					i = 10;
					break;
				}
			}
		}
		bot.sleep(1000);
		// plugin.xml of the monetization plug-in adds Buyer to the perspective: a reset brings it back
		assertEquals("Buyer is back after the reset", "Buyer", bot.viewByTitle("Buyer").getTitle());
		assertEquals("no error dialog", null, errorDialogOpen());
	}
}
