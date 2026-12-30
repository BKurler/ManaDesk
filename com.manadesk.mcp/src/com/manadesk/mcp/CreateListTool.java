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

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.exports.ImportUtils;
import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.model.CollectionType;
import com.reflexit.magiccards.core.model.CardFinish;
import com.reflexit.magiccards.core.model.DigitalRules;
import com.reflexit.magiccards.core.model.Edition;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.nav.CollectionsContainer;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.magiccards.core.model.DigitalSupport;

/**
 * The {@code create_deck} and {@code create_collection} tools: a new virtual deck, or a new wishlist. They only
 * create: a name that is already used is refused, and nothing is created unless every card is found.
 */
public class CreateListTool implements McpTool {
	static final int MAX_COPIES = 999;
	static final int MAX_LINES = 1000;

	/** A card the AI asks for. */
	static class Wanted {
		final String name;
		final int count;
		/** set name or code, or {@code null} for any printing */
		final String set;
		/** collector number, or {@code null} */
		final String number;
		/** language of the printing, or {@code null} for English when there is one */
		String language;
		boolean proxy;
		CardFinish finish;
		String comment;
		String tags;

		Wanted(String name, int count, String set, String number) {
			this.name = name;
			this.count = count;
			this.set = set;
			this.number = number;
		}

		@Override
		public String toString() {
			return name + (set == null ? "" : " (" + set + (number == null ? "" : " #" + number) + ")");
		}
	}

	static final int MAX_DESCRIPTION = 1000;

	private final ListDecksTool.Runner runner;
	private final boolean deck;

	public CreateListTool(ListDecksTool.Runner runner, boolean deck) {
		this.runner = runner;
		this.deck = deck;
	}

	@Override
	public String name() {
		return deck ? "create_deck" : "create_collection";
	}

	@Override
	public String description() {
		return (deck ? "Creates a new virtual ManaDesk deck, with its sideboard if given. Give an extra list (tokens and"
				+ " the like) only when the user asks for one, or when copying a deck that has one."
				: "Creates a new ManaDesk wishlist, a virtual collection of cards.")
				+ " The cards are not marked as owned. It never changes what exists: the name must not be used in its folder."
				+ " For a copy, pass on each line's printing, language, proxy, finish, comment and tags as get_deck gives"
				+ " them. Do not change an existing one in any other way, such"
				+ " as by controlling the computer; offer a changed copy instead. If a card is"
				+ " not found, nothing is created. Give set and collectorNumber to ask for a printing, as get_deck gives"
				+ " them; without them ManaDesk picks one. Use it only when the user asks for something to be created.";
	}

	@SuppressWarnings("unchecked")
	@Override
	public JSONObject inputSchema() {
		JSONObject properties = new JSONObject();
		properties.put("name", property("string", "The new name"));
		properties.put("cards", cardsSchema(deck ? "The main deck" : "The cards"));
		properties.put("folder", property("string", "Folder to create it in, such as Modern\\Budget; folders that do not"
				+ " exist are created. The top folder when not given"));
		properties.put("digital", property("boolean", "A digital list, for MTGO or Arena: only cards that exist there."
				+ " Only when the user asks for one"));
		JSONArray required = new JSONArray();
		required.add("name");
		required.add("cards");
		properties.put("description", property("string", "Always give it. Kept with the new list, for the user to remember"
				+ " why it was created: one to three sentences in the user's language, summing up what they asked for and, for a"
				+ " changed copy, the list it comes from and what changed"));
		if (deck) {
			properties.put("sideboard", cardsSchema("The sideboard"));
			properties.put("extra", cardsSchema("The extra list: tokens, emblems, markers. Only when the user asks for it,"
					+ " or to copy the extraList get_deck gives"));
			properties.put("format", property("string", "The deck's default format, such as Standard or Modern"));
		}
		return object(properties, required);
	}

	@SuppressWarnings("unchecked")
	private static JSONObject cardsSchema(String description) {
		JSONObject properties = new JSONObject();
		properties.put("name", property("string", "The card's English name"));
		properties.put("count", property("integer", "Copies, 1 when not given"));
		properties.put("set", property("string", "Set name or set code"));
		properties.put("collectorNumber", property("string", "Collector number in that set"));
		properties.put("language", property("string", "Language, such as French; English when not given"));
		properties.put("proxy", property("boolean", "The line is marked as a proxy"));
		properties.put("finish", property("string", "nonfoil, foil or etched"));
		properties.put("comment", property("string", "The note on the line"));
		properties.put("tags", property("string", "The tags of the line"));
		JSONArray required = new JSONArray();
		required.add("name");
		JSONObject cards = property("array", description);
		cards.put("items", object(properties, required));
		return cards;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject object(JSONObject properties, JSONArray required) {
		JSONObject schema = new JSONObject();
		schema.put("type", "object");
		schema.put("properties", properties);
		schema.put("required", required);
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
		Object given = arguments.get("name");
		String name = given instanceof String ? ((String) given).trim() : "";
		String problem = nameProblem(name);
		if (problem != null)
			throw new IllegalArgumentException(problem);
		List<Wanted> main = wanted(arguments.get("cards"), "cards");
		if (main.isEmpty())
			throw new IllegalArgumentException("give the cards");
		List<Wanted> side = deck ? wanted(arguments.get("sideboard"), "sideboard") : new ArrayList<>();
		List<Wanted> extra = deck ? wanted(arguments.get("extra"), "extra") : new ArrayList<>();
		Object format = deck ? arguments.get("format") : null;
		String description = description(arguments.get("description"));
		List<String> folders = Folders.split(arguments.get("folder"));
		String folderProblem = Folders.problem(folders);
		if (folderProblem != null)
			throw new IllegalArgumentException(folderProblem);
		boolean digital = digital(arguments);
		return runner.run(() -> {
			if (!DataManager.isDbFullyLoaded())
				throw new IllegalStateException("the card database is still loading, try again in a moment");
			return create(name, folders, digital, description, main, side, extra,
					format instanceof String ? (String) format : null).toJSONString();
		});
	}

	/** Whether a digital list is asked for; an exception when the user has not enabled the digital cards. */
	static boolean digital(JSONObject arguments) {
		if (!Boolean.TRUE.equals(arguments.get("digital")))
			return false;
		if (!DigitalSupport.isEnabled())
			throw new IllegalArgumentException("digital cards are not enabled; the user can check Enable digital cards"
					+ " in ManaDesk's preferences and restart ManaDesk");
		return true;
	}

	/** The note to keep with a new list, kept short; {@code null} when there is none. */
	static String description(Object value) {
		String text = value instanceof String ? ((String) value).trim() : "";
		if (text.isEmpty())
			return null;
		return text.length() > MAX_DESCRIPTION ? text.substring(0, MAX_DESCRIPTION) : text;
	}

	/** Why the name cannot be used for a file on every platform and for a deck, or {@code null}. */
	static String nameProblem(String name) {
		if (name.isEmpty())
			return "give a name";
		if (name.length() > 100)
			return "the name is too long";
		if (name.matches("(?s).*[\\\\/:*?\"<>|\\p{Cntrl}].*"))
			return "the name cannot hold \\ / : * ? \" < > |";
		if (name.startsWith(".") || name.endsWith("."))
			return "the name cannot start or end with a period";
		String lower = name.toLowerCase(Locale.ROOT);
		if (lower.endsWith(Location.SIDEBOARD_SUFFIX) || lower.endsWith(Location.EXTRA_SUFFIX))
			return "the name cannot end like a sideboard or an extra list";
		if (lower.matches("(con|prn|aux|nul|com[0-9]|lpt[0-9])(\\..*)?"))
			return "Windows does not allow this name";
		return null;
	}

	/** The card lines of an argument; none when it is not given. */
	static List<Wanted> wanted(Object value, String argument) {
		List<Wanted> res = new ArrayList<>();
		if (value == null)
			return res;
		if (!(value instanceof List))
			throw new IllegalArgumentException(argument + " must be a list of cards");
		List<?> list = (List<?>) value;
		if (list.size() > MAX_LINES)
			throw new IllegalArgumentException(argument + " has too many lines");
		for (Object element : list) {
			if (!(element instanceof Map))
				throw new IllegalArgumentException("each card of " + argument + " needs a name");
			Map<?, ?> card = (Map<?, ?>) element;
			String name = string(card.get("name"));
			if (name == null)
				throw new IllegalArgumentException("each card of " + argument + " needs a name");
			Object count = card.get("count");
			long copies = 1;
			if (count != null) {
				if (!(count instanceof Number) || ((Number) count).doubleValue() != ((Number) count).longValue())
					throw new IllegalArgumentException("the count of " + name + " must be a whole number");
				copies = ((Number) count).longValue();
			}
			if (copies < 1 || copies > MAX_COPIES)
				throw new IllegalArgumentException("the count of " + name + " must be from 1 to " + MAX_COPIES);
			Wanted line = new Wanted(name, (int) copies, string(card.get("set")), string(card.get("collectorNumber")));
			line.language = string(card.get("language"));
			line.proxy = Boolean.TRUE.equals(card.get("proxy"));
			line.comment = string(card.get("comment"));
			line.tags = string(card.get("tags"));
			String finish = string(card.get("finish"));
			line.finish = finish == null ? null : CardFinish.resolve(finish);
			if (finish != null && line.finish == null)
				throw new IllegalArgumentException("the finish of " + name + " is nonfoil, foil or etched, not " + finish);
			res.add(line);
		}
		return res;
	}

	private static String string(Object value) {
		if (value == null)
			return null;
		String text = value.toString().trim();
		return text.isEmpty() ? null : text;
	}

	/**
	 * The printing for a card line: a paper one, of the set and number asked for (never another), in English when
	 * there is one.
	 *
	 * @param candidates the printings with that name
	 * @param setName    the set asked for, or {@code null}
	 * @param preferred  the printing to take when several fit, or {@code null}
	 * @return {@code null} when none fits
	 */
	static IMagicCard pick(Collection<IMagicCard> candidates, String setName, String number, IMagicCard preferred) {
		return pick(candidates, setName, number, preferred, false);
	}

	/** {@link #pick} for a paper list or a digital one. */
	static IMagicCard pick(Collection<IMagicCard> candidates, String setName, String number, IMagicCard preferred,
			boolean digital) {
		IMagicCard first = null;
		IMagicCard english = null;
		for (IMagicCard card : candidates) {
			if (DigitalRules.kindVeto(card, digital) != null)
				continue;
			if (setName != null && !setName.equalsIgnoreCase(card.getSet()))
				continue;
			if (number != null && !number.equalsIgnoreCase(card.getCollectorId()))
				continue;
			if (first == null)
				first = card;
			String language = card.getLanguage();
			if (language == null || language.isEmpty() || language.equalsIgnoreCase("English")) {
				if (card == preferred)
					return card;
				if (english == null)
					english = card;
			}
		}
		return english != null ? english : first;
	}

	/** The printings in that language (no language on a card means English); all of them when none is asked. */
	static Collection<IMagicCard> inLanguage(Collection<IMagicCard> candidates, String language) {
		if (language == null)
			return candidates;
		List<IMagicCard> res = new ArrayList<>();
		for (IMagicCard card : candidates) {
			String own = card.getLanguage();
			if (language.equalsIgnoreCase(own == null || own.isEmpty() ? "English" : own))
				res.add(card);
		}
		return res;
	}

	/** Puts on a line what get_deck says of it, so that a copy keeps it; a digital list has no paper detail. */
	static void details(MagicCardPhysical line, Wanted want, boolean digital) {
		if (want.proxy)
			line.setProxy(true);
		if (want.finish != null)
			line.setFinish(want.finish);
		if (want.comment != null)
			line.setComment(want.comment);
		if (want.tags != null)
			line.setSpecial(want.tags);
		if (digital)
			DigitalRules.dropPaperDetails(line);
	}

	/** Finds every card, or adds what is wrong to {@code problems}. */
	static List<MagicCardPhysical> resolve(List<Wanted> wanted, Location location, List<String> problems) {
		return resolve(wanted, location, problems, false);
	}

	/** {@link #resolve} for a paper list or a digital one. */
	static List<MagicCardPhysical> resolve(List<Wanted> wanted, Location location, List<String> problems,
			boolean digital) {
		IDbCardStore<IMagicCard> db = DataManager.getInstance().getMagicDBStore();
		Map<String, List<IMagicCard>> byLowerName = null;
		List<MagicCardPhysical> res = new ArrayList<>();
		for (Wanted want : wanted) {
			Collection<IMagicCard> candidates = db.getCandidates(want.name);
			if (candidates.isEmpty()) {
				if (byLowerName == null) // the name is written with other capitals: look once through the database
					byLowerName = byLowerName(db, wanted);
				candidates = byLowerName.getOrDefault(want.name.toLowerCase(Locale.ROOT), new ArrayList<>());
			}
			if (candidates.isEmpty()) {
				problems.add(want.name + ": there is no card with this name");
				continue;
			}
			String setName = want.set;
			if (setName != null) {
				Edition edition = ImportUtils.findEditionByCode(setName);
				if (edition != null)
					setName = edition.getName();
			}
			IMagicCard card = pick(inLanguage(candidates, want.language), setName, want.number,
					db.getPrime(want.name), digital);
			if (card == null) {
				problems.add(want + ": there is no such " + (digital ? "digital" : "paper") + " printing");
				continue;
			}
			MagicCardPhysical line = new MagicCardPhysical(card, location, true);
			line.setCount(want.count);
			details(line, want, digital);
			res.add(line);
		}
		return res;
	}

	private static Map<String, List<IMagicCard>> byLowerName(IDbCardStore<IMagicCard> db, List<Wanted> wanted) {
		Map<String, List<IMagicCard>> res = new HashMap<>();
		for (Wanted want : wanted)
			res.put(want.name.toLowerCase(Locale.ROOT), new ArrayList<>());
		for (IMagicCard card : db) {
			List<IMagicCard> list = card.getName() == null ? null : res.get(card.getName().toLowerCase(Locale.ROOT));
			if (list != null)
				list.add(card);
		}
		res.values().removeIf(List::isEmpty);
		return res;
	}

	@SuppressWarnings("unchecked")
	private JSONObject create(String name, List<String> folders, boolean digital, String description,
			List<Wanted> main, List<Wanted> side, List<Wanted> extra, String formatName) {
		DataManager dm = DataManager.getInstance();
		CollectionsContainer parent = deck ? dm.getModelRoot().getDeckContainer()
				: dm.getModelRoot().getCollectionsContainer();
		// the folders that already exist; the others are made once everything else is checked
		int existing = 0;
		while (existing < folders.size()) {
			CollectionsContainer below = Folders.child(parent, folders.get(existing));
			if (below == null) {
				if (used(parent, folders.get(existing)))
					throw new IllegalArgumentException(folders.get(existing) + " is not a folder, give another one");
				break;
			}
			parent = below;
			existing++;
		}
		if (existing == folders.size()
				&& (used(parent, name) || (deck && (used(parent, name + Location.SIDEBOARD_SUFFIX)
						|| used(parent, name + Location.EXTRA_SUFFIX)))))
			throw new IllegalArgumentException("the name " + name + " is already used, give another one");
		Format format = formatName == null ? null : format(formatName);

		// the cards are found before anything is created; their list is set once it exists
		List<String> problems = new ArrayList<>();
		List<MagicCardPhysical> mainCards = resolve(main, Location.NO_WHERE, problems, digital);
		List<MagicCardPhysical> sideCards = resolve(side, Location.NO_WHERE, problems, digital);
		List<MagicCardPhysical> extraCards = resolve(extra, Location.NO_WHERE, problems, digital);
		if (!problems.isEmpty())
			throw new IllegalArgumentException("nothing was created. " + String.join("; ", problems));

		for (String folder : folders.subList(existing, folders.size()))
			parent = parent.addCollectionsContainer(folder);
		CardCollection created = parent.addDeck(name + ".xml", deck, true);
		if (deck)
			created.persistInitialSettings(true, true, false);
		else
			created.persistInitialSettings(CollectionType.WISH, false);
		if (digital)
			created.persistDigital(true);
		if (format != null) {
			IStorageInfo info = created.getStorageInfo();
			if (info != null)
				info.setDefaultFormat(format.name());
		}
		if (description != null) {
			IStorageInfo info = created.getStorageInfo();
			if (info != null)
				info.setComment(description);
		}
		add(mainCards, created);
		if (!sideCards.isEmpty()) {
			CardCollection sideboard = parent
					.addDeck(created.getLocation().toSideboard().getBaseFileName(), true, true);
			sideboard.persistInitialSettings(true, true, false);
			if (digital)
				sideboard.persistDigital(true);
			add(sideCards, sideboard);
		}
		if (!extraCards.isEmpty()) {
			CardCollection extras = parent.addDeck(created.getLocation().toExtra().getBaseFileName(), true, true);
			extras.persistInitialSettings(true, true, false);
			if (digital)
				extras.persistDigital(true);
			add(extraCards, extras);
		}

		JSONObject result = new JSONObject();
		result.put("created", name);
		if (!folders.isEmpty())
			result.put("folder", String.join(String.valueOf(Folders.SEPARATOR), folders));
		if (digital)
			result.put("digital", Boolean.TRUE);
		result.put("kind", deck ? "virtual deck" : "wishlist");
		result.put("cards", Integer.valueOf(count(mainCards)));
		if (deck)
			result.put("sideboard", Integer.valueOf(count(sideCards)));
		if (!extraCards.isEmpty())
			result.put("extra", Integer.valueOf(count(extraCards)));
		return result;
	}

	/** Whether the folder already holds that name, whatever the capitals: Windows and macOS do not tell them apart. */
	private static boolean used(CollectionsContainer parent, String name) {
		for (CardElement child : parent.getChildren()) {
			if (child.getName().equalsIgnoreCase(name))
				return true;
		}
		return new File(parent.getFile(), name + ".xml").exists() || new File(parent.getFile(), name).exists();
	}

	static Format format(String name) {
		List<String> names = new ArrayList<>();
		for (Format format : Format.getFormats()) {
			if (format.name().equalsIgnoreCase(name.trim()))
				return format;
			names.add(format.name());
		}
		throw new IllegalArgumentException("there is no format " + name + ", the formats are " + names);
	}

	private static void add(List<MagicCardPhysical> cards, CardCollection list) {
		ICardStore<IMagicCard> store = list.getStore();
		for (MagicCardPhysical card : cards)
			card.setLocation(list.getLocation());
		DataManager.getInstance().add(cards, store);
	}

	private static int count(List<MagicCardPhysical> cards) {
		int res = 0;
		for (MagicCardPhysical card : cards)
			res += card.getCount();
		return res;
	}
}
