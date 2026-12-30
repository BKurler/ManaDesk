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
import java.util.ArrayList;
import com.reflexit.magiccards.core.model.DigitalSupport;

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
				+ " it is virtual, boxed, digital or read-only, its value, proxies and what it costs to replace them (each deck"
				+ " on its own), playability, rarity, mana sources and Commander Game Changers. Also gives the deck folders, and whether digital cards are"
				+ " enabled. Use get_deck for the cards of a deck.";
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject inputSchema() {
		JSONObject schema = new JSONObject();
		schema.put("type", "object");
		JSONObject folder = new JSONObject();
		folder.put("type", "string");
		folder.put("description", "Only the decks of this folder and the folders in it");
		JSONObject properties = new JSONObject();
		properties.put("folder", folder);
		schema.put("properties", properties);
		return schema;
	}

	@Override
	public String call(JSONObject arguments) throws Exception {
		return runner.run(() -> {
			if (!DataManager.isDbFullyLoaded())
				throw new IllegalStateException("the card database is still loading, try again in a moment");
			Object folder = arguments.get("folder");
			List<DeckOverview> decks = new ArrayList<>(DeckOverview.report().decks);
			decks.removeIf(deck -> !Folders.isIn(deck.folder, folder));
			JSONObject result = toJson(decks);
			result.put("folders", Folders.all(DataManager.getInstance().getModelRoot().getDeckContainer(), folder));
			CardInfo.putPriceSource(result);
			result.put("digitalCardsEnabled", Boolean.valueOf(DigitalSupport.isEnabled()));
			return result.toJSONString();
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
			putColumns(o, deck);
			if (deck.description != null && !deck.description.isEmpty())
				o.put("description", deck.description);
			list.add(o);
		}
		JSONObject result = new JSONObject();
		result.put("decks", list);
		return result;
	}

	/** The other columns of the My Decks view; those that say nothing are left out. */
	@SuppressWarnings("unchecked")
	private static void putColumns(JSONObject o, DeckOverview deck) {
		// a deck that is neither owned nor boxed has no readiness text
		if (deck.readiness != null)
			CardInfo.putText(o, "playability", deck.readiness.readinessText());
		CardInfo.putText(o, "sideboardColors", deck.sideboardColors);
		CardInfo.putText(o, "rarity", deck.rarity);
		if (deck.maxRepeats > 0)
			o.put("maxRepeats", Integer.valueOf(deck.maxRepeats));
		if (deck.gameChangers > 0) {
			o.put("gameChangers", Integer.valueOf(deck.gameChangers));
			o.put("gameChangerNames", deck.gameChangerNames);
		}
		CardInfo.putText(o, "manaSources", deck.manaSources);
		if (deck.proxies == null) // a digital deck has no proxy or price figures
			return;
		o.put("value", GetDeckTool.money(deck.price));
		int unpriced = deck.unpriced.values().stream().mapToInt(Integer::intValue).sum();
		if (unpriced > 0)
			o.put("copiesWithoutPrice", Integer.valueOf(unpriced));
		if (deck.userPrice > 0)
			o.put("userPrice", GetDeckTool.money(deck.userPrice));
		if (deck.proxies.proxies() > 0) {
			o.put("proxies", Integer.valueOf(deck.proxies.proxies()));
			o.put("proxiesReplaceableFromCollections", Integer.valueOf(deck.proxies.fromCollections()));
			o.put("proxiesReplaceableFromOtherDecks", Integer.valueOf(deck.proxies.fromDecks()));
			o.put("proxiesToBuy", Integer.valueOf(deck.proxies.toBuy()));
			o.put("costToBuy", GetDeckTool.money(deck.proxies.cost()));
		}
	}
}
