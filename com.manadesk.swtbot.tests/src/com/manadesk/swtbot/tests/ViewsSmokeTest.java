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
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Every view of the ManaDesk perspective can be brought to the front without an error: the card database,
 * My Cards, Collector, Gallery, Proxier and Buyer. Runs as a JUnit Plug-in Test (SwtBotTests.launch), in the
 * {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class ViewsSmokeTest extends AbstractSwtBotTest {
	private static final String[] VIEWS = { "Scryfall Database", "My Cards", "Collector", "Gallery", "Proxier", "Buyer" };

	@Test
	public void testEveryViewOpens() {
		for (String title : VIEWS) {
			SWTBotView view = bot.viewByTitle(title);
			view.show();
			bot.sleep(500);
			assertTrue("the '" + title + "' view is visible", view.isActive());
			assertEquals("no error dialog after showing '" + title + "'", null, errorDialogOpen());
		}
	}
}
