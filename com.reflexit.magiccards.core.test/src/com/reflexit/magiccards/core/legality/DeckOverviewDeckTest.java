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
package com.reflexit.magiccards.core.legality;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CollectionsContainer;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.unittesting.TestFileUtils;

import junit.framework.TestCase;

/** The overview's rows from real deck lists: one row per main deck. Uses the test card database. */
public class DeckOverviewDeckTest extends TestCase {
	private static boolean reset = true;
	private static int n = 0;
	private CardCollection main;
	private CardCollection side;

	@Override
	protected void setUp() throws Exception {
		if (reset) {
			TestFileUtils.resetDb();
			reset = false;
		}
		DataManager dm = DataManager.getInstance();
		dm.waitForInit(10);
		dm.getLibraryCardStore();
		CollectionsContainer decks = dm.getModelRoot().getDeckContainer();
		main = decks.addDeck("overviewdeck" + (++n), true, true);
		side = decks.addDeck(main.getLocation().toSideboard().getBaseFileName(), true, true);
		for (CardCollection c : new CardCollection[] { main, side }) {
			c.getStorageInfo().setType(IStorageInfo.DECK_TYPE);
			c.getStorageInfo().setVirtual(true);
		}
	}

	@Override
	protected void tearDown() throws Exception {
		side.remove();
		main.remove();
		super.tearDown();
	}

	private DeckOverview row(DeckOverview.Report report) {
		DeckOverview res = null;
		for (DeckOverview deck : report.decks) {
			assertFalse("no row of its own for a sideboard", deck.location.isSideboard());
			if (deck.location.equals(main.getLocation()))
				res = deck;
		}
		return res;
	}

	public void testADeckWithoutAFormat() {
		DeckOverview row = row(DeckOverview.report());
		assertNotNull(row);
		assertEquals(main.getName(), row.name);
		assertEquals("directly under Decks: no folder", main.getName(), row.path());
		assertEquals(DeckOverview.Status.NO_FORMAT, row.status());
		assertEquals(0, row.cards);
		assertEquals(0, row.proxies.proxies());
	}

	public void testADeckWithAFormatIsChecked() {
		main.getStorageInfo().setDefaultFormat(Format.MODERN.name());
		DeckOverview row = row(DeckOverview.report());
		assertEquals("an empty deck", DeckOverview.Status.NOT_LEGAL, row.status());
	}
}
