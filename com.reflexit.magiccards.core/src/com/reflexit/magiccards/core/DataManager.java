/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed DataManager.add/remove/moveCards (generic collection and store parameters)
 *     Rémi Dutil (2026) - typed generics and removed unused code to fix compilation warnings
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - move(): a failed add puts the card back in its list
 *     Rémi Dutil (2026) - removed a leftover XXX mark
 *     Rémi Dutil (2026) - syncInitDb(): prices are announced once, by initialize()
 *     Rémi Dutil (2026) - a move that would take a protected deck's card out of the collections is refused
 *******************************************************************************/

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - added relocateTo(File): getModelRoot() is a
 *                         lazily-initialized, process-wide singleton locked
 *                         in by whichever caller reaches it first in a given
 *                         JVM, so a "JUnit Plug-in Test" suite where some
 *                         earlier test class touches DataManager before a
 *                         later one gets to set ma.magiccards.area has no
 *                         way to redirect root afterward - reset(File) can't
 *                         be used for this against a real, populated
 *                         database since it deletes dir first. relocateTo()
 *                         does the same root-swap + store reload as reset()
 *                         but without the deletion, safe to point at an
 *                         existing directory.
 *     Rémi Dutil (2026) - strict move / copy (see OwnershipRules): move never
 *                         owned -> virtual, and a virtual card moved into a
 *                         non-virtual list becomes Own; copy
 *                         never owned -> non-virtual (always blocked now, the
 *                         "Allow to copy non-virtual cards" preference is
 *                         gone), the copy takes the destination's ownership
 *     Rémi Dutil (2026) - reconcile(): a card id Scryfall merged into another one
 *                         is linked to the card that replaced it (ScryfallMigrations)
 *     Rémi Dutil (2026) - owned (non-virtual) decks: copy / move refuse cards that
 *                         would create owned cards, setField(COUNT) refuses a
 *                         count increase (OwnershipRules)
 *     Rémi Dutil (2026) - For Trade collections: add/copy/move/import tag every card, a proxy is
 *                         refused, the fortrade tag cannot be removed (ForTradeRules)
 *     Rémi Dutil (2026) - TRACE_SETFIELD: timing of the steps of setField (slow count change diagnosis)
 *     Rémi Dutil (2026) - copyCards()/moveCards(): dropped an unused isUnsorted() read
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - removed materialize(), replaced by DeckMaterializer
 *     Rémi Dutil (2026) - a card added / moved into an extra list replaces the count-0 entries of the same token
 *     Rémi Dutil (2026) - a count cannot drop below what a protected deck needs, nor its copy become a proxy
 *     Rémi Dutil (2026) - a card id of another face resolves to the first face; such copies are moved to it
 */

package com.reflexit.magiccards.core;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.reflexit.magiccards.core.exports.ImportUtils;
import com.reflexit.magiccards.core.model.CardFaces;
import com.reflexit.magiccards.core.model.CardGroup;
import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator;
import com.reflexit.magiccards.core.model.DigitalRules;
import com.reflexit.magiccards.core.model.ForTradeRules;
import com.reflexit.magiccards.core.model.ICardHandler;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.IMagicCardPhysical;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardList;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.OwnershipRules;
import com.reflexit.magiccards.core.model.Predicate;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.core.model.nav.ProtectedCopies;
import com.reflexit.magiccards.core.model.nav.ModelRoot;
import com.reflexit.magiccards.core.model.storage.AbstractFilteredCardStore;
import com.reflexit.magiccards.core.model.storage.AbstractMultiStore;
import com.reflexit.magiccards.core.model.storage.CollectionCardStore;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;
import com.reflexit.magiccards.core.model.storage.IDbPriceStore;
import com.reflexit.magiccards.core.model.storage.ILocatable;
import com.reflexit.magiccards.core.model.xml.DbMultiFileCardStore;
import com.reflexit.magiccards.core.model.xml.XmlCardHolder;
import com.reflexit.magiccards.core.sync.ScryfallMigrations;

public class DataManager {
	/** Trace flag: each card reconciled with the database. */
	static boolean TRACE_RECONCILE = false;
	public static final String ID = "com.reflexit.magiccards.core";
	public static final Set<? extends ICardField> COUNT_FIELDSET = Collections.singleton(MagicCardField.COUNT);
	private static DataManager instance = new DataManager();
	private ICardHandler handler;
	private ModelRoot root;
	private HashMap<String, IMagicCard> links = new HashMap<>();

	/** Which lists the owned counts of a printing add up: all of them, the paper ones only, or the digital ones only. */
	public enum OwnedKind {
		ALL, PAPER, DIGITAL
	}

	private volatile OwnedKind ownedKind = OwnedKind.ALL;
	/** The copies of one printing in the lists of the current {@link #ownedKind}, built when asked and dropped when the links change. */
	private final java.util.Map<String, CardGroup> kindLinks = new java.util.concurrent.ConcurrentHashMap<>();

	/**
	 * Makes the owned counts (the Own column, Collector's totals and percentages) add up only the copies
	 * that sit in paper lists, or only those in digital lists. {@link OwnedKind#ALL} is the default and
	 * the way it always was; the views must be refreshed after a change.
	 */
	public void setOwnedKind(OwnedKind kind) {
		this.ownedKind = kind == null ? OwnedKind.ALL : kind;
		kindLinks.clear();
	}

	public OwnedKind getOwnedKind() {
		return ownedKind;
	}
	private Thread initThread;
	private Object initThreadLock = new Object();

	/**
	 * Lightweight startup-progress channel for the database load. The core plugin
	 * is kept Eclipse-free, so this exposes plain values rather than an
	 * {@code IProgressMonitor}; the RCP splash handler polls them while it holds
	 * the splash screen open during {@link #syncInitDb()}.
	 */
	private static volatile int initWorked;
	private static volatile int initTotal;
	private static volatile String initTask = "";
	private static volatile boolean dbFullyLoaded;

	/** Called by the database loaders to publish progress during {@link #syncInitDb()}. */
	public static void reportInit(int worked, int total, String task) {
		initWorked = worked;
		initTotal = total;
		if (task != null)
			initTask = task;
	}

	public static int getInitWorked() {
		return initWorked;
	}

	public static int getInitTotal() {
		return initTotal;
	}

	public static String getInitTask() {
		return initTask;
	}

	/** {@code true} once {@link #syncInitDb()} has finished (or failed). */
	public static boolean isDbFullyLoaded() {
		return dbFullyLoaded;
	}

	// Overall startup progress is reported on a fixed 0..INIT_SCALE scale so the
	// splash bar advances smoothly across the phases of syncInitDb() instead of
	// jumping 0->100 per phase.
	public static final int INIT_SCALE = 1000;
	private static final int BAND_SEED_START = 20;
	private static final int BAND_SEED_END = 90;
	private static final int BAND_DB_START = 90;
	private static final int BAND_DB_END = 700;
	private static final int BAND_PRICE_START = 700;
	private static final int BAND_PRICE_END = 800;
	private static final int BAND_RECONCILE_START = 850;
	private static final int BAND_RECONCILE_END = INIT_SCALE;

	private static int band(int start, int end, long done, long total) {
		return total > 0 ? start + (int) ((long) (end - start) * Math.min(done, total) / total) : start;
	}

	/** {@code "(3/500)  "} count prefix, or {@code ""} when the total is unknown. */
	private static String count(int done, int total) {
		return total > 0 ? "(" + done + "/" + total + ")  " : "";
	}

	/** Per-edition progress while seeding set files (before the main load). */
	public static void reportDbSeed(int done, int total, String setName) {
		reportInit(band(BAND_SEED_START, BAND_SEED_END, done, total), INIT_SCALE,
				count(done, total) + (setName == null ? "Preparing sets…" : "Preparing " + setName));
	}

	/** Per-set progress from the card-database loader, mapped into the card-DB band. */
	public static void reportDbLoad(int setsDone, int setsTotal, String setName) {
		reportInit(band(BAND_DB_START, BAND_DB_END, setsDone, setsTotal), INIT_SCALE,
				count(setsDone, setsTotal) + (setName == null ? "Loading card database…" : "Loading " + setName));
	}

	/** Per-file progress while loading cached prices. */
	public static void reportPriceLoad(int done, int total) {
		reportInit(band(BAND_PRICE_START, BAND_PRICE_END, done, total), INIT_SCALE,
				count(done, total) + "Loading prices…");
	}

	/** Per-card progress from reconcile(), mapped into the reconcile band. */
	private static void reportReconcile(int done, int total) {
		reportInit(band(BAND_RECONCILE_START, BAND_RECONCILE_END, done, total), INIT_SCALE,
				"Linking collections to cards…");
	}

	private DataManager() {
		MagicLogger.debug("Data Manager instance " + this.hashCode());
		handler = new XmlCardHolder();
	}

	public static final DataManager getInstance() {
		return instance;
	}

	public static final ICardHandler getCardHandler() {
		return instance.handler;
	}

	public ICardStore<IMagicCard> getLibraryCardStore() {
		return handler.getLibraryCardStore();
	}

	public IDbCardStore<IMagicCard> getMagicDBStore() {
		return handler.getMagicDBStore();
	}

	public static IDbPriceStore getDBPriceStore() {
		return instance.handler.getDBPriceStore();
	}

	public boolean isInitialized() {
		return root != null;
	}

	public ModelRoot getModelRoot() {
		if (root != null)
			return root;
		synchronized (this) {
			if (root == null)
				root = ModelRoot.getInstance(FileUtils.getMagicCardsDir());
			return root;
		}
	}

	public ICardStore<IMagicCard> getCardStore(Location to) {
		return getCardHandler().getCardStore(to);
	}

	public void reset(File dir) {
		synchronized (this) {
			System.setProperty("ma.magiccards.area", dir.getAbsolutePath());
			FileUtils.deleteTree(dir);
			if (root == null) {
				root = ModelRoot.getInstance(dir);
				return;
			}
			root.resetRoot(dir);
		}
		((DbMultiFileCardStore) (getCardHandler().getMagicDBStore())).reload();
		((AbstractFilteredCardStore<?>) (getCardHandler().getLibraryFilteredStore())).reload();
		reconcile();
	}

	public void reset() {
		reset(getRootDir());
	}

	/**
	 * Like {@link #reset(File)}, but never deletes anything under {@code dir} -
	 * for pointing at an existing, real database (e.g. a developer's own
	 * runtime workspace) rather than a disposable, test-owned directory that is
	 * safe to wipe and rebuild. {@link #getModelRoot()} is a lazily-initialized,
	 * process-wide singleton: whichever caller reaches it FIRST in a given JVM
	 * locks in whatever {@code FileUtils.getMagicCardsDir()} resolved to at that
	 * moment, and nothing after that first call can change it just by setting
	 * {@code ma.magiccards.area} later - that property is only consulted on the
	 * very first access. This forces root back onto {@code dir} regardless of
	 * who won that race (a plugin's own eager startup load, an unrelated test
	 * that happened to run first in the same suite, ...), without touching
	 * anything on disk.
	 */
	public void relocateTo(File dir) {
		synchronized (this) {
			System.setProperty("ma.magiccards.area", dir.getAbsolutePath());
			if (root == null) {
				root = ModelRoot.getInstance(dir);
				return;
			}
			root.resetRoot(dir);
		}
		((DbMultiFileCardStore) (getCardHandler().getMagicDBStore())).reload();
		((AbstractFilteredCardStore<?>) (getCardHandler().getLibraryFilteredStore())).reload();
		reconcile();
	}

	public File getRootDir() {
		File rootDir = getModelRoot().getRootDir();
		if (rootDir == null)
			throw new NullPointerException();
		return rootDir;
	}

	boolean copyCards(Collection<IMagicCard> cards, ICardStore<IMagicCard> store, Location to) {
		if (store == null)
			throw new NullPointerException();
		boolean virtual = store.isVirtual();
		ArrayList<IMagicCard> list = new ArrayList<>(cards.size());
		for (IMagicCard card : cards) {
			String digitalVeto = DigitalRules.addVeto(card, store);
			if (digitalVeto != null)
				throw new MagicException(digitalVeto);
			String deckVeto = OwnershipRules.ownedDeckVeto(card, store, false);
				if (deckVeto != null)
					throw new MagicException(deckVeto);
				// never owned -> non-virtual (it would be counted twice); every other
			// copy takes the destination's ownership (see OwnershipRules)
			if (!virtual && card instanceof MagicCardPhysical && ((MagicCardPhysical) card).isOwn())
				throw new MagicException(OwnershipRules.NO_COPY_OWNED_TO_OWNED);
			MagicCardPhysical phi = new MagicCardPhysical(card, to, virtual);
			list.add(phi);
		}
		return add(list, store);
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	public boolean copyCards(Collection cards1, ICardStore<IMagicCard> sto) {
		return copyCards(cards1, sto, sto.getLocation());
	}

	/**
	 * Using card representation create proper link to base or find actuall base
	 * card to replace fake one
	 *
	 * @param input
	 * @return
	 */
	public Collection<IMagicCard> resolve(Collection<IMagicCard> input) {
		return resolve(input, new ArrayList<>(), getMagicDBStore());
	}

	private Collection<IMagicCard> resolve(Collection<IMagicCard> input, Collection<IMagicCard> output, ICardStore<?> db) {
		for (Object element : input) {
			IMagicCard card = (IMagicCard) element;
			if (card instanceof CardGroup) {
				resolve(((CardGroup) card).getChildren(), output, db);
			} else {
				// Need to repair references to MagicCard instances
				IMagicCard cardRes = resolve(card, db);
				if (cardRes != null)
					output.add(cardRes);
			}
		}
		return output;
	}

	private Collection<IMagicCard> resolve(ICard[] input, Collection<IMagicCard> output, ICardStore<?> db) {
		for (ICard card : input) {
			if (card instanceof CardGroup) {
				resolve(((CardGroup) card).getChildren(), output, db);
			} else {
				// Need to repair references to MagicCard instances
				IMagicCard cardRes = resolve((IMagicCard) card, db);
				if (cardRes != null)
					output.add(cardRes);
			}
		}
		return output;
	}

	public IMagicCard resolve(IMagicCard card, ICardStore<?> db) {
		if (card instanceof MagicCard) {
			card = dbCard(db, card.getCardId());
			return card;
		} else if (card instanceof MagicCardPhysical) {
			IMagicCard base = dbCard(db, card.getCardId());
			if (base != null) {
				((MagicCardPhysical) card).setMagicCard((MagicCard) base);
			} else {
				return null;
			}
		}
		return card;
	}

	/** The database card of an id; the id of another face of a card gives its first face, the one to collect. */
	private static IMagicCard dbCard(ICardStore<?> db, String id) {
		return CardFaces.firstFace((IMagicCard) db.getCard(id), other -> (IMagicCard) db.getCard(other));
	}

	/**
	 * Copies recorded on another face of a card (lists made when those faces could be added) move to the first
	 * face.
	 *
	 * @return whether any copy moved
	 */
	private static boolean moveToFirstFaces(List<IMagicCard> cards, ICardStore<?> db) {
		boolean moved = false;
		for (IMagicCard card : cards) {
			if (!(card instanceof MagicCardPhysical) || card.getCardId() == null)
				continue;
			IMagicCard first = dbCard(db, card.getCardId());
			if (first != null && !card.getCardId().equals(first.getCardId())) {
				((MagicCardPhysical) card).setMagicCard((MagicCard) first);
				moved = true;
			}
		}
		return moved;
	}

	public boolean moveCards(Collection<IMagicCard> cards1, ICardStore<IMagicCard> sto) {
		return moveCards(cards1, sto, sto.getLocation());
	}

	boolean moveCards(Collection<? extends IMagicCard> cards, ICardStore<IMagicCard> store, Location to) {
		if (store == null)
			throw new NullPointerException();
		String protectedVeto = ProtectedCopies.moveVeto(cards, store);
		if (protectedVeto != null)
			throw new MagicException(protectedVeto);
		boolean virtual = store.isVirtual();
		ArrayList<IMagicCard> list = new ArrayList<>(cards.size());
		for (Object card2 : cards) {
			IMagicCard card = (IMagicCard) card2;
			String digitalVeto = DigitalRules.addVeto(card, store);
			if (digitalVeto != null)
				throw new MagicException(digitalVeto);
			String deckVeto = OwnershipRules.ownedDeckVeto(card, store, true);
			if (deckVeto != null)
				throw new MagicException(deckVeto);
			MagicCardPhysical phi = new MagicCardPhysical(card, to, virtual);
			if (card instanceof MagicCardPhysical) {
				if (((IMagicCardPhysical) card).isOwn()) {
					if (virtual)
						throw new MagicException(OwnershipRules.NO_MOVE_OWNED_TO_VIRTUAL);
					phi.setOwn(true);
				} else {
					// virtual into a non-virtual list: it has been bought / printed,
					// so it becomes Own (the UI confirms before calling this)
					phi.setOwn(!virtual);
				}
			}
			list.add(phi);
		}
		boolean res = add(list, store, cards);
		if (res) {
			Location from = getLocation(cards);
			if (from != null) { // optimization
				ICardStore<IMagicCard> sfrom2 = getCardStore(from);
				if (sfrom2 != null) {
					remove(cards, sfrom2);
				}
			} else {
				for (Object card2 : cards) {
					IMagicCard card = (IMagicCard) card2;
					if (!(card instanceof MagicCardPhysical))
						continue;
					MagicCardPhysical mcp = (MagicCardPhysical) card;
					remove(mcp);
				}
			}
		}
		return res;
	}

	public Location getLocation(Collection<? extends IMagicCard> cards) {
		Location from = null;
		for (Object card2 : cards) {
			IMagicCard card = (IMagicCard) card2;
			if (!(card instanceof MagicCardPhysical))
				break;
			Location from2 = ((MagicCardPhysical) card).getLocation();
			if (from2 != null) {
				if (from == null)
					from = from2;
				else if (!from.equals(from2)) {
					from = null;
					break;
				}
			}
		}
		return from;
	}

	public List<IMagicCard> splitCards(Collection<IMagicCard> cards1, int count) {
		Collection<IMagicCard> cards = expandGroups(cards1);
		List<IMagicCard> x = new ArrayList<>();
		for (IMagicCard o : cards) {
			if (o instanceof MagicCardPhysical) {
				MagicCardPhysical mcp = (MagicCardPhysical) o;
				MagicCardPhysical toMove = split(mcp, count);
				if (toMove != null)
					x.add(toMove);
			} else if (o instanceof MagicCard) {
				for (int i = 0; i < count; i++) {
					x.add(o);
				}
			}
		}
		return x;
	}

	public List<IMagicCard> splitCards(Map<IMagicCard, Integer> countMap) {
		List<IMagicCard> x = new ArrayList<>();
		for (IMagicCard o : countMap.keySet()) {
			int count = countMap.get(o);
			if (o instanceof MagicCardPhysical) {
				MagicCardPhysical mcp = (MagicCardPhysical) o;
				MagicCardPhysical toMove = split(mcp, count);
				if (toMove != null)
					x.add(toMove);
			} else if (o instanceof MagicCard) {
				for (int i = 0; i < count; i++) {
					x.add(o);
				}
			}
		}
		return x;
	}

	public boolean add(Collection<? extends IMagicCard> list, ICardStore<IMagicCard> store) {
		return add(list, store, Collections.<IMagicCard> emptyList());
	}

	/** @param moved the cards {@code list} was made from, when they are about to leave their list */
	private boolean add(Collection<? extends IMagicCard> list, ICardStore<IMagicCard> store,
			Collection<? extends IMagicCard> moved) {
		for (Object card : list) {
			String digitalVeto = DigitalRules.addVeto(card, store);
			if (digitalVeto != null)
				throw new MagicException(digitalVeto);
			String tradeVeto = ForTradeRules.addVeto(card, store);
			if (tradeVeto != null)
				throw new MagicException(tradeVeto);
		}
		// a For Trade collection: every card that comes in is for trade
		for (Object card : list)
			ForTradeRules.prepare(card, store);
		removeReplacedAccessories(list, store, moved);
		boolean res = store.addAll(list);
		reconcile(list);
		return res;
	}

	/**
	 * Cards coming into a deck's extra list take the place of its count-0 entries of the same token. A store
	 * of several lists takes each card to the list the card names.
	 */
	private void removeReplacedAccessories(Collection<? extends IMagicCard> incoming, ICardStore<IMagicCard> store,
			Collection<? extends IMagicCard> keep) {
		Map<Location, List<IMagicCard>> extras = new HashMap<>();
		for (IMagicCard card : incoming) {
			Location loc = store.getLocation();
			if (store instanceof AbstractMultiStore && card instanceof MagicCardPhysical)
				loc = ((MagicCardPhysical) card).getLocation();
			if (loc != null && loc.isExtra())
				extras.computeIfAbsent(loc, k -> new ArrayList<>()).add(card);
		}
		for (Map.Entry<Location, List<IMagicCard>> e : extras.entrySet()) {
			ICardStore<IMagicCard> extra = store instanceof AbstractMultiStore ? getCardStore(e.getKey()) : store;
			if (extra == null)
				continue;
			List<IMagicCard> replaced = DeckAccessoriesPopulator.replacedBy(extra.getCards(), e.getValue(), keep);
			if (!replaced.isEmpty())
				remove(replaced, extra);
		}
	}

	public void remove(Collection<? extends IMagicCard> list, ICardStore<IMagicCard> store) {
		if (list == null) {
			store.removeAll();
			reconcile();
		} else {
			store.removeAll(list);
			reconcile(list);
		}
	}

	public void remove(MagicCardPhysical mcp) {
		Location from = mcp.getLocation();
		ICardStore<IMagicCard> store = getCardStore(from);
		if (store == null)
			throw new IllegalArgumentException("Cannot find store for " + from);
		store.remove(mcp);
		reconcile(mcp);
	}

	public boolean add(MagicCardPhysical mcp) {
		Location loc = mcp.getLocation();
		ICardStore<IMagicCard> store = getCardStore(loc);
		if (store == null)
			throw new IllegalArgumentException("Cannot find store for " + store);
		String digitalVeto = DigitalRules.addVeto(mcp, store);
		if (digitalVeto != null)
			throw new MagicException(digitalVeto);
		String tradeVeto = ForTradeRules.addVeto(mcp, store);
		if (tradeVeto != null)
			throw new MagicException(tradeVeto);
		ForTradeRules.prepare(mcp, store);
		List<IMagicCard> one = Collections.<IMagicCard> singletonList(mcp);
		removeReplacedAccessories(one, store, one);
		boolean res = store.add(mcp);
		reconcile(mcp);
		return res;
	}

	public void move(MagicCardPhysical card, Location toLoc) {
		// check before the card leaves its list: add() would refuse it too late
		String digitalVeto = DigitalRules.addVeto(card, getCardStore(toLoc));
		if (digitalVeto != null)
			throw new MagicException(digitalVeto);
		String tradeVeto = ForTradeRules.addVeto(card, getCardStore(toLoc));
		if (tradeVeto != null)
			throw new MagicException(tradeVeto);
		Location from = card.getLocation();
		remove(card);
		card.setLocation(toLoc);
		try {
			add(card);
		} catch (RuntimeException e) {
			// the add failed after the card left its list: put it back, then report the failure
			card.setLocation(from);
			try {
				add(card);
			} catch (RuntimeException restore) {
				e.addSuppressed(restore);
			}
			throw e;
		}
	}

	public MagicCardPhysical split(MagicCardPhysical card, int right) {
		if (!card.isMigrated())
			throw new IllegalArgumentException("Has to be migrated first");
		if (right <= 0)
			return null;
		if (right >= card.getCount())
			return null;
		Location loc = card.getLocation();
		ICardStore<IMagicCard> cardStore = getCardStore(loc);
		if (cardStore == null)
			throw new IllegalArgumentException("Cannot find store for " + cardStore);
		int left = card.getCount() - right;
		Set<MagicCardField> fieldSet = Collections.singleton(MagicCardField.COUNT);
		MagicCardPhysical card2;
		if (cardStore instanceof CollectionCardStore) {
			// Never move or re-sort the source pile: lower its count where it
			// sits and drop the new pile directly behind it.
			card.setCount(left);
			cardStore.update(card, fieldSet);
			card2 = ((CollectionCardStore) cardStore).addRightAfter(card, right);
		} else {
			card2 = new MagicCardPhysical(card, card.getLocation());
			card.setCount(left);
			card2.setCount(right);
			cardStore.update(card, fieldSet);
			cardStore.setMergeOnAdd(false);
			cardStore.add(card2);
			cardStore.setMergeOnAdd(!cardStore.isUnsorted());
		}
		updateList(cardStore.getCards(card.getCardId()), fieldSet);
		return card2;
	}

	public void updateMCP(MagicCardPhysical mcp, Set<? extends ICardField> fieldSet) {
		Location loc = mcp.getLocation();
		ICardStore<IMagicCard> store = getCardStore(loc);
		if (store == null)
			throw new IllegalArgumentException("Cannot find store for " + store);
		store.update(mcp, fieldSet);
		reconcile(mcp);
	}

	public void updateMC(MagicCard mc, Set<? extends ICardField> fieldSet) {
		getMagicDBStore().update(mc, fieldSet);
	}

	public void setField(MagicCardPhysical mc, ICardField field, Object newValue) {
		setField(null, mc, field, newValue);
	}

	/** [perf] times the steps of {@link #setField}, to find what makes a count change slow. */
	public static boolean TRACE_SETFIELD = false;

	private static void strace(String step, long startNanos) {
		if (TRACE_SETFIELD)
			MagicLogger.log("[perf] setField " + step + ": " + (System.nanoTime() - startNanos) / 1000000 + " ms");
	}

	public void setField(ICardStore<IMagicCard> cardStore, MagicCardPhysical mc, ICardField field, Object newValue) {
		long perfT = System.nanoTime();
		Object oldValue = mc.get(field);
		if ((newValue != null && newValue.equals(oldValue)) || (newValue == null && oldValue == null))
			return;
		if (field == MagicCardField.COUNT && oldValue instanceof Number && newValue instanceof Number) {
			// an owned deck's counts only change by moving cards in or out
			ICardStore<?> where = cardStore != null ? cardStore : getCardStore(mc.getLocation());
			String veto = OwnershipRules.countChangeVeto(where, ((Number) oldValue).intValue(),
					((Number) newValue).intValue());
			if (veto == null)
				veto = ProtectedCopies.countVeto(Collections.singletonList(mc), ((Number) newValue).intValue());
			if (veto != null)
				throw new MagicException(veto);
		}
		if (field == MagicCardField.PROXY && newValue != null && Boolean.parseBoolean(newValue.toString())) {
			String veto = ProtectedCopies.removeVeto(Collections.singletonList(mc));
			if (veto != null)
				throw new MagicException(veto);
		}
		ICardStore<?> where = cardStore != null || mc.getLocation() == null ? cardStore : getCardStore(mc.getLocation());
		String digitalVeto = DigitalRules.fieldVeto(where, field, newValue);
		if (digitalVeto != null)
			throw new MagicException(digitalVeto);
		String tradeVeto = ForTradeRules.fieldVeto(where, field, newValue);
		if (tradeVeto != null)
			throw new MagicException(tradeVeto);
		strace("vetoes", perfT);
		perfT = System.nanoTime();
		mc.set(field, newValue);
		if (cardStore == null) {
			Location loc = mc.getLocation();
			cardStore = getCardStore(loc);
			if (cardStore == null)
				throw new IllegalArgumentException("Cannot find store for " + cardStore);
		}
		strace("find store " + cardStore.getClass().getSimpleName(), perfT);
		perfT = System.nanoTime();
		cardStore.update(mc, Collections.singleton(field));
		strace("cardStore.update", perfT);
		perfT = System.nanoTime();
		reconcile(mc);
		strace("reconcile", perfT);
	}

	public void update(ICardStore<IMagicCard> cardStore, Set<? extends ICardField> fieldSet) {
		cardStore.updateList(null, fieldSet);
		reconcile(cardStore);
	}

	public void update(IMagicCard card, Set<? extends ICardField> fieldSet) {
		if (card instanceof MagicCard) {
			updateMC((MagicCard) card, fieldSet);
		} else if (card instanceof MagicCardPhysical) {
			updateMCP((MagicCardPhysical) card, fieldSet);
		} else {
			// ignore
		}
	}

	public void updateList(Collection<IMagicCard> list, Set<? extends ICardField> fieldSet) {
		if (list == null || list.isEmpty()) {
			getMagicDBStore().updateList(null, fieldSet);
			reconcile();
		} else {
			IMagicCard card = list.iterator().next();
			if (card instanceof ILocatable) {
				Location loc = ((ILocatable) card).getLocation();
				ICardStore<IMagicCard> store = getCardStore(loc);
				if (store == null)
					throw new IllegalArgumentException("Cannot find store for " + loc);
				store.updateList(list, fieldSet);
			} else {
				getMagicDBStore().updateList(list, fieldSet);
			}
			reconcile(list);
		}
	}

	/**
	 * Repairs back link between base cards and physical cards, expensive since it
	 * reads whole database
	 */
	public void reconcile() {
		links.clear();
		kindLinks.clear();
		ICardStore<IMagicCard> lib = getLibraryCardStore();
		ICardStore<?> db = getMagicDBStore();
		db.initialize();
		reconcile(lib);
	}

	public void reconcile(Iterable<? extends IMagicCard> cards) {
		if (cards == null)
			return;
		ICardStore<?> db = getMagicDBStore();
		ICardStore<?> library = getLibraryCardStore();
		List<IMagicCard> list = new MagicCardList(cards).getList();
		if (moveToFirstFaces(list, db))
			library.reindex(); // indexed by card id
		int total = list.size();
		int done = 0;
		for (Object card : list) {
			// Need to repair references to MagicCard instances
			if (card instanceof MagicCardPhysical) {
				MagicCardPhysical mcp = (MagicCardPhysical) card;
				if (mcp.getName() != null) {
					reconcile(mcp, db, library, false);
				}
			}
			if ((++done & 0x3ff) == 0)
				reportReconcile(done, total);
		}
		Collection<IMagicCard> list2 = new MagicCardList(list).getMagicBaseList();
		getMagicDBStore().updateList(list2, Collections.singleton(MagicCardField.OWN_COUNT));
	}

	private void reconcile(MagicCardPhysical mcp) {
		reconcile(mcp, getMagicDBStore(), getLibraryCardStore(), true);
	}

	private void reconcile(MagicCardPhysical mcp, ICardStore<?> db, ICardStore<?> library, boolean update) {
		if (TRACE_RECONCILE)
			MagicLogger.log("reconcile " + mcp + " " + System.identityHashCode(mcp));
		String id = mcp.getCardId();
		if (id == null)
			return;
		MagicCard base = (MagicCard) dbCard(db, id);
		if (base != null) {
			mcp.setMagicCard(base);
			id = mcp.getCardId();
		} else {

			// A card id Scryfall merged into another one (see ScryfallMigrations): link to
			// the card that replaced it
			String replacement = ScryfallMigrations.newIdFor(id);
			MagicCard merged = replacement == null ? null : (MagicCard) db.getCard(replacement);
			if (merged != null) {
				mcp.setMagicCard(merged);
			} else {
				// RD To allow automatic "link" for collections and decks using different ids
				// This is not "updating" the source file, just linking them
				ImportUtils.updateCardReference(mcp);
			}

			id = mcp.getCardId();
			if (id == null)
				return;
			base = (MagicCard) db.getCard(id);
			if (base != null) {
				mcp.setMagicCard(base);
			} else {
				MagicLogger.log("Cannot reconsile after retry " + mcp);
			}

		}
		CardGroup realcards = new CardGroup(MagicCardField.ID, mcp.getName());
		realcards.addAll(library.getCards(id));
		links.put(id, realcards);
		kindLinks.remove(id);
		if (update)
			update(mcp.getBase(), Collections.singleton(MagicCardField.OWN_COUNT));
	}

	/** Every copy of the printing in any list, whatever {@link #setOwnedKind}: what the Proxier and the Buyer count with. */
	public CardGroup getAllRealCards(MagicCard mc) {
		String id = mc.getCardId();
		return links.containsKey(id) ? (CardGroup) links.get(id) : null;
	}

	public CardGroup getRealCards(MagicCard mc) {
		String id = mc.getCardId();
		if (links.containsKey(id)) {
			CardGroup all = (CardGroup) links.get(id);
			OwnedKind kind = ownedKind;
			if (kind == OwnedKind.ALL)
				return all;
			CardGroup part = kindLinks.get(id);
			if (part == null) {
				part = new CardGroup(MagicCardField.ID, mc.getName());
				java.util.HashMap<Location, Boolean> digitalLists = new java.util.HashMap<>();
				for (ICard child : all.getChildren()) {
					Location where = child instanceof MagicCardPhysical ? ((MagicCardPhysical) child).getLocation() : null;
					Boolean digital = digitalLists.get(where);
					if (digital == null) {
						digital = DigitalRules.isDigital(where);
						digitalLists.put(where, digital);
					}
					if (digital == (kind == OwnedKind.DIGITAL))
						part.add(child);
				}
				kindLinks.put(id, part);
			}
			return part;
		}
		return null;
	}

	public boolean waitForInit(int sec) {
		IDbCardStore<IMagicCard> magicDBStore = getMagicDBStore();
		synchronized (magicDBStore) {
			if (!magicDBStore.isInitialized())
				asyncInitDb();
			while (!magicDBStore.isInitialized() && sec-- > 0) {
				try {
					magicDBStore.wait(1000);
				} catch (InterruptedException e) {
					break;
				}
			}
			return magicDBStore.isInitialized();
		}
	}

	public void syncInitDb() {
		MagicLogger.traceStart("syncDb");
		try {
			reportInit(0, INIT_SCALE, "Scanning card folders…");
			getModelRoot();
			reportInit(BAND_SEED_START, INIT_SCALE, "Preparing sets…");
			// getMagicDBStore().initialize() loads every <DB>/*.xml (reportDbLoad).
			// An empty <DB> dir just means the database has not been downloaded yet.
			getMagicDBStore().initialize();
			reportInit(BAND_PRICE_START, INIT_SCALE, "Loading prices…");
			getDBPriceStore().initialize();
			reportInit(BAND_PRICE_END, INIT_SCALE, "Loading your collections…");
			getCardHandler().getLibraryCardStore().initialize();
			reportInit(BAND_RECONCILE_START, INIT_SCALE, "Linking collections to cards…");
			reconcile();
		} finally {
			reportInit(INIT_SCALE, INIT_SCALE, "Ready");
			dbFullyLoaded = true;
			MagicLogger.traceEnd("syncDb");
		}
	}

	public void asyncInitDb() {
		synchronized (initThreadLock) {
			if (initThread == null) {
				MagicLogger.trace("sync db thread");
				initThread = new Thread("Init DB") {
					@Override
					public void run() {
						syncInitDb();
						initThread = null;
					}
				};
				initThread.start();
			} else {
				MagicLogger.trace("sync db bailed");
				return;
			}
		}
	}

	public File getPricesDir() {
		File dir = getModelRoot().getMagicDBContainer().getFile();
		File pricesDir = new File(dir, "prices");
		if (!pricesDir.exists())
			pricesDir.mkdirs();
		return pricesDir;
	}

	public File getTablesDir() {
		File dir = getModelRoot().getMagicDBContainer().getFile();
		File pricesDir = new File(dir, "tables");
		if (!pricesDir.exists())
			pricesDir.mkdirs();
		return pricesDir;
	}

	public static Collection<IMagicCard> expandGroups(Collection<?> cards) {
		Collection<IMagicCard> result = new ArrayList<>(cards.size());
		expandGroups(result, cards, new CardGroup.NonGroupPredicate());
		return result;
	}

	public static Collection<?> expandGroups(Collection<?> result, Collection<?> cards) {
		return expandGroups(result, cards, new CardGroup.NonGroupPredicate());
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static Collection expandGroups(Collection result, Collection cards, Predicate<Object> filter) {
		for (Object o : cards) {
			if (filter.test(o))
				result.add(o);
			if (o instanceof CardGroup)
				expandGroups(result, ((CardGroup) o).getChildren(), filter);
		}
		return result;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static Collection expandGroups(Collection result, ICard[] cards, Predicate<Object> filter) {
		for (ICard o : cards) {
			if (filter.test(o))
				result.add(o);
			if (o instanceof CardGroup)
				expandGroups(result, ((CardGroup) o).getChildren(), filter);
		}
		return result;
	}
}
