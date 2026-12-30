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
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Legality;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.DeckNeeds;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;
import com.reflexit.magiccards.core.model.DigitalSupport;
import com.reflexit.magiccards.core.sync.ScryfallRulings;

/** The {@code get_cards} tool: everything about some cards, by name. */
public class GetCardsTool implements McpTool {
	static final int MAX_NAMES = 20;
	static final int MAX_PRINTINGS = 20;

	private final ListDecksTool.Runner runner;

	public GetCardsTool(ListDecksTool.Runner runner) {
		this.runner = runner;
	}

	@Override
	public String name() {
		return "get_cards";
	}

	@Override
	public String description() {
		return "Cards by their English names, at most " + MAX_NAMES + " at a time: rules text, the formats they are"
				+ " legal, banned or restricted in, printings with their prices, the copies owned and available, and in"
				+ " which decks and collections the owned copies are, and which list it without owning it.";
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject inputSchema() {
		JSONObject item = new JSONObject();
		item.put("type", "string");
		JSONObject names = new JSONObject();
		names.put("type", "array");
		names.put("items", item);
		names.put("description", "Card names");
		JSONObject properties = new JSONObject();
		properties.put("names", names);
		JSONArray required = new JSONArray();
		required.add("names");
		JSONObject schema = new JSONObject();
		schema.put("type", "object");
		schema.put("properties", properties);
		schema.put("required", required);
		return schema;
	}

	@Override
	public String call(JSONObject arguments) throws Exception {
		List<String> names = names(arguments.get("names"));
		return runner.run(() -> {
			CardInfo.loaded();
			return read(names).toJSONString();
		});
	}

	static List<String> names(Object value) {
		List<String> res = new ArrayList<>();
		if (value instanceof List) {
			for (Object name : (List<?>) value) {
				if (name instanceof String && !((String) name).trim().isEmpty())
					res.add(((String) name).trim());
			}
		}
		if (res.isEmpty())
			throw new IllegalArgumentException("give the names of the cards");
		if (res.size() > MAX_NAMES)
			throw new IllegalArgumentException("ask for at most " + MAX_NAMES + " cards at a time");
		return res;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject read(List<String> names) {
		DataManager dm = DataManager.getInstance();
		IDbCardStore<IMagicCard> db = dm.getMagicDBStore();
		Map<String, Collection<IMagicCard>> printings = new LinkedHashMap<>();
		Map<String, List<IMagicCard>> otherCapitals = new LinkedHashMap<>();
		for (String name : names) {
			Collection<IMagicCard> found = db.getCandidates(name);
			printings.put(name, found);
			if (found.isEmpty())
				otherCapitals.put(name.toLowerCase(Locale.ROOT), new ArrayList<>());
		}
		if (!otherCapitals.isEmpty()) { // look once through the database
			for (IMagicCard card : db) {
				List<IMagicCard> list = card.getName() == null ? null
						: otherCapitals.get(card.getName().toLowerCase(Locale.ROOT));
				if (list != null)
					list.add(card);
			}
			for (String name : names) {
				if (printings.get(name).isEmpty())
					printings.put(name, otherCapitals.get(name.toLowerCase(Locale.ROOT)));
			}
		}

		Map<String, IMagicCard> chosen = new LinkedHashMap<>();
		printings.forEach((name, found) -> {
			IMagicCard card = CreateListTool.pick(found, null, null, db.getPrime(name));
			if (card == null && DigitalSupport.isEnabled()) // a card that only exists digitally
				card = CreateListTool.pick(found, null, null, db.getPrime(name), true);
			if (card != null)
				chosen.put(name, card);
		});
		Map<String, DeckNeeds.Row> stock = CardInfo.stock(chosen.values());
		Map<String, Map<String, int[]>> where = where(dm);
		Map<String, Map<String, Integer>> listed = listed(dm);

		JSONArray cards = new JSONArray();
		JSONArray missing = new JSONArray();
		for (String name : names) {
			IMagicCard card = chosen.get(name);
			if (card == null) {
				missing.add(name);
				continue;
			}
			JSONObject json = CardInfo.describe(card);
			json.put("manaValue", Integer.valueOf(card.getCmc()));
			putLegality(json, card);
			// ManaDesk keeps no rulings, only where to read them
			CardInfo.putText(json, "rulingsUrl", ScryfallRulings.extractRulingsUrl(card.getText()));
			putPrintings(json, printings.get(name));
			CardInfo.putCopies(json, stock.get(CardInfo.key(card)));
			Map<String, int[]> lists = where.get(CardInfo.key(card));
			if (lists != null)
				json.put("ownedIn", ownedIn(lists));
			Map<String, Integer> listing = listed.get(CardInfo.key(card));
			if (listing != null)
				json.put("listedWithoutOwningIn", listedIn(listing));
			cards.add(json);
		}
		JSONObject result = new JSONObject();
		result.put("cards", cards);
		CardInfo.putPriceSource(result);
		if (!missing.isEmpty())
			result.put("notFound", missing);
		return result;
	}

	@SuppressWarnings("unchecked")
	private static void putLegality(JSONObject json, IMagicCard card) {
		Map<String, JSONArray> byLegality = new LinkedHashMap<>();
		if (card.getLegalityMap() != null) {
			for (Map.Entry<Format, Legality> e : card.getLegalityMap().mapOfLegality().entrySet()) {
				String key = e.getValue() == Legality.LEGAL ? "legalIn"
						: e.getValue() == Legality.BANNED ? "bannedIn"
								: e.getValue() == Legality.RESTRICTED ? "restrictedIn" : null;
				if (key != null)
					byLegality.computeIfAbsent(key, k -> new JSONArray()).add(e.getKey().name());
			}
		}
		byLegality.forEach(json::put);
	}

	@SuppressWarnings("unchecked")
	private static void putPrintings(JSONObject json, Collection<IMagicCard> found) {
		List<IMagicCard> sorted = new ArrayList<>(found);
		sorted.removeIf(DigitalSupport::isHidden);
		// cheapest first; a printing without a price goes last
		sorted.sort(Comparator.comparingDouble(c -> c.getDbPrice() > 0 ? c.getDbPrice() : Double.MAX_VALUE));
		JSONArray list = new JSONArray();
		for (IMagicCard card : sorted.subList(0, Math.min(MAX_PRINTINGS, sorted.size()))) {
			JSONObject printing = new JSONObject();
			CardInfo.putPrinting(printing, card);
			list.add(printing);
		}
		json.put("printingCount", Integer.valueOf(sorted.size()));
		json.put("printings", list);
	}

	/** For each card, the lists that name it without holding it: virtual decks and wishlists, digital ones too. */
	private static Map<String, Map<String, Integer>> listed(DataManager dm) {
		Map<String, Map<String, Integer>> res = new LinkedHashMap<>();
		for (IMagicCard card : dm.getLibraryCardStore()) {
			if (!(card instanceof MagicCardPhysical))
				continue;
			MagicCardPhysical line = (MagicCardPhysical) card;
			if (line.isOwn() || line.getCount() <= 0)
				continue;
			res.computeIfAbsent(CardInfo.key(card), k -> new LinkedHashMap<>()).merge(line.getLocation().toString(),
					Integer.valueOf(line.getCount()), Integer::sum);
		}
		return res;
	}

	@SuppressWarnings("unchecked")
	private static JSONArray listedIn(Map<String, Integer> lists) {
		JSONArray res = new JSONArray();
		lists.forEach((list, copies) -> {
			JSONObject json = new JSONObject();
			json.put("list", list);
			json.put("copies", copies);
			res.add(json);
		});
		return res;
	}

	/** For each card, the genuine and proxy copies owned in each list. */
	private static Map<String, Map<String, int[]>> where(DataManager dm) {
		Map<String, Map<String, int[]>> res = new LinkedHashMap<>();
		for (IMagicCard card : dm.getLibraryCardStore()) {
			if (!CardInfo.isOwnedPaperCopy(card))
				continue;
			MagicCardPhysical copy = (MagicCardPhysical) card;
			int[] counts = res.computeIfAbsent(CardInfo.key(card), k -> new LinkedHashMap<>())
					.computeIfAbsent(copy.getLocation().toString(), k -> new int[2]);
			counts[copy.isProxy() ? 1 : 0] += copy.getCount();
		}
		return res;
	}

	@SuppressWarnings("unchecked")
	private static JSONArray ownedIn(Map<String, int[]> lists) {
		JSONArray res = new JSONArray();
		lists.forEach((list, counts) -> {
			JSONObject json = new JSONObject();
			json.put("list", list);
			json.put("genuine", Integer.valueOf(counts[0]));
			json.put("proxy", Integer.valueOf(counts[1]));
			res.add(json);
		});
		return res;
	}
}
