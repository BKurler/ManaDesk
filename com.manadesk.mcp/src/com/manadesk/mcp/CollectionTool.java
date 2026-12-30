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
package com.manadesk.mcp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.CollectionType;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.storage.ICardStore;

/** The {@code list_collections} and {@code get_collection} tools. */
public class CollectionTool implements McpTool {
	static final int PAGE = 100;

	private final ListDecksTool.Runner runner;
	private final boolean list;

	public CollectionTool(ListDecksTool.Runner runner, boolean list) {
		this.runner = runner;
		this.list = list;
	}

	@Override
	public String name() {
		return list ? "list_collections" : "get_collection";
	}

	@Override
	public String description() {
		return list
				? "Lists the user's collections in ManaDesk (not the decks): name, folder, type (Standard, For Trade or"
						+ " Wishlist), number of cards and value."
				: "The cards of one collection, " + PAGE + " lines at a time with the total number of lines. To find"
						+ " particular cards among what the user owns, use search_cards.";
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject inputSchema() {
		JSONObject properties = new JSONObject();
		JSONArray required = new JSONArray();
		if (list)
			properties.put("folder", property("string", "Only the collections of this folder and the folders in it"));
		if (!list) {
			properties.put("name", property("string", "The collection's name, as list_collections gives it"));
			properties.put("folder", property("string", "Its folder, needed when two have the same name"));
			properties.put("offset", property("integer", "Lines to skip, for the next page"));
			required.add("name");
		}
		JSONObject schema = new JSONObject();
		schema.put("type", "object");
		schema.put("properties", properties);
		schema.put("required", required);
		return schema;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject property(String type, String description) {
		JSONObject property = new JSONObject();
		property.put("type", type);
		property.put("description", description);
		return property;
	}

	@Override
	public String call(JSONObject arguments) throws Exception {
		Object name = arguments.get("name");
		if (!list && !(name instanceof String))
			throw new IllegalArgumentException("give the name of a collection");
		Object folder = arguments.get("folder");
		Object offset = arguments.get("offset");
		int from = offset instanceof Number ? Math.max(0, ((Number) offset).intValue()) : 0;
		return runner.run(() -> {
			CardInfo.loaded();
			return (list ? all(folder)
					: one((String) name, folder instanceof String ? (String) folder : null, from)).toJSONString();
		});
	}

	private static List<CardCollection> collections() {
		List<CardCollection> res = new ArrayList<>();
		for (CardCollection element : new ArrayList<>(
				DataManager.getInstance().getModelRoot().getCollectionsContainer().getAllElements())) {
			if (!element.isDeck() && !element.getLocation().isSideboard() && !element.getLocation().isExtra())
				res.add(element);
		}
		return res;
	}

	private static String folder(CardCollection element) {
		CardElement root = DataManager.getInstance().getModelRoot().getCollectionsContainer();
		StringBuilder res = new StringBuilder();
		for (CardElement folder = element.getParent(); folder != null && folder != root; folder = folder.getParent()) {
			if (res.length() > 0)
				res.insert(0, '\\');
			res.insert(0, folder.getName());
		}
		return res.toString();
	}

	private static String type(CardCollection element) {
		CollectionType type = element.getCollectionType();
		return type == null ? null : type.getLabel();
	}

	private static List<IMagicCard> cards(CardCollection element) {
		ICardStore<IMagicCard> store = DataManager.getInstance().getCardStore(element.getLocation());
		List<IMagicCard> res = new ArrayList<>();
		if (store != null) {
			for (IMagicCard card : store)
				res.add(card);
		}
		return res;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject all(Object wanted) {
		JSONArray res = new JSONArray();
		for (CardCollection element : collections()) {
			if (!Folders.isIn(folder(element), wanted))
				continue;
			JSONObject json = new JSONObject();
			json.put("name", element.getName());
			json.put("folder", folder(element));
			CardInfo.putText(json, "type", type(element));
			if (element.isDigital())
				json.put("digital", Boolean.TRUE);
			int count = 0;
			double value = 0;
			for (IMagicCard card : cards(element)) {
				int copies = card instanceof MagicCardPhysical ? ((MagicCardPhysical) card).getCount() : 1;
				count += copies;
				value += (double) Math.max(0, card.getDbPrice()) * copies;
			}
			json.put("cards", Integer.valueOf(count));
			json.put("value", GetDeckTool.money(value));
			res.add(json);
		}
		JSONObject result = new JSONObject();
		result.put("collections", res);
		result.put("folders",
				Folders.all(DataManager.getInstance().getModelRoot().getCollectionsContainer(), wanted));
		CardInfo.putPriceSource(result);
		return result;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject one(String name, String folder, int offset) {
		List<CardCollection> found = new ArrayList<>();
		List<String> folders = new ArrayList<>();
		for (CardCollection element : collections()) {
			String path = folder(element);
			if (element.getName().equalsIgnoreCase(name) && (folder == null || folder.equalsIgnoreCase(path))) {
				found.add(element);
				folders.add(path);
			}
		}
		if (found.isEmpty())
			throw new IllegalArgumentException(
					"there is no collection named " + name + "; list_collections gives the names");
		if (found.size() > 1)
			throw new IllegalArgumentException("several collections are named " + name + ", give the folder: " + folders);
		CardCollection collection = found.get(0);
		JSONObject result = page(cards(collection), offset);
		result.put("name", collection.getName());
		GetDeckTool.putDescription(result, collection);
		result.put("folder", folders.get(0));
		CardInfo.putText(result, "type", type(collection));
		return result;
	}

	/** A page of lines, one per printing, proxies apart, in name order. */
	@SuppressWarnings("unchecked")
	static JSONObject page(List<IMagicCard> cards, int offset) {
		Map<String, IMagicCard> first = new LinkedHashMap<>();
		Map<String, Integer> counts = new LinkedHashMap<>();
		Map<String, Integer> forTrade = new LinkedHashMap<>();
		List<IMagicCard> sorted = new ArrayList<>(cards);
		sorted.sort(Comparator.comparing(card -> String.valueOf(card.getName()), String.CASE_INSENSITIVE_ORDER));
		for (IMagicCard card : sorted) {
			int copies = card instanceof MagicCardPhysical ? ((MagicCardPhysical) card).getCount() : 1;
			if (copies <= 0)
				continue;
			String key = card.getName() + "/" + card.getSet() + "/" + card.getCollectorId()
					+ (isProxy(card) ? "/proxy" : "") + CardInfo.detailsKey(card);
			first.putIfAbsent(key, card);
			counts.merge(key, copies, Integer::sum);
			if (card instanceof MagicCardPhysical && ((MagicCardPhysical) card).isOwn()
					&& ((MagicCardPhysical) card).getForTrade() > 0)
				forTrade.merge(key, ((MagicCardPhysical) card).getForTrade(), Integer::sum);
		}
		List<String> keys = new ArrayList<>(first.keySet());
		JSONArray lines = new JSONArray();
		for (String key : keys.subList(Math.min(offset, keys.size()), (int) Math.min((long) offset + PAGE, keys.size()))) {
			IMagicCard card = first.get(key);
			JSONObject line = new JSONObject();
			line.put("count", counts.get(key));
			CardInfo.putText(line, "name", card.getName());
			CardInfo.putPrinting(line, card);
			CardInfo.putCopyDetails(line, card);
			if (forTrade.containsKey(key))
				line.put("forTrade", forTrade.get(key));
			if (isProxy(card))
				line.put("proxy", Boolean.TRUE);
			lines.add(line);
		}
		JSONObject result = new JSONObject();
		result.put("totalLines", Integer.valueOf(keys.size()));
		result.put("offset", Integer.valueOf(offset));
		result.put("cards", lines);
		return result;
	}

	private static boolean isProxy(IMagicCard card) {
		return card instanceof MagicCardPhysical && ((MagicCardPhysical) card).isProxy();
	}
}
