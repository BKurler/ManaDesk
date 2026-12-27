/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - Linux: runs while another window has the focus
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Window > Preferences: every page under "ManaDesk Preferences" builds when it is selected. The pages are
 * listed from the tree itself, so a page added later is visited too. Runs as a JUnit Plug-in Test
 * (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class PreferencePagesTest extends AbstractSwtBotTest {

	@Test
	public void testEveryManaDeskPageOpens() {
		activateOnLinux();
		bot.menu("Window").menu("Preferences").click();
		SWTBotShell dialog = bot.shell("Preferences");
		dialog.activate();
		try {
			SWTBotTreeItem root = dialog.bot().tree().getTreeItem("ManaDesk Preferences");
			root.select();
			root.expand();
			List<String> pages = root.getNodes();
			assertTrue("the ManaDesk pages are listed: " + pages, pages.size() >= 10);
			for (String page : pages) {
				SWTBotTreeItem item = root.getNode(page);
				item.select();
				bot.sleep(200);
				activateOnLinux(dialog.widget);
				// the dialog is still there, and still on top of the workbench
				assertTrue("the Preferences dialog is open after '" + page + "'", dialog.isOpen());
				assertEquals("no other dialog opened for '" + page + "'", dialog.getText(), bot.activeShell().getText());
			}
		} finally {
			if (dialog.isOpen())
				dialog.bot().button("Cancel").click();
		}
	}
}
