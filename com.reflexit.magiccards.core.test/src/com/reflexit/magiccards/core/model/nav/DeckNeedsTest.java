/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - DeckNeeds (shared by the Proxier and Buyer views):
 *                         wanted / owned / boxed / shortfall /
 *                         genuineShortfall / per-list breakdown.
 *     Rémi Dutil (2026) - an owned (non-virtual) deck claims its copies.
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - planned boxed / owned decks, extra list cards at count 0
 *     Rémi Dutil (2026) - a token and the card of the same name
 *     Rémi Dutil (2026) - shortages of the boxed decks
 *******************************************************************************/
package com.reflexit.magiccards.core.model.nav;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.DeckNeeds.Row;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.unittesting.TestFileUtils;

import junit.framework.TestCase;

public class DeckNeedsTest extends TestCase {
	static final String CARD_ID = "8b069e6a-2c0e-4fc9-8e19-08bf1245a6c0"; // Mystic Decree
	private static boolean reset = true;
	private static int n = 0;
	private DataManager dm;
	private CardCollection wantDeck;
	private CardCollection stock;
	private CardCollection boxedDeck;

	@Override
	protected void setUp() throws Exception {
		if (reset) {
			TestFileUtils.resetDb();
			reset = false;
		}
		dm = DataManager.getInstance();
		dm.waitForInit(10);
		dm.getLibraryCardStore();
		wantDeck = create(true, true);
		stock = create(false, false);
		boxedDeck = null;
	}

	@Override
	protected void tearDown() throws Exception {
		wantDeck.remove();
		stock.remove();
		if (boxedDeck != null)
			boxedDeck.remove();
		super.tearDown();
	}

	private CardCollection create(boolean deck, boolean virtual) {
		n++;
		CardCollection cc = dm.getModelRoot().getDeckContainer().addDeck("needs" + n, false, virtual);
		IStorageInfo info = cc.getStorageInfo();
		info.setVirtual(virtual);
		info.setType(deck ? IStorageInfo.DECK_TYPE : IStorageInfo.COLLECTION_TYPE);
		return cc;
	}

	private MagicCardPhysical add(CardCollection cc, int count, boolean own, boolean proxy) {
		IMagicCard base = dm.getMagicDBStore().getCard(CARD_ID);
		assertNotNull(base);
		MagicCardPhysical c = new MagicCardPhysical(base, cc.getLocation());
		c.setOwn(own);
		c.setProxy(proxy);
		c.setCount(count);
		dm.add(c);
		return c;
	}

	private Row row(List<CardCollection> sources) {
		List<Row> rows = DeckNeeds.compute(sources, false);
		assertEquals(1, rows.size());
		return rows.get(0);
	}

	public void testNothingOwnedEverythingIsShort() {
		add(wantDeck, 3, false, false);
		Row r = row(Collections.singletonList(wantDeck));
		assertEquals(3, r.wanted);
		int owned = r.owned.total();
		assertEquals(Math.max(0, 3 - owned), r.shortfall());
		assertEquals(1, r.perList.size());
		assertEquals(3, r.perList.values().iterator().next().needed);
	}

	public void testProxiesCoverSlotsUnlessReplaced() {
		add(wantDeck, 3, false, false);
		Row before = row(Collections.singletonList(wantDeck));
		int g0 = before.owned.genuine;
		int p0 = before.owned.proxy;
		add(stock, 1, true, false); // one genuine copy
		add(stock, 1, true, true); // one proxy copy
		Row r = row(Collections.singletonList(wantDeck));
		assertEquals(g0 + 1, r.owned.genuine);
		assertEquals(p0 + 1, r.owned.proxy);
		// proxies cover a slot for "To Print" / plain "To Buy"...
		assertEquals(Math.max(0, 3 - (g0 + 1) - (p0 + 1)), r.shortfall());
		// ...but not when proxies are to be replaced (genuine copies only)
		assertEquals(Math.max(0, 3 - (g0 + 1)), r.genuineShortfall());
	}

	public void testBoxedDeckClaimsStock() {
		add(wantDeck, 2, false, false);
		add(stock, 2, true, false);
		Row free = row(Collections.singletonList(wantDeck));
		boxedDeck = create(true, true);
		add(boxedDeck, 1, false, false); // a virtual slot in a boxed deck still claims a real copy
		boxedDeck.getStorageInfo().setBoxed(true);
		Row r = row(Collections.singletonList(wantDeck));
		assertEquals(free.boxed.genuine + 1, r.boxed.genuine);
		assertEquals(Math.max(0, free.available().genuine - 1), r.available().genuine);
		assertTrue(r.shortfall() >= free.shortfall());
	}

	public void testOwnedDeckClaimsItsCopies() {
		add(wantDeck, 2, false, false);
		add(stock, 2, true, false);
		Row free = row(Collections.singletonList(wantDeck));
		boxedDeck = create(true, false); // an owned (non-virtual) deck, not flagged boxed
		add(boxedDeck, 1, true, false);
		assertTrue(boxedDeck.isOwnedDeck());
		assertFalse(wantDeck.isOwnedDeck()); // a virtual deck
		assertFalse(stock.isOwnedDeck()); // a collection
		Row r = row(Collections.singletonList(wantDeck));
		// the copy in the owned deck is counted as owned (the total never changes)...
		assertEquals(free.owned.genuine + 1, r.owned.genuine);
		// ...but it is spoken for: nothing new becomes available for the virtual deck
		assertEquals(free.boxed.genuine + 1, r.boxed.genuine);
		assertEquals(free.available().genuine, r.available().genuine);
		assertEquals(free.shortfall(), r.shortfall());
	}

	public void testCheckedBoxedDeckDoesNotClaimAgainstItself() {
		add(wantDeck, 2, false, false);
		add(stock, 2, true, false);
		Row unboxed = row(Collections.singletonList(wantDeck));
		wantDeck.getStorageInfo().setBoxed(true);
		assertTrue(DeckNeeds.isPlannable(wantDeck));
		Row r = row(Collections.singletonList(wantDeck));
		// Boxed counts it, checked or not; what it needs does not change
		assertEquals(unboxed.boxed.genuine + 2, r.boxed.genuine);
		assertEquals(unboxed.shortfall(), r.shortfall());
	}

	public void testCheckedOwnedDeckIsCoveredByItsOwnCopies() {
		boxedDeck = create(true, false);
		add(boxedDeck, 2, true, false);
		assertTrue(DeckNeeds.isPlannable(boxedDeck));
		Row r = row(Collections.singletonList(boxedDeck));
		assertEquals(2, r.wanted);
		assertTrue(r.freeForSources().genuine >= 2);
		assertEquals(0, r.shortfall());
		assertEquals(0, r.genuineShortfall());
	}

	public void testExtraCardAtZeroNeedsOneCopy() {
		CardCollection extra = createExtra();
		try {
			add(extra, 0, false, false);
			add(extra, 0, false, false); // a second empty line of the same card asks for no more
			Row r = row(Collections.singletonList(wantDeck));
			assertEquals(1, r.wanted);
			assertEquals(1, r.perList.values().iterator().next().needed);
		} finally {
			extra.remove();
		}
	}

	public void testExtraCardAtZeroNextToAHeldCopyAddsNothing() {
		CardCollection extra = createExtra();
		try {
			add(extra, 0, false, false);
			add(extra, 2, false, false);
			assertEquals(2, row(Collections.singletonList(wantDeck)).wanted);
		} finally {
			extra.remove();
		}
	}

	public void testMainDeckCardAtZeroIsIgnored() {
		add(wantDeck, 0, false, false);
		assertTrue(DeckNeeds.compute(Collections.singletonList(wantDeck), false).isEmpty());
	}

	private IMagicCard dbCard(String name, String type, String set) {
		MagicCard card = new MagicCard();
		card.set(MagicCardField.ID, "needs-" + name + "-" + set);
		card.setName(name);
		card.setType(type);
		card.set(MagicCardField.SET, set);
		card.set(MagicCardField.POWER, "1");
		card.set(MagicCardField.TOUGHNESS, "1");
		dm.getMagicDBStore().add(card);
		return dm.getMagicDBStore().getCard("needs-" + name + "-" + set);
	}

	private void add(CardCollection cc, IMagicCard base, int count, boolean own) {
		MagicCardPhysical c = new MagicCardPhysical(base, cc.getLocation());
		c.setOwn(own);
		c.setCount(count);
		dm.add(c);
	}

	public void testTokenIsNotTheCardOfTheSameName() {
		IMagicCard card = dbCard("Twin Test Mage", "Creature - Otter Wizard", "Twin Set");
		IMagicCard token = dbCard("Twin Test Mage", "Token Creature - Otter Wizard", "Twin Tokens");
		add(wantDeck, card, 1, false);
		add(wantDeck, token, 1, false);
		add(stock, card, 2, true); // copies of the card only
		List<Row> rows = DeckNeeds.compute(Collections.singletonList(wantDeck), false);
		assertEquals(2, rows.size());
		assertFalse(rows.get(0).isToken());
		assertEquals(0, rows.get(0).shortfall());
		assertEquals("Twin Test Mage (token)", rows.get(1).label());
		assertEquals(0, rows.get(1).owned.total());
		assertEquals(1, rows.get(1).shortfall());
		assertEquals(0, ((MagicCard) token).getGenuineOwnTotalAll());
		assertEquals(2, ((MagicCard) card).getGenuineOwnTotalAll());
	}

	public void testBoxedDecksListingMoreThanYouOwnAreShort() {
		IMagicCard card = dbCard("Short Test Mage", "Creature - Otter Wizard", "Short Set");
		add(stock, card, 2, true);
		add(wantDeck, card, 2, false);
		wantDeck.getStorageInfo().setBoxed(true);
		assertTrue(DeckNeeds.shortages(wantDeck.getStore().getCards()).isEmpty());
		boxedDeck = create(true, true);
		add(boxedDeck, card, 1, false);
		boxedDeck.getStorageInfo().setBoxed(true);
		// every deck using the card sees the same shortage
		for (CardCollection deck : Arrays.asList(wantDeck, boxedDeck)) {
			DeckNeeds.Shortage s = DeckNeeds.shortages(deck.getStore().getCards()).get("Short Test Mage");
			assertEquals(3, s.listed);
			assertEquals(2, s.owned);
		}
		add(stock, card, 1, true);
		assertTrue(DeckNeeds.shortages(wantDeck.getStore().getCards()).isEmpty());
	}

	private static DeckNeeds.Split split(int genuine, int proxy) {
		DeckNeeds.Split s = new DeckNeeds.Split();
		s.genuine = genuine;
		s.proxy = proxy;
		return s;
	}

	public void testBoxedIsFlaggedOnlyWhenTheDecksListMoreThanYouOwn() {
		assertNull(DeckNeeds.overBoxedReason(split(2, 1), split(2, 1)));
		assertNull(DeckNeeds.overBoxedReason(split(4, 0), split(0, 0)));
		String reason = DeckNeeds.overBoxedReason(split(2, 0), split(4, 0));
		assertTrue(reason, reason.contains("Listed: 4 (4/0), owned: 2 (2/0)"));
		assertNotNull("genuine short, the total is not", DeckNeeds.overBoxedReason(split(0, 4), split(1, 0)));
		assertNotNull("proxy short", DeckNeeds.overBoxedReason(split(4, 0), split(0, 1)));
	}

	public void testCheckingADeckChangesNeitherBoxedNorAvailable() {
		add(wantDeck, 2, false, false);
		add(stock, 2, true, false);
		boxedDeck = create(true, true);
		add(boxedDeck, 3, false, false);
		boxedDeck.getStorageInfo().setBoxed(true);
		Row one = row(Collections.singletonList(wantDeck));
		Row both = row(Arrays.asList(wantDeck, boxedDeck));
		assertEquals(one.boxed.genuine, both.boxed.genuine);
		assertEquals(one.available().genuine, both.available().genuine);
		assertEquals(5, both.wanted);
		// the checked boxed deck's own claim is free for the two of them
		assertEquals(Math.max(0, 5 - both.owned.genuine - both.owned.proxy), both.shortfall());
	}

	private CardCollection createExtra() {
		CardCollection extra = dm.getModelRoot().getDeckContainer()
				.addDeck(wantDeck.getLocation().toExtra().getBaseFileName(), false, true);
		IStorageInfo info = extra.getStorageInfo();
		info.setVirtual(true);
		info.setType(IStorageInfo.DECK_TYPE);
		return extra;
	}

	public void testByFinishKeepsFoilAndNonFoilApart() {
		MagicCardPhysical foilWant = new MagicCardPhysical(dm.getMagicDBStore().getCard(CARD_ID),
				wantDeck.getLocation());
		foilWant.setOwn(false);
		foilWant.setCount(2);
		foilWant.setFinish(com.reflexit.magiccards.core.model.CardFinish.FOIL);
		dm.add(foilWant);
		add(wantDeck, 1, false, false); // non-foil want
		add(stock, 3, true, false); // 3 genuine NON-foil owned
		List<Row> rows = DeckNeeds.compute(Collections.singletonList(wantDeck), false, true);
		assertEquals(2, rows.size());
		Row nonFoil = null;
		Row foil = null;
		for (Row r : rows)
			if (r.finish == com.reflexit.magiccards.core.model.CardFinish.FOIL)
				foil = r;
			else
				nonFoil = r;
		assertNotNull(foil);
		assertNotNull(nonFoil);
		assertEquals(2, foil.wanted);
		assertEquals(1, nonFoil.wanted);
		// non-foil copies don't cover the foil ones
		assertEquals(0, foil.owned.genuine);
		assertEquals(2, foil.shortfall());
		assertTrue(nonFoil.owned.genuine >= 3);
		assertEquals(0, nonFoil.shortfall());
		// without byFinish: one pooled row, as the Proxier sees it
		assertEquals(1, DeckNeeds.compute(Collections.singletonList(wantDeck), false, false).size());
	}

	public void testSourcesArePooledAndListedSeparately() {
		CardCollection other = create(true, true);
		try {
			add(wantDeck, 2, false, false);
			add(other, 1, false, false);
			Row r = row(Arrays.asList(wantDeck, other));
			assertEquals(3, r.wanted);
			assertEquals(2, r.perList.size());
		} finally {
			other.remove();
		}
	}
}
