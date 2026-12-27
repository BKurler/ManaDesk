/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the Export tab opens with ManaDesk Full CSV
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.analyzers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.reflexit.magiccards.core.exports.ImportExportFactory;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.SortOrder;
import com.reflexit.unittesting.CardGenerator;

/**
 * The order of an exported deck ({@link ExportDeckPage}): it follows the Cards tab's sort, and the main
 * deck, the sideboard and the extra list stay one after the other. Pure logic, but the class needs the
 * Eclipse UI classes: run it as a JUnit Plug-in Test (AllUiTests.launch), registered in AllTests.
 */
public class ExportDeckSortTest {
	private static List<IMagicCard> cards(int n) {
		List<IMagicCard> res = new ArrayList<IMagicCard>();
		for (int i = 0; i < n; i++)
			res.add(CardGenerator.generateRandomCard());
		return res;
	}

	@Test
	public void testOnlyAnEmptyNewestFirstSortIsNewestFirst() {
		assertTrue(ExportDeckPage.isNewestFirstExport(SortOrder.NEWEST_TOKEN + "/"));
		assertFalse("no sort at all: the list's own order", ExportDeckPage.isNewestFirstExport(""));
		assertFalse("null", ExportDeckPage.isNewestFirstExport(null));
		assertFalse("a column sort", ExportDeckPage.isNewestFirstExport("NAME^/"));
	}

	@Test
	public void testASectionIsReversedOnlyForNewestFirst() {
		List<IMagicCard> section = cards(3);
		IMagicCard first = section.get(0);
		IMagicCard last = section.get(2);
		ExportDeckPage.orderSection(section, false);
		assertSame(first, section.get(0));
		ExportDeckPage.orderSection(section, true);
		assertSame(last, section.get(0));
		assertSame(first, section.get(2));
	}

	@Test
	public void testSeveralSectionsStayOneAfterTheOther() {
		SortOrder order = ExportDeckPage.exportSortOrder("NAME^/", 3);
		// the section fields sort last-set-first: extra, then sideboard, then the user's sort inside each
		assertTrue(order.hasSortField(MagicCardField.NAME));
		assertTrue(order.hasSortField(MagicCardField.SIDEBOARD));
		assertTrue(order.hasSortField(MagicCardField.EXTRA));
		assertEquals(MagicCardField.EXTRA, order.peek().getField());
	}

	@Test
	public void testASingleSectionKeepsTheSortAsIs() {
		SortOrder order = ExportDeckPage.exportSortOrder("NAME^/SET^/", 1);
		assertFalse(order.hasSortField(MagicCardField.SIDEBOARD));
		assertFalse(order.hasSortField(MagicCardField.EXTRA));
		assertEquals("NAME^/SET^/", order.getStringValue());
	}

	@Test
	public void testNewestFirstIsNeverKeptOnTheWholeList() {
		// it is applied per section: on the whole list it would put the extra list before the main deck
		SortOrder order = ExportDeckPage.exportSortOrder(SortOrder.NEWEST_TOKEN + "/", 3);
		assertFalse(order.isNewestFirst());
		assertTrue(order.isEmpty());
	}

	@Test
	public void testNoSortKeepsTheSectionsInInsertionOrder() {
		SortOrder order = ExportDeckPage.exportSortOrder("", 3);
		assertTrue("nothing to sort: main deck, sideboard, extra as added", order.isEmpty());
	}

	@Test
	public void testExportTabOpensWithFullCsv() {
		assertEquals("ManaDesk Full CSV",
				ExportDeckPage.defaultReportType(ImportExportFactory.getListExportTypes()).getLabel());
	}
}
