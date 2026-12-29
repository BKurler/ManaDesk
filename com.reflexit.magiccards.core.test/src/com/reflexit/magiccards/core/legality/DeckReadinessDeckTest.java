/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - a mark per part, with proxies
 *     Rémi Dutil (2026) - a boxed deck of cards you do not own is "?" until you own them
 *******************************************************************************/
package com.reflexit.magiccards.core.legality;

import java.util.ArrayList;
import java.util.List;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.Legality;
import com.reflexit.magiccards.core.model.LegalityMap;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CollectionsContainer;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.unittesting.TestFileUtils;

import junit.framework.TestCase;

/** Sanctioned play readiness of real deck lists, following card and property changes. Uses the test card database. */
public class DeckReadinessDeckTest extends TestCase {
	private static boolean reset = true;
	private static int n = 0;
	private DataManager dm;
	private CardCollection main;
	private CardCollection side;
	/** The collection holding the Forests you own, when a test needs them. */
	private CardCollection stock;

	@Override
	protected void setUp() throws Exception {
		if (reset) {
			TestFileUtils.resetDb();
			reset = false;
		}
		dm = DataManager.getInstance();
		dm.waitForInit(10);
		dm.getLibraryCardStore();
		CollectionsContainer decks = dm.getModelRoot().getDeckContainer();
		main = decks.addDeck("readydeck" + (++n), true, true);
		side = decks.addDeck(main.getLocation().toSideboard().getBaseFileName(), true, true);
		for (CardCollection c : new CardCollection[] { main, side }) {
			c.getStorageInfo().setType(IStorageInfo.DECK_TYPE);
			c.getStorageInfo().setVirtual(true);
		}
	}

	@Override
	protected void tearDown() throws Exception {
		if (stock != null)
			stock.remove();
		side.remove();
		main.remove();
		super.tearDown();
	}

	/** A basic land (no limit of copies) legal in Modern. */
	private MagicCardPhysical add(CardCollection to, int count, boolean proxy) {
		MagicCard base = new MagicCard();
		base.set(MagicCardField.ID, "ready-" + (++n));
		base.setName("Forest");
		base.setType("Basic Land - Forest");
		base.setCost("");
		base.setProperty(MagicCardField.LEGALITY, LegalityMap.EMPTY.put(Format.MODERN, Legality.LEGAL));
		MagicCardPhysical p = new MagicCardPhysical(base, to.getLocation());
		p.setCount(count);
		p.setProxy(proxy);
		dm.add(p);
		return p;
	}

	/** Puts genuine copies of the test database's Forest into a collection. */
	private void own(int count) {
		String id = "ready-owned-" + (++n);
		MagicCard card = new MagicCard();
		card.set(MagicCardField.ID, id);
		card.setName("Forest");
		card.setType("Basic Land - Forest");
		card.set(MagicCardField.SET, "Ready Set"); // the database files a card by its set
		dm.getMagicDBStore().add(card);
		stock = dm.getModelRoot().getDeckContainer().addDeck("readystock" + n, false, false);
		stock.getStorageInfo().setVirtual(false);
		stock.getStorageInfo().setType(IStorageInfo.COLLECTION_TYPE);
		MagicCardPhysical p = new MagicCardPhysical(dm.getMagicDBStore().getCard(id), stock.getLocation());
		p.setOwn(true);
		p.setCount(count);
		dm.add(p);
	}

	private String symbol() {
		return DeckReadiness.of(main.getLocation(), Format.MODERN).symbol();
	}

	private static final String NOT_LEGAL = "Modern \u2717";
	private static final String LEGAL = "Modern \u2713";
	private static final String ALL_READY = LEGAL + " \u2605\u2605\u2605";

	public void testFollowsTheCardsAndTheBox() {
		add(main, 59, false);
		assertEquals("one card short", NOT_LEGAL, symbol());

		add(main, 1, false);
		assertEquals("virtual, not boxed", LEGAL, symbol());

		main.getStorageInfo().setBoxed(true);
		assertEquals("boxed, but you own no Forest", LEGAL + " ?\u2605\u2605", symbol());
		own(60);
		assertEquals("no token needed, no extra list: complete", ALL_READY, symbol());
		assertEquals("asked from the sideboard", ALL_READY,
				DeckReadiness.of(side.getLocation(), Format.MODERN).symbol());

		add(side, 1, true);
		assertEquals(LEGAL + " \u2605P\u2605", symbol());

		add(main, 1, true);
		assertEquals(LEGAL + " PP\u2605", symbol());
	}

	public void testTooManyInTheSideboardIsNotLegal() {
		add(main, 60, false);
		add(side, 16, false);
		assertEquals(NOT_LEGAL, symbol());
	}

	public void testCopiesInMainAndSideboardAddUp() {
		add(main, 56, false);
		addSpell(main, 4);
		assertEquals(LEGAL, symbol());
		addSpell(side, 1);
		assertEquals("4 + 1 of the same card", NOT_LEGAL, symbol());
	}

	/** A card with the usual limit of copies, legal in Modern. */
	private void addSpell(CardCollection to, int count) {
		MagicCard base = new MagicCard();
		base.set(MagicCardField.ID, "ready-" + (++n));
		base.setName("Shock");
		base.setType("Instant");
		base.setCost("{R}");
		base.setProperty(MagicCardField.LEGALITY, LegalityMap.EMPTY.put(Format.MODERN, Legality.LEGAL));
		MagicCardPhysical p = new MagicCardPhysical(base, to.getLocation());
		p.setCount(count);
		dm.add(p);
	}

	public void testCommanderWithoutItsCommanderIsNotLegal() {
		add(main, 99, false);
		assertEquals("Commander \u2717",
				DeckReadiness.of(main.getLocation(), Format.valueOf("Commander")).symbol());
	}

	public void testTheDecksCardsAreNotChanged() {
		add(main, 60, false);
		add(side, 2, false);
		symbol();
		List<Integer> counts = new ArrayList<>();
		for (CardCollection c : new CardCollection[] { main, side })
			for (Object card : c.getStore())
				counts.add(((MagicCardPhysical) card).getCount());
		assertEquals("[60, 2]", counts.toString());
	}
}
