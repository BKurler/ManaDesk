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

import java.util.List;
import java.util.Locale;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

/** The {@code search_help} and {@code get_help} tools: ManaDesk's help, for the AI to read. */
public class HelpTool implements McpTool {
	/** The page that tells an AI how ManaDesk works and how to behave. */
	static final String GUIDE = "data/ai_guide";
	private static final int RESULTS = 8;

	private final HelpPages help;
	private final boolean search;

	HelpTool(HelpPages help, boolean search) {
		this.help = help;
		this.search = search;
	}

	@Override
	public String name() {
		return search ? "search_help" : "get_help";
	}

	@Override
	public String description() {
		return search
				? "Finds pages of ManaDesk's help by words and gives their page names. Without words, lists all the pages."
				: "The text of one page of ManaDesk's help. The page " + GUIDE + " explains decks, collections, owned"
						+ " and virtual cards, proxies and boxed decks: read it before analysing, comparing or creating"
						+ " decks. The help is written for people using ManaDesk's screens: use it to understand and to"
						+ " explain, not to operate the program.";
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject inputSchema() {
		JSONObject text = new JSONObject();
		text.put("type", "string");
		text.put("description", search ? "Words to look for" : "A page name, such as " + GUIDE);
		JSONObject properties = new JSONObject();
		properties.put(search ? "query" : "page", text);
		JSONObject schema = new JSONObject();
		schema.put("type", "object");
		schema.put("properties", properties);
		JSONArray required = new JSONArray();
		if (!search)
			required.add("page");
		schema.put("required", required);
		return schema;
	}

	@SuppressWarnings("unchecked")
	@Override
	public String call(JSONObject arguments) {
		Object value = arguments.get(search ? "query" : "page");
		String given = value instanceof String ? ((String) value).trim() : "";
		if (!search) {
			String text = help.text(given);
			if (text == null)
				throw new IllegalArgumentException("there is no help page " + given + "; search_help gives the names");
			return text;
		}
		List<HelpPages.Page> pages = given.isEmpty() ? help.pages() : help.search(given, RESULTS);
		JSONArray list = new JSONArray();
		for (HelpPages.Page page : pages) {
			JSONObject entry = new JSONObject();
			entry.put("page", page.id);
			entry.put("title", page.title);
			if (!given.isEmpty())
				entry.put("extract", extract(help.text(page.id), given));
			list.add(entry);
		}
		JSONObject result = new JSONObject();
		result.put("pages", list);
		return result.toJSONString().replace("\\/", "/");
	}

	/** A few lines around the first word found. */
	static String extract(String text, String query) {
		if (text == null)
			return "";
		String lower = text.toLowerCase(Locale.ROOT);
		int at = -1;
		for (String word : query.toLowerCase(Locale.ROOT).split("\\s+")) {
			at = word.isEmpty() ? -1 : lower.indexOf(word);
			if (at >= 0)
				break;
		}
		int from = Math.max(0, at - 100);
		int to = Math.min(text.length(), from + 300);
		return text.substring(from, to).replace('\n', ' ');
	}
}
