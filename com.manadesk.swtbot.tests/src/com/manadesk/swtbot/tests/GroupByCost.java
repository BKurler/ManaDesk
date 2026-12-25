/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - removed commented-out code
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;
import com.reflexit.magiccards.ui.views.MagicDbView;

import static org.eclipse.swtbot.swt.finder.SWTBotAssert.assertMatchesRegex;

@RunWith(SWTBotJunit4ClassRunner.class)
public class GroupByCost extends AbstractSwtBotTest {
	@Override
	@Before
	public void setUp() {
		bot.resetWorkbench();
		super.setUp();
		editionsFilter("Alara Reborn");
		bot.sleep(1000);
		SWTBotView dbView = bot.viewById(MagicDbView.ID);
		dbView.setFocus();
		((MagicDbView) dbView.getViewReference().getView(false)).reloadData();
		bot.sleep(2000);
	}



	/**
	 * Main test method.
	 */
	@Test
	public void testGroupByCost() throws Exception {
		SWTBotMagicView dbView = bot.viewById(MagicDbView.ID);
		assertMatchesRegex("Anathemancer", cellByHeader(bot.table(), 0, "Name"));
		dbView.clickToolbarDropDownButtonMenu("Group By", "Cost");
		dbView.show();
		bot.sleep(1000);
		SWTBotTree tree = bot.tree(0);
		tree.expandNode("All (" + SEED_COUNT + ")");
		bot.sleep(1000);
	}
}