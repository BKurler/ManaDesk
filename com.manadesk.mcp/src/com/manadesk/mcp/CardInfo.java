/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - describes every face of a multi-faced card
 *******************************************************************************/
package com.manadesk.mcp;

import org.json.simple.JSONArray;
import java.util.List;
import java.util.Collection;
import java.util.Currency;
import java.util.Map;

import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator;
import com.reflexit.magiccards.core.model.DigitalRules;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.DeckNeeds;
import com.reflexit.magiccards.core.seller.IPriceProvider;
import com.reflexit.magiccards.core.seller.PriceSources;
import com.reflexit.magiccards.core.sync.CurrencyConvertor;
import com.reflexit.magiccards.core.model.DigitalSupport;
import com.reflexit.magiccards.core.model.CardFaces;
import com.reflexit.magiccards.core.model.CardFinish;

/** What the card tools say about a card. */
final class CardInfo {
	private CardInfo() {
	}

	/** Whether this is a copy the user owns, in a paper list. */
	static boolean isOwnedPaperCopy(IMagicCard card) {
		if (!(card instanceof MagicCardPhysical))
			return false;
		MagicCardPhysical copy = (MagicCardPhysical) card;
		return copy.isOwn() && copy.getCount() > 0 && !DigitalRules.isInDigitalList(copy);
	}

	static String key(IMagicCard card) {
		return DeckAccessoriesPopulator.identity(card);
	}

	static Map<String, DeckNeeds.Row> stock(Collection<IMagicCard> cards) {
		return DeckNeeds.stock(cards);
	}

	@SuppressWarnings("unchecked")
	static void putText(JSONObject json, String key, String value) {
		if (value != null && !value.isEmpty())
			json.put(key, value.replace("<br>", "\n"));
	}

	/** Whether this is a copy in a digital list that holds its cards. */
	static boolean isOwnedDigitalCopy(IMagicCard card) {
		if (!(card instanceof MagicCardPhysical))
			return false;
		MagicCardPhysical copy = (MagicCardPhysical) card;
		return copy.isOwn() && copy.getCount() > 0 && DigitalRules.isInDigitalList(copy);
	}

	/** What the user noted on a copy: finish, condition, comment, tags, price, copies for trade, language. */
	@SuppressWarnings("unchecked")
	static void putCopyDetails(JSONObject json, IMagicCard card) {
		String language = card.getLanguage();
		if (language != null && !language.isEmpty() && !language.equalsIgnoreCase("English"))
			json.put("language", language);
		if (!(card instanceof MagicCardPhysical))
			return;
		MagicCardPhysical copy = (MagicCardPhysical) card;
		if (copy.getRawFinish() != null && copy.getRawFinish() != CardFinish.NONFOIL)
			json.put("finish", copy.getRawFinish().toString());
		if (copy.getCondition() != null)
			json.put("condition", copy.getCondition().toString());
		putText(json, "comment", copy.getComment());
		putText(json, "tags", copy.getSpecial());
		if (copy.getPrice() > 0)
			json.put("userPrice", Double.valueOf(Math.round(copy.getPrice() * 100) / 100.0));
		if (copy.isOwn() && copy.getForTrade() > 0)
			json.put("forTrade", Integer.valueOf(copy.getForTrade()));
	}

	/** Tells apart the copies whose details differ, so that one line never stands for both. */
	static String detailsKey(IMagicCard card) {
		JSONObject details = new JSONObject();
		putCopyDetails(details, card);
		details.remove("forTrade"); // a number of copies, added up with the line
		return new java.util.TreeMap<Object, Object>((java.util.Map<?, ?>) details).toString();
	}

	/** Says where the prices of an answer come from and what currency they are in. */
	static void putPriceSource(JSONObject json) {
		IPriceProvider provider = DataManager.getDBPriceStore().getProvider();
		putPriceSource(json, provider == null ? null : provider.getName(), CurrencyConvertor.getCurrency());
	}

	@SuppressWarnings("unchecked")
	static void putPriceSource(JSONObject json, String provider, Currency currency) {
		if (provider != null) // the label ends with the source's own currency, which may not be the one shown
			json.put("priceSource", PriceSources.label(provider).replaceAll(" \\([A-Z]{3}\\)$", ""));
		json.put("currency", currency.getCurrencyCode());
	}

	/** The second face of a two-faced card: an entry of its own in the database, but not a card one can own. */
	static boolean isBackFace(IMagicCard card) {
		return CardFaces.isBackFace(card);
	}

	/** Name, cost, type and rules text. */
	static JSONObject describe(IMagicCard card) {
		JSONObject json = new JSONObject();
		putText(json, "name", card.getName());
		putText(json, "manaCost", card.getCost());
		putText(json, "type", card.getType());
		putText(json, "text", card.getOracleText());
		putText(json, "power", card.getPower());
		putText(json, "toughness", card.getToughness());
		putBackFace(json, card);
		return json;
	}

	/** The other faces of a multi-faced card, whose rules are not in the front one's. */
	@SuppressWarnings("unchecked")
	static void putBackFace(JSONObject json, IMagicCard card) {
		if (card.getFlipId() == null || isBackFace(card))
			return;
		List<IMagicCard> faces = CardFaces.otherFaces(card);
		if (faces.isEmpty())
			return;
		json.put("backFace", describeFace(faces.get(0)));
		if (faces.size() > 1) {
			JSONArray more = new JSONArray();
			for (IMagicCard face : faces.subList(1, faces.size()))
				more.add(describeFace(face));
			json.put("moreFaces", more);
		}
	}

	/** The rules of the second face of a card. */
	@SuppressWarnings("unchecked")
	private static JSONObject describeFace(IMagicCard face) {
		JSONObject json = new JSONObject();
		putText(json, "manaCost", face.getCost());
		putText(json, "type", face.getType());
		putText(json, "text", face.getOracleText());
		putText(json, "power", face.getPower());
		putText(json, "toughness", face.getToughness());
		return json;
	}

	/** Set, number, rarity and price; a price that is not known is left out. */
	@SuppressWarnings("unchecked")
	static void putPrinting(JSONObject json, IMagicCard card) {
		putText(json, "set", card.getSet());
		putText(json, "collectorNumber", card.getCollectorId());
		putText(json, "rarity", card.getRarity());
		if (DigitalSupport.isDigitalOnly(card))
			json.put("digitalOnly", Boolean.TRUE);
		else if (DigitalSupport.isEnabled() && DigitalSupport.isOnline(card))
			json.put("alsoOnline", Boolean.TRUE);
		float price = card.getDbPrice();
		if (price > 0)
			json.put("price", Double.valueOf(Math.round(price * 100) / 100.0));
	}

	@SuppressWarnings("unchecked")
	static void putCopies(JSONObject json, DeckNeeds.Row row) {
		if (row == null)
			return;
		json.put("genuineCopiesOwned", Integer.valueOf(row.owned.genuine));
		json.put("proxyCopiesOwned", Integer.valueOf(row.owned.proxy));
		json.put("genuineCopiesAvailable", Integer.valueOf(row.available().genuine));
		json.put("proxyCopiesAvailable", Integer.valueOf(row.available().proxy));
	}

	static boolean loaded() {
		if (!DataManager.isDbFullyLoaded())
			throw new IllegalStateException("the card database is still loading, try again in a moment");
		return true;
	}
}
