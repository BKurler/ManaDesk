/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - sanctioned play readiness shown by default
 *     Rémi Dutil (2026) - deck colors shown by default
 *******************************************************************************/
/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - software update check on startup is on by default
 *     Rémi Dutil (2026) - default sorts: Scryfall Database and Gallery by name, release date, set, number; My Cards by location first; Collector by set, number
 *     Rémi Dutil (2026) - Proxy column defaults + collector "count proxies" default
 *     Rémi Dutil (2026) - dropped the stale "-Rating" token from every default
 *                         column-order string - the column itself no longer
 *                         exists (see MagicColumnCollection/CollectorColumnCollection)
 *     Rémi Dutil (2026) - getCollectionStore(): Collection views now persist
 *                         their own column visibility/width/order instead of
 *                         sharing the Deck store
 *     Rémi Dutil (2026) - default-column review across all 8 views: Set and
 *                         Collector's Number now default visible everywhere
 *                         they exist; Artist/Language/Release Date now
 *                         default hidden everywhere (Printings used to show
 *                         all three, Instances Language too); Comment now
 *                         hidden by default in Instances too; Scryfall
 *                         Database's Online Price is now visible by default
 *                         (see also MagicColumnCollection/DeckColumnCollection/
 *                         CollectorColumnCollection/SplitViewer for the
 *                         matching column-availability changes - Location
 *                         dropped from Deck/Collection, Sideboard/Extra/Date/
 *                         User Price dropped from Scryfall Database, Finish
 *                         added to Collector)
 *     Rémi Dutil (2026) - setToDefault() no longer relies on
 *                         preferenceNames() to discover which keys to reset -
 *                         see its own header for why that was unreliable
 *                         (Reset Filter could silently leave a checked
 *                         Finish/Color/etc. box persisted)
 *     Rémi Dutil (2026) - second default-column pass: Printings' Multiverse
 *                         ID and Rarity now hidden by default (identity
 *                         columns Name/Collector's Number/Set already cover
 *                         it); Finish now visible by default in Collection/
 *                         Collector/Instances/My Cards (not Deck - left
 *                         hidden there); Ownership now visible by default in
 *                         Collection/Deck/Instances/My Cards, and dropped
 *                         entirely from Scryfall Database (see SplitViewer);
 *                         Collector's User Price now hidden by default
 *                         (Online Price - market value - is the one meant to
 *                         be seen at a glance there); Online Price now
 *                         visible by default in Printings and My Cards (was
 *                         already visible in Scryfall Database); Release
 *                         Date now visible by default in Scryfall Database
 *     Rémi Dutil (2026) - third pass: Collector's Rarity now hidden by
 *                         default (Set/Collector's Number already identify
 *                         the printing); Count/Location/Condition/Proxy/
 *                         Comment/Special/For Trade dropped entirely from
 *                         Scryfall Database, not just hidden - see
 *                         SplitViewer's NOT_APPLICABLE_TO_DB_BROWSING
 *     Rémi Dutil (2026) - fourth pass: Proxy and Comment now visible by
 *                         default in Collection/Deck/Instances/My Cards
 *     Rémi Dutil (2026) - fifth pass: reordered every LOCAL_COLUMNS default
 *                         (every view except Collector, which keeps its own
 *                         progress-first order) to a single canonical column
 *                         order: Count, Name, Card Id, Set, Collector's
 *                         Number, Ownership, Finish, Proxy, Online Price,
 *                         User Price, Type, Cost, Power, Toughness, Rarity,
 *                         Special, Comment, Color, Color Type, Color
 *                         Identity, Extended Color Identity, Artist,
 *                         Language, Text, Oracle Text, For Trade, Release
 *                         Date - then whatever a view has that isn't on that
 *                         list (Multiverse ID, TCGplayer ID, Location,
 *                         Condition, Legality, Sideboard, Extra, Date)
 *                         appended after, in that same fixed order. Only the
 *                         order changed here - every column's visible/hidden
 *                         default is untouched from the passes above.
 *     Rémi Dutil (2026) - sixth pass: folded every column from the fifth
 *                         pass's leftover bucket into the canonical order
 *                         proper instead of tacking them on at the end -
 *                         Condition now sits right after Finish (before
 *                         Proxy); Multiverse ID/TCGplayer ID/Location/
 *                         Legality now sit right after Language (before
 *                         Text); Sideboard/Extra now sit right after Oracle
 *                         Text (before For Trade); Date now sits right
 *                         before Release Date. Collector's own order gets
 *                         the same treatment, plus Progress/Progress4/Own
 *                         Count/Own Unique/Own Total inserted right after
 *                         Name (before Card Id/Set) - still the one view
 *                         that doesn't follow the shared order as-is.
 *     Rémi Dutil (2026) - SIMULATE_WEB_DOWN default (replaces WORK_OFFLINE).
 *     Rémi Dutil (2026) - PRICE_PROVIDER default from the locale: Cardmarket in
 *                         Europe, TCGplayer elsewhere (PriceSources).
 *     Rémi Dutil (2026) - SETS_BY_RELEASE_DATE: set drop lists sorted by
 *                         release date (oldest first) instead of alphabetically
 *     Rémi Dutil (2026) - ENABLE_DIGITAL default (off): digital cards stay hidden
 *                         unless enabled
 *     Rémi Dutil (2026) - Collector defaults to Group By Set, sets in alphabetical order
 *     Rémi Dutil (2026) - setToDefault(): no save of an in-memory store (no file -
 *                         "File name not specified" from the Location picker)
 *     Rémi Dutil (2026) - getListViewStore() / resetListViewSettings(): a deck's
 *                         or collection's own presentation, grouping and sort
 *     Rémi Dutil (2026) - removed the unused GATHERER_* defaults
 *     Rémi Dutil (2026) - Collector / Instances defaults: card face columns no longer exist there
 *     Rémi Dutil (2026) - Finish now visible by default in Scryfall Database and Deck
 *     Rémi Dutil (2026) - removed the disabled group-by and presentation defaults (the Table presentation is the default)
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - the display currency defaults to the price source's own
 *     Rémi Dutil (2026) - Deck Overview view column and sort defaults
 */
package com.reflexit.magiccards.ui.preferences;

import org.eclipse.core.runtime.preferences.AbstractPreferenceInitializer;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.preference.IPersistentPreferenceStore;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.osgi.service.prefs.BackingStoreException;

import com.reflexit.magiccards.core.FileUtils;
import com.reflexit.magiccards.core.model.FilterField;
import com.reflexit.magiccards.core.model.GroupOrder;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.actions.UnsortAction;
import com.reflexit.magiccards.ui.gallery.GalleryPreferencePage;
import com.reflexit.magiccards.ui.views.Presentation;
import com.reflexit.magiccards.ui.views.instances.InstancesView;
import com.reflexit.magiccards.ui.views.overview.DeckOverviewColumnCollection;
import com.reflexit.magiccards.ui.views.overview.DeckOverviewView;
import com.reflexit.magiccards.ui.views.printings.PrintingsView;

/**
 * Class used to initialize default preference values.
 */
public class PreferenceInitializer extends AbstractPreferenceInitializer {
	private static IPreferenceStore deckStore;
	private static IPreferenceStore collectionStore;
	private static IPreferenceStore libStore;
	private static IPreferenceStore mdbStore;
	private static IPreferenceStore collectorStore;
	private static final String MY_CARRDS_PP_ID = LibViewPreferencePage.PPID;

	/**
	 * The default order of the lists (all ascending, the first column is the main sort): it is both the
	 * stored default sort and what the "Default order" button restores.
	 * Scryfall Database and Gallery: name, oldest printing first, set, collector number.
	 */
	public static final ICardField[] DB_DEFAULT_SORT = { MagicCardField.NAME, MagicCardField.SET_RELEASE,
			MagicCardField.SET, MagicCardField.COLLNUM };
	/** My Cards: location (the Cards Navigator's order), then like the database. */
	public static final ICardField[] LIB_DEFAULT_SORT = { MagicCardField.LOCATION, MagicCardField.NAME,
			MagicCardField.SET_RELEASE, MagicCardField.SET, MagicCardField.COLLNUM };
	/** Collector: set, collector number. */
	public static final ICardField[] COLLECTOR_DEFAULT_SORT = { MagicCardField.SET, MagicCardField.COLLNUM };
	private static final String DECK_VIEW_PP_ID = DeckViewPreferencePage.PPID;
	private static final String COLLECTION_VIEW_PP_ID = CollectionViewPreferencePage.PPID;
	private static final String DB_PP_ID = MagicDbViewPreferencePage.PPID;
	private static final String COLLECTOR_PP_ID = CollectorViewPreferencePage.PPID;

	@Override
	public void initializeDefaultPreferences() {
		IPreferenceStore storeCore = MagicUIActivator.getDefault().getCorePreferenceStore();
		storeCore.setDefault(PreferenceConstants.DIR_MAGICCARDS, FileUtils.MAGICCARDS);
		storeCore.setDefault(PreferenceConstants.DIR_BACKUP, FileUtils.BACKUP);
		IPreferenceStore store = getGlobalStore();
		store.setDefault(PreferenceConstants.CACHE_IMAGES, true);
		store.setDefault(PreferenceConstants.LOAD_IMAGES, true);
		store.setDefault(PreferenceConstants.LOAD_RULINGS, false);
		store.setDefault(PreferenceConstants.LOAD_EXTRAS, false);
		store.setDefault(PreferenceConstants.LOAD_PRINTINGS, false);
		store.setDefault(PreferenceConstants.SHOW_GRID, false);
		store.setDefault(PreferenceConstants.SETS_BY_RELEASE_DATE, false); // alphabetical
		store.setDefault(PreferenceConstants.ENABLE_DIGITAL, false);
		store.setDefault(PreferenceConstants.SHOW_DECK_READINESS, true);
		store.setDefault(PreferenceConstants.SHOW_DECK_COLORS, true);
		store.setDefault(PreferenceConstants.CHECK_FOR_UPDATES, true);
		store.setDefault(PreferenceConstants.CHECK_FOR_CARDS, false);
		store.setDefault(PreferenceConstants.CURRENCY, ""); // the price source's own
		store.setDefault(PreferenceConstants.SIMULATE_WEB_DOWN, false);
		// TCGplayer, or Cardmarket for European users
		store.setDefault(PreferenceConstants.PRICE_PROVIDER,
				com.reflexit.magiccards.core.seller.PriceSources.defaultFor(java.util.Locale.getDefault()));
		store.setDefault(PreferenceConstants.LAST_SELECTION, 205961);
		store.setDefault(PreferenceConstants.COLLECTOR_COUNT_PROXIES, false);
		store.setDefault(PreferenceConstants.COLLECTOR_COUNT_FINISHES_SEPARATELY, false);
		store.setDefault(PreferenceConstants.COLLECTOR_DIGITAL, false);
		// magic store
		getMdbStore().setDefault(PreferenceConstants.LOCAL_COLUMNS,
				"Name,-Card Id,Set,Collector's Number,Finish,Online Price,Type,Cost,Power,Toughness,-Rarity,-Color,"
						+ "-Color Type,-Color Identity,-Extended Color Identity,-Artist,-Language,-Multiverse ID,"
						+ "-TCGplayer ID,-Legality,-Text,-Oracle Text,Release Date");
		getMdbStore().setDefault(PreferenceConstants.LOCAL_SHOW_QUICKFILTER, true);
		getMdbStore().setDefault(PreferenceConstants.SORT_ORDER, UnsortAction.defaultSortString(DB_DEFAULT_SORT));
		getMdbStore().setDefault(PreferenceConstants.PRESENTATION_VIEW, Presentation.TABLE.key());
		// library store
		getLibStore().setDefault(PreferenceConstants.LOCAL_COLUMNS,
				"Count,Name,-Card Id,Set,Collector's Number,Ownership,Finish,Condition,Proxy,Online Price,"
						+ "-User Price,Type,Cost,Power,Toughness,-Rarity,-Special,Comment,-Color,-Color Type,"
						+ "-Color Identity,-Extended Color Identity,-Artist,-Language,-Multiverse ID,-TCGplayer ID,"
						+ "Location,-Legality,-Text,-Oracle Text,-Sideboard,-Extra,-For Trade,-Date,-Release Date");
		getLibStore().setDefault(PreferenceConstants.LOCAL_SHOW_QUICKFILTER, true);
		// My Cards starts in its "Default order" (by name), as the Scryfall Database does
		getLibStore().setDefault(PreferenceConstants.SORT_ORDER, UnsortAction.defaultSortString(LIB_DEFAULT_SORT));
		getLibStore().setDefault(PreferenceConstants.PRESENTATION_VIEW, Presentation.TABLE.key());
		// deck store
		getDeckStore().setDefault(PreferenceConstants.LOCAL_COLUMNS,
				"Count,Name,-Card Id,Set,Collector's Number,Ownership,Finish,Condition,Proxy,-Online Price,"
						+ "-User Price,Type,Cost,Power,Toughness,-Rarity,-Special,Comment,-Color,-Color Type,"
						+ "-Color Identity,-Extended Color Identity,-Artist,-Language,-Multiverse ID,-TCGplayer ID,"
						+ "-Legality,-Text,-Oracle Text,-For Trade,-Date,-Release Date");
		getDeckStore().setDefault(PreferenceConstants.LOCAL_SHOW_QUICKFILTER, false);
		getDeckStore().setDefault(PreferenceConstants.PRESENTATION_VIEW, Presentation.TABLE.key());

		// collection store - same starting point as the deck store, but persisted
		// separately so a change to one doesn't bleed into the other
		getCollectionStore().setDefault(PreferenceConstants.LOCAL_COLUMNS,
				"Count,Name,-Card Id,Set,Collector's Number,Ownership,Finish,Condition,Proxy,-Online Price,"
						+ "-User Price,Type,Cost,Power,Toughness,-Rarity,-Special,Comment,-Color,-Color Type,"
						+ "-Color Identity,-Extended Color Identity,-Artist,-Language,-Multiverse ID,-TCGplayer ID,"
						+ "-Legality,-Text,-Oracle Text,-For Trade,-Date,-Release Date");
		getCollectionStore().setDefault(PreferenceConstants.LOCAL_SHOW_QUICKFILTER, false);
		getCollectionStore().setDefault(PreferenceConstants.PRESENTATION_VIEW, Presentation.TABLE.key());

		// collector store - rows are whole-database printings; the default focuses
		// on the collection side (progress + all the quantities). User Price is
		// available but off by default - Online Price (market value) is the one
		// meant to be seen at a glance; User Price is there for whoever tracks
		// their own valuation instead (see CollectorColumnCollection - no
		// per-copy columns, Finish is the one exception since a printing can
		// offer more than one).
		getCollectorStore().setDefault(PreferenceConstants.LOCAL_COLUMNS,
				"Name,Progress,Progress4,Own Count,Own Unique,Own Total,-Card Id,Set,Collector's Number,Finish,"
						+ "-Online Price,-User Price,-Rarity,-Artist,-Language,-Multiverse ID,-TCGplayer ID,"
						+ "-Release Date");
		getCollectorStore().setDefault(PreferenceConstants.LOCAL_SHOW_QUICKFILTER, true);
		// grouped by set, sets in alphabetical order (the "Set" Group By entry)
		getCollectorStore().setDefault(PreferenceConstants.GROUP_FIELD,
				new GroupOrder(MagicCardField.SET).getKey());
		getCollectorStore().setDefault(PreferenceConstants.SORT_ORDER, UnsortAction.defaultSortString(COLLECTOR_DEFAULT_SORT));
		getCollectorStore().setDefault(PreferenceConstants.PRESENTATION_VIEW, Presentation.TABLE.key());

		// gallery
		IPersistentPreferenceStore gallerySettings = getLocalStore(GalleryPreferencePage.getId());
		gallerySettings.setDefault(PreferenceConstants.LOCAL_SHOW_QUICKFILTER, true);
		gallerySettings.setDefault(PreferenceConstants.SORT_ORDER, UnsortAction.defaultSortString(DB_DEFAULT_SORT));

		// deck overview - one row per deck
		IPersistentPreferenceStore overviewSettings = getLocalStore(DeckOverviewView.ID);
		overviewSettings.setDefault(PreferenceConstants.LOCAL_COLUMNS, DeckOverviewColumnCollection.defaultLayout());
		overviewSettings.setDefault(PreferenceConstants.SORT_ORDER, "deck:up");

		// printings - card-database columns only; no SORT_ORDER default so the
		// list stays in oldest-print-first order until the user sorts a column
		IPersistentPreferenceStore printingsSettings = getLocalStore(PrintingsView.ID);
		printingsSettings.setDefault(PreferenceConstants.LOCAL_COLUMNS,
				"Name,-Card Id,Set,Collector's Number,-Finish,Online Price,-Rarity,-Artist,-Language,"
						+ "-Multiverse ID,-TCGplayer ID,-Release Date");
		printingsSettings.setDefault(PreferenceConstants.PRESENTATION_VIEW, Presentation.TABLE.key());

		// instances - full deck/collection column set: Name, Count, Set, Num,
		// Location first; default row order is by location (handled at the
		// model level in InstancesListControl)
		IPersistentPreferenceStore instancesSettings = getLocalStore(InstancesView.ID);
		instancesSettings.setDefault(PreferenceConstants.LOCAL_COLUMNS,
				"Name,Count,Set,Collector's Number,Location,Ownership,Finish,Condition,Proxy,-Card Id,"
						+ "-Online Price,-User Price,-Rarity,-Special,Comment,-Artist,-Language,-Multiverse ID,"
						+ "-TCGplayer ID,-Sideboard,-Extra,-For Trade,-Date,-Release Date");
		instancesSettings.setDefault(PreferenceConstants.LOCAL_SHOW_QUICKFILTER, false);
		instancesSettings.setDefault(PreferenceConstants.PRESENTATION_VIEW, Presentation.TABLE.key());
	}

	public static IPreferenceStore getGlobalStore() {
		return MagicUIActivator.getDefault().getPreferenceStore();
	}

	public static IPersistentPreferenceStore getLocalStore(String id) {
		if (id == null)
			id = MagicUIActivator.PLUGIN_ID;
		ScopedPreferenceStore store = new ScopedPreferenceStore(InstanceScope.INSTANCE, id);
		return store;
	}

	/** Node name suffix of a deck's / collection's own view settings (see getListViewStore). */
	private static final String LIST_VIEW_SUFFIX = ".view";

	/**
	 * One deck's or collection's own presentation (View As), grouping and sort
	 * - the columns stay in the shared {@link #getLocalStore(String)} of its
	 * view page. Node {@code <pageId>.deck.<listId>.view}, next to the list's
	 * filter node ({@code <pageId>.deck.<name>}). Its defaults are those of the
	 * shared store.
	 */
	public static IPersistentPreferenceStore getListViewStore(String pageId, String listId) {
		// a list id is a path ("Collections/Main"): a '/' would nest the node under
		// one named after the folder, out of reach of resetListViewSettings()
		String flatId = listId.replace('/', '_').replace('\\', '_');
		ScopedPreferenceStore store = new ScopedPreferenceStore(InstanceScope.INSTANCE,
				pageId + ".deck." + flatId + LIST_VIEW_SUFFIX);
		if (com.reflexit.magiccards.ui.views.AbstractMagicCardsListControl.TRACE_VIEW_RESTORE)
			com.reflexit.magiccards.core.MagicLogger.info("[view] list store node " + pageId + ".deck." + flatId
					+ LIST_VIEW_SUFFIX);
		IPreferenceStore shared = getLocalStore(pageId);
		for (String key : new String[] { PreferenceConstants.PRESENTATION_VIEW, PreferenceConstants.GROUP_FIELD,
				PreferenceConstants.SORT_ORDER })
			store.setDefault(key, shared.getDefaultString(key));
		return store;
	}

	/**
	 * Restore Defaults of a view page: every deck's / collection's own grouping
	 * and sort go back to the defaults too (open tabs follow, through their
	 * store listener).
	 */
	public static void resetListViewSettings(String pageId) {
		try {
			// the instance scope root: parent of any plug-in node
			org.osgi.service.prefs.Preferences root = InstanceScope.INSTANCE.getNode(pageId).parent();
			String prefix = pageId + ".deck.";
			for (String name : root.childrenNames()) {
				if (!name.startsWith(prefix) || !name.endsWith(LIST_VIEW_SUFFIX))
					continue;
				org.osgi.service.prefs.Preferences node = root.node(name);
				node.remove(PreferenceConstants.GROUP_FIELD);
				node.remove(PreferenceConstants.SORT_ORDER);
				node.flush();
			}
		} catch (BackingStoreException e) {
			MagicUIActivator.log(e);
		}
	}

	public static IPersistentPreferenceStore getFilterStore(String id) {
		if (id == null)
			id = MagicUIActivator.PLUGIN_ID;
		id += ".filter";
		ScopedPreferenceStore store = new ScopedPreferenceStore(InstanceScope.INSTANCE, id);
		return store;
	}

	public static IEclipsePreferences getPreferences(String id) {
		if (id == null)
			id = MagicUIActivator.PLUGIN_ID;
		return InstanceScope.INSTANCE.getNode(id);
	}

	public static synchronized IPreferenceStore getDeckStore() {
		if (deckStore == null)
			deckStore = getLocalStore(DECK_VIEW_PP_ID);
		return deckStore;
	}

	public static synchronized IPreferenceStore getCollectionStore() {
		if (collectionStore == null)
			collectionStore = getLocalStore(COLLECTION_VIEW_PP_ID);
		return collectionStore;
	}

	public static synchronized IPreferenceStore getLibStore() {
		if (libStore == null) {
			libStore = getLocalStore(MY_CARRDS_PP_ID);
		}
		return libStore;
	}

	public static synchronized IPreferenceStore getMdbStore() {
		if (mdbStore == null)
			mdbStore = getLocalStore(DB_PP_ID);
		return mdbStore;
	}

	public static synchronized IPreferenceStore getCollectorStore() {
		if (collectorStore == null)
			collectorStore = getLocalStore(COLLECTOR_PP_ID);
		return collectorStore;
	}

	/**
	 * Resets every known filter preference on {@code store} back to its
	 * default. Every current caller passes a filter store (Reset Filter,
	 * Restore Defaults, Location filter's own reset), so
	 * {@link FilterField#getAllIds()} - the same authoritative id list
	 * {@code AbstractMagicCardsListControl#storeToMap()} already reads from
	 * to build the live filter - is the right, complete set to clear, unlike
	 * the old {@link #preferenceNames(IPreferenceStore)}-based approach: that
	 * only reset whatever keys a {@link ScopedPreferenceStore}'s own
	 * {@code getPreferenceNodes(false)[0].keys()} happened to enumerate for
	 * THIS particular store instance.
	 * <p>
	 * Explicitly {@code setValue()}s the default STRING rather than calling
	 * {@code store.setToDefault(id)}: confirmed by testing that opening the
	 * Filter dialog and pressing OK - which writes each field's value via
	 * {@code BooleanFieldEditor#doStore()}'s {@code setValue(name, boolean)} -
	 * persists to disk correctly, while the previous {@code setToDefault()}
	 * (a removal, not a value write) did not survive an app restart on this
	 * {@link ScopedPreferenceStore}. Writing the same way the working path
	 * does sidesteps whatever makes {@code setToDefault()} unreliable here.
	 * <p>
	 * Also flushes immediately instead of waiting for the eventual
	 * {@code dispose()}-time save - a Reset Filter that only "sticks" if the
	 * app later closes cleanly is not really reset yet, and every caller of
	 * this method already treats it as an immediate, final action.
	 */
	/** Writes a view setting (sort, grouping) to disk now: it must survive a restart even if the application is not closed normally. */
	public static void saveNow(IPreferenceStore store) {
		if (store instanceof IPersistentPreferenceStore && !(store instanceof org.eclipse.jface.preference.PreferenceStore)) {
			try {
				((IPersistentPreferenceStore) store).save();
			} catch (java.io.IOException e) {
				MagicUIActivator.log(e);
			}
		}
	}

	public static void setToDefault(IPreferenceStore store) {
		for (String id : FilterField.getAllIds()) {
			store.setValue(id, store.getDefaultString(id));
		}
		// an in-memory store (new PreferenceStore(), e.g. the Location picker's
		// page) has no file: saving it only throws "File name not specified"
		if (store instanceof IPersistentPreferenceStore
				&& !(store instanceof org.eclipse.jface.preference.PreferenceStore)) {
			try {
				((IPersistentPreferenceStore) store).save();
			} catch (java.io.IOException e) {
				MagicUIActivator.log(e);
			}
		}
	}

	public static String[] preferenceNames(IPreferenceStore store) {
		String res[] = null;
		if (store instanceof PreferenceStore) {
			res = ((PreferenceStore) store).preferenceNames();
		} else if (store instanceof ScopedPreferenceStore) {
			IEclipsePreferences[] preferenceNodes = ((ScopedPreferenceStore) store).getPreferenceNodes(false);
			try {
				if (preferenceNodes.length > 0)
					res = preferenceNodes[0].keys();
			} catch (BackingStoreException e) {
			}
		}
		if (res == null)
			return null;
		return res;
	}
}
