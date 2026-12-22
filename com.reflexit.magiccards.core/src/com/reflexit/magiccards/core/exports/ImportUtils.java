/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *    Rémi Dutil (2026) - name lookups only match printings fit for the kind (digital / paper) of the list imported into; a sideboard created by an import inherits the main deck's digital flag
 *    Rémi Dutil (2026) - forceKind(): an import into a digital (or paper) list swaps each card to a fitting printing of the same set, or flags it (never another set)
 *    Rémi Dutil (2026) - performImport(): a card that does not fit the list is left out (and logged) instead of failing the import
 *    Rémi Dutil (2026) - performImport(): a proxy is left out of a For Trade collection
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - removed unused private code and added serialVersionUID (warnings)
 *     Rémi Dutil (2026) - typed DataManager.add/remove/moveCards (generic collection and store parameters)
 *     Rémi Dutil (2026) - typed generics and removed unused code to fix compilation warnings
 *******************************************************************************/

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - applyDeclaredLanguages(): a card the file gives in
 *                         another language is bound to that language's
 *                         printing when the card database has it (same set)
 *     Rémi Dutil (2026) - removed loadLanguageForCard (Gatherer language loader, no longer used)
 *     Rémi Dutil (2026) - resolve(list, data): a card with no id is first looked up in the language the file gave
 *     Rémi Dutil (2026) - a card imported in English although the file gave another language gets the Special
 *                         tag "lang=French", so the language is not lost
 */

package com.reflexit.magiccards.core.exports;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.model.DigitalRules;
import com.reflexit.magiccards.core.model.Edition;
import com.reflexit.magiccards.core.model.Editions;
import com.reflexit.magiccards.core.model.ForTradeRules;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardList;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.nav.CollectionsContainer;
import com.reflexit.magiccards.core.model.nav.LocationPath;
import com.reflexit.magiccards.core.model.nav.ModelRoot;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;
import com.reflexit.magiccards.core.model.storage.IStorage;
import com.reflexit.magiccards.core.model.xml.DbMultiFileCardStore;
import com.reflexit.magiccards.core.monitor.ICoreProgressMonitor;
import com.reflexit.magiccards.core.sync.TextPrinter;

/**
 * Utils to perform import
 */
public class ImportUtils {
	public static ImportData performPreImport(IImportDelegate worker, ImportData result, ICoreProgressMonitor monitor)
			throws InvocationTargetException, InterruptedException {
		worker.init(result);
		worker.run(monitor);
		return result;
	}

	/**
	 * For each card whose file language differs from its printing's
	 * ({@link ImportData#declareLanguage}): bind it to the printing of the same
	 * card, same set, in that language when the card database has one (the same
	 * collector number preferred), and stop reporting it. A card already in
	 * that language is not reported either. What is left is really imported in
	 * another language than the file's (shown in the preview). Run after
	 * resolution; running it again changes nothing.
	 */
	public static void applyDeclaredLanguages(ImportData data) {
		if (data == null || data.getLanguageOverridden().isEmpty())
			return;
		IDbCardStore<IMagicCard> db = DataManager.getInstance().getMagicDBStore();
		for (Object o : new ArrayList<>(data.getLanguageOverridden())) {
			if (!(o instanceof MagicCardPhysical))
				continue;
			MagicCardPhysical card = (MagicCardPhysical) o;
			String lang = data.getDeclaredLanguage(card);
			if (sameLanguage(lang, card.getLanguage())) {
				data.clearDeclaredLanguage(card); // already that printing
				removeLanguageTag(card, lang);
				continue;
			}
			Collection<IMagicCard> candidates = db == null || card.getName() == null ? null
					: db.getCandidates(card.getName());
			MagicCard localized = findLocalizedPrinting(card, lang, candidates);
			if (localized != null) {
				card.setMagicCard(localized);
				data.clearDeclaredLanguage(card);
				removeLanguageTag(card, lang);
			} else {
				// stays English: the language the file gave is kept in the Special tags, the value is not lost
				addLanguageTag(card, lang);
			}
		}
	}

	/** The Special tag of a language: "lang=French" - first letter upper case, the others lower case. */
	static String languageTag(String language) {
		String l = language == null ? "" : language.trim();
		if (l.isEmpty())
			return "";
		return LANGUAGE_TAG + "=" + l.substring(0, 1).toUpperCase(Locale.ROOT) + l.substring(1).toLowerCase(Locale.ROOT);
	}

	/** The key of the Special tag that keeps the language the file gave. */
	static final String LANGUAGE_TAG = "lang";

	/** {@code card} keeps the language the file gave in its Special tags, as "lang=French" (once: a tag is a set). */
	static void addLanguageTag(MagicCardPhysical card, String language) {
		String tag = languageTag(language);
		if (!tag.isEmpty())
			card.setSpecialTag(tag);
	}

	/** The card has that language after all (found in the database): its "lang=..." tag goes away. */
	static void removeLanguageTag(MagicCardPhysical card, String language) {
		if (language == null || language.trim().isEmpty())
			return;
		String kept = card.getSpecialTagValue(LANGUAGE_TAG);
		if (kept != null && kept.equalsIgnoreCase(language.trim()))
			card.removeSpecialTag(LANGUAGE_TAG);
	}

	/**
	 * The printing of {@code card} in {@code lang} among {@code candidates}:
	 * same set, same collector number preferred; {@code null} when there is
	 * none.
	 */
	static MagicCard findLocalizedPrinting(IMagicCard card, String lang, Collection<IMagicCard> candidates) {
		if (candidates == null || lang == null)
			return null;
		MagicCard sameSet = null;
		for (IMagicCard c : candidates) {
			if (!(c instanceof MagicCard) || !sameLanguage(lang, c.getLanguage()))
				continue;
			if (card.getSet() == null || !card.getSet().equals(c.getSet()))
				continue;
			String num = card.getCollectorId();
			if (num != null && num.equals(c.getCollectorId()))
				return (MagicCard) c;
			if (sameSet == null)
				sameSet = (MagicCard) c;
		}
		return sameSet;
	}

	/** English is stored as no language. */
	private static boolean sameLanguage(String a, String b) {
		String x = a == null || a.isEmpty() ? "English" : a;
		String y = b == null || b.isEmpty() ? "English" : b;
		return x.equalsIgnoreCase(y);
	}

	/**
	 * An import must never fail because of the kind of the target deck or collection: every resolved card is
	 * made to fit it. Into a digital list a card whose printing is paper-only takes the printing of the
	 * same name that exists on MTGO or Arena IN THE SAME SET (the same collector number preferred), and the
	 * paper-only details (Etched finish, Proxy, Condition) are dropped. Into a paper list a digital-only printing
	 * is swapped for a paper one of the same set the same way. The set is never changed: when the set has no
	 * fitting printing the card gets an error (the set has no digital / paper version of it) and is left out,
	 * instead of stopping the import. The user can pick another set in the preview. Run after {@link #resolve}; running it again changes nothing.
	 */
	public static void forceKind(Collection<? extends ICard> list, boolean digitalTarget) {
		DigitalRules.trace("forceKind: " + list.size() + " card(s) into a " + (digitalTarget ? "digital" : "paper") + " list");
		IDbCardStore<IMagicCard> db = DataManager.getInstance().getMagicDBStore();
		for (ICard o : list) {
			if (!(o instanceof MagicCardPhysical))
				continue;
			MagicCardPhysical card = (MagicCardPhysical) o;
			if (card.getError() != null) // not resolved: nothing to fit
				continue;
			if (DigitalRules.kindVeto(card, digitalTarget) != null) {
				MagicCard fit = pickPrinting(card, db == null ? null : db.getCandidates(card.getName()), digitalTarget);
				if (fit == null) {
					// the set stays as the file has it (never another set): the card gets an error saying the set has no
					// version of it for this kind of list, and no database card any more, so the import drops it (or, with
					// "Ignore cards with errors", leaves it out) instead of failing when it is added
					DigitalRules.trace("forceKind " + card + ": its set has no " + (digitalTarget ? "digital" : "paper") + " printing");
					MagicCard unresolved = (MagicCard) card.getBase().clone(); // do not touch the shared database card
					unresolved.setCardId(0);
					card.setMagicCard(unresolved);
					card.setError(digitalTarget ? ImportError.SET_NOT_DIGITAL_ERROR : ImportError.SET_NOT_PAPER_ERROR);
					continue;
				}
				DigitalRules.trace("forceKind " + card + " -> " + fit + " (" + fit.getCardId() + ")");
				card.setMagicCard(fit);
			}
			if (digitalTarget)
				DigitalRules.dropPaperDetails(card);
		}
	}

	/**
	 * The printing among {@code candidates} that fits a list of the given kind, in the SAME set as {@code card}
	 * (the same collector number preferred); {@code null} when that set has none - never a printing of another set.
	 */
	static MagicCard pickPrinting(IMagicCard card, Collection<IMagicCard> candidates, boolean digitalTarget) {
		if (candidates == null)
			return null;
		MagicCard sameSet = null;
		for (IMagicCard c : candidates) {
			if (!(c instanceof MagicCard) || DigitalRules.kindVeto(c, digitalTarget) != null)
				continue;
			if (card.getSet() != null && card.getSet().equals(c.getSet())) {
				if (card.getCollectorId() != null && card.getCollectorId().equals(c.getCollectorId()))
					return (MagicCard) c;
				if (sameSet == null)
					sameSet = (MagicCard) c;
			}
		}
		return sameSet;
	}

	public static void resolve(List<? extends ICard> list) {
		resolve(list, null);
	}

	/**
	 * {@code resolve(list)}, where a card the file gives in another language ({@link ImportData#declareLanguage},
	 * not set on the card) is looked up in that language first, see {@link #resolveInDeclaredLanguage}.
	 */
	public static void resolve(List<? extends ICard> list, ImportData data) {
		DataManager.getInstance().getMagicDBStore().initialize();
		for (ICard card : list) {
			if (card instanceof MagicCardPhysical) {
				MagicCardPhysical physical = (MagicCardPhysical) card;
				resolveInDeclaredLanguage(physical, data == null ? null : data.getDeclaredLanguage(physical),
						ImportUtils::updateCardReference);
			}
		}
	}

	/**
	 * A card with no id is matched by its name and set, and a card with no language only matches an English
	 * printing: a French card of a set that has French printings only (Foreign Black Border) got "Language is not
	 * loaded in DB". The file gave the language, so the card is looked up in it first: when the database has that
	 * printing the card is bound to it - no error, and no warning, the card is in the file's language. When it has
	 * not, the card is looked up as the file gave it (without the language), and the preview warns that it is
	 * imported in English ({@link #applyDeclaredLanguages}).
	 *
	 * @param declaredLanguage
	 *            the language the file gave, {@code null} when it gave none (or English)
	 * @param resolver
	 *            finds the card in the database and sets its error, see {@link #updateCardReference}
	 */
	static void resolveInDeclaredLanguage(MagicCardPhysical card, String declaredLanguage,
			java.util.function.Function<MagicCardPhysical, MagicCard> resolver) {
		boolean hasId = card.getCardId() != null && !card.getCardId().isEmpty();
		if (declaredLanguage == null || declaredLanguage.trim().isEmpty() || hasId) {
			resolver.apply(card); // an id is exact: the printing it names has its own language
			return;
		}
		MagicCard asTheFileGaveIt = (MagicCard) card.getBase().clone();
		card.getBase().setLanguage(declaredLanguage);
		resolver.apply(card);
		if (card.getError() == null)
			return; // found in that language
		// not in that language: the card as the file gave it - the resolver may have filled the base from the
		// printing it found, and the error belongs to the attempt in that language
		card.setMagicCard(asTheFileGaveIt);
		card.setError(null);
		resolver.apply(card);
	}

	public static void performImport(Collection<?> importedCards, ICardStore<?> cardStore) {
		if (importedCards != null) {
			// the lists handed to an import hold IMagicCard cards and go into a card list
			@SuppressWarnings("unchecked")
			Collection<IMagicCard> cards = (Collection<IMagicCard>) importedCards;
			@SuppressWarnings("unchecked")
			ICardStore<IMagicCard> store = (ICardStore<IMagicCard>) cardStore;
			Collection<Location> importedLocations = getLocations(cards);
			createDecks(importedLocations);
			// import into card store
			// an import is never refused as a whole because of one card: a card that does not fit the list it is
			// imported into (digital / paper) is left out, and the log says which one and why
			for (java.util.Iterator<?> it = importedCards.iterator(); it.hasNext();) {
				Object card = it.next();
				String veto = DigitalRules.addVeto(card, cardStore);
				if (veto == null)
					veto = ForTradeRules.addVeto(card, cardStore); // a proxy cannot go to a For Trade collection
				if (veto != null) {
					MagicLogger.log("Import: card left out - " + card + " (" + (card instanceof IMagicCard ? ((IMagicCard) card).getSet() : "?")
							+ "): " + veto);
					it.remove();
				}
			}
			DataManager.getInstance().add(cards, store);
		}
	}

	private static void createDecks(Collection<Location> importedLocations) {
		for (Object importedLocation : importedLocations) {
			Location location = (Location) importedLocation;
			if (location.isSideboard()) {
				ModelRoot root = DataManager.getInstance().getModelRoot();
				String containerName = location.getParent().getPath();
				final CardElement resource = root.findElement(new LocationPath(containerName));
				if (!(resource instanceof CollectionsContainer)) {
					continue; // ???
				}
				CollectionsContainer parent = (CollectionsContainer) resource;
				if (parent.contains(location)) {
					continue;
				}
				boolean virtual = true;
				boolean digital = false;
				CardCollection maindeck = (CardCollection) parent.findChield(location.toMainDeck());
				if (maindeck != null) {
					virtual = maindeck.isVirtual();
					digital = maindeck.isDigital();
				}
				parent.addDeck(location.getBaseFileName(), true, virtual).persistDigital(digital);
			}
		}
	}

	private static Collection<Location> getLocations(Collection<? extends IMagicCard> importedCards) {
		return new MagicCardList(importedCards).<Location>getUnique(MagicCardField.LOCATION);
	}

	public static String getFixedSet(MagicCard card) {
		String set = card.getSet();
		Edition eset = resolveSet(set);
		if (eset != null) {
			set = eset.getName();
			card.setSet(set);
		}
		return set;
	}

	static Map<String, Edition> setAlias = new HashMap<>();

	/**
	 * The edition one of whose abbreviations (the main one, or an alternate one such as Magic Assistant's or
	 * Deckbox's) is {@code code}: an exact match first, else ignoring the case - other applications write
	 * "m10" or "wl" where ManaDesk stores "M10" and "WL". {@code null} when there is none.
	 */
	public static Edition findEditionByCode(Collection<Edition> editions, String code) {
		if (code == null || code.trim().isEmpty() || editions == null)
			return null;
		String c = code.trim();
		Edition ignoringCase = null;
		for (Edition ed : editions) {
			if (ed == null)
				continue;
			if (ed.abbreviationOf(c))
				return ed;
			if (ignoringCase == null) {
				for (String abbr : ed.getAbbreviations()) {
					if (abbr != null && abbr.equalsIgnoreCase(c)) {
						ignoringCase = ed;
						break;
					}
				}
			}
		}
		return ignoringCase;
	}

	/** {@link #findEditionByCode(Collection, String)} among all the known editions. */
	public static Edition findEditionByCode(String code) {
		Edition ed = Editions.getInstance().getEditionByAbbr(code == null ? null : code.trim());
		if (ed != null)
			return ed;
		return findEditionByCode(Editions.getInstance().getAllEditions(), code);
	}

	public static Edition resolveSet(String origSet) {
		if (origSet == null)
			return null;
		if (setAlias.containsKey(origSet))
			return setAlias.get(origSet);
		String set = origSet.trim();
		if (set.contains(" : ")) {
			set = set.replaceAll(" : ", ": ");
		}
		if (set.contains("''")) {
			set = set.replaceAll("''", "\"");
		}
		if (set.startsWith("token ") || set.startsWith("Token ")) {
			set = set.substring(6);
		}
		Edition eset = Editions.getInstance().getEditionByName(set);
		if (eset != null) {
			setAlias.put(origSet, eset);
			return eset;
		}
		eset = Editions.getInstance().getEditionByNameIgnoreCase(set);
		if (eset != null) {
			setAlias.put(origSet, eset);
			return eset;
		}
		return null;
	}

	public static String getFixedName(MagicCard card) {
		String name = card.getName();
		if (name == null)
			return null;
		if (name.contains("Aet")) // Æther
			name = name.replaceAll("Aet", "Æt");
		else
			return name;
		card.setName(name);
		return name;
	}

	public static Map<String, String> getSetCandidates(Iterable<IMagicCard> cards) {
		HashMap<String, String> badSets = new HashMap<>();
		cards: for (Object card2 : cards) {
			IMagicCard card = (IMagicCard) card2;
			String set = card.getSet();
			if (set == null)
				continue;
			Edition eset = resolveSet(set);
			if (eset == null) {
				badSets.put(set, null);
			} else if (!eset.getName().equals(set)) {
				for (String alias : eset.getAliases()) {
					if (alias.equals(set)) {
						continue cards;
					}
				}
				badSets.put(set, eset.getName());
			}
		}
		return badSets;
	}

	public static void updateCardReference(Collection<ICard> result) {
		for (Object element : result) {
			IMagicCard card = (IMagicCard) element;
			if (card instanceof MagicCardPhysical) {
				ImportUtils.updateCardReference((MagicCardPhysical) card);
			}
		}
	}

	public static MagicCard updateCardReference(MagicCardPhysical card) {
		if (card == null)
			return null;

		MagicCard base = card.getCard();
		IMagicCard iref = DataManager.getInstance().resolve(card.getCard(),
				DataManager.getInstance().getMagicDBStore());

		// Id found, we're 100% happy.
		if (iref != null) {
			card.setMagicCard((MagicCard) iref);
			return null;
		}

		String originalSet = card.getSet();
		Edition ed = resolveSet(originalSet);
		if (ed != null) {
			card.getBase().setSet(ed.getName());
			originalSet = ed.getName();
		}
		ICardStore<?> lookupStore = DataManager.getInstance().getMagicDBStore();
		if (lookupStore == null) {
			card.setError(ImportError.NO_DB_ERROR);
			return base;
		}
		MagicCard ref = findRef(base, lookupStore);

		if (ref != null) {
			if (ref.getSet().equals(originalSet)) {

				boolean langMatches = false;
				String lang = base.getLanguage();

				if (lang != null) {
					if (lang.equals(ref.getLanguage())) {
						langMatches = true;
					}
				} else if (ref.getLanguage() == null) {
					langMatches = true;
				}

				if (!langMatches) {
					base.setEmptyFromCard(ref);
					card.setError(ImportError.NO_LANG);
					// if (!hadId) base.setCardId(0);// cannot use same id we should attempt to
					// resolve it
					return card.getBase();
				}

				card.setMagicCard(ref);
				return null;
			} else {
				// !!! RD Probably impossible to get here
				if (ed == null || ed.isUnknown()) {
					base.setEmptyFromCard(ref);
					card.setError(ImportError.SET_NOT_FOUND_ERROR);
					return card.getBase();
				} else {
					String id = base.getCardId();
					base.setEmptyFromCard(ref);
					String imageUrl = base.getImageUrl();
					if (id == null) {
						base.setCardId(base.syntesizeId());
					} else {
						base.setCardId(id);// cannot use same id because set is new
					}
					base.set(MagicCardField.IMAGE_URL, imageUrl); // but we can use image from prev set
					card.setError(ImportError.NAME_NOT_FOUND_IN_SET_ERROR);
				}
			}
		} else {
			// If not resolve but CardId specified, this is the root error		
			if (card.getCardId() != null && !card.getCardId().isEmpty()) {
				card.setError(ImportError.NAME_NOT_FOUND_IN_DB_ERROR);
				// If not resolve and set unknown, this is the root error				
			} else if (ed == null || ed.isUnknown()) {
				card.setError(ImportError.SET_NOT_FOUND_ERROR);
				// Last possibility, card name not found				
			} else {
				card.setError(ImportError.NAME_NOT_FOUND_IN_SET_ERROR);
			}
		}
		return card.getBase();
	}


	public static long matchRating(IMagicCard base, IMagicCard candidate) {
		long result = 0;
		long m = 1000 * 1000;

		// Once here, we know that Scryfall ID is not found/specified
		// or GathererID is not matching if provided

		// Note: We know that set is matching
		// Let used the other fields
		// In priority Name, then String Collector Number

		// a printing that does not fit the kind of list being imported into is no match
		if (DigitalRules.isOutOfImportTarget(candidate))
			return 0;

		String collectorId = base.getCollectorId();
		String candName = candidate.getName();
		String name = base.getName();

		int essential = 0;
		boolean namematched = false;
		if (name != null) {
			if (name.equalsIgnoreCase(candName)) {
				result += 28 * m;
				essential++;
				essential++; // If perfect match, we're convince this is good, but be sure to select the
								// right card CollNum
				namematched = true;
			}
		}

		// Set is always matching here, just keep the logic
		// But doesn't count this as an "essential" anymore
		result += 25 * m;

		// Consider only perfect collectorId match
		if (!collectorId.isEmpty() && candidate.getCollectorId().equals(collectorId)) {
			result += 26 * m;
			essential++;
		}

		if (essential < 2 && !namematched)
			return 0;

		String lang = base.getLanguage();

		if (lang != null) {
			if (lang.equals(candidate.getLanguage())) {
				result += 20 * m;
			}
		} else if (candidate.getLanguage() == null) {
			result += 20 * m;
		}

		if (result > 100 * m)
			result = 100 * m;
		return result;
	}

	public static MagicCard findRef(MagicCard base, ICardStore<?> lookupStore) {
		// System.err.println("*** LOOKING FOR " + base);
		MagicCard ref = null;

		// First reference, ID matching Scryfall Id
		// by Scryfall id (new reference)
		if (base.getCardId() != null) {
			ref = (MagicCard) lookupStore.getCard(base.getCardId());

			return ref;
		}

		// Do a ranking search to find the best matching card
		long maxRank = 0;
		long threashold = 80 * 1000 * 1000;

		// First, search right away for the matching set
		DbMultiFileCardStore dbM = DbMultiFileCardStore.getInstance();

		String locBase = base.getSet();
		if (base.getSet() != null) {
			locBase = locBase.replaceAll("[\\W]", "_");
		}

		Location set = Location.valueOf(locBase);

		if (set != Location.NO_WHERE) {
			ICardStore<?> setStore = dbM.getStore(set);

			if (setStore != null) {
				IStorage<?> storage = setStore.getStorage();

				// Search within the right set
				for (Object element : storage) {
					MagicCard a = (MagicCard) element;

					// Second priority, check for perfect match using card Gatherer id, if provided
					if (base.getGathererCardId() != null
							&& String.valueOf(a.getGathererCardId()).compareTo(base.getGathererCardId()) == 0) {
						ref = a;
						break;
					}

					// Else, iterate the cards to find the best fit
					long rank = matchRating(base, a);
					if (rank > maxRank && rank != 0) {
						ref = a;
						maxRank = rank;

						if (rank > threashold)
							break;
					}
				}
			}
		}
		// Do Full Search across all the cards (more than 100k) as before, but this is
		// very long
		/*
		 * !!! RD Disable for now if (maxRank == 0) { for (Object element : lookupStore) { MagicCard a = (MagicCard) element; long rank = matchRating(base, a); if (rank > maxRank && rank != 0) { ref = a; maxRank = rank;
		 * 
		 * if (rank > threashold) break; } } // System.err.println(base+" ----> "+ref+" ---> "+maxRank); }
		 */

		return ref;
	}

	public static class LookupHash {
		private static String ALL = "All";
		private HashMap<String, HashMap<String, List<IMagicCard>>> mapSetNames = new HashMap<>();
		private Pattern brackers = Pattern.compile("(.*) \\((.*)\\)");

		public LookupHash(ICardStore<?> lookupStore) {
			mapSetNames.put(ALL, new HashMap<>());
			if (lookupStore != null)
				for (Object element : lookupStore) {
					MagicCard a = (MagicCard) element;
					String lname = a.getName().toLowerCase(Locale.ENGLISH);
					addToLookup(a, lname);
					if (lname.contains("(")) {
						Matcher m = brackers.matcher(lname);
						if (m.matches()) {
							String one = m.group(1);
							String two = m.group(2);
							addToLookup(a, one);
							addToLookup(a, two);
						}
					} else if (lname.length() != lname.getBytes().length) {
						String x = decompose(lname);
						x = x.replaceAll("æ", "ae");
						// System.err.println(lname + "->" + x);
						addToLookup(a, x);
					}
				}
		}

		public void addToLookup(MagicCard a, String lname) {
			addName(lname, a, mapSetNames.get(ALL));
			addSetName(a.getSet(), lname, a);
		}

		private void addName(String lname, MagicCard a, HashMap<String, List<IMagicCard>> map) {
			List<IMagicCard> x = map.get(lname);
			if (x == null) {
				x = new ArrayList<>(1);
				map.put(lname, x);
			}
			x.add(a);
		}

		private void addSetName(String set, String name, MagicCard a) {
			HashMap<String, List<IMagicCard>> setmap = mapSetNames.get(set);
			if (setmap == null) {
				setmap = new HashMap<>(50);
				mapSetNames.put(set, setmap);
			}
			addName(name, a, setmap);
		}

		public static String decompose(String s) {
			return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
					.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
		}

		public List<IMagicCard> getCandidates(String name) {
			return getCandidates(name, ALL);
		}

		public List<IMagicCard> getCandidates(String name, String set) {
			HashMap<String, List<IMagicCard>> map = mapSetNames.get(set);
			if (map == null)
				return Collections.emptyList();
			List<IMagicCard> list = map.get(name.toLowerCase(Locale.ENGLISH));
			if (list == null)
				return Collections.emptyList();
			// only the printings that fit the kind of list being imported into
			List<IMagicCard> fit = null;
			for (int i = 0; i < list.size(); i++) {
				if (DigitalRules.isOutOfImportTarget(list.get(i))) {
					fit = new ArrayList<>(list);
					fit.removeIf(DigitalRules::isOutOfImportTarget);
					break;
				}
			}
			return fit != null ? fit : list;
		}
	}

	/**
	 * Finds and associates imported cards with magic db cards. If card not found in db creates new db cards and adds to newdbrecords
	 */
	public static void performPreImportWithDb(Collection<IMagicCard> result, Collection<IMagicCard> newdbrecords,
			ICardField[] columns) {
		for (Object element : result) {
			IMagicCard card = (IMagicCard) element;
			if (card instanceof MagicCardPhysical) {
				MagicCard oldCard = card.getBase();
				MagicCard newCard = ImportUtils.updateCardReference((MagicCardPhysical) card);
				if (newCard != null) {
					// import int DB
					newdbrecords.add(newCard);
					Object error = ((MagicCardPhysical) card).getError();
					if (error == ImportError.NAME_NOT_FOUND_IN_SET_ERROR
							|| error == ImportError.NAME_NOT_FOUND_IN_DB_ERROR) {
						((MagicCardPhysical) card).setError(null); // clear error on db import
					}
				} else if (oldCard != card.getBase()) {
					// card is updated - merge
					card.getBase().setNonEmptyFromCard(columns, oldCard);
					newdbrecords.add(card); // !!! RD Try to fix unit test
				}
			} else if (card instanceof MagicCard) {
				newdbrecords.add(card);
			}
		}
		return;
	}

	public static void validateDbRecords(ArrayList<IMagicCard> newdbrecords, ArrayList<String> lerrors) {
		for (Iterator<?> iterator = newdbrecords.iterator(); iterator.hasNext();) {
			IMagicCard card = (IMagicCard) iterator.next();
			MagicCard newCard = card.getBase();
			String prefix = TextPrinter.getString(newCard) + ": Cannot import new card into db: ";
			if (newCard.getName() == null) {
				lerrors.add(prefix + " name is missing");
				iterator.remove();
			} else if (newCard.getSet() == null) {
				lerrors.add(prefix + " set is missing");
				iterator.remove();
			} else if (newCard.getType() == null) {
				lerrors.add(prefix + " type is missing");
				iterator.remove();
			} else if (newCard.getCollectorNumberId() == 0) {
				lerrors.add(prefix + " collector number is missing (required to import new card into db)");
				iterator.remove();
			}
		}
	}

	public static void importIntoDb(Collection<IMagicCard> newdbrecords) {
		ICardStore<IMagicCard> magicDbHandler = DataManager.getInstance().getMagicDBStore();
		for (Object newdbrecord : newdbrecords) {
			IMagicCard card = (IMagicCard) newdbrecord;
			MagicCard newCard = card.getBase();
			magicDbHandler.add(newCard);
		}
		magicDbHandler.getStorage().save();
	}

	public static void fixSets(Collection<IMagicCard> result, Map<String, String> badSets) {
		for (Iterator<?> iterator = result.iterator(); iterator.hasNext();) {
			IMagicCard card = (IMagicCard) iterator.next();
			String set = card.getSet();
			String corr = badSets.get(set);
			if (set != null && corr != null) {
				if (corr.equals("Skip Import")) { // XXX!
					iterator.remove();
				}
				MagicCard newCard = card.getBase();
				newCard.setSet(corr);
			}
		}
	}

	public static void updateLocation(Collection<IMagicCard> cards, Location location) {
		Location sideboard = location.toSideboard();
		for (Object card : cards) {
			IMagicCard iMagicCard = (IMagicCard) card;
			if (iMagicCard instanceof MagicCardPhysical) {
				MagicCardPhysical mcp = (MagicCardPhysical) iMagicCard;
				if (!mcp.isSideboard())
					mcp.setLocation(location);
				else
					mcp.setLocation(sideboard);
			}
		}
	}
}
