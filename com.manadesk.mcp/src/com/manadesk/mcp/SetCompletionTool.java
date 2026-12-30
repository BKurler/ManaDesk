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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.exports.ImportUtils;
import com.reflexit.magiccards.core.model.DigitalRules;
import com.reflexit.magiccards.core.model.Edition;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;

/** The {@code get_set_completion} tool: how much of a set the user owns, as the Collector view counts it. */
public class SetCompletionTool implements McpTool {
	static final int DEFAULT_LIMIT = 100;
	static final int MAX_LIMIT = 300;

	private final ListDecksTool.Runner runner;

	public SetCompletionTool(ListDecksTool.Runner runner) {
		this.runner = runner;
	}

	@Override
	public String name() {
		return "get_set_completion";
	}

	@Override
	public String description() {
		return "How much of a set the user owns, counting each printing (collector number) of the set, as ManaDesk's"
				+ " Collector view does. With a set: totals, by rarity, the missing cards a page at a time and what they"
				+ " cost. Without one: every set the user owns something of. Paper cards only.";
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject inputSchema() {
		JSONObject properties = new JSONObject();
		properties.put("set", property("string", "Set name or code; all sets when not given"));
		properties.put("countProxies", property("boolean", "Count a proxy as owned; only genuine cards when not given"));
		properties.put("limit", property("integer", "Missing cards in a page, " + DEFAULT_LIMIT + " by default"));
		properties.put("offset", property("integer", "Missing cards to skip"));
		JSONObject schema = new JSONObject();
		schema.put("type", "object");
		schema.put("properties", properties);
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
		Object given = arguments.get("set");
		String set = given == null || given.toString().trim().isEmpty() ? null : given.toString().trim();
		boolean proxies = Boolean.TRUE.equals(arguments.get("countProxies"));
		Object limit = arguments.get("limit");
		Object offset = arguments.get("offset");
		int size = limit instanceof Number ? Math.max(1, Math.min(MAX_LIMIT, ((Number) limit).intValue()))
				: DEFAULT_LIMIT;
		int from = offset instanceof Number ? Math.max(0, ((Number) offset).intValue()) : 0;
		return runner.run(() -> {
			CardInfo.loaded();
			return (set == null ? all(proxies) : one(set, proxies, from, size)).toJSONString();
		});
	}

	/** One printing of a set, whatever its language. */
	static String printing(IMagicCard card) {
		return card.getName() + "|" + card.getCollectorId();
	}

	/** One entry per printing of a set's cards, by collector number. */
	static List<IMagicCard> printings(Iterable<IMagicCard> cards) {
		Map<String, IMagicCard> res = new LinkedHashMap<>();
		for (IMagicCard card : cards) {
			if (CardInfo.isBackFace(card))
				continue;
			String language = card.getLanguage();
			boolean english = language == null || language.isEmpty() || language.equalsIgnoreCase("English");
			if (english)
				res.put(printing(card), card);
			else
				res.putIfAbsent(printing(card), card);
		}
		List<IMagicCard> sorted = new ArrayList<>(res.values());
		sorted.sort(Comparator.<IMagicCard> comparingInt(card -> number(card.getCollectorId()))
				.thenComparing(card -> String.valueOf(card.getCollectorId()))
				.thenComparing(card -> String.valueOf(card.getName())));
		return sorted;
	}

	/** The number a collector number starts with; the last place when it has none. */
	static int number(String collectorId) {
		int end = 0;
		while (collectorId != null && end < collectorId.length() && end < 9
				&& Character.isDigit(collectorId.charAt(end)))
			end++;
		return end == 0 ? Integer.MAX_VALUE : Integer.parseInt(collectorId.substring(0, end));
	}

	/** The printings the user owns, by set, and the names they own in any set. */
	private static Map<String, Set<String>> owned(boolean proxies, Set<String> names) {
		Map<String, Set<String>> res = new LinkedHashMap<>();
		for (IMagicCard card : DataManager.getInstance().getLibraryCardStore()) {
			if (!CardInfo.isOwnedPaperCopy(card) || (!proxies && ((MagicCardPhysical) card).isProxy()))
				continue;
			res.computeIfAbsent(card.getSet(), k -> new HashSet<>()).add(printing(card));
			names.add(card.getName());
		}
		return res;
	}

	/** The paper printings of the database, by set, for the sets wanted. */
	private static Map<String, List<IMagicCard>> database(Set<String> sets) {
		Map<String, List<IMagicCard>> res = new LinkedHashMap<>();
		for (IMagicCard card : DataManager.getInstance().getMagicDBStore()) {
			if (sets.contains(card.getSet()) && DigitalRules.kindVeto(card, false) == null)
				res.computeIfAbsent(card.getSet(), k -> new ArrayList<>()).add(card);
		}
		return res;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject all(boolean proxies) {
		Map<String, Set<String>> owned = owned(proxies, new HashSet<>());
		List<JSONObject> sets = new ArrayList<>();
		database(owned.keySet()).forEach((set, cards) -> {
			List<IMagicCard> printings = printings(cards);
			int have = (int) printings.stream().filter(card -> owned.get(set).contains(printing(card))).count();
			JSONObject json = new JSONObject();
			json.put("set", set);
			counts(json, have, printings.size());
			sets.add(json);
		});
		sets.sort(Comparator.comparingDouble((JSONObject json) -> -((Number) json.get("percent")).doubleValue())
				.thenComparing(json -> String.valueOf(json.get("set"))));
		JSONArray list = new JSONArray();
		list.addAll(sets);
		JSONObject result = new JSONObject();
		result.put("sets", list);
		return result;
	}

	@SuppressWarnings("unchecked")
	private static void counts(JSONObject json, int owned, int total) {
		json.put("owned", Integer.valueOf(owned));
		json.put("total", Integer.valueOf(total));
		json.put("percent", Double.valueOf(total == 0 ? 0 : Math.round(owned * 1000.0 / total) / 10.0));
	}

	private static JSONObject one(String set, boolean proxies, int offset, int limit) {
		Edition edition = ImportUtils.findEditionByCode(set);
		String wanted = edition != null ? edition.getName() : set;
		List<IMagicCard> cards = new ArrayList<>();
		for (IMagicCard card : DataManager.getInstance().getMagicDBStore()) {
			if (wanted.equalsIgnoreCase(card.getSet()) && DigitalRules.kindVeto(card, false) == null)
				cards.add(card);
		}
		if (cards.isEmpty())
			throw new IllegalArgumentException("there is no paper set " + set + "; list_sets gives the sets");
		Set<String> names = new HashSet<>();
		Map<String, Set<String>> owned = owned(proxies, names);
		String setName = cards.get(0).getSet();
		JSONObject result = completion(printings(cards), owned.getOrDefault(setName, new HashSet<>()), names, offset,
				limit);
		result.put("set", setName);
		CardInfo.putPriceSource(result);
		return result;
	}

	/** Totals and the missing printings of one set. */
	@SuppressWarnings("unchecked")
	static JSONObject completion(List<IMagicCard> printings, Set<String> owned, Set<String> ownedNames, int offset,
			int limit) {
		Map<String, int[]> rarities = new LinkedHashMap<>();
		JSONArray missing = new JSONArray();
		int have = 0;
		int lacking = 0;
		int unpriced = 0;
		double cost = 0;
		for (IMagicCard card : printings) {
			boolean has = owned.contains(printing(card));
			int[] rarity = rarities.computeIfAbsent(String.valueOf(card.getRarity()), k -> new int[2]);
			rarity[1]++;
			if (has) {
				rarity[0]++;
				have++;
				continue;
			}
			float price = card.getDbPrice();
			if (price > 0)
				cost += price;
			else
				unpriced++;
			if (lacking >= offset && missing.size() < limit) {
				JSONObject json = new JSONObject();
				json.put("name", card.getName());
				CardInfo.putPrinting(json, card);
				json.remove("set");
				if (ownedNames.contains(card.getName()))
					json.put("ownedInAnotherPrinting", Boolean.TRUE);
				missing.add(json);
			}
			lacking++;
		}
		JSONObject result = new JSONObject();
		counts(result, have, printings.size());
		JSONObject byRarity = new JSONObject();
		rarities.forEach((rarity, count) -> {
			JSONObject json = new JSONObject();
			counts(json, count[0], count[1]);
			byRarity.put(rarity, json);
		});
		result.put("byRarity", byRarity);
		result.put("missingCount", Integer.valueOf(lacking));
		result.put("costOfMissing", GetDeckTool.money(cost));
		result.put("missingWithoutPrice", Integer.valueOf(unpriced));
		result.put("offset", Integer.valueOf(offset));
		result.put("missing", missing);
		return result;
	}
}
