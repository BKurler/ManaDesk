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
import java.util.concurrent.Callable;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.legality.DeckOverview;

/** The {@code list_decks} tool: the decks of the workspace, with the facts the My Decks view shows. */
public class ListDecksTool implements McpTool {
	/** Runs a task where the decks can safely be read (the UI thread). */
	public interface Runner {
		String run(Callable<String> task) throws Exception;
	}

	private final Runner runner;

	public ListDecksTool(Runner runner) {
		this.runner = runner;
	}

	@Override
	public String name() {
		return "list_decks";
	}

	@Override
	public String description() {
		return "Lists the user's Magic: The Gathering decks in ManaDesk: name, folder, number of cards and sideboard"
				+ " cards, colors, average mana cost, default format and whether the deck is legal in it, and whether"
				+ " it is virtual, boxed, digital or read-only. Use get_deck for the cards of a deck.";
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject inputSchema() {
		JSONObject schema = new JSONObject();
		schema.put("type", "object");
		schema.put("properties", new JSONObject());
		return schema;
	}

	@Override
	public String call(JSONObject arguments) throws Exception {
		return runner.run(() -> {
			if (!DataManager.isDbFullyLoaded())
				throw new IllegalStateException("the card database is still loading, try again in a moment");
			return toJson(DeckOverview.report().decks).toJSONString();
		});
	}

	@SuppressWarnings("unchecked")
	static JSONObject toJson(List<DeckOverview> decks) {
		JSONArray list = new JSONArray();
		for (DeckOverview deck : decks) {
			JSONObject o = new JSONObject();
			o.put("name", deck.name);
			o.put("folder", deck.folder);
			o.put("cards", Integer.valueOf(deck.cards));
			o.put("sideboard", Integer.valueOf(deck.sideboard));
			o.put("colors", deck.colors);
			if (deck.averageCost >= 0)
				o.put("averageManaCost", Double.valueOf(Math.round(deck.averageCost * 100) / 100.0));
			if (deck.format != null) {
				o.put("format", deck.format);
				o.put("legal", Boolean.valueOf(deck.status() == DeckOverview.Status.LEGAL));
			}
			o.put("virtual", Boolean.valueOf(deck.virtual));
			o.put("boxed", Boolean.valueOf(deck.boxed));
			o.put("digital", Boolean.valueOf(deck.digital));
			o.put("readOnly", Boolean.valueOf(deck.readOnly));
			if (deck.description != null && !deck.description.isEmpty())
				o.put("description", deck.description);
			list.add(o);
		}
		JSONObject result = new JSONObject();
		result.put("decks", list);
		return result;
	}
}
