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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.model.Edition;
import com.reflexit.magiccards.core.model.Editions;

/** The {@code list_sets} tool: the sets ManaDesk knows, newest first. */
public class ListSetsTool implements McpTool {
	static final int DEFAULT_LIMIT = 30;

	private final ListDecksTool.Runner runner;

	public ListSetsTool(ListDecksTool.Runner runner) {
		this.runner = runner;
	}

	@Override
	public String name() {
		return "list_sets";
	}

	@Override
	public String description() {
		return "The card sets ManaDesk knows, newest first: name, code, release date and kind. A set not released yet"
				+ " is marked. query keeps the sets whose name or code holds it.";
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject inputSchema() {
		JSONObject query = new JSONObject();
		query.put("type", "string");
		query.put("description", "Part of a set name or code");
		JSONObject limit = new JSONObject();
		limit.put("type", "integer");
		limit.put("description", "Sets to give, " + DEFAULT_LIMIT + " by default");
		JSONObject properties = new JSONObject();
		properties.put("query", query);
		properties.put("limit", limit);
		JSONObject schema = new JSONObject();
		schema.put("type", "object");
		schema.put("properties", properties);
		return schema;
	}

	@Override
	public String call(JSONObject arguments) throws Exception {
		Object query = arguments.get("query");
		Object limit = arguments.get("limit");
		int max = limit instanceof Number ? Math.max(1, ((Number) limit).intValue()) : DEFAULT_LIMIT;
		return runner.run(() -> {
			CardInfo.loaded();
			return toJson(Editions.getInstance().getAllEditions(),
					query instanceof String ? (String) query : "", max).toJSONString();
		});
	}

	@SuppressWarnings("unchecked")
	static JSONObject toJson(Collection<Edition> editions, String query, int limit) {
		String words = query.trim().toLowerCase(Locale.ROOT);
		List<Edition> found = new ArrayList<>();
		for (Edition edition : editions) {
			if (words.isEmpty() || edition.getName().toLowerCase(Locale.ROOT).contains(words)
					|| java.util.Arrays.stream(edition.getAbbreviations()).anyMatch(code -> words.equalsIgnoreCase(code)))
				found.add(edition);
		}
		found.sort(Comparator.comparing(Edition::getReleaseDate, Comparator.nullsFirst(Comparator.<Date> naturalOrder()))
				.reversed().thenComparing(Edition::getName));
		SimpleDateFormat day = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
		JSONArray sets = new JSONArray();
		for (Edition edition : found.subList(0, Math.min(limit, found.size()))) {
			JSONObject json = new JSONObject();
			json.put("name", edition.getName());
			CardInfo.putText(json, "code", edition.getMainAbbreviation());
			if (edition.getReleaseDate() != null)
				json.put("released", day.format(edition.getReleaseDate()));
			if (edition.isComingSoon())
				json.put("comingSoon", Boolean.TRUE);
			CardInfo.putText(json, "kind", edition.getType());
			sets.add(json);
		}
		JSONObject result = new JSONObject();
		result.put("total", Integer.valueOf(found.size()));
		result.put("sets", sets);
		return result;
	}
}
