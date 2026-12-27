/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - SHOW_DECK_READINESS
 *     Rémi Dutil (2026) - SHOW_DECK_COLORS
 *******************************************************************************/
/*
 * Contributors:
 *     Rémi Dutil (2026) - COLLECTOR_COUNT_PROXIES constant
 *     Rémi Dutil (2026) - COLLECTOR_COUNT_FINISHES_SEPARATELY constant
 *     Rémi Dutil (2026) - WORK_OFFLINE replaced by SIMULATE_WEB_DOWN (testing
 *                         only, debug launches).
 *     Rémi Dutil (2026) - SETS_BY_RELEASE_DATE: set drop lists sorted by
 *                         release date (oldest first) instead of alphabetically
 *     Rémi Dutil (2026) - removed the unused GATHERER_* preference keys
 *     Rémi Dutil (2026) - removed commented-out code
 */
package com.reflexit.magiccards.ui.preferences;

import com.reflexit.magiccards.core.CorePreferenceConstants;
import com.reflexit.magiccards.core.model.FilterField;
import com.reflexit.magiccards.ui.MagicUIActivator;

/**
 * Constant definitions for plug-in preferences
 */
public class PreferenceConstants extends CorePreferenceConstants {
	private static final String PREFIX = MagicUIActivator.PLUGIN_ID;
	public static final String CACHE_IMAGES = PREFIX + ".cacheImages";
	public static final String LOAD_IMAGES = PREFIX + ".loadImages";
	public static final String LOAD_RULINGS = PREFIX + ".loadRulings";
	public static final String LOAD_EXTRAS = PREFIX + ".loadExtra";
	public static final String LOAD_PRINTINGS = PREFIX + ".loadPrintings";
	public static final String PRICE_PROVIDER = PREFIX + ".priceProvider";
	public static final String SHOW_GRID = PREFIX + ".grid";
	/** Set drop lists: by release date (oldest first) instead of alphabetically. */
	public static final String SETS_BY_RELEASE_DATE = PREFIX + ".setsByReleaseDate";
	/** Digital (MTGO / Arena) cards: shown, filterable, allowed in digital decks and collections. Read at startup. */
	public static final String ENABLE_DIGITAL = PREFIX + ".enableDigital";
	/** Card Navigator: show a deck's legality and sanctioned play readiness after its name. */
	public static final String SHOW_DECK_READINESS = PREFIX + ".showDeckReadiness";
	/** Card Navigator: show a deck's mana colors (sideboard included) after its name. */
	public static final String SHOW_DECK_COLORS = PREFIX + ".showDeckColors";
	public static final String LOCAL_SHOW_QUICKFILTER = "quickfilter";
	public static final String LOCAL_COLUMNS = "columnlayout";
	public static final String CHECK_FOR_UPDATES = "updates";
	public static final String CHECK_FOR_CARDS = "cardUpdates";
	public static final String CURRENCY = PREFIX + ".currency";
	/** Testing only, shown in debug launches: make every web access fail as if
	 *  the network were down (see {@code WebUtils#setSimulateWebDown}). */
	public static final String SIMULATE_WEB_DOWN = PREFIX + ".simulateWebDown";
	public static final String LAST_SELECTION = PREFIX + ".cardselection";
	public static final String GROUP_FIELD = FilterField.GROUP_FIELD.toString();
	public static final String SORT_ORDER = PREFIX + ".sortorder";
	public static final String PRESENTATION_VIEW = PREFIX + ".viewas";
	/** Collector view: include proxy copies in completion % and value totals. */
	public static final String COLLECTOR_COUNT_PROXIES = PREFIX + ".collectorCountProxies";
	/** Collector view: treat each finish (nonfoil/foil/etched) of a printing
	 *  as its own slot to complete, instead of any one finish completing the
	 *  whole printing. */
	public static final String COLLECTOR_COUNT_FINISHES_SEPARATELY = PREFIX + ".collectorCountFinishesSeparately";
	/** Collector: show and count the digital cards (MTGO / Arena) instead of the paper ones. */
	public static final String COLLECTOR_DIGITAL = PREFIX + ".collectorDigital";
}
