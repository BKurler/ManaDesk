/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - collector numbers, and a line for each printing
 *     Rémi Dutil (2026) - proxies owned, and the copies available, as the Proxier counts them
 *     Rémi Dutil (2026) - value and missing copies, color identity problems
 *     Rémi Dutil (2026) - card language, the extra list
 *******************************************************************************/
package com.manadesk.mcp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.legality.CommanderFormat;
import com.reflexit.magiccards.core.legality.DeckReadiness;
import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.nav.DeckNeeds;
import com.reflexit.magiccards.core.model.storage.ICardStore;

/** The {@code get_deck} tool: the cards of one deck, and why it is not legal in its default format. */
public class GetDeckTool implements McpTool {
	/** The copies of a card, over all its printings, as ManaDesk counts them. */
	static class Usage {
		int genuineOwned;
		int proxyOwned;
		/** owned, and in no boxed or owned deck */
		int genuineAvailable;
		int proxyAvailable;
		/** what this deck can use: its own claim is not counted against it */
		int genuineFree;
		int proxyFree;
	}

	private final ListDecksTool.Runner runner;

	public GetDeckTool(ListDecksTool.Runner runner) {
		this.runner = runner;
	}

	@Override
	public String name() {
		return "get_deck";
	}

	@Override
	public String description() {
		return "The cards of one ManaDesk deck, main deck, sideboard and extra list (tokens and the like): count, name, mana cost, type, rules text,"
				+ " set, collector number and whether it is a proxy. Also, over all printings of the card, as ManaDesk"
				+ " counts them: the genuine and proxy copies owned, those available (in no boxed or owned deck) and"
				+ " those free for this deck. When the deck has a default"
				+ " format, also whether it is legal in it and, if not, why. Use list_decks for the deck names.";
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject inputSchema() {
		JSONObject properties = new JSONObject();
		properties.put("name", text("The deck's name, as list_decks gives it"));
		properties.put("folder", text("The deck's folder, needed when two decks have the same name"));
		JSONArray required = new JSONArray();
		required.add("name");
		JSONObject schema = new JSONObject();
		schema.put("type", "object");
		schema.put("properties", properties);
		schema.put("required", required);
		return schema;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject text(String description) {
		JSONObject property = new JSONObject();
		property.put("type", "string");
		property.put("description", description);
		return property;
	}

	@Override
	public String call(JSONObject arguments) throws Exception {
		Object name = arguments.get("name");
		if (!(name instanceof String))
			throw new IllegalArgumentException("give the name of a deck");
		Object folder = arguments.get("folder");
		return runner.run(() -> {
			if (!DataManager.isDbFullyLoaded())
				throw new IllegalStateException("the card database is still loading, try again in a moment");
			return read((String) name, folder instanceof String ? (String) folder : null).toJSONString();
		});
	}

	/** The deck of that name, or an exception saying what to give. */
	static CardCollection find(String name, String folder) {
		if (folder == null) { // the folder may be written before the name: Modern\Burn
			List<String> parts = Folders.split(name);
			if (parts.size() > 1) {
				name = parts.get(parts.size() - 1);
				folder = String.join(String.valueOf(Folders.SEPARATOR), parts.subList(0, parts.size() - 1));
			}
		}
		DataManager dm = DataManager.getInstance();
		CardElement root = dm.getModelRoot().getDeckContainer();
		List<CardCollection> found = new ArrayList<>();
		List<String> folders = new ArrayList<>();
		for (CardCollection element : new ArrayList<>(dm.getModelRoot().getDeckContainer().getAllElements())) {
			Location loc = element.getLocation();
			if (loc.isSideboard() || loc.isExtra() || !element.isDeck() || !element.getName().equalsIgnoreCase(name))
				continue;
			String path = folderPath(element, root);
			if (folder == null || folder.equalsIgnoreCase(path)) {
				found.add(element);
				folders.add(path);
			}
		}
		if (found.isEmpty())
			throw new IllegalArgumentException("there is no deck named " + name + "; list_decks gives the names");
		if (found.size() > 1)
			throw new IllegalArgumentException("several decks are named " + name + ", give the folder: " + folders);

		return found.get(0);
	}

	@SuppressWarnings("unchecked")
	private static JSONObject read(String name, String folder) {
		DataManager dm = DataManager.getInstance();
		CardCollection deck = find(name, folder);
		Location mainLoc = deck.getLocation();
		List<IMagicCard> main = cards(dm.getCardStore(mainLoc));
		List<IMagicCard> side = cards(dm.getCardStore(mainLoc.toSideboard()));
		String formatName = deck.getDefaultFormat();
		Format format = formatName == null || formatName.trim().isEmpty() ? null : Format.valueOf(formatName);
		DeckReadiness readiness = format == null ? null : DeckReadiness.of(mainLoc, format);

		JSONObject result = toJson(main, side, format, readiness == null || readiness.isLegal() ? null
				: readiness.tooltip(), card -> card.getBase().getGenuineOwnTotalAll(), usage(deck));
		result.put("name", deck.getName());
		List<IMagicCard> extra = cards(dm.getCardStore(mainLoc.toExtra()));
		if (!extra.isEmpty())
			result.put("extraList", lines(extra, card -> card.getBase().getGenuineOwnTotalAll(), null));
		result.put("folder", folderPath(deck, dm.getModelRoot().getDeckContainer()));
		if (!deck.isDigital()) {
			putValue(result, deck, main, side);
			CardInfo.putPriceSource(result);
		}
		putDescription(result, deck);
		result.put("virtual", Boolean.valueOf(deck.isVirtual()));
		result.put("boxed", Boolean.valueOf(deck.isBoxed()));
		result.put("digital", Boolean.valueOf(deck.isDigital()));
		return result;
	}

	/** Value and what is missing, at the price of the printings the deck lists. */
	@SuppressWarnings("unchecked")
	private static void putValue(JSONObject result, CardCollection deck, List<IMagicCard> main,
			List<IMagicCard> side) {
		double value = 0;
		int unpriced = 0;
		for (List<IMagicCard> part : java.util.Arrays.asList(main, side)) {
			for (IMagicCard card : part) {
				if (card.getDbPrice() > 0)
					value += (double) card.getDbPrice() * copies(card);
				else
					unpriced += copies(card);
			}
		}
		int missing = 0;
		int genuine = 0;
		double cost = 0;
		for (DeckNeeds.Row row : DeckNeeds.compute(Collections.singletonList(deck), false)) {
			missing += row.shortfall();
			genuine += row.genuineShortfall();
			cost += (double) Math.max(0, row.sample.getDbPrice()) * row.genuineShortfall();
		}
		result.put("value", money(value));
		result.put("copiesWithoutPrice", Integer.valueOf(unpriced));
		result.put("copiesMissing", Integer.valueOf(missing));
		result.put("genuineCopiesMissing", Integer.valueOf(genuine));
		result.put("costOfGenuineCopiesMissing", money(cost));
	}

	/** What the user, or whoever created the list, wrote about it. */
	static void putDescription(JSONObject result, CardCollection list) {
		IStorageInfo info = list.getStorageInfo();
		if (info != null)
			CardInfo.putText(result, "description", info.getComment());
	}

	static Double money(double value) {
		return Double.valueOf(Math.round(value * 100) / 100.0);
	}

	/** The numbers of the Proxier for this deck; none for a digital deck, which uses no paper card. */
	private static Function<IMagicCard, Usage> usage(CardCollection deck) {
		if (deck.isDigital())
			return null;
		Map<String, DeckNeeds.Row> rows = new HashMap<>();
		for (DeckNeeds.Row row : DeckNeeds.compute(Collections.singletonList(deck), false))
			rows.put(DeckNeeds.rowKeyFor(row.sample, false), row);
		return card -> {
			DeckNeeds.Row row = card instanceof MagicCardPhysical
					? rows.get(DeckNeeds.rowKeyFor((MagicCardPhysical) card, false))
					: null;
			if (row == null)
				return null;
			Usage usage = new Usage();
			usage.genuineOwned = row.owned.genuine;
			usage.proxyOwned = row.owned.proxy;
			usage.genuineAvailable = row.available().genuine;
			usage.proxyAvailable = row.available().proxy;
			usage.genuineFree = row.freeForSources().genuine;
			usage.proxyFree = row.freeForSources().proxy;
			return usage;
		};
	}

	private static String folderPath(CardElement element, CardElement root) {
		StringBuilder res = new StringBuilder();
		for (CardElement folder = element.getParent(); folder != null && folder != root; folder = folder.getParent()) {
			if (res.length() > 0)
				res.insert(0, '\\');
			res.insert(0, folder.getName());
		}
		return res.toString();
	}

	private static List<IMagicCard> cards(ICardStore<IMagicCard> store) {
		List<IMagicCard> res = new ArrayList<>();
		if (store != null) {
			for (IMagicCard card : store)
				res.add(card);
		}
		return res;
	}

	/**
	 * The cards and the legality, without the stores.
	 *
	 * @param format  the deck's default format, or {@code null}
	 * @param illegal ManaDesk's own words for why the deck is not legal, or {@code null} when it is legal
	 * @param owned   the genuine copies the user owns of a card
	 */
	static JSONObject toJson(List<IMagicCard> main, List<IMagicCard> side, Format format, String illegal,
			ToIntFunction<IMagicCard> owned) {
		return toJson(main, side, format, illegal, owned, null);
	}

	/** @param usage the copies of a card, or {@code null} when ManaDesk counts none */
	@SuppressWarnings("unchecked")
	static JSONObject toJson(List<IMagicCard> main, List<IMagicCard> side, Format format, String illegal,
			ToIntFunction<IMagicCard> owned, Function<IMagicCard, Usage> usage) {
		JSONObject result = new JSONObject();
		result.put("mainDeckCount", Integer.valueOf(count(main)));
		result.put("sideboardCount", Integer.valueOf(count(side)));
		result.put("mainDeck", lines(main, owned, usage));
		result.put("sideboard", lines(side, owned, usage));
		if (format != null) {
			result.put("format", format.name());
			result.put("legal", Boolean.valueOf(illegal == null));
			if (illegal != null) {
				JSONArray problems = problems(main, side, format);
				result.put("problems", problems);
				result.put("legalityCheck", illegal);
			}
		}
		return result;
	}

	/** Every problem found, not only the first one. */
	@SuppressWarnings("unchecked")
	static JSONArray problems(List<IMagicCard> main, List<IMagicCard> side, Format format) {
		JSONArray problems = new JSONArray();
		addProblem(problems, null, format.validateDeckCount(count(main)));
		addProblem(problems, null, format.validateSideboardCount(count(side)));
		List<IMagicCard> all = new ArrayList<>(main);
		all.addAll(side);
		Map<String, String> byCard = new LinkedHashMap<>();
		for (IMagicCard card : all) {
			String error = format.validateCardLegality(card);
			if (error != null)
				byCard.put(card.getName(), error);
		}
		byCard.forEach((card, error) -> addProblem(problems, card, error));
		format.copyErrors(all).forEach((card, error) -> addProblem(problems, card, error));
		if (format instanceof CommanderFormat && !side.isEmpty()) // the sideboard is the commander zone
			addProblem(problems, null, CommanderFormat.validateColorIdentity(side, main));
		return problems;
	}

	@SuppressWarnings("unchecked")
	private static void addProblem(JSONArray problems, String card, String error) {
		if (error != null)
			problems.add(card == null ? error : card + ": " + error);
	}

	private static int copies(IMagicCard card) {
		return card instanceof MagicCardPhysical ? ((MagicCardPhysical) card).getCount() : 1;
	}

	private static int count(List<IMagicCard> cards) {
		int res = 0;
		for (IMagicCard card : cards)
			res += copies(card);
		return res;
	}

	/** One line per printing, genuine and proxy copies apart. */
	@SuppressWarnings("unchecked")
	private static JSONArray lines(List<IMagicCard> cards, ToIntFunction<IMagicCard> owned,
			Function<IMagicCard, Usage> usage) {
		Map<String, JSONObject> lines = new LinkedHashMap<>();
		for (IMagicCard card : cards) {
			if (copies(card) <= 0)
				continue;
			boolean proxy = card instanceof MagicCardPhysical && ((MagicCardPhysical) card).isProxy();
			String key = card.getName() + "/" + card.getSet() + "/" + card.getCollectorId() + "/" + card.getLanguage()
					+ (proxy ? "/proxy" : "") + CardInfo.detailsKey(card);
			JSONObject line = lines.get(key);
			if (line != null) {
				line.put("count", Integer.valueOf((Integer) line.get("count") + copies(card)));
				continue;
			}
			line = new JSONObject();
			line.put("count", Integer.valueOf(copies(card)));
			line.put("name", card.getName());
			putText(line, "manaCost", card.getCost());
			putText(line, "type", card.getType());
			putText(line, "text", card.getOracleText());
			putText(line, "set", card.getSet());
			putText(line, "collectorNumber", card.getCollectorId());
			CardInfo.putCopyDetails(line, card);
			CardInfo.putBackFace(line, card);
			if (proxy)
				line.put("proxy", Boolean.TRUE);
			line.put("genuineCopiesOwned", Integer.valueOf(owned.applyAsInt(card)));
			Usage copies = usage == null ? null : usage.apply(card);
			if (copies != null)
				putUsage(line, copies);
			lines.put(key, line);
		}
		JSONArray res = new JSONArray();
		res.addAll(lines.values());
		return res;
	}

	@SuppressWarnings("unchecked")
	private static void putUsage(JSONObject line, Usage usage) {
		line.put("genuineCopiesOwned", Integer.valueOf(usage.genuineOwned));
		line.put("proxyCopiesOwned", Integer.valueOf(usage.proxyOwned));
		line.put("genuineCopiesAvailable", Integer.valueOf(usage.genuineAvailable));
		line.put("proxyCopiesAvailable", Integer.valueOf(usage.proxyAvailable));
		line.put("genuineCopiesFreeForThisDeck", Integer.valueOf(usage.genuineFree));
		line.put("proxyCopiesFreeForThisDeck", Integer.valueOf(usage.proxyFree));
	}

	@SuppressWarnings("unchecked")
	private static void putText(JSONObject line, String key, String value) {
		if (value != null && !value.isEmpty())
			line.put(key, value.replace("<br>", "\n"));
	}
}
