

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - proxy support: isProxy() + genuine-only own counts
 *     Rémi Dutil (2026) - removed getCommunityRating() (community rating is
 *                         not a concept this app tracks anymore)
 *     Rémi Dutil (2026) - matches(): strips parenthetical reminder text
 *                         before matching when right.stripParens is set (a
 *                         [ability] search - see TextValue/MagicCardFilter's
 *                         own headers), so a card mentioning an ability by
 *                         name only inside another ability's reminder text
 *                         doesn't count as having it
 *     Rémi Dutil (2026) - collectorNumberId(): fast parse, no exception / regex (it runs millions of times in a sort)
 *     Rémi Dutil (2026) - removed a misleading comment
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - a token is not counted with the card of the same name
 *     Rémi Dutil (2026) - a card with 0 copies is not collected
 */

package com.reflexit.magiccards.core.model;

import java.util.Collection;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.core.model.abs.ICardModifiable;
import com.reflexit.magiccards.core.model.abs.ICardVisitor;
import com.reflexit.magiccards.core.model.expr.TextValue;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;

public abstract class AbstractMagicCard implements ICard, ICardModifiable, IMagicCard, IMagicCardPhysical, Cloneable {
	@Override
	public String getString(ICardField field) {
		Object v = get(field);
		if (v == null)
			return null;
		if (v instanceof String)
			return (String) v;
		return String.valueOf(v);
	}

	@Override
	public int getInt(ICardField field) {
		Object v = get(field);
		if (v instanceof String) {
			return Integer.valueOf((String) v);
		}
		Integer x = (Integer) v;
		if (x == null)
			return 0;
		return x;
	}

	@Override
	public float getFloat(ICardField field) {
		Object object = get(field);
		if (object instanceof String) {
			return convertFloat((String) object);
		}
		Float x = (Float) object;
		if (x == null)
			return 0;
		return x;
	}

	public boolean getBoolean(ICardField field) {
		Object v = get(field);
		if (v == null)
			return false;
		if (v instanceof String) {
			return Boolean.valueOf((String) v);
		}
		return (Boolean) v;
	}

	public static float convertFloat(String str) {
		float t;
		if (str == null || str.length() == 0)
			t = NOT_APPLICABLE_POWER;
		else {
			try {
				t = Float.parseFloat(str);
			} catch (NumberFormatException e) {
				t = STAR_POWER;
			}
		}
		return t;
	}

	@Override
	public IMagicCard cloneCard() {
		try {
			return (AbstractMagicCard) clone();
		} catch (CloneNotSupportedException e) {
			return null;
		}
	}

	@Override
	public Location getLocation() {
		return (Location) get(MagicCardField.LOCATION);
	}

	@Override
	public int getCount() {
		return getInt(MagicCardField.COUNT);
	}

	@Override
	public String getComment() {
		return getString(MagicCardField.COMMENT);
	}

	@Override
	public boolean isOwn() {
		Object v = get(MagicCardField.OWNERSHIP);
		if (v == null)
			return false;
		return (Boolean) v;
	}

	@Override
	public int getForTrade() {
		return getInt(MagicCardField.FORTRADECOUNT);
	}

	@Override
	public String getSpecial() {
		return getString(MagicCardField.SPECIAL);
	}

	@Override
	public boolean isSideboard() {
		Location v = getLocation();
		if (v == null)
			return false;
		return v.isSideboard();
	}

	@Override
	public int getOwnCount() {
		return getInt(MagicCardField.OWN_COUNT);
	}

	@Override
	public int getOwnUnique() {
		return getInt(MagicCardField.OWN_UNIQUE);
	}

	/** Copies you own that are the real card (proxies excluded). */
	public int getGenuineOwnCount() {
		return getInt(MagicCardField.GENUINE_OWN_COUNT);
	}

	/** Unique cards you own a genuine (non-proxy) copy of. */
	public int getGenuineOwnUnique() {
		return getInt(MagicCardField.GENUINE_OWN_UNIQUE);
	}

	/**
	 * Whether at least one owned copy of this card is the real thing (not a
	 * proxy). An owned entry of 0 copies is not one. Base cards ask their physical copies;
	 * {@link MagicCardPhysical} overrides.
	 */
	public boolean hasGenuineOwnedCopy() {
		return getOwnCount() > 0 && !isProxy();
	}

	/** A proxy is a copy you physically have that is not the real card. */
	public boolean isProxy() {
		return false;
	}

	public boolean isForTrade() {
		return isSpecialTag(MagicCardField.FORTRADECOUNT.specialTag());
	}

	public boolean isSpecialTag(String key) {
		String str = SpecialTags.getInstance().getSpecialValue(getSpecial(), key);
		return Boolean.valueOf(str);
	}

	@Override
	public int getOwnTotalAll() {
		Collection<IMagicCard> cards = db().getCandidates(getName());
		int sum = 0;
		for (IMagicCard card : cards) {
			if (card instanceof MagicCard && DeckAccessoriesPopulator.isSameCard(this, card))
				sum += ((MagicCard) card).getOwnCount();
		}
		return sum;
	}

	/**
	 * Genuine (non-proxy) copies of this card owned across <b>all</b> collections,
	 * counting every printing (print-flexible) - i.e. how many real copies you
	 * could swap in for a proxy of this card.
	 */
	public int getGenuineOwnTotalAll() {
		Collection<IMagicCard> cards = db().getCandidates(getName());
		int sum = 0;
		for (IMagicCard card : cards) {
			if (card instanceof MagicCard && DeckAccessoriesPopulator.isSameCard(this, card))
				sum += ((MagicCard) card).getGenuineOwnCount();
		}
		return sum;
	}

	public IDbCardStore<IMagicCard> db() {
		return DataManager.getInstance().getMagicDBStore();
	}

	@Override
	public float getPrice() {
		return getFloat(MagicCardField.PRICE);
	}

	@Override
	public boolean isPhysical() {
		return false;
	}

	@Override
	public String getCost() {
		return getString(MagicCardField.COST);
	}

	@Override
	public String getCardId() {
		return getString(MagicCardField.ID);
	}

	@Override
	public String getGathererCardId() {
		return getString(MagicCardField.GATHERERID);
	}

	@Override
	public String getTcgCardId() {
		return getString(MagicCardField.TCGID);
	}

	@Override
	public int getGathererId() {
		String sid = getGathererCardId();
		if (sid == null)
			return 0;
		if (sid.isEmpty())
			return 0;
		char c = sid.charAt(0);
		if (Character.isAlphabetic(c)) {
			return 0;
		}
		try {
			int id = Integer.parseInt(sid);
			if (id > 0)
				return id;
			if (id < 0 && (id & (1 << 30)) != 0)
				return -id;
		} catch (Exception e) {
		}
		return 0;
	}

	@Override
	public int getTcgId() {
		String sid = getTcgCardId();
		if (sid == null)
			return 0;
		if (sid.isEmpty())
			return 0;
		char c = sid.charAt(0);
		if (Character.isAlphabetic(c)) {
			return 0;
		}
		try {
			int id = Integer.parseInt(sid);
			if (id > 0)
				return id;
			if (id < 0 && (id & (1 << 30)) != 0)
				return -id;
		} catch (Exception e) {
		}
		return 0;
	}

	@Override
	public String getOracleText() {
		return getString(MagicCardField.ORACLE);
	}

	@Override
	public String getRarity() {
		return getString(MagicCardField.RARITY);
	}

	@Override
	public String getSet() {
		return getString(MagicCardField.SET);
	}

	@Override
	public String getType() {
		return getString(MagicCardField.TYPE);
	}

	@Override
	public String getPower() {
		return getString(MagicCardField.POWER);
	}

	@Override
	public String getToughness() {
		return getString(MagicCardField.TOUGHNESS);
	}

	@Override
	public String getColorType() {
		return getString(MagicCardField.CTYPE);
	}

	@Override
	public int getCmc() {
		return getInt(MagicCardField.CMC);
	}

	@Override
	public float getDbPrice() {
		return getFloat(MagicCardField.DBPRICE);
	}

	@Override
	public String getArtist() {
		return getString(MagicCardField.ARTIST);
	}

	@Override
	public String getRulings() {
		return getString(MagicCardField.RULINGS);
	}

	@Override
	public String getAccessories() {
		return getString(MagicCardField.ACCESSORIES);
	}

	@Override
	public MagicCard getBase() {
		return null;
	}

	@Override
	public String getText() {
		return getString(MagicCardField.TEXT);
	}

	@Override
	public String getLanguage() {
		return getString(MagicCardField.LANG);
	}

	@Override
	public boolean matches(ICardField left, TextValue right) {
		return matches(this, left, right);
	}

	public static boolean matches(IMagicCard card, ICardField left, TextValue right) {
		String value = String.valueOf(card.get(left));
		if (left == MagicCardField.TYPE && !right.regex) {
			return CardTypes.getInstance().hasType(card, right.getText());
		}
		if (right.stripParens && value.indexOf('(') >= 0) {
			value = value.replaceAll("\\([^)]*\\)", " ");
		}
		return right.getPattern().matcher(value).find();
	}

	@Override
	public String getEnglishCardId() {
		return getString(MagicCardField.ENID);
	}

	@Override
	public String getFlipId() {
		return getString(MagicCardField.FLIPID);
	}

	@Override
	public int getUniqueCount() {
		return getInt(MagicCardField.UNIQUE_COUNT);
	}

	@Override
	public int getSide() {
		return getInt(MagicCardField.SIDE);
	}

	@Override
	public String getCollectorId() {
		return getString(MagicCardField.COLLNUM);
	}

	@Override
	public int getCollectorNumberId() {
		String num = getString(MagicCardField.COLLNUM);
		CollNumId c = collNumId;
		if (c != null && c.source == num)
			return c.id;
		int id = collectorNumberId(num);
		collNumId = new CollNumId(num, id);
		return id;
	}

	/** The parsed collector number, kept with the string it came from: a sort asks for it millions of times. */
	private static final class CollNumId {
		final String source;
		final int id;

		CollNumId(String source, int id) {
			this.source = source;
			this.id = id;
		}
	}

	private transient volatile CollNumId collNumId;

	/**
	 * The number part of a collector number ("12", "A5", "12a" -> 12; anything else -> 0). Same result as
	 * Integer.parseInt on the number, then on the number without its trailing non-digit characters, but
	 * without the exceptions and the regex (they made sorting the card database take many seconds).
	 */
	static int collectorNumberId(String num) {
		if (num == null || num.isEmpty())
			return 0;
		if (Character.isAlphabetic(num.charAt(0))) // A5
			num = num.substring(1);
		long v = parseInt(num, 0, num.length());
		if (v != NOT_A_NUMBER)
			return (int) v;
		// RD remove all non numeric char at the end (a digit or a dot stops the removal)
		int end = num.length();
		while (end > 0 && !isDigitOrDot(num.charAt(end - 1)))
			end--;
		v = parseInt(num, 0, end);
		return v == NOT_A_NUMBER ? 0 : (int) v;
	}

	private static final long NOT_A_NUMBER = Long.MIN_VALUE;

	private static boolean isDigitOrDot(char c) {
		return c == '.' || (c >= '0' && c <= '9');
	}

	/** What Integer.parseInt accepts (optional sign, at least one digit, fits an int), or NOT_A_NUMBER. */
	private static long parseInt(String s, int from, int to) {
		int i = from;
		boolean negative = false;
		if (i < to && (s.charAt(i) == '-' || s.charAt(i) == '+')) {
			negative = s.charAt(i) == '-';
			i++;
		}
		if (i >= to)
			return NOT_A_NUMBER;
		long value = 0;
		for (; i < to; i++) {
			int d = Character.digit(s.charAt(i), 10);
			if (d < 0)
				return NOT_A_NUMBER;
			value = value * 10 + d;
			if (value > 2147483648L)
				return NOT_A_NUMBER;
		}
		if (negative)
			value = -value;
		return value < Integer.MIN_VALUE || value > Integer.MAX_VALUE ? NOT_A_NUMBER : value;
	}

	@Override
	public LegalityMap getLegalityMap() {
		return (LegalityMap) get(MagicCardField.LEGALITY);
	}

	private static CardTypes MTYPES = CardTypes.getInstance();

	@Override
	public boolean isBasicLand() {
		if (isLand()) {
			if (MTYPES.hasType(this, CardTypes.TYPES.Type_Basic)) {
				return true;
			}
		}
		return false;
	}

	public boolean isLand() {
		String cost = getCost();
		if (cost != null && cost.length() > 0)
			return false;
		if (MTYPES.hasType(this, CardTypes.TYPES.Type_Land)) {
			return true;
		}
		return false;
	}

	@Override
	public Object accept(ICardVisitor visitor, Object data) {
		return visitor.visit(this, data);
	}

	@Override
	public String getEnglishName() {
		String x = getEnglishCardId();
		if (x == null)
			return getName();
		IMagicCard norm = db().getCard(x);
		if (norm == null)
			norm = this;
		return norm.getName();
	}

	@Override
	public Edition getEdition() {
		return ed().getEditionByNameAlways(getSet());
	}

	protected Editions ed() {
		return Editions.getInstance();
	}
}
