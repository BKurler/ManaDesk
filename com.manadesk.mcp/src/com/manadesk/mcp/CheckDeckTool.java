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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.DeckNeeds;

/** The {@code check_deck} tool: what ManaDesk says about a proposed list, without creating it. */
public class CheckDeckTool implements McpTool {
	private final ListDecksTool.Runner runner;

	public CheckDeckTool(ListDecksTool.Runner runner) {
		this.runner = runner;
	}

	@Override
	public String name() {
		return "check_deck";
	}

	@Override
	public String description() {
		return "Checks a list of cards without creating anything: whether it is legal in a format and why not, the"
				+ " mana curve, its value, and the copies the user does not have available and what they cost. Use it"
				+ " before proposing or creating a deck.";
	}

	@Override
	public JSONObject inputSchema() {
		// the same lists as create_deck, without a name
		JSONObject schema = new CreateListTool(runner, true).inputSchema();
		((Map<?, ?>) schema.get("properties")).remove("name");
		((List<?>) schema.get("required")).remove("name");
		((Map<?, ?>) schema.get("properties")).remove("folder");
		((Map<?, ?>) schema.get("properties")).remove("description");
		((Map<?, ?>) schema.get("properties")).remove("extra");
		return schema;
	}

	@Override
	public String call(JSONObject arguments) throws Exception {
		List<CreateListTool.Wanted> main = CreateListTool.wanted(arguments.get("cards"), "cards");
		if (main.isEmpty())
			throw new IllegalArgumentException("give the cards");
		List<CreateListTool.Wanted> side = CreateListTool.wanted(arguments.get("sideboard"), "sideboard");
		Object format = arguments.get("format");
		boolean digital = CreateListTool.digital(arguments);
		return runner.run(() -> {
			CardInfo.loaded();
			return check(main, side, format instanceof String ? (String) format : null, digital).toJSONString();
		});
	}

	@SuppressWarnings("unchecked")
	private static JSONObject check(List<CreateListTool.Wanted> main, List<CreateListTool.Wanted> side,
			String formatName, boolean digital) {
		Format format = formatName == null ? null : CreateListTool.format(formatName);
		List<String> notFound = new ArrayList<>();
		List<MagicCardPhysical> mainCards = CreateListTool.resolve(main, Location.NO_WHERE, notFound, digital);
		List<MagicCardPhysical> sideCards = CreateListTool.resolve(side, Location.NO_WHERE, notFound, digital);
		List<IMagicCard> all = new ArrayList<>(mainCards);
		all.addAll(sideCards);

		JSONObject result = new JSONObject();
		if (!notFound.isEmpty()) {
			JSONArray list = new JSONArray();
			list.addAll(notFound);
			result.put("notFound", list);
		}
		result.put("mainDeckCount", Integer.valueOf(count(mainCards)));
		result.put("sideboardCount", Integer.valueOf(count(sideCards)));
		if (format != null) {
			JSONArray problems = GetDeckTool.problems(new ArrayList<>(mainCards), new ArrayList<>(sideCards), format);
			result.put("format", format.name());
			result.put("legal", Boolean.valueOf(problems.isEmpty() && notFound.isEmpty()));
			result.put("problems", problems);
		}
		result.put("manaCurve", curve(mainCards));
		if (!digital) // a digital card has no paper copy and no paper price
			putAvailability(result, all);
		return result;
	}

	/** Copies of the main deck by mana value; lands are counted apart. */
	@SuppressWarnings("unchecked")
	static JSONObject curve(List<MagicCardPhysical> cards) {
		Map<Integer, Integer> byValue = new TreeMap<>();
		int lands = 0;
		for (MagicCardPhysical card : cards) {
			if (card.getType() != null && card.getType().contains("Land"))
				lands += card.getCount();
			else
				byValue.merge(card.getCmc(), card.getCount(), Integer::sum);
		}
		JSONObject values = new JSONObject();
		byValue.forEach((value, copies) -> values.put(String.valueOf(value), copies));
		JSONObject result = new JSONObject();
		result.put("lands", Integer.valueOf(lands));
		result.put("spellsByManaValue", values);
		return result;
	}

	@SuppressWarnings("unchecked")
	private static void putAvailability(JSONObject result, List<IMagicCard> cards) {
		Map<String, Integer> wanted = new LinkedHashMap<>();
		Map<String, IMagicCard> first = new LinkedHashMap<>();
		double value = 0;
		for (IMagicCard card : cards) {
			int copies = ((MagicCardPhysical) card).getCount();
			wanted.merge(CardInfo.key(card), copies, Integer::sum);
			first.putIfAbsent(CardInfo.key(card), card);
			value += (double) Math.max(0, card.getDbPrice()) * copies;
		}
		Map<String, DeckNeeds.Row> stock = CardInfo.stock(first.values());
		JSONArray missing = new JSONArray();
		double cost = 0;
		for (Map.Entry<String, Integer> e : wanted.entrySet()) {
			DeckNeeds.Row row = stock.get(e.getKey());
			int available = row == null ? 0 : row.available().genuine;
			int lacking = Math.max(0, e.getValue() - available);
			if (lacking == 0)
				continue;
			IMagicCard card = first.get(e.getKey());
			double price = Math.max(0, card.getDbPrice());
			cost += price * lacking;
			JSONObject line = new JSONObject();
			line.put("name", card.getName());
			line.put("copies", Integer.valueOf(lacking));
			if (price > 0)
				line.put("unitPrice", GetDeckTool.money(price));
			missing.add(line);
		}
		result.put("value", GetDeckTool.money(value));
		result.put("notAvailableAsGenuine", missing);
		result.put("costOfThem", GetDeckTool.money(cost));
		CardInfo.putPriceSource(result);
	}

	private static int count(List<MagicCardPhysical> cards) {
		int res = 0;
		for (MagicCardPhysical card : cards)
			res += card.getCount();
		return res;
	}
}
