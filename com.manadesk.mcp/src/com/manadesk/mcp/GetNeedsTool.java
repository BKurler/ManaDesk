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
import java.util.List;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.DeckNeeds;

/** The {@code get_needs} tool: what some decks lack together, as the Proxier and the Buyer count it. */
public class GetNeedsTool implements McpTool {
	private final ListDecksTool.Runner runner;

	public GetNeedsTool(ListDecksTool.Runner runner) {
		this.runner = runner;
	}

	@Override
	public String name() {
		return "get_needs";
	}

	@Override
	public String description() {
		return "What the given decks need together, as ManaDesk's Proxier and Buyer count it: for each card lacking,"
				+ " the copies to print as proxies (no copy at all) and the genuine copies to buy (proxies replaced),"
				+ " with their price. A free copy serves only one of the decks.";
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject inputSchema() {
		JSONObject item = new JSONObject();
		item.put("type", "string");
		JSONObject decks = new JSONObject();
		decks.put("type", "array");
		decks.put("items", item);
		decks.put("description", "Deck names, as list_decks gives them; write Folder\\Name when two decks have the same name");
		JSONObject properties = new JSONObject();
		properties.put("decks", decks);
		JSONArray required = new JSONArray();
		required.add("decks");
		JSONObject schema = new JSONObject();
		schema.put("type", "object");
		schema.put("properties", properties);
		schema.put("required", required);
		return schema;
	}

	@Override
	public String call(JSONObject arguments) throws Exception {
		List<String> names = names(arguments.get("decks"));
		return runner.run(() -> {
			CardInfo.loaded();
			return needs(names).toJSONString();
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
			throw new IllegalArgumentException("give the names of the decks");
		return res;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject needs(List<String> names) {
		List<CardCollection> decks = new ArrayList<>();
		for (String name : names) {
			CardCollection deck = GetDeckTool.find(name, null);
			if (deck.isDigital())
				throw new IllegalArgumentException(name + " is a digital deck: it needs no paper card");
			if (!decks.contains(deck))
				decks.add(deck);
		}
		JSONArray cards = new JSONArray();
		int print = 0;
		int buy = 0;
		double cost = 0;
		for (DeckNeeds.Row row : DeckNeeds.compute(decks, false)) {
			if (row.genuineShortfall() == 0)
				continue;
			double price = Math.max(0, row.sample.getDbPrice());
			print += row.shortfall();
			buy += row.genuineShortfall();
			cost += price * row.genuineShortfall();
			JSONObject line = new JSONObject();
			line.put("name", row.label());
			line.put("wanted", Integer.valueOf(row.wanted));
			line.put("proxiesToPrint", Integer.valueOf(row.shortfall()));
			line.put("genuineToBuy", Integer.valueOf(row.genuineShortfall()));
			if (price > 0)
				line.put("unitPrice", GetDeckTool.money(price));
			cards.add(line);
		}
		JSONObject result = new JSONObject();
		result.put("cards", cards);
		result.put("proxiesToPrint", Integer.valueOf(print));
		result.put("genuineToBuy", Integer.valueOf(buy));
		result.put("costToBuy", GetDeckTool.money(cost));
		CardInfo.putPriceSource(result);
		return result;
	}
}
