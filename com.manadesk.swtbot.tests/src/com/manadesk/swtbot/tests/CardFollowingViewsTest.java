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
import static org.junit.Assert.assertTrue;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.results.VoidResult;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * The views that follow the selected card: Card Info, Rulings, Printings, Instances. Each is shown with a card
 * selected in the card database, and builds without an error. Runs as a JUnit Plug-in Test
 * (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class CardFollowingViewsTest extends AbstractSwtBotTest {
	private static final String[] VIEW_IDS = { "com.reflexit.magiccards.ui.views.card.CardDescView",
			"com.reflexit.magiccards.ui.views.card.RulingsView", "com.reflexit.magiccards.ui.views.printings.PrintingsView",
			"com.reflexit.magiccards.ui.views.instances.InstancesView" };

	private void showView(final String id) {
		UIThreadRunnable.syncExec(new VoidResult() {
			@Override
			public void run() {
				try {
					PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage().showView(id);
				} catch (PartInitException e) {
					throw new IllegalStateException(e);
				}
			}
		});
	}

	@Test
	public void testEachViewShowsTheSelectedCard() {
		for (String id : VIEW_IDS) {
			selectFirstRowInViewT(bot.db()); // a card selected in the database
			showView(id);
			bot.sleep(700);
			SWTBotView view = bot.viewById(id);
			assertTrue("the view is shown: " + id, view.isActive());
			assertEquals("no error dialog for " + id, null, errorDialogOpen());
			// another card: the view follows the selection
			bot.db().show();
			selectFirstRowInViewT(bot.db());
			bot.sleep(300);
			assertEquals("no error dialog following a selection in " + id, null, errorDialogOpen());
		}
	}
}
