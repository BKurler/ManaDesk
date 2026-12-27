/*
 * Contributors:
 *     Rémi Dutil (2026) - registered every remaining real Scryfall format
 *                         (previously only Standard/Pioneer/Modern/Commander/
 *                         Legacy/Vintage existed) - see BuildLegalities() in
 *                         ParseScryFallChecklist for the matching per-card
 *                         legality data. All new ones use ordinal >=
 *                         SAN_ORDINAL so they never enter the Standard..
 *                         Vintage ordinal-order inheritance chain
 *     Rémi Dutil (2026) - formats created on the fly (valueOf - a format
 *                         Scryfall reports that isn't registered) start at
 *                         ordinal 100 instead of 6: they used to land inside
 *                         that chain and inherit Vintage's legality.
 *     Rémi Dutil (2026) - removed the disabled Classic and Freeform formats
 *     Rémi Dutil (2026) - the copy limit and the restricted rule count a card over the whole deck
 *                         (main deck and sideboard), not line by line (copyErrors)
 *     Rémi Dutil (2026) - a card whose text allows more copies (Relentless Rats, Seven Dwarves)
 *                         follows its own limit (ownCopyLimit)
 */
package com.reflexit.magiccards.core.legality;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.reflexit.magiccards.core.NotNull;
import com.reflexit.magiccards.core.model.CardGroup;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Legality;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.abs.ICardCountable;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.utils.CardStoreUtils;

public class Format {
	public static final Format STANDARD = new ConstructedFormat("Standard", 1);
	public static final Format PIONEER = new ConstructedFormat("Pioneer", 2);
	public static final Format MODERN = new ConstructedFormat("Modern", 3);
	public static final Format LEGACY = new ConstructedFormat("Legacy", 5);
	public static final Format VINTAGE = new ConstructedFormat("Vintage", 6);
	public static final int SAN_ORDINAL = 10;
	/** Ordinal of the next format created on the fly ({@link #valueOf} - a format Scryfall reports that
	 *  isn't registered below): after every built-in one, never inside the Standard..Vintage
	 *  legality chain (ordinals below {@link #SAN_ORDINAL}). */
	public static int ordcount = 100;
	private final static LinkedHashMap<String, Format> formats = new LinkedHashMap<>();
	static {
		add(Format.STANDARD);
		add(Format.PIONEER);
		add(Format.MODERN);
		add(new CommanderFormat());
		add(Format.LEGACY);
		add(Format.VINTAGE);

		// Every other real Scryfall format, matching the full legalities
		// object (see ParseScryFallChecklist#BuildLegalities()). Ordinals
		// are all >= SAN_ORDINAL(10) so none of them fall into the
		// Standard..Vintage ordinal-order "inherits the previous format's
		// legality when unknown" chain (LegalityMap#completeL()) - each one
		// is independent, defaulting to Not Legal when Scryfall has no data,
		// never silently inheriting a neighboring format's status.
		add(new ConstructedFormat("Future", 20));
		add(new ConstructedFormat("Historic", 21));
		add(new ConstructedFormat("Timeless", 22));
		add(new ConstructedFormat("Explorer", 23));
		add(new ConstructedFormat("Pauper", 24));
		add(new ConstructedFormat("Penny Dreadful", 25));
		add(new ConstructedFormat("Alchemy", 26));
		add(new ConstructedFormat("Old School", 27));
		add(new ConstructedFormat("Premodern", 28));
		// Singleton, no commander
		add(new SingletonFormat("Gladiator", 29, 100, 0));
		// Commander-family: singleton main deck + a small commander zone
		// (the deck's sideboard slot) - see CommanderFormat's header comment
		add(new CommanderFormat("Duel Commander", 30));
		add(new CommanderFormat("Pauper Commander", 31));
		add(new CommanderFormat("PreDH", 32));
		add(new CommanderFormat("Brawl", 33, 59, 1));
		add(new CommanderFormat("Standard Brawl", 34, 59, 1));
		add(new CommanderFormat("Oathbreaker", 35, 58, 2));
	}
	@NotNull
	private final String name;
	private int ordinal = SAN_ORDINAL;

	public Format(String name) {
		this.name = name.intern();
		this.ordinal = ordcount++;
	}

	private static void add(Format f) {
		formats.put(f.name(), f);
	}

	protected Format(String name, int ord) {
		this.name = name.intern();
		this.ordinal = ord;
	}

	public final static Collection<Format> getFormats() {
		return formats.values();
	}

	@Override
	public final int hashCode() {
		return 23 + name.hashCode();
	}

	@Override
	public final boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		Format other = (Format) obj;
		if (!name.equals(other.name))
			return false;
		return true;
	}

	public int getMainDeckCount() {
		return 40;
	}

	public int getSideboardCount() {
		return 15;
	}

	public String name() {
		return name;
	}

	public int ordinal() {
		return ordinal;
	}

	@Override
	public String toString() {
		return name;
	}

	public static Format valueOf(String f) {
		Format real = get(f);
		if (real != null)
			return real;
		Format format = new Format(f);
		add(format);
		return format;
	}

	public static Format get(String f) {
		Format real = formats.get(f);
		if (real == null && f.equals("Extended"))
			return MODERN;
		return real;
	}

	public String validateLegality(ICardStore<IMagicCard> store, CardStoreUtils.CardStats stats) {
		if (stats == null)
			return null;
		String err = validateStoreLegality(store);
		if (err != null)
			return err;
		if ((err = validateDeckCount(stats.mainCount)) != null)
			return err;
		if ((err = validateSideboardCount(stats.sideboardCount)) != null)
			return err;
		if ((err = validateCardCount(stats.maxRepeats)) != null)
			return err;
		return null;
	}

	protected String validateStoreLegality(ICardStore<IMagicCard> store) {
		for (IMagicCard card : store) {
			String err = validateCardLegality(card);
			if (err != null)
				return err;
		}
		for (String err : copyErrors(store).values())
			return err;
		return null;
	}

	/**
	 * The copy limit and the restricted rule, counting a card by name over all the lists given (main deck
	 * and sideboard: every line and printing adds up). Basic lands have no limit, and a card whose text
	 * says how many a deck can have follows that instead ({@link #ownCopyLimit}).
	 *
	 * @return the error of each card over its limit, by card name, in the order the cards are met
	 */
	public Map<String, String> copyErrors(Iterable<? extends IMagicCard> cards) {
		Map<String, Integer> counts = new LinkedHashMap<>();
		Map<String, IMagicCard> first = new LinkedHashMap<>();
		for (IMagicCard card : cards) {
			if (ownCopyLimit(card) == Integer.MAX_VALUE || !(card instanceof ICardCountable))
				continue;
			counts.merge(card.getName(), ((ICardCountable) card).getCount(), Integer::sum);
			first.putIfAbsent(card.getName(), card);
		}
		Map<String, String> errors = new LinkedHashMap<>();
		for (Map.Entry<String, Integer> e : counts.entrySet()) {
			String err = validateCopies(first.get(e.getKey()), e.getValue());
			if (err != null)
				errors.put(e.getKey(), err);
		}
		return errors;
	}

	private String validateCopies(IMagicCard card, int count) {
		if (getLegality(card) == Legality.RESTRICTED && count > 1)
			return "Restricted for " + this + ". Only 1 " + card.getName() + " is allowed";
		int own = ownCopyLimit(card);
		if (own < 0)
			return validateCardCount(count);
		return count <= own ? null : "Card count is " + count + " expected <= " + own;
	}

	private static final Pattern OWN_LIMIT = Pattern
			.compile("A deck can have (any number of|up to (\\w+)) cards named ");
	private static final String NUMBERS = " one two three four five six seven eight nine ten eleven twelve ";

	/**
	 * The number of copies the card itself allows, whatever the format: basic lands and cards like
	 * Relentless Rats have no limit ({@link Integer#MAX_VALUE}), Seven Dwarves allows seven.
	 *
	 * @return the limit, or -1 when the format's limit applies
	 */
	public static int ownCopyLimit(IMagicCard card) {
		if (card.isBasicLand())
			return Integer.MAX_VALUE;
		String text = card.getOracleText();
		Matcher m = text == null ? null : OWN_LIMIT.matcher(text);
		if (m == null || !m.find())
			return -1;
		if (m.group(2) == null)
			return Integer.MAX_VALUE;
		int at = NUMBERS.indexOf(" " + m.group(2) + " ");
		if (at < 0)
			return -1;
		return NUMBERS.substring(0, at + 1).split(" ").length;
	}

	public Legality getLegality(IMagicCard card) {
		return card.getLegalityMap().mapOfLegality().get(this);
	}

	public String validateCardCount(IMagicCard card) {
		if (ownCopyLimit(card) == Integer.MAX_VALUE)
			return null;
		if (card instanceof ICardCountable) {
			int count = ((ICardCountable) card).getCount();
			return validateCopies(card, count);
		}
		return null;
	}

	/**
	 * @param count - count of the cards to validate
	 */
	public String validateCardCount(int count) {
		return null;
	}

	public String validateCardOrGroup(IMagicCard element) {
		String err = validateCardLegality(element);
		if (err != null)
			return err;
		if (element instanceof CardGroup) {
			CardGroup group = (CardGroup) element;
			int count = group.getCount();
			ICardField field = group.getFieldIndex();
			if (field == MagicCardField.SIDEBOARD) {
				if (group.isSideboard()) {
					err = validateSideboardCount(count);
				} else {
					err = validateDeckCount(count);
				}
			} else if (field == MagicCardField.NAME) {
				err = validateCardCount(element);
			}
		} else {
			err = validateCardCount(element);
		}
		return err;
	}

	public String validateCardLegality(IMagicCard card) {
		Legality leg = getLegality(card);
		switch (leg) {
		case UNKNOWN:
			return ("Unknown legality for " + this);
		case NOT_LEGAL:
			return ("Not legal for " + this);
		case BANNED:
			return ("Banned for " + this);
		case LEGAL:
		case RESTRICTED:
			return null;
		default:
			return null;
		}
	}

	/**
	 * @param count deck total cards
	 * @return error string or null if legal
	 */
	public String validateDeckCount(int count) {
		int min = getMainDeckCount();
		if (min == -1 || count >= min)
			return null;
		return "Deck card count is " + count + " expected >= " + min;
	}

	/**
	 * @param count sideboard total cards
	 * @return error string or null if legal
	 */
	public String validateSideboardCount(int count) {
		int max = getSideboardCount();
		if (count <= max)
			return null;
		return "Sideboard card count is " + count + " expected <= " + max;
	}
}
