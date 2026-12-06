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

import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory;
import org.eclipse.swtbot.swt.finder.results.Result;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;

/**
 * The card database's quick name filter (with the "*" one-letter wildcard) and its Find bar. Runs as a JUnit
 * Plug-in Test (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class QuickFilterAndFindTest extends AbstractSwtBotTest {

	private static String selectedName(final SWTBotTable table) {
		return UIThreadRunnable.syncExec(new Result<String>() {
			@Override
			public String run() {
				if (table.widget.getSelectionCount() == 0)
					return null;
				org.eclipse.swt.widgets.TableColumn[] cols = table.widget.getColumns();
				for (int i = 0; i < cols.length; i++)
					if ("Name".equals(cols[i].getText()))
						return table.widget.getSelection()[0].getText(i);
				return null;
			}
		});
	}

	@Test
	public void testNameFilterNarrowsTheList() {
		SWTBotMagicView db = bot.db();
		db.setFocus();
		SWTBotTable table = db.bot().table();
		assertEquals("all the seeded cards", SEED_COUNT, table.rowCount());

		db.bot().text().setText("Forest");
		bot.sleep(1000);
		assertEquals("only the Forest", 1, table.rowCount());
		assertEquals("Forest", cellByHeader(table, 0, "Name"));

		// "*" stands for one letter
		db.bot().text().setText("Fo*est");
		bot.sleep(1000);
		assertEquals("Fo*est finds Forest", 1, table.rowCount());

		db.bot().text().setText("");
		bot.sleep(1000);
		assertEquals("the filter is cleared", SEED_COUNT, table.rowCount());
	}

	@Test
	public void testFindBarSelectsTheCard() {
		SWTBotMagicView db = bot.db();
		SWTBotTable table = db.bot().table();
		selectFirstRowInViewT(db); // focus in the list
		runCommand("org.eclipse.ui.edit.findReplace");
		bot.sleep(500);

		// the Find bar's text field is the one with the SEARCH style
		@SuppressWarnings("unchecked")
		List<Text> texts = (List<Text>) db.bot().widgets(WidgetMatcherFactory.widgetOfType(Text.class));
		Text search = null;
		for (final Text t : texts) {
			boolean isSearch = UIThreadRunnable.syncExec(new Result<Boolean>() {
				@Override
				public Boolean run() {
					return (t.getStyle() & SWT.SEARCH) != 0;
				}
			});
			if (isSearch)
				search = t;
		}
		assertTrue("the Find bar opened (a text field with the search style): " + texts.size() + " text field(s)",
				search != null);

		new SWTBotText(search).setText("Swamp");
		long end = System.currentTimeMillis() + 5000;
		while (!"Swamp".equals(selectedName(table)) && System.currentTimeMillis() < end)
			bot.sleep(200);
		assertEquals("Find selected the matching card", "Swamp", selectedName(table));
		assertEquals(null, errorDialogOpen());
	}
}
