
/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - genuine (proxy-excluded) own-count coverage
 *     Rémi Dutil (2026) - owned (non-virtual) deck rules: no created cards, no count increase
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - added testMoveToAnotherList and testMoveThatFailsKeepsTheCardInItsList
 */

package com.reflexit.magiccards.core;

import static org.junit.Assert.assertNotEquals;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;

import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.magiccards.core.test.assist.Profiler;
import com.reflexit.unittesting.TestFileUtils;

import junit.framework.TestCase;

@FixMethodOrder(MethodSorters.JVM)
public class DataManagerTest extends TestCase {
	private DataManager dm;
	static final String CARD_ID_MYSTICDECREE = "8b069e6a-2c0e-4fc9-8e19-08bf1245a6c0";
	private MagicCardPhysical card;
	private CardCollection deck2;
	private CardCollection deck1;
	private ICardStore<IMagicCard> store2;
	static boolean reset = true;
	static int i = 0;

	static void init() {
		if (reset) {
			TestFileUtils.resetDb();
			reset = false;
		}
	}

	@Override
	protected void setUp() throws Exception {
		init();
		dm = DataManager.getInstance();
		dm.waitForInit(10);
		dm.getLibraryCardStore();
		deck1 = createDeck(true);
		deck2 = createDeck(true);
		store2 = deck2.getStore();
		card = phyCard(CARD_ID_MYSTICDECREE, deck1.getLocation());
		dm.add(card);
	}

	@Override
	protected void tearDown() throws Exception {
		deck1.remove();
		deck2.remove();
		super.tearDown();
	}

	public CardCollection createDeck(boolean vir) {
		i++;
		CardCollection deck2 = dm.getModelRoot().getDeckContainer().addDeck("bla" + i, false, vir);

		// Storage now exists because associate() has already run.
		IStorageInfo info = deck2.getStorageInfo();
		assertNotNull(info);

		info.setVirtual(vir);
		info.setType(IStorageInfo.DECK_TYPE);

		return deck2;
	}

	public MagicCardPhysical phyCard(String cardId, Location loc) {
		IMagicCard base = dm.getMagicDBStore().getCard(cardId);
		assertNotNull("Cannot find " + cardId + " " + FileUtils.getMagicCardsDir() + " " + dm.getMagicDBStore().size(),
				base);
		MagicCardPhysical card = new MagicCardPhysical(base, loc);
		card.setOwn(true);
		card.setCount(1);
		return card;
	}

	@Test
	public void testMoveToAnotherList() {
		card.setOwn(true);
		setVirtual(false);
		dm.move(card, deck2.getLocation());
		assertEquals(0, deck1.getStore().size());
		assertEquals(1, store2.size());
		assertEquals(deck2.getLocation(), card.getLocation());
	}

	@Test
	public void testMoveThatFailsKeepsTheCardInItsList() {
		// the destination has no store: the add fails after the card left its list
		Location ghost = Location.valueOf("no such list");
		Location from = card.getLocation();
		try {
			dm.move(card, ghost);
			fail("moved to a list that does not exist");
		} catch (RuntimeException e) {
			// good: the move is refused
		}
		assertEquals("the card is still in its list", 1, deck1.getStore().size());
		assertEquals(from, card.getLocation());
	}

	@Test
	public void testSplitCard() {
		card.setCount(2);
		MagicCardPhysical left = dm.split(card, 1);
		assertEquals(1, left.getCount());
		assertEquals(1, card.getCount());
		card.setCount(2);
		assertEquals(1, left.getCount());
	}

	@Test
	public void testSplitCard4() {
		card.setCount(4);
		MagicCardPhysical left = dm.split(card, 2);
		assertEquals(2, left.getCount());
		assertEquals(2, card.getCount());
		card.setCount(3);
		assertEquals(2, left.getCount());
		assertEquals(3, card.getCount());
	}

	@Test
	public void testSplitCardMore() {
		card.setCount(2);
		MagicCardPhysical left = dm.split(card, 2);
		assertNull(left);
	}

	@Test
	public void testCopyCards() {
		card.setOwn(false);
		setVirtual(true);
		dm.copyCards(Collections.singletonList(card), store2);
		assertEquals(1, store2.size());
		MagicCardPhysical card1 = getFirst();
		assertNotEquals(card, card1);
		assertTrue(card + " vs " + card1, card.matching(card1));
	}

	protected MagicCardPhysical getFirst() {
		MagicCardPhysical card1 = (MagicCardPhysical) store2.iterator().next();
		return card1;
	}

	protected void setVirtual(boolean vir) {
		//deck2.setVirtual(vir);
		deck2.remove();
		deck2 = createDeck(vir);
		store2 = deck2.getStore();
	}

	@Test
	public void testCopyCardsOwn() {
		card.setOwn(true);
		setVirtual(true);
		dm.copyCards(Collections.singletonList(card), store2);
		assertEquals(1, store2.size());
		MagicCardPhysical card1 = getFirst();
		assertNotEquals(card, card1);
		assertTrue(card + " vs " + card1, card.getBase().equals(card1.getBase()));
		assertFalse(card.isOwn() == card1.isOwn());
	}

	@Test
	public void testCopyCardsVi() {
		// owned -> non-virtual is always refused (it would be counted twice)
		card.setOwn(true);
		setVirtual(false);
		try {
			dm.copyCards(Collections.singletonList(card), store2);
			fail("Should throw ex");
		} catch (MagicException e) {
			// good
		}
	}

	/** Replaces the destination by a (non-)virtual COLLECTION - the way cards are bought / printed. */
	protected void useCollection(boolean vir) {
		deck2.remove();
		i++;
		deck2 = dm.getModelRoot().getCollectionsContainer().addDeck("blc" + i, false, vir);
		IStorageInfo info = deck2.getStorageInfo();
		assertNotNull(info);
		info.setVirtual(vir);
		info.setType(IStorageInfo.COLLECTION_TYPE);
		store2 = deck2.getStore();
	}

	@Test
	public void testCopyCardsVirOwn() {
		// virtual -> non-virtual collection is allowed (bought / printed): the copy is owned
		card.setOwn(false);
		useCollection(false);
		dm.copyCards(Collections.singletonList(card), store2);
		assertEquals(1, store2.size());
		assertTrue(getFirst().isOwn());
	}

	@Test
	public void testMoveCardsVirOwn() {
		// a virtual card moved into a non-virtual collection becomes Own (bought / printed)
		card.setOwn(false);
		useCollection(false);
		dm.moveCards(Collections.singletonList(card), store2);
		assertEquals(1, store2.size());
		assertTrue(getFirst().isOwn());
	}

	@Test
	public void testOwnedDeckRefusesCopyOfVirtualAndDbCards() {
		// an owned (non-virtual) deck never receives created cards
		card.setOwn(false);
		setVirtual(false);
		try {
			dm.copyCards(Collections.singletonList(card), store2);
			fail("virtual card copied into an owned deck");
		} catch (MagicException e) {
			assertEquals(com.reflexit.magiccards.core.model.OwnershipRules.NO_ADD_TO_OWNED_DECK, e.getMessage());
		}
		try {
			dm.copyCards(list(card.getBase()), store2);
			fail("database card copied into an owned deck");
		} catch (MagicException e) {
			// good
		}
		assertEquals(0, store2.size());
	}

	@Test
	public void testOwnedDeckRefusesMoveOfVirtualAndDbCards() {
		card.setOwn(false);
		setVirtual(false);
		try {
			dm.moveCards(Collections.singletonList(card), store2);
			fail("virtual card moved into an owned deck would become Own");
		} catch (MagicException e) {
			// good
		}
		try {
			dm.moveCards(list(card.getBase()), store2);
			fail("database card moved into an owned deck");
		} catch (MagicException e) {
			// good
		}
		assertEquals(0, store2.size());
		assertEquals(1, deck1.getStore().size()); // nothing was taken away either
	}

	@Test
	public void testOwnedDeckAcceptsMovedOwnedCards() {
		card.setOwn(true);
		setVirtual(false);
		dm.moveCards(Collections.singletonList(card), store2);
		assertEquals(0, deck1.getStore().size());
		assertEquals(1, store2.size());
		assertTrue(getFirst().isOwn());
	}

	@Test
	public void testOwnedDeckRefusesAnyCountChange() {
		card.setOwn(true);
		card.setCount(3);
		setVirtual(false);
		dm.moveCards(Collections.singletonList(card), store2);
		MagicCardPhysical inDeck = getFirst();
		assertEquals(3, inDeck.getCount());
		// more would create owned cards, fewer would destroy them: cards only move out
		for (int wanted : new int[] { 4, 2, 0 }) {
			try {
				dm.setField(store2, inDeck, MagicCardField.COUNT, wanted);
				fail("a count change in an owned deck must be refused: " + wanted);
			} catch (MagicException e) {
				assertEquals(com.reflexit.magiccards.core.model.OwnershipRules.NO_COUNT_CHANGE_IN_OWNED_DECK,
						e.getMessage());
			}
			assertEquals(3, inDeck.getCount());
		}
	}

	@Test
	public void testOwnedDeckRefusesDeletingCards() {
		setVirtual(false);
		assertNotNull(com.reflexit.magiccards.core.model.OwnershipRules.removeVeto(store2));
		setVirtual(true);
		assertNull(com.reflexit.magiccards.core.model.OwnershipRules.removeVeto(store2));
		useCollection(false);
		assertNull("a collection may delete cards", com.reflexit.magiccards.core.model.OwnershipRules.removeVeto(store2));
	}

	@Test
	public void testVirtualDeckAndCollectionStillAcceptMoreCopies() {
		card.setOwn(false);
		setVirtual(true);
		dm.moveCards(Collections.singletonList(card), store2);
		MagicCardPhysical inDeck = getFirst();
		dm.setField(store2, inDeck, MagicCardField.COUNT, 4);
		assertEquals(4, inDeck.getCount());
		useCollection(false);
		card.setOwn(true);
		dm.copyCards(list(card.getBase()), store2); // from the database: how a collection gets cards
		assertEquals(1, store2.size());
		dm.setField(store2, getFirst(), MagicCardField.COUNT, 5);
		assertEquals(5, getFirst().getCount());
	}

	//
	// @Test
	// public void testInstantiateCollectionOfIMagicCard() {
	// fail("Not yet implemented");
	// }
	//
	// @Test
	// public void testInstantiateIMagicCardICardStore() {
	// fail("Not yet implemented");
	// }
	//
	@Test
	public void testMoveCardsVirVir() {
		card.setOwn(false);
		setVirtual(true);
		dm.moveCards(Collections.singletonList(card), store2);
		assertEquals(1, deck1.getStore().size());
		assertEquals(1, store2.size());
		MagicCardPhysical card1 = getFirst();
		assertTrue(card + " vs " + card1, card.matching(card1));
	}

	@Test
	public void testMoveCards() {
		card.setOwn(true);
		setVirtual(false);
		dm.moveCards(Collections.singletonList(card), store2);
		assertEquals(0, deck1.getStore().size());
		assertEquals(1, store2.size());
		MagicCardPhysical card1 = getFirst();
		assertTrue(card + " vs " + card1, card.matching(card1));
	}

	@Test
	public void testMoveCards2() {
		card.setOwn(true);
		setVirtual(false);
		dm.moveCards(Collections.singletonList(card), store2);
		assertEquals(0, deck1.getStore().size());
		assertEquals(1, store2.size());
		MagicCardPhysical card1 = getFirst();
		assertTrue(card + " vs " + card1, card.matching(card1));
	}

	@Test
	public void testMoveCardsSep() {
		card.setOwn(true);
		setVirtual(false);
		CardCollection deck3 = createDeck(true);
		MagicCardPhysical cardA = phyCard(CARD_ID_MYSTICDECREE, deck3.getLocation());
		cardA.setCount(2);
		dm.add(cardA);
		assertEquals(1, deck1.getStore().size());
		assertEquals(1, deck3.getStore().size());
		dm.moveCards(list(card, cardA), store2);
		assertEquals(0, deck1.getStore().size());
		assertEquals(0, deck3.getStore().size());
		assertEquals(1, store2.size());
		MagicCardPhysical card1 = getFirst();
		assertTrue(card + " vs " + card1, card.matching(card1));
		assertEquals(3, card1.getCount());
	}

	@Test
	public void testMoveCardsDB() {
		card.setOwn(false);
		dm.moveCards(list(card.getBase()), store2);
		assertEquals(1, deck1.getStore().size());
		assertEquals(1, store2.size());
		MagicCardPhysical card1 = getFirst();
		assertTrue(card + " vs " + card1, card.matching(card1));
		assertEquals(1, card1.getCount());
	}

	private Collection<IMagicCard> list(IMagicCard... args) {
		ArrayList<IMagicCard> list = new ArrayList<>();
		for (IMagicCard object : args) {
			list.add(object);
		}
		return list;
	}

	@Test
	public void testMoveCardsOwnVir() {
		card.setOwn(true);
		setVirtual(true);
		try {
			dm.moveCards(Collections.singletonList(card), store2);
			fail();
		} catch (MagicException e) {
			// good
		}
	}

	@Test
	public void testAddMagicCardPhysical() {
		MagicCardPhysical cardA = phyCard(CARD_ID_MYSTICDECREE, deck2.getLocation());
		cardA.setCount(2);
		MagicCard base = cardA.getBase();
		int x = base.getOwnCount();
		dm.add(cardA);
		MagicCardPhysical card1 = getFirst();
		assertTrue(cardA + " vs " + card1, card.matching(card1));
		assertEquals(x + 2, base.getOwnCount());
	}

	@Test
	public void testGenuineOwnCountExcludesProxies() {
		MagicCard base = card.getBase(); // setUp: 1 genuine copy of MYSTICDECREE in deck1
		int startOwn = base.getOwnCount();
		assertEquals("no proxies yet", startOwn, base.getGenuineOwnCount());
		assertEquals(1, base.getGenuineOwnUnique());

		assertTrue(base.hasGenuineOwnedCopy());

		MagicCardPhysical proxy = phyCard(CARD_ID_MYSTICDECREE, deck2.getLocation());
		proxy.setCount(3);
		proxy.setProxy(true);
		dm.add(proxy);

		assertEquals("a proxy still counts as a card you physically have", startOwn + 3, base.getOwnCount());
		assertEquals("the genuine count ignores proxy copies", startOwn, base.getGenuineOwnCount());
		assertEquals("still own a genuine copy", 1, base.getGenuineOwnUnique());
		assertTrue("owned as both genuine and proxy", base.hasGenuineOwnedCopy());

		dm.remove(card); // drop the only genuine copy
		assertEquals(3, base.getOwnCount());
		assertEquals("no genuine copy left", 0, base.getGenuineOwnCount());
		assertEquals(0, base.getGenuineOwnUnique());
		assertFalse("only a proxy copy remains", base.hasGenuineOwnedCopy());
	}

	@Test
	public void testCountZeroOwnedPileDoesNotSkewGenuineUnique() {
		// a count-0 owned (non-proxy) pile must count the same for own-unique and
		// genuine-own-unique - toggling "Count Proxies" should not move it
		MagicCardPhysical zero = phyCard(CARD_ID_MYSTICDECREE, deck2.getLocation());
		zero.setCount(0);
		dm.add(zero);
		MagicCard base = zero.getBase();
		assertTrue(base.hasGenuineOwnedCopy());
		assertEquals(base.getOwnUnique(), base.getGenuineOwnUnique());
	}

	@Test
	public void testGenuineOwnTotalAllIgnoresProxies() {
		MagicCard base = card.getBase(); // setUp: 1 genuine MYSTICDECREE in deck1
		int start = base.getGenuineOwnTotalAll();
		assertEquals("no proxies yet", base.getOwnTotalAll(), start);

		MagicCardPhysical proxy = phyCard(CARD_ID_MYSTICDECREE, deck2.getLocation());
		proxy.setCount(4);
		proxy.setProxy(true);
		dm.add(proxy);

		assertEquals("proxies bump the plain cross-collection total", start + 4, base.getOwnTotalAll());
		assertEquals("genuine cross-collection total ignores them", start, base.getGenuineOwnTotalAll());
	}

	@Test
	public void testEveryProxyOnlyCardDropsFromGroupGenuineUnique() {
		// mirrors the Collector: own a proxy-only copy of several distinct cards
		// and confirm the grouped genuine-unique total is lower by exactly that
		// many (the "Count Proxies" toggle delta)
		java.util.List<MagicCard> picks = new ArrayList<>();
		for (IMagicCard c : dm.getMagicDBStore()) {
			if (c instanceof MagicCard && !c.getCardId().equals(CARD_ID_MYSTICDECREE)) {
				picks.add((MagicCard) c);
				if (picks.size() == 5)
					break;
			}
		}
		assertEquals(5, picks.size());
		for (MagicCard mc : picks) {
			MagicCardPhysical p = new MagicCardPhysical(mc, deck2.getLocation());
			p.setOwn(true);
			p.setCount(1);
			p.setProxy(true);
			dm.add(p);
		}
		for (MagicCard mc : picks) {
			assertTrue("owned: " + mc.getName(), mc.getOwnCount() > 0);
			assertFalse("proxy-only is not genuine: " + mc.getName(), mc.hasGenuineOwnedCopy());
		}
		com.reflexit.magiccards.core.model.storage.IFilteredCardStore<?> fs = DataManager.getCardHandler()
				.getMagicDBFilteredStoreWorkingCopy();
		fs.update();
		com.reflexit.magiccards.core.model.CardGroup root = (com.reflexit.magiccards.core.model.CardGroup) fs
				.getCardGroupRoot();
		int own = root.getOwnUnique();
		int genuine = root.getGenuineOwnUnique();
		assertEquals("all 5 proxy-only cards drop from the genuine count", own - 5, genuine);
	}

	@Test
	public void testAddICardStoreCollection() {
		MagicCardPhysical cardA = phyCard(CARD_ID_MYSTICDECREE, deck2.getLocation());
		dm.add(Collections.singleton(cardA), store2);
		MagicCardPhysical card1 = getFirst();
		assertTrue(cardA + " vs " + card1, card.matching(card1));
	}

	@Test
	public void testRemoveICardStoreCollection() {
		assertEquals(1, deck1.getStore().size());
		dm.remove(Collections.singleton(card), deck1.getStore());
		assertEquals(0, deck1.getStore().size());
	}

	@Test
	public void testRemoveMagicCardPhysical() {
		MagicCard base = card.getBase();
		card.setOwn(true);
		int x = base.getOwnCount();
		assertEquals(1, deck1.getStore().size());
		dm.remove(card);
		assertEquals(0, deck1.getStore().size());
		assertEquals(x - 1, base.getOwnCount());
	}

	// @Test
	// public void testUpdateMagicCardPhysical() {
	// fail("Not yet implemented");
	// }
	//
	// @Test
	// public void testUpdateMagicCard() {
	// fail("Not yet implemented");
	// }
	//
	// @Test
	// public void testUpdateICardStoreMagicCardPhysical() {
	// fail("Not yet implemented");
	// }
	//
	// @Test
	// public void testUpdateIMagicCard() {
	// fail("Not yet implemented");
	// }
	//
	// @Test
	// public void testUpdateList() {
	// fail("Not yet implemented");
	// }
	//
	// @Test
	// public void testReconcile() {
	// fail("Not yet implemented");
	// }
	//
	// @Test
	// public void testReconcileIterable() {
	// fail("Not yet implemented");
	// }
	@Test
	public void testInitProgressChannel() {
		DataManager.reportInit(30, 120, "phase x");
		assertEquals(30, DataManager.getInitWorked());
		assertEquals(120, DataManager.getInitTotal());
		assertEquals("phase x", DataManager.getInitTask());
	}

	@Test
	public void testSyncInitDbCompletesProgress() {
		dm.syncInitDb();
		assertTrue(DataManager.isDbFullyLoaded());
		assertEquals(DataManager.INIT_SCALE, DataManager.getInitTotal());
		assertEquals(DataManager.getInitTotal(), DataManager.getInitWorked());
	}

	@Test
	public void testMaterialize() {
		MagicCardPhysical card2 = new MagicCardPhysical(card, deck2.getLocation());
		card2.setOwn(false);
		Collection<? extends IMagicCard> materialize = dm.materialize(Collections.singletonList(card2),
				deck1.getStore());
		assertEquals(1, materialize.size());
		MagicCardPhysical card1 = (MagicCardPhysical) materialize.iterator().next();
		assertTrue(card + " vs " + card1, card.matching(card1));
		assertEquals(true, card1.isOwn());
	}

	public void testMaterializeCount() {
		dm.remove(card);
		card.setCount(3);
		dm.add(card);
		MagicCardPhysical card2 = new MagicCardPhysical(card, deck2.getLocation());
		card2.setOwn(false);
		card2.setCount(1);
		Collection<? extends IMagicCard> materialize = dm.materialize(Collections.singletonList(card2),
				deck1.getStore());
		assertEquals(1, materialize.size());
		MagicCardPhysical card1 = (MagicCardPhysical) materialize.iterator().next();
		assertTrue(card + " vs " + card1, card.matching(card1));
		assertEquals(1, card1.getCount());
	}

	public void testMaterializeCountMis() {
		card.setCount(1);
		MagicCardPhysical card2 = new MagicCardPhysical(card, deck2.getLocation());
		card2.setOwn(false);
		card2.setCount(3);
		Collection<? extends IMagicCard> materialize = dm.materialize(Collections.singletonList(card2),
				deck1.getStore());
		assertEquals(2, materialize.size());
		MagicCardPhysical card1 = (MagicCardPhysical) materialize.iterator().next();
		assertTrue(card + " vs " + card1, card.matching(card1));
		assertEquals(1, card1.getCount());
	}

	@Test
	public void testMaterializeNotFound() {
		card.setOwn(false);
		Collection<? extends IMagicCard> materialize = dm.materialize(Collections.singletonList(card),
				deck2.getStore());
		assertEquals(1, materialize.size());
		MagicCardPhysical card1 = (MagicCardPhysical) materialize.iterator().next();
		assertTrue(card + " vs " + card1, card.matching(card1));
		assertEquals(false, card1.isOwn());
	}

	@Test
	public void testMaterializeOwnNotFound() {
		card.setOwn(false);
		Collection<? extends IMagicCard> materialize = dm.materialize(Collections.singletonList(card),
				deck2.getStore());
		assertEquals(1, materialize.size());
		MagicCardPhysical card1 = (MagicCardPhysical) materialize.iterator().next();
		assertTrue(card + " vs " + card1, card.matching(card1));
		assertEquals(false, card1.isOwn());
	}

	public void testMaterializeOtherNotOwn() {
		dm.remove(card);
		card.setCount(3);
		card.setOwn(false);
		dm.add(card);
		MagicCardPhysical card2 = new MagicCardPhysical(card, deck2.getLocation());
		card2.setOwn(false);
		card2.setCount(1);
		Collection<? extends IMagicCard> materialize = dm.materialize(Collections.singletonList(card2),
				deck1.getStore());
		assertEquals(1, materialize.size());
		MagicCardPhysical card1 = (MagicCardPhysical) materialize.iterator().next();
		assertTrue(card + " vs " + card1, card.matching(card1));
		assertEquals(1, card1.getCount());
		assertEquals(false, card1.isOwn());
	}

	public void testMaterializeOtherNotOwnAndAnother() {
		dm.remove(card);
		card.setCount(3);
		card.setOwn(false);
		dm.add(card);
		card.setCount(2);
		card.setOwn(true);
		dm.add(card);
		MagicCardPhysical card2 = new MagicCardPhysical(card, deck2.getLocation());
		card2.setOwn(false);
		card2.setCount(1);
		Collection<? extends IMagicCard> materialize = dm.materialize(Collections.singletonList(card2),
				deck1.getStore());
		assertEquals(1, materialize.size());
		MagicCardPhysical card1 = (MagicCardPhysical) materialize.iterator().next();
		assertTrue(card + " vs " + card1, card.matching(card1));
		assertEquals(1, card1.getCount());
		assertEquals(true, card1.isOwn());
	}

	public void testMaterializeOtherNotOwnAndAnother2() {
		dm.remove(card);
		card.setCount(2);
		card.setOwn(true);
		dm.add(card);
		card.setCount(3);
		card.setOwn(false);
		dm.add(card);
		MagicCardPhysical card2 = new MagicCardPhysical(card, deck2.getLocation());
		card2.setOwn(false);
		card2.setCount(1);
		Collection<? extends IMagicCard> materialize = dm.materialize(Collections.singletonList(card2),
				deck1.getStore());
		assertEquals(1, materialize.size());
		MagicCardPhysical card1 = (MagicCardPhysical) materialize.iterator().next();
		assertEquals(1, card1.getCount());
		assertEquals(true, card1.isOwn());
	}

	public static void main(String[] args) {
		Profiler.testTimeAndMem(DataManagerTest::init, 1300, 18 * 1024 * 1024);
		// Profiler.sleep(10 * 1000);
		System.err.println("done");
	}
}
