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
package com.reflexit.magiccards.core.model.nav;

import java.util.ArrayList;
import java.util.List;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicException;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.DeckMaterializer.Plan;
import com.reflexit.magiccards.core.model.nav.DeckMaterializer.Requirement;
import com.reflexit.magiccards.core.model.nav.DeckMaterializer.Source;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.unittesting.TestFileUtils;

import junit.framework.TestCase;

public class DeckMaterializerTest extends TestCase {
	static final String CARD_ID = "8b069e6a-2c0e-4fc9-8e19-08bf1245a6c0"; // Mystic Decree
	private static boolean reset = true;
	private static int n = 0;
	private DataManager dm;
	private final List<CardCollection> created = new ArrayList<>();
	private CardCollection deck;
	private CardCollection binder;
	private CardCollection box;

	@Override
	protected void setUp() throws Exception {
		if (reset) {
			TestFileUtils.resetDb();
			reset = false;
		}
		dm = DataManager.getInstance();
		dm.waitForInit(10);
		dm.getLibraryCardStore();
		deck = create(true, true);
		deck.getStorageInfo().setBoxed(true);
		binder = create(false, false);
		box = create(false, false);
	}

	@Override
	protected void tearDown() throws Exception {
		for (CardCollection cc : created) {
			cc.getStorageInfo().setReadOnly(false);
			cc.remove();
		}
		super.tearDown();
	}

	private CardCollection create(boolean isDeck, boolean virtual) {
		n++;
		return create("materialize" + n, isDeck, virtual);
	}

	private CardCollection create(String name, boolean isDeck, boolean virtual) {
		CardCollection cc = dm.getModelRoot().getDeckContainer().addDeck(name, false, virtual);
		IStorageInfo info = cc.getStorageInfo();
		info.setVirtual(virtual);
		info.setType(isDeck ? IStorageInfo.DECK_TYPE : IStorageInfo.COLLECTION_TYPE);
		created.add(cc);
		return cc;
	}

	private CardCollection sideboardOf(CardCollection main) {
		return create(main.getLocation().toSideboard().getName(), true, true);
	}

	private void add(CardCollection cc, int count, boolean own, String comment) {
		MagicCardPhysical c = new MagicCardPhysical(dm.getMagicDBStore().getCard(CARD_ID), cc.getLocation());
		c.setOwn(own);
		c.setCount(count);
		c.setComment(comment);
		dm.add(c);
	}

	private static List<MagicCardPhysical> cards(CardCollection cc) {
		List<MagicCardPhysical> res = new ArrayList<>();
		for (IMagicCard c : cc.getStore())
			res.add((MagicCardPhysical) c);
		return res;
	}

	private static int count(CardCollection cc, boolean own) {
		int sum = 0;
		for (MagicCardPhysical c : cards(cc))
			if (c.isOwn() == own)
				sum += c.getCount();
		return sum;
	}

	/** Another printing of {@link #CARD_ID}'s card name is not in the fixtures: two printings of Forest are. */
	private List<IMagicCard> printingsOf(String name, int atLeast) {
		List<IMagicCard> res = new ArrayList<>(dm.getMagicDBStore().getCandidates(name));
		assertTrue("fixtures hold several printings of " + name, res.size() >= atLeast);
		return res;
	}

	private void add(CardCollection cc, IMagicCard printing, int count, boolean own, boolean proxy) {
		MagicCardPhysical c = new MagicCardPhysical(printing, cc.getLocation());
		c.setOwn(own);
		c.setCount(count);
		c.setProxy(proxy);
		dm.add(c);
	}

	public void testOtherPrintingsAndProxiesFillACardTogether() {
		List<IMagicCard> forests = printingsOf("Forest", 3);
		add(deck, forests.get(0), 3, false, false);
		add(binder, forests.get(1), 1, true, false);
		add(box, forests.get(2), 1, true, true);
		add(box, forests.get(0), 1, true, false);
		Plan plan = DeckMaterializer.plan(deck);
		Requirement r = only(plan);
		assertEquals(3, r.getSources().size());
		assertEquals(DeckMaterializer.Match.SAME_PRINT, r.getSources().get(0).match);
		assertEquals(DeckMaterializer.Match.OTHER_PRINT, r.getSources().get(1).match);
		plan.chooseObvious(); // every copy is needed
		assertTrue(plan.isComplete());
		assertEquals(1, plan.getChosenProxies());
		DeckMaterializer.apply(plan);
		assertEquals(3, count(deck, true));
		assertEquals(3, cards(deck).size()); // one pile per printing picked
		assertEquals(0, cards(binder).size());
		assertEquals(0, cards(box).size());
	}

	public void testTwoLinesOfOneCardShareItsCopies() {
		List<IMagicCard> forests = printingsOf("Forest", 2);
		add(deck, forests.get(0), 2, false, false);
		add(deck, forests.get(1), 2, false, false);
		add(binder, forests.get(1), 3, true, false);
		add(box, forests.get(0), 1, true, false);
		Plan plan = DeckMaterializer.plan(deck);
		assertEquals(2, plan.getRequirements().size());
		assertEquals(0, plan.getMissing());
		plan.chooseRemaining();
		assertTrue(plan.isComplete());
		for (Requirement r : plan.getRequirements())
			for (Source s : r.getSources())
				assertTrue("no pile is taken twice", s.getFree() >= 0);
		DeckMaterializer.apply(plan);
		assertEquals(4, count(deck, true));
		assertEquals(0, cards(binder).size());
		assertEquals(0, cards(box).size());
	}

	public void testCopiesTakenByOneLineAreNotFreeForTheOther() {
		List<IMagicCard> forests = printingsOf("Forest", 2);
		add(deck, forests.get(0), 1, false, false);
		add(deck, forests.get(1), 1, false, false);
		add(binder, forests.get(0), 1, true, false);
		Plan plan = DeckMaterializer.plan(deck);
		assertEquals(1, plan.getMissing());
		Requirement first = plan.getRequirements().get(0);
		Requirement second = plan.getRequirements().get(1);
		first.choose(first.getSources().get(0), 1);
		second.choose(second.getSources().get(0), 1);
		assertEquals(0, second.getChosen());
		assertEquals(1, second.getMissing());
	}

	/** The only requirement of the plan, with the sources of this test's own lists. */
	private Requirement only(Plan plan) {
		assertEquals(1, plan.getRequirements().size());
		return plan.getRequirements().get(0);
	}

	private static Source source(Requirement r, CardCollection list) {
		for (Source s : r.getSources())
			if (s.list.getLocation().equals(list.getLocation()))
				return s;
		fail("no source in " + list);
		return null;
	}

	public void testOfferedOnlyForBoxedVirtualMainDecks() {
		assertTrue(DeckMaterializer.isOffered(deck));
		assertFalse(DeckMaterializer.isOffered(binder));
		assertFalse(DeckMaterializer.isOffered(sideboardOf(deck)));
		deck.getStorageInfo().setBoxed(false);
		assertFalse(DeckMaterializer.isOffered(deck));
	}

	public void testReadOnlyDeckIsRefused() {
		assertNull(DeckMaterializer.veto(deck));
		deck.getStorageInfo().setReadOnly(true);
		assertNotNull(DeckMaterializer.veto(deck));
	}

	public void testMissingCardsKeepThePlanIncomplete() {
		add(deck, 3, false, null);
		add(binder, 1, true, null);
		add(box, 1, false, null); // not owned: not a source
		Plan plan = DeckMaterializer.plan(deck);
		Requirement r = only(plan);
		assertEquals(3, r.getNeeded());
		assertEquals(1, r.getAvailable());
		assertEquals(2, r.getMissing());
		plan.chooseRemaining();
		assertFalse(plan.isComplete());
		try {
			DeckMaterializer.apply(plan);
			fail("materialized with missing cards");
		} catch (MagicException e) {
			// good
		}
		assertTrue(deck.isVirtual());
		assertTrue(deck.isBoxed());
		assertEquals(1, count(binder, true));
		assertEquals(3, count(deck, false));
	}

	public void testARealChoiceIsLeftToTheUser() {
		add(deck, 2, false, null);
		add(binder, 2, true, "from the binder");
		add(box, 2, true, "from the box");
		Plan plan = DeckMaterializer.plan(deck);
		plan.chooseObvious();
		assertEquals(0, only(plan).getChosen());
		assertFalse(plan.isComplete());
	}

	public void testEveryCopyNeededIsChosenWithoutAsking() {
		add(deck, 3, false, null);
		add(binder, 2, true, null);
		add(box, 1, true, null);
		Plan plan = DeckMaterializer.plan(deck);
		plan.chooseObvious();
		assertTrue(plan.isComplete());
	}

	public void testChoiceIsLimitedToWhatIsNeeded() {
		add(deck, 2, false, null);
		add(binder, 5, true, null);
		add(box, 5, true, null);
		Requirement r = only(DeckMaterializer.plan(deck));
		r.choose(source(r, binder), 4);
		assertEquals(2, r.getChosen());
		r.choose(source(r, box), 1);
		assertEquals(2, r.getChosen());
		assertEquals(0, source(r, box).getChosen());
	}

	public void testApplyMovesTheChosenCopies() {
		add(deck, 3, false, "deck note");
		add(binder, 2, true, "from the binder");
		add(box, 4, true, "from the box");
		Plan plan = DeckMaterializer.plan(deck);
		Requirement r = only(plan);
		r.choose(source(r, binder), 2);
		r.choose(source(r, box), 1);
		assertTrue(plan.isComplete());
		DeckMaterializer.apply(plan);

		assertFalse(deck.isVirtual());
		assertFalse(deck.isBoxed());
		assertEquals(3, count(deck, true));
		assertEquals(0, count(deck, false));
		assertEquals(0, cards(binder).size()); // emptied: removed
		assertEquals(3, count(box, true)); // lowered
		for (MagicCardPhysical c : cards(deck))
			assertFalse("the owned copy keeps its own data", "deck note".equals(c.getComment()));
	}

	public void testSideboardBecomesOwnedToo() {
		CardCollection sideboard = sideboardOf(deck);
		add(deck, 1, false, null);
		add(sideboard, 2, false, null);
		add(binder, 3, true, null);
		Plan plan = DeckMaterializer.plan(deck);
		assertEquals(3, only(plan).getNeeded());
		plan.chooseObvious();
		DeckMaterializer.apply(plan);

		assertFalse(sideboard.isVirtual());
		assertEquals(1, count(deck, true));
		assertEquals(2, count(sideboard, true));
		assertEquals(0, cards(binder).size());
	}

	public void testOwnedDeckIsASource() {
		add(deck, 1, false, null);
		CardCollection other = create(true, false);
		add(other, 1, true, null);
		Plan plan = DeckMaterializer.plan(deck);
		plan.chooseObvious();
		DeckMaterializer.apply(plan);
		assertEquals(1, count(deck, true));
		assertEquals(0, cards(other).size());
	}

	public void testReadOnlyCollectionIsNotASource() {
		add(deck, 1, false, null);
		add(binder, 1, true, null);
		binder.getStorageInfo().setReadOnly(true);
		Requirement r = only(DeckMaterializer.plan(deck));
		assertEquals(0, r.getSources().size());
		assertEquals(1, r.getReadOnlyCopies());
		assertEquals(1, r.getMissing());
	}

	public void testChangedSourceStopsEverything() {
		add(deck, 1, false, null);
		add(binder, 1, true, null);
		Plan plan = DeckMaterializer.plan(deck);
		plan.chooseObvious();
		dm.remove(cards(binder).get(0));
		try {
			DeckMaterializer.apply(plan);
			fail("materialized from a copy that is gone");
		} catch (MagicException e) {
			// good
		}
		assertTrue(deck.isVirtual());
		assertEquals(1, count(deck, false));
	}

	public void testEmptyExtraEntryNeedsNothingAndBecomesOwn() {
		CardCollection extra = create(deck.getLocation().toExtra().getName(), true, true);
		add(extra, 0, false, null);
		add(deck, 1, false, null);
		add(binder, 1, true, null);
		Plan plan = DeckMaterializer.plan(deck);
		assertEquals(1, plan.getNeeded());
		plan.chooseObvious();
		DeckMaterializer.apply(plan);
		Location loc = extra.getLocation();
		assertEquals(1, cards(extra).size());
		assertTrue(loc + " entry is Own", cards(extra).get(0).isOwn());
	}

	public void testTheCopiesOfAProtectedDeckCannotBeTaken() {
		CardCollection locked = create(true, true);
		locked.getStorageInfo().setBoxed(true);
		add(locked, 1, false, null);
		locked.getStorageInfo().setReadOnly(true);
		add(deck, 1, false, null);
		add(binder, 1, true, null);

		Requirement r = only(DeckMaterializer.plan(deck));
		assertEquals(1, r.getProtectedCopies());
		assertEquals(1, r.getMissing());

		add(box, 1, true, null); // a second copy: one is free
		Plan plan = DeckMaterializer.plan(deck);
		plan.chooseRemaining();
		assertTrue(plan.isComplete());
		assertEquals(1, plan.getChosen());

		locked.getStorageInfo().setReadOnly(false); // unlocked: nothing is held
		assertEquals(0, only(DeckMaterializer.plan(deck)).getProtectedCopies());
	}

	public void testAProtectedDecksCardCannotBeMovedFromACollectionIntoADeck() {
		CardCollection locked = create(true, true);
		locked.getStorageInfo().setBoxed(true);
		add(locked, 1, false, null);
		locked.getStorageInfo().setReadOnly(true);
		CardCollection owned = create(true, false);
		add(binder, 1, true, null);
		List<IMagicCard> copy = new ArrayList<>(cards(binder));

		assertNotNull(ProtectedCopies.moveVeto(copy, owned.getStore()));
		try {
			dm.moveCards(copy, owned.getStore());
			fail("the move must be refused");
		} catch (MagicException e) {
			assertEquals(1, count(binder, true));
		}
		assertNull("between collections", ProtectedCopies.moveVeto(copy, box.getStore()));

		add(box, 1, true, null); // a second copy: one can go
		assertNull(ProtectedCopies.moveVeto(copy, owned.getStore()));
		List<IMagicCard> both = new ArrayList<>(copy);
		both.addAll(cards(box));
		assertNotNull("but not both", ProtectedCopies.moveVeto(both, owned.getStore()));
	}

	public void testAProtectedDecksCardCannotBeDeleted() {
		CardCollection locked = create(true, true);
		locked.getStorageInfo().setBoxed(true);
		add(locked, 1, false, null);
		locked.getStorageInfo().setReadOnly(true);
		add(binder, 2, true, null);
		MagicCardPhysical pile = cards(binder).get(0);

		assertNotNull(ProtectedCopies.removeVeto(cards(binder)));
		assertNull("one is spare", ProtectedCopies.countVeto(cards(binder), 1));
		assertNotNull(ProtectedCopies.countVeto(cards(binder), 0));
		dm.setField(pile, MagicCardField.COUNT, 1);
		try {
			dm.setField(pile, MagicCardField.COUNT, 0);
			fail("the last copy must stay");
		} catch (MagicException e) {
			assertEquals(1, pile.getCount());
		}

		locked.getStorageInfo().setReadOnly(false);
		assertNull(ProtectedCopies.removeVeto(cards(binder)));
	}

	public void testAProtectedDecksCopyCannotBecomeAProxy() {
		CardCollection locked = create(true, true);
		locked.getStorageInfo().setBoxed(true);
		add(locked, 1, false, null);
		locked.getStorageInfo().setReadOnly(true);
		add(binder, 1, true, null);
		MagicCardPhysical real = cards(binder).get(0);
		try {
			dm.setField(real, MagicCardField.PROXY, Boolean.TRUE);
			fail("the copy must stay real");
		} catch (MagicException e) {
			assertFalse(real.isProxy());
		}
		MagicCardPhysical fake = new MagicCardPhysical(real, box.getLocation());
		fake.setProxy(true);
		dm.add(fake);
		assertNull("a proxy can always go", ProtectedCopies.removeVeto(cards(box)));

		add(box, 1, true, null); // a second real copy
		List<IMagicCard> mixed = new ArrayList<>(cards(box));
		assertNull("the proxy does not count with the spare copy", ProtectedCopies.removeVeto(mixed));
	}
}
