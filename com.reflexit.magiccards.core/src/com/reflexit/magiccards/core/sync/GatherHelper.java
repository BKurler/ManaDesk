/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - owns DETAILS_QUERY_URL_BASE (moved from the removed ParseGathererOracle)
 *     Rémi Dutil (2026) - removed the Gatherer search/scraping code (getSearchQuery, htmlToString, saveManaSymbol,
 *                         patterns): nothing called it
 *     Rémi Dutil (2026) - removed the Gatherer image builders (card, set and mana symbol) and the unused constructor; only the internal Flip link remains
 */
package com.reflexit.magiccards.core.sync;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.reflexit.magiccards.core.MagicException;

public abstract class GatherHelper extends ParserHtmlHelper {
	// The Gatherer web site is gone. These addresses are only kept as the internal "Flip" link of the
	// card description: the click is intercepted (extractCardIdFromURL) and never opens the site.
	public static final String GATHERER_URL_BASE = "http://gatherer.wizards.com/";
	public static final String DETAILS_QUERY_URL_BASE = GATHERER_URL_BASE + "Pages/Card/Details.aspx?multiverseid=";

	public static URL createImageDetailURL(String cardId) {
		try {
			return new URL(DETAILS_QUERY_URL_BASE + cardId);
		} catch (MalformedURLException e) {
			throw new MagicException(e);
		}
	}

	public static String extractCardIdFromURL(URL url) {
		String query = url.getQuery();

		// RD Updated to support Scryfall card ID that contains letters, numbers, dashes
		// and underscore
		Pattern pattern = Pattern.compile("multiverseid=([\\-a-zA-Z0-9_]+)");
		Matcher matcher = pattern.matcher(query);
		if (matcher.find()) {
			return matcher.group(1);
		}
		return null;
	}

}