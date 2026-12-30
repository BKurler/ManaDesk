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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.exports.ImportUtils;
import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.model.ColorTypes;
import com.reflexit.magiccards.core.model.Colors;
import com.reflexit.magiccards.core.model.DigitalRules;
import com.reflexit.magiccards.core.model.Edition;
import com.reflexit.magiccards.core.model.FilterField;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Legality;
import com.reflexit.magiccards.core.model.MagicCardFilter;
import com.reflexit.magiccards.core.model.nav.DeckNeeds;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;
import com.reflexit.magiccards.core.model.CardCondition;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.nav.CardOrganizer;
import com.reflexit.magiccards.core.model.storage.ICardStore;

/**
 * The {@code search_cards} tool: ManaDesk's own filter over the card database or the user's cards. The search
 * runs here, and only a page of matching cards is given to the AI. The user's views are not touched.
 */
public class SearchCardsTool implements McpTool {
	static final int DEFAULT_LIMIT = 30;
	static final int MAX_LIMIT = 100;
	private static final String COLOR_LETTERS = "WUBRGC";
	private static final Pattern RANGE = Pattern
			.compile("\\s*(?:(<=|>=|=)\\s*(\\d+(?:\\.\\d+)?)|(\\d+(?:\\.\\d+)?)(?:\\s*-\\s*(\\d+(?:\\.\\d+)?))?)\\s*");

	private final ListDecksTool.Runner runner;

	public SearchCardsTool(ListDecksTool.Runner runner) {
		this.runner = runner;
	}

	@Override
	public String name() {
		return "search_cards";
	}

	@Override
	public String description() {
		return "Searches the cards with ManaDesk's own filter: the whole card database (the one ManaDesk calls the"
				+ " Scryfall Database), or only the user's cards. Without criteria, its totals count the database. With scope owned, or in,"
				+ " copies totals the copies matched (real cards, proxies, tokens among them, value of the real ones;"
				+ " digitalCopies are the user's MTGO or Arena copies, not physical cards and not in the other totals;"
				+ " genuinePrintings is the different printings among the real cards, as ManaDesk's Collector view counts"
				+ " them, while total counts different names, proxies included and different tokens apart):"
				+ " use it to say how many cards the user owns or what they are worth, never add up collections. Gives"
				+ " one entry per card with its text, a printing, its price and the copies owned and available, a page at"
				+ " a time with the total. name takes wildcards (Jace*). text searches the rules text: words (all of"
				+ " them), \"a phrase\", -excluded, [flying] for cards that really have an ability, [reserved] or [game"
				+ " changer], symbols like {T}. Numbers are written 3, <=3, >=2 or 2-4. See the help page"
				+ " reference/syntax.";
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject inputSchema() {
		JSONObject properties = new JSONObject();
		properties.put("name", property("string", "Card name or part of it"));
		properties.put("type", property("string", "Words of the type line, such as Legendary Creature"));
		properties.put("text", property("string", "Rules text search"));
		JSONObject colors = property("array", "Colors: W, U, B, R, G, or C for colorless");
		colors.put("items", property("string", "One letter"));
		properties.put("colors", colors);
		properties.put("colorMatch", choice("any (default): one of the colors; all: every one of them; only: no other color",
				"any", "all", "only"));
		properties.put("colorIdentity", property("boolean", "Apply colors to the color identity (Commander)"));
		properties.put("manaValue", property("string", "Mana value"));
		properties.put("power", property("string", "Power"));
		properties.put("toughness", property("string", "Toughness"));
		properties.put("price", property("string", "Price, in the currency the answers name"));
		properties.put("set", strings("Set names or codes: one of them"));
		properties.put("rarity", strings("Common, Uncommon, Rare or Mythic: one of them"));
		properties.put("language", property("string", "Printing language, such as French"));
		properties.put("finish", choice("Printings or copies with this finish", "nonfoil", "foil", "etched"));
		properties.put("collectorNumber", property("string", "Collector number, as a number or a range such as 1-50"));
		properties.put("produces", strings("Mana the card can produce, all of them: W, U, B, R, G, C"));
		properties.put("in", property("string", "Only the cards of this deck or collection"));
		properties.put("condition", property("string", "The user's copies in this condition, such as Near Mint"));
		properties.put("comment", property("string", "The user's copies whose comment holds this"));
		properties.put("tags", property("string", "The user's copies with this tag"));
		properties.put("format", property("string", "Only cards legal in this format, such as Modern, or with the status"
				+ " asked in legality"));
		properties.put("legality", choice("With format: legal (default, restricted included), banned, restricted or"
				+ " not_legal. banned lists the format's ban list", "legal", "banned", "restricted", "not_legal"));
		properties.put("artist", property("string", "Artist"));
		properties.put("scope", choice("database (default): every card; owned: the user's cards; available: the user's"
				+ " cards that are in no boxed or owned deck", "database", "owned", "available"));
		properties.put("sort", choice("name (default), manaValue or price. By price, each card is given at its cheapest"
				+ " matching printing, or its most expensive one when descending", "name", "manaValue", "price"));
		properties.put("order", choice("ascending (default): A to Z, lowest first; descending: Z to A, highest or most"
				+ " expensive first", "ascending", "descending"));
		properties.put("digital", property("boolean", "Search the cards usable in a digital deck (MTGO or Arena) instead"
				+ " of paper cards. They have no price"));
		properties.put("limit", property("integer", "Cards in a page, " + DEFAULT_LIMIT + " by default, at most " + MAX_LIMIT));
		properties.put("offset", property("integer", "Cards to skip, for the next page"));
		JSONObject schema = new JSONObject();
		schema.put("type", "object");
		schema.put("properties", properties);
		return schema;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject strings(String description) {
		JSONObject property = property("array", description);
		property.put("items", property("string", "One value"));
		return property;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject property(String type, String description) {
		JSONObject property = new JSONObject();
		property.put("type", type);
		property.put("description", description);
		return property;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject choice(String description, String... values) {
		JSONObject property = property("string", description);
		JSONArray list = new JSONArray();
		for (String value : values)
			list.add(value);
		property.put("enum", list);
		return property;
	}

	@Override
	public String call(JSONObject arguments) throws Exception {
		MagicCardFilter filter = filter(arguments);
		String scope = oneOf(arguments, "scope", "database", "owned", "available");
		String sort = oneOf(arguments, "sort", "name", "manaValue", "price");
		boolean descending = oneOf(arguments, "order", "ascending", "descending").equals("descending");
		int limit = whole(arguments, "limit", DEFAULT_LIMIT, 1, MAX_LIMIT);
		int offset = whole(arguments, "offset", 0, 0, Integer.MAX_VALUE);
		boolean digital = CreateListTool.digital(arguments);
		if (digital && (scope.equals("available") || sort.equals("price") || string(arguments, "price") != null))
			throw new IllegalArgumentException("digital cards have no price and no available copies");
		String in = string(arguments, "in");
		boolean copies = string(arguments, "condition") != null || string(arguments, "comment") != null
				|| string(arguments, "tags") != null;
		if (copies && in == null && scope.equals("database"))
			throw new IllegalArgumentException("condition, comment and tags are about the user's copies: use scope owned"
					+ " or in");
		Predicate<IMagicCard> details = details(arguments);
		return runner.run(() -> {
			CardInfo.loaded();
			Predicate<IMagicCard> wanted = card -> !filter.isFiltered(card);
			wanted = wanted.and(exact(arguments)).and(details);
			List<IMagicCard> list = in == null ? null : listCards(in);
			return search(wanted, list, scope, sort, descending, digital, offset, limit).toJSONString();
		});
	}

	/** The criteria the filter of ManaDesk's lists knows. */
	static MagicCardFilter filter(JSONObject arguments) {
		HashMap<String, String> map = new HashMap<>();
		put(map, FilterField.NAME_LINE, string(arguments, "name"));
		put(map, FilterField.TYPE_LINE, string(arguments, "type"));
		put(map, FilterField.TEXT_LINE, string(arguments, "text"));
		put(map, FilterField.ARTIST, string(arguments, "artist"));
		put(map, FilterField.CCC, range(string(arguments, "manaValue")));
		put(map, FilterField.POWER, range(string(arguments, "power")));
		put(map, FilterField.TOUGHNESS, range(string(arguments, "toughness")));
		put(map, FilterField.DBPRICE, range(string(arguments, "price")));
		Object colors = arguments.get("colors");
		if (colors instanceof List && !((List<?>) colors).isEmpty()) {
			for (Object color : (List<?>) colors) {
				String letter = String.valueOf(color).trim().toUpperCase(Locale.ROOT);
				if (letter.length() != 1 || !COLOR_LETTERS.contains(letter))
					throw new IllegalArgumentException("a color is one of W, U, B, R, G, C, not " + color);
				map.put(Colors.getInstance().getPrefConstant(Colors.getColorName("{" + letter + "}")), "true");
			}
			String match = oneOf(arguments, "colorMatch", "any", "all", "only");
			if (match.equals("all"))
				map.put(ColorTypes.AND_ID, "true");
			if (match.equals("only"))
				map.put(ColorTypes.ONLY_ID, "true");
			if (Boolean.TRUE.equals(arguments.get("colorIdentity")))
				map.put(ColorTypes.IDENTITY_ID, "true");
		}
		MagicCardFilter filter = new MagicCardFilter();
		filter.update(map);
		return filter;
	}

	/** A string or a list of strings, as the values asked for; none when not given. */
	static List<String> values(Object value) {
		List<String> res = new ArrayList<>();
		for (Object one : value instanceof List ? (List<?>) value : java.util.Arrays.asList(value)) {
			if (one != null && !one.toString().trim().isEmpty())
				res.add(one.toString().trim());
		}
		return res;
	}

	/** Language, finish, collector number, mana produced and the notes on a copy. */
	static Predicate<IMagicCard> details(JSONObject arguments) {
		String language = string(arguments, "language");
		String finish = string(arguments, "finish");
		String number = range(string(arguments, "collectorNumber"));
		List<String> produces = values(arguments.get("produces"));
		for (String color : produces) {
			if (color.length() != 1 || !COLOR_LETTERS.contains(color.toUpperCase(Locale.ROOT)))
				throw new IllegalArgumentException("a color is one of W, U, B, R, G, C, not " + color);
		}
		String condition = string(arguments, "condition");
		CardCondition grade = condition == null ? null : CardCondition.resolve(condition);
		if (condition != null && grade == null)
			throw new IllegalArgumentException("there is no condition " + condition);
		String comment = string(arguments, "comment");
		String tags = string(arguments, "tags");
		return card -> {
			if (language != null) {
				String has = card.getLanguage() == null || card.getLanguage().isEmpty() ? "English" : card.getLanguage();
				if (!has.equalsIgnoreCase(language))
					return false;
			}
			if (finish != null && !holds(card.get(MagicCardField.FINISH), finish))
				return false;
			if (number != null) {
				String[] ends = number.split(":", -1);
				int has = SetCompletionTool.number(card.getCollectorId());
				if (has == Integer.MAX_VALUE || (!ends[0].isEmpty() && has < Double.parseDouble(ends[0]))
						|| (!ends[1].isEmpty() && has > Double.parseDouble(ends[1])))
					return false;
			}
			for (String color : produces) {
				Object mana = card.get(MagicCardField.PRODUCED_MANA);
				if (mana == null || !mana.toString().contains("{" + color.toUpperCase(Locale.ROOT) + "}"))
					return false;
			}
			MagicCardPhysical copy = card instanceof MagicCardPhysical ? (MagicCardPhysical) card : null;
			if (grade != null && (copy == null || copy.getCondition() != grade))
				return false;
			if (comment != null && (copy == null || !contains(copy.getComment(), comment)))
				return false;
			return tags == null || (copy != null && contains(copy.getSpecial(), tags));
		};
	}

	/** Whether a comma separated field has that value. */
	private static boolean holds(Object field, String value) {
		for (String part : String.valueOf(field).split(",")) {
			if (part.trim().equalsIgnoreCase(value))
				return true;
		}
		return false;
	}

	private static boolean contains(String text, String part) {
		return text != null && text.toLowerCase(Locale.ROOT).contains(part.toLowerCase(Locale.ROOT));
	}

	/** The cards of the decks and collections of that name, a deck with its sideboard. */
	private static List<IMagicCard> listCards(String name) {
		DataManager dm = DataManager.getInstance();
		List<CardCollection> found = new ArrayList<>();
		for (CardElement root : new CardElement[] { dm.getModelRoot().getDeckContainer(),
				dm.getModelRoot().getCollectionsContainer() }) {
			for (CardCollection element : new ArrayList<>(((CardOrganizer) root).getAllElements())) {
				Location loc = element.getLocation();
				if (!loc.isSideboard() && !loc.isExtra() && element.getName().equalsIgnoreCase(name))
					found.add(element);
			}
		}
		if (found.isEmpty())
			throw new IllegalArgumentException("there is no deck or collection named " + name);
		List<IMagicCard> res = new ArrayList<>();
		for (CardCollection element : found) {
			Location loc = element.getLocation();
			for (Location part : element.isDeck() ? new Location[] { loc, loc.toSideboard() } : new Location[] { loc }) {
				ICardStore<IMagicCard> store = dm.getCardStore(part);
				if (store != null) {
					for (IMagicCard card : store)
						res.add(card);
				}
			}
		}
		return res;
	}

	/** Set, rarity and format: the exact values. */
	private static Predicate<IMagicCard> exact(JSONObject arguments) {
		List<String> sets = new ArrayList<>();
		for (String set : values(arguments.get("set"))) {
			Edition edition = ImportUtils.findEditionByCode(set);
			sets.add((edition != null ? edition.getName() : set).toLowerCase(Locale.ROOT));
		}
		List<String> rarities = new ArrayList<>();
		for (String rarity : values(arguments.get("rarity")))
			rarities.add(rarity.toLowerCase(Locale.ROOT));
		String formatName = string(arguments, "format");
		Format format = formatName == null ? null : CreateListTool.format(formatName);
		String status = oneOf(arguments, "legality", "legal", "banned", "restricted", "not_legal");
		if (format == null && string(arguments, "legality") != null)
			throw new IllegalArgumentException("legality needs the format it is about");
		return card -> (sets.isEmpty() || sets.contains(String.valueOf(card.getSet()).toLowerCase(Locale.ROOT)))
				&& (rarities.isEmpty() || rarities.contains(String.valueOf(card.getRarity()).toLowerCase(Locale.ROOT)))
				&& (format == null || hasLegality(card, format, status));
	}

	/** Whether the card has that status in the format: legal (restricted included), banned, restricted or not_legal. */
	static boolean hasLegality(IMagicCard card, Format format, String status) {
		if (status.equals("legal"))
			return format.validateCardLegality(card) == null;
		Legality wanted = status.equals("banned") ? Legality.BANNED
				: status.equals("restricted") ? Legality.RESTRICTED : Legality.NOT_LEGAL;
		return card.getLegalityMap() != null && card.getLegalityMap().get(format) == wanted;
	}

	private static void put(HashMap<String, String> map, FilterField field, String value) {
		if (value != null)
			map.put(field.getPrefConstant(), value);
	}

	/** "3", "<=3", ">=2" or "2-4" as the filter's "min:max"; {@code null} when there is none. */
	static String range(String value) {
		if (value == null)
			return null;
		Matcher m = RANGE.matcher(value);
		if (!m.matches())
			throw new IllegalArgumentException("write a number as 3, <=3, >=2 or 2-4, not " + value);
		String operator = m.group(1);
		if (operator != null) {
			String number = m.group(2);
			if (operator.equals("<="))
				return ":" + number;
			return operator.equals(">=") ? number + ":" : number + ":" + number;
		}
		return m.group(3) + ":" + (m.group(4) == null ? m.group(3) : m.group(4));
	}

	private static String string(JSONObject arguments, String key) {
		Object value = arguments.get(key);
		String text = value == null ? "" : value.toString().trim();
		return text.isEmpty() ? null : text;
	}

	private static String oneOf(JSONObject arguments, String key, String... values) {
		String given = string(arguments, key);
		if (given == null)
			return values[0];
		for (String value : values) {
			if (value.equalsIgnoreCase(given))
				return value;
		}
		throw new IllegalArgumentException(key + " is one of " + String.join(", ", values));
	}

	private static int whole(JSONObject arguments, String key, int standard, int min, int max) {
		Object value = arguments.get(key);
		if (!(value instanceof Number))
			return standard;
		return (int) Math.max(min, Math.min(max, ((Number) value).longValue()));
	}

	@SuppressWarnings("unchecked")
	private static JSONObject search(Predicate<IMagicCard> wanted, List<IMagicCard> list, String scope, String sort, boolean descending,
			boolean digital, int offset, int limit) {
		DataManager dm = DataManager.getInstance();
		IDbCardStore<IMagicCard> db = dm.getMagicDBStore();
		boolean everyCard = list == null && scope.equals("database");
		Iterable<IMagicCard> source = list != null ? list : everyCard ? db : dm.getLibraryCardStore();
		Map<String, List<IMagicCard>> found = new LinkedHashMap<>();
		List<IMagicCard> digitalOwned = new ArrayList<>(); // left out of a paper search, but still counted apart
		for (IMagicCard card : source) {
			if (!digital && list == null && !everyCard && CardInfo.isOwnedDigitalCopy(card) && wanted.test(card))
				digitalOwned.add(card);
			// the cards of a list are taken as they are; "owned" then keeps the copies it holds
			if (list != null ? scope.equals("owned") && !(card instanceof MagicCardPhysical
					&& ((MagicCardPhysical) card).isOwn())
					: everyCard ? CardInfo.isBackFace(card) || DigitalRules.kindVeto(card, digital) != null
					: digital ? !CardInfo.isOwnedDigitalCopy(card) : !CardInfo.isOwnedPaperCopy(card))
				continue;
			if (wanted.test(card))
				found.computeIfAbsent(CardInfo.key(card), k -> new ArrayList<>()).add(card);
		}
		// one card for each name: a usual printing of the database, one of the copies otherwise; by price, the
		// printing at the end of the range the order starts from
		List<IMagicCard> cards = new ArrayList<>();
		for (List<IMagicCard> printings : found.values()) {
			IMagicCard card = sort.equals("price") ? byPrice(printings, descending) : null;
			if (card == null && everyCard)
				card = CreateListTool.pick(printings, null, null, db.getPrime(printings.get(0).getName()), digital);
			cards.add(card != null ? card : printings.get(0));
		}
		Map<String, DeckNeeds.Row> stock = null;
		if (scope.equals("available")) {
			stock = CardInfo.stock(cards);
			Map<String, DeckNeeds.Row> rows = stock;
			cards.removeIf(card -> rows.get(CardInfo.key(card)).available().total() == 0);
		}
		cards.sort(order(sort, descending));
		List<IMagicCard> page = cards.subList(Math.min(offset, cards.size()),
				(int) Math.min((long) offset + limit, cards.size()));
		if (stock == null)
			stock = digital ? new HashMap<>() : CardInfo.stock(page);

		JSONArray entries = new JSONArray();
		for (IMagicCard card : page) {
			JSONObject json = CardInfo.describe(card);
			CardInfo.putPrinting(json, card);
			CardInfo.putCopies(json, stock.get(CardInfo.key(card)));
			if (digital)
				json.remove("price"); // the price of the paper printing says nothing here
			entries.add(json);
		}
		JSONObject result = new JSONObject();
		result.put("total", Integer.valueOf(cards.size()));
		if (everyCard) { // the database: how many printings those cards have, the ones that matched
			int printings = 0;
			for (List<IMagicCard> versions : found.values())
				printings += versions.size();
			result.put("totalPrintings", Integer.valueOf(printings));
		} else if (!scope.equals("available")) { // the copies matched, not only those of this page
			List<List<IMagicCard>> counted = new ArrayList<>(found.values());
			counted.add(digitalOwned);
			JSONObject copies = copies(counted, digital ? null : IMagicCard::getDbPrice,
					DigitalRules::isInDigitalList);
			result.put("copies", copies);
		}
		result.put("offset", Integer.valueOf(offset));
		result.put("cards", entries);
		if (!digital)
			CardInfo.putPriceSource(result);
		return result;
	}

	/**
	 * Adds up copies: the real cards and the proxies the user owns, and the copies only listed (a virtual deck or a
	 * wishlist). Tokens and emblems are among them, and also given apart. The value is that of the real cards; there
	 * is none when no price is given.
	 */
	static JSONObject copies(Iterable<List<IMagicCard>> found, ToDoubleFunction<IMagicCard> prices) {
		return copies(found, prices, card -> false);
	}

	/**
	 * The same, where the owned copies of a digital deck or collection are no physical cards: they are only given in
	 * {@code digitalCopies}.
	 */
	@SuppressWarnings("unchecked")
	static JSONObject copies(Iterable<List<IMagicCard>> found, ToDoubleFunction<IMagicCard> prices,
			Predicate<IMagicCard> inDigitalList) {
		Set<String> printings = new HashSet<>(); // of the real cards, as the Collector view counts them
		int digital = 0;
		int genuine = 0;
		int proxy = 0;
		int listed = 0;
		int tokens = 0;
		int unpriced = 0;
		double value = 0;
		for (List<IMagicCard> cards : found) {
			for (IMagicCard card : cards) {
				if (!(card instanceof MagicCardPhysical))
					continue;
				MagicCardPhysical copy = (MagicCardPhysical) card;
				int count = Math.max(0, copy.getCount());
				if (!copy.isOwn()) {
					listed += count;
					continue;
				}
				if (inDigitalList.test(copy)) {
					digital += count;
					continue;
				}
				String type = String.valueOf(copy.getType());
				if (type.contains("Token") || type.contains("Emblem"))
					tokens += count;
				if (copy.isProxy()) {
					proxy += count;
					continue;
				}
				genuine += count;
				if (count > 0 && copy.getCardId() != null)
					printings.add(copy.getCardId());
				double price = prices == null ? 0 : prices.applyAsDouble(copy);
				if (price > 0)
					value += price * count;
				else
					unpriced += count;
			}
		}
		JSONObject result = new JSONObject();
		result.put("genuine", Integer.valueOf(genuine));
		result.put("genuinePrintings", Integer.valueOf(printings.size()));
		result.put("proxy", Integer.valueOf(proxy));
		result.put("tokensAndEmblemsAmongThem", Integer.valueOf(tokens));
		if (listed > 0)
			result.put("listedNotOwned", Integer.valueOf(listed));
		if (digital > 0)
			result.put("digitalCopies", Integer.valueOf(digital));
		if (prices != null) {
			result.put("genuineValue", GetDeckTool.money(value));
			result.put("genuineWithoutPrice", Integer.valueOf(unpriced));
		}
		return result;
	}

	/** The cheapest or most expensive of the printings that have a price; {@code null} when none has. */
	static IMagicCard byPrice(List<IMagicCard> printings, boolean highest) {
		IMagicCard best = null;
		for (IMagicCard card : printings) {
			float price = card.getDbPrice();
			if (price > 0 && (best == null || (highest ? price > best.getDbPrice() : price < best.getDbPrice())))
				best = card;
		}
		return best;
	}

	/** The order of the results; cards of the same mana value or price stay A to Z. */
	static Comparator<IMagicCard> order(String sort, boolean descending) {
		Comparator<IMagicCard> byName = Comparator.comparing(card -> String.valueOf(card.getName()),
				String.CASE_INSENSITIVE_ORDER);
		if (sort.equals("manaValue")) {
			Comparator<IMagicCard> byValue = Comparator.comparingInt(IMagicCard::getCmc);
			return (descending ? byValue.reversed() : byValue).thenComparing(byName);
		}
		if (sort.equals("price")) {
			Comparator<IMagicCard> byPrice = Comparator.comparingDouble(IMagicCard::getDbPrice);
			// a card without a price goes last, whatever the direction
			return Comparator.<IMagicCard, Boolean> comparing(card -> card.getDbPrice() <= 0)
					.thenComparing(descending ? byPrice.reversed() : byPrice).thenComparing(byName);
		}
		return descending ? byName.reversed() : byName;
	}
}
