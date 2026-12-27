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

import java.util.ArrayList;
import java.util.List;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.legality.SanctionedPlayReadiness.Level;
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
public class SanctionedPlayReadinessDeckTest extends TestCase {
	private static boolean reset = true;
	private static int n = 0;
	private DataManager dm;
	private CardCollection main;
	private CardCollection side;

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

	private Level level() {
		return SanctionedPlayReadiness.of(main.getLocation(), Format.MODERN);
	}

	public void testFollowsTheCardsAndTheBox() {
		add(main, 59, false);
		assertEquals("one card short", Level.NOT_LEGAL, level());

		add(main, 1, false);
		assertEquals("virtual, not boxed", Level.LEGAL, level());

		main.getStorageInfo().setBoxed(true);
		assertEquals("no token needed, no extra list: complete", Level.ALL_READY, level());
		assertEquals("asked from the sideboard", Level.ALL_READY,
				SanctionedPlayReadiness.of(side.getLocation(), Format.MODERN));

		add(side, 1, true);
		assertEquals(Level.MAIN_READY, level());

		add(main, 1, true);
		assertEquals(Level.LEGAL, level());
	}

	public void testTooManyInTheSideboardIsNotLegal() {
		add(main, 60, false);
		add(side, 16, false);
		assertEquals(Level.NOT_LEGAL, level());
	}

	public void testCopiesInMainAndSideboardAddUp() {
		add(main, 56, false);
		addSpell(main, 4);
		assertEquals(Level.LEGAL, level());
		addSpell(side, 1);
		assertEquals("4 + 1 of the same card", Level.NOT_LEGAL, level());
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
		assertEquals(Level.NOT_LEGAL, SanctionedPlayReadiness.of(main.getLocation(), Format.valueOf("Commander")));
	}

	public void testTheDecksCardsAreNotChanged() {
		add(main, 60, false);
		add(side, 2, false);
		level();
		List<Integer> counts = new ArrayList<>();
		for (CardCollection c : new CardCollection[] { main, side })
			for (Object card : c.getStore())
				counts.add(((MagicCardPhysical) card).getCount());
		assertEquals("[60, 2]", counts.toString());
	}
}
