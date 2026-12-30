/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - Proxies filter group
 *     Rémi Dutil (2026) - CardKinds filter group (Paper / Digital)
 *     Rémi Dutil (2026) - removed COMMUNITYRATING (community rating is not a
 *                         concept this app tracks anymore)
 *     Rémi Dutil (2026) - CardFinishes filter group (Nonfoil / Foil / Etched)
 *     Rémi Dutil (2026) - createFinishGroup(): "Only" mode for Finish, reusing
 *                         the orOp/notOp mechanism Color's own (never wired to
 *                         a checkbox) ONLY_ID already relied on
 *     Rémi Dutil (2026) - "Only" renamed to "And", redefined as an exact
 *                         match: notOp is now tied to the "And" flag itself
 *                         (was always false), so once And is on, every
 *                         unchecked finish is excluded too, not just the
 *                         checked ones required together
 *     Rémi Dutil (2026) - createColorGroup(): "Extended Identity" checkbox
 *                         switches the color-identity match from the
 *                         default, COLOR_IDENTITY (Scryfall's authoritative
 *                         color_identity), to COLOR_IDENTITY_EXTENDED (the
 *                         app's own oracle-text heuristic)
 *     Rémi Dutil (2026) - createColorGroup(): fixed "Extended Identity" only
 *                         taking effect when "Identity" was ALSO checked -
 *                         the two read as independent checkboxes, so
 *                         checking Extended Identity alone must search by
 *                         identity (the extended one) too, not silently fall
 *                         through to plain COLOR
 *     Rémi Dutil (2026) - tokenSearch()'s ABI case: the TextValue built from
 *                         an ability's Pattern now sets stripParens=true, so
 *                         a [ability] search strips reminder text before
 *                         matching, the same as Abilities.RegexAbilityMatcher
 *                         #match() already does for ability grouping/stats -
 *                         see TextValue's own header. Before this, [Flying]
 *                         matched a Reach creature whose only mention of
 *                         "flying" was inside Reach's own reminder text
 *                         ("...can block creatures with flying.").
 *     Rémi Dutil (2026) - tokenSearch()'s ABI case: [ability] now matches the
 *                         card's Scryfall keywords (MagicCardField.KEYWORDS,
 *                         see Abilities) instead of searching the rules text.
 *     Rémi Dutil (2026) - [reserved] / [game changer] / [reprint] / [first printing]
 *                         (traitSearch())
 *     Rémi Dutil (2026) - traitSearch(): [showcase], [borderless], [full art], [oversized],
 *                         [watermark: x]... any label of the Traits list (CardTraits)
 *     Rémi Dutil (2026) - createColorGroup(): new "Produced" checkbox (ColorTypes.PRODUCED_ID)
 *                         searches the mana a card can produce instead of its identity
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - removed the disabled 'only last set' code
 *     Rémi Dutil (2026) - setHideBackFaces(): the Collector counts a two-faced card once
 *     Rémi Dutil (2026) - commented-out debug output turned into a trace behind a flag
 */

package com.reflexit.magiccards.core.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;

import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.core.model.abs.ICardGroup;
import com.reflexit.magiccards.core.model.expr.BinaryExpr;
import com.reflexit.magiccards.core.model.expr.CardFieldExpr;
import com.reflexit.magiccards.core.model.expr.Expr;
import com.reflexit.magiccards.core.model.expr.Operation;
import com.reflexit.magiccards.core.model.expr.TextValue;
import com.reflexit.magiccards.core.model.utils.SearchStringTokenizer.SearchToken;
import com.reflexit.magiccards.core.model.utils.SearchStringTokenizer.TokenType;

public class MagicCardFilter implements Cloneable {
	private boolean hideBackFaces;
	/** Trace flag: time taken to filter a list of cards. */
	static boolean TRACE_FILTER = false;

	private Expr root = Expr.TRUE;
	private SortOrder sortOrder = new SortOrder();
	private GroupOrder groupOrder = new GroupOrder();
	private boolean nameGroupping = true;

	@Override
	public Object clone() {
		try {
			MagicCardFilter ret = (MagicCardFilter) super.clone();
			ret.groupOrder = (GroupOrder) this.groupOrder.clone();
			SortOrder x = new SortOrder();
			x.setFrom(this.sortOrder);
			ret.sortOrder = x;
			return ret;
		} catch (CloneNotSupportedException e) {
			throw new RuntimeException(e.getMessage());
		}
	}

	@Override
	public String toString() {
		return root.toString();
	}

	public Expr getRoot() {
		return this.root;
	}

	public static BinaryExpr tokenSearch(ICardField field, SearchToken token) {
		String value = token.getValue();
		if (token.getType() == TokenType.REGEX) {
			TextValue tvalue = new TextValue(value, false, false, true);
			return new BinaryExpr(new CardFieldExpr(field), Operation.MATCHES, tvalue);
		} else if (token.getType() == TokenType.ABI) {
			BinaryExpr trait = traitSearch(value);
			if (trait != null)
				return trait;
			String ability = Abilities.getAbility(value);
			if (ability != null) {
				// what Scryfall says the card has - not a text search, so a mention
				// of the word (in reminder text or not) does not count
				TextValue tvalue = new TextValue(Abilities.keywordPattern(ability));
				return new BinaryExpr(new CardFieldExpr(MagicCardField.KEYWORDS), Operation.MATCHES, tvalue);
			} else {
				// fall back to text value
			}
		}
		TextValue tvalue = new TextValue(value, false, false, false);
		char c = value.charAt(0);
		if (Character.isLetter(c) && token.getType() != TokenType.QUOTED) {
			tvalue.setWordBoundary(true);
		}
		return new BinaryExpr(new CardFieldExpr(field), Operation.MATCHES, tvalue);
	}

	/** The yes/no facts Scryfall gives a card, searchable in brackets next to the abilities: {@code [reserved]},
	 *  {@code [game changer]}, {@code [reprint]}, {@code [first printing]}. */
	public static final String[] TRAITS = { "reserved", "game changer", "reprint", "first printing" };

	/** @return the search for one of {@link #TRAITS} (any case), or {@code null} if {@code name} is not one */
	static BinaryExpr traitSearch(String name) {
		if (name == null)
			return null;
		switch (name.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", " ")) {
		case "reserved":
			return BinaryExpr.fieldEquals(MagicCardField.RESERVED, "true");
		case "game changer":
		case "gamechanger":
			return BinaryExpr.fieldEquals(MagicCardField.GAME_CHANGER, "true");
		case "reprint":
			return BinaryExpr.fieldEquals(MagicCardField.REPRINT, "true");
		case "first printing":
		case "firstprinting":
			// stored only for a reprint: no value means a first printing
			return BinaryExpr.fieldEquals(MagicCardField.REPRINT, null);
		default:
			// any other trait of the list: [showcase], [borderless], [full art], [oversized],
			// [watermark: selesnya]...
			String label = CardTraits.canonicalLabel(name);
			if (label == null)
				return null;
			return new BinaryExpr(new CardFieldExpr(MagicCardField.TRAITS), Operation.MATCHES,
					new TextValue(CardTraits.labelPattern(label)));
		}
	}

	public void setFilter(Expr root) {
		if (root == null)
			root = Expr.TRUE;
		this.root = root;
	}

	public void update(HashMap<String, String> map) {
		Expr expr = Expr.TRUE;
		expr = expr.and(createColorGroup(map));
		expr = expr.and(createOrGroup(map, CardTypes.getInstance())).and(createOrGroup(map, Editions.getInstance()))
				.and(createOrGroup(map, Locations.getInstance())).and(createOrGroup(map, Rarity.getInstance()))
			.and(createOrGroup(map, CardConditions.getInstance()))
				.and(createFinishGroup(map))
				.and(createOrGroup(map, Proxies.getInstance()))
				.and(createOrGroup(map, CardKinds.getInstance()))
				.and(FilterField.LANG.valueExpr(map)).and(FilterField.TYPE_LINE.valueExpr(map))
				.and(FilterField.NAME_LINE.valueExpr(map)).and(FilterField.POWER.valueExpr(map))
				.and(FilterField.TOUGHNESS.valueExpr(map)).and(FilterField.CCC.valueExpr(map))
				.and(FilterField.COUNT.valueExpr(map)).and(FilterField.PRICE.valueExpr(map))
				.and(FilterField.DBPRICE.valueExpr(map)).and(FilterField.COMMENT.valueExpr(map))
				.and(FilterField.OWNERSHIP.valueExpr(map))
				.and(FilterField.COLLNUM.valueExpr(map)).and(FilterField.ARTIST.valueExpr(map))
				.and(FilterField.SPECIAL.valueExpr(map)).and(FilterField.FORTRADECOUNT.valueExpr(map))
				.and(FilterField.FORMAT.valueExpr(map)).and(FilterField.FORMAT_TEXT.valueExpr(map));
		// text fields
		Expr text = FilterField.TEXT_LINE.valueExpr(map).or(FilterField.TEXT_LINE_2.valueExpr(map))
				.or(FilterField.TEXT_LINE_3.valueExpr(map));

		Expr textNot = FilterField.TEXT_NOT_1.valueExpr(map).and(FilterField.TEXT_NOT_2.valueExpr(map))
				.and(FilterField.TEXT_NOT_3.valueExpr(map)).not();
		this.root = expr.and(text).and(textNot);
	}

	public Expr createColorGroup(HashMap<String, String> map) {
		FilterField ff = FilterField.COLOR;
		boolean orOp = true;
		boolean only = false;
		if (map.containsKey(ColorTypes.PRODUCED_ID)) {
			// "Produced": the colors of mana the card can produce (Scryfall's
			// produced_mana) - the most specific of the three, so it wins over
			// Identity and Extended Identity when several are checked
			ff = FilterField.COLOR_PRODUCED;
		} else if (map.containsKey(ColorTypes.EXTENDED_ID)) {
			// Extended Identity works standalone - checking it alone (without
			// Identity too) must still search by identity, just the app's own
			// oracle-text heuristic instead of Scryfall's own authoritative
			// color_identity. Checked together with Identity, Extended wins
			// (it is the more specific choice of the two).
			ff = FilterField.COLOR_IDENTITY_EXTENDED;
		} else if (map.containsKey(ColorTypes.IDENTITY_ID)) {
			ff = FilterField.COLOR_IDENTITY;
			// IDENTITY must work like color (using extra fields like and, only, etc...)
		}
		if (map.containsKey(ColorTypes.AND_ID)) {
			orOp = false;
		}
		if (map.containsKey(ColorTypes.ONLY_ID)) {
			only = true;
		}

		// Special handling for Colorless ("C")
		boolean hasColorless = map.containsKey(Colors.getInstance().getPrefConstant(Colors.getColorName("{C}")));

		Expr expr;

		// If only is not selected but colorless is selected
		// If only and colorless are selected
		// We must search for the specified colors, including colorless
		if ((!only && hasColorless) || (only && hasColorless)) {
			expr = createGroup(map, Colors.getInstance(), orOp, only, ff);
		} else {
			// If only and colorless are not selected
			// If only is selected but colorless is not selected
			// We must search for the specified colors, excluding colorless
			expr = createGroup(map, Colors.getInstanceWithoutColorless(), orOp, only, ff);
		}

		// remaining color types
		map.remove(ColorTypes.ONLY_ID);
		map.remove(ColorTypes.AND_ID);
		map.remove(ColorTypes.IDENTITY_ID);
		map.remove(ColorTypes.EXTENDED_ID);
		map.remove(ColorTypes.PRODUCED_ID);
		expr = expr.and(createOrGroup(map, ColorTypes.getInstance()));
		return expr;
	}

	private Expr createOrGroup(HashMap<String, String> map, ISearchableProperty sp) {
		return createGroup(map, sp, true, false);
	}

	/**
	 * {@link CardFinishes}, with the "And" checkbox wired in - the same
	 * {@code orOp}/{@code notOp} mechanism {@link #createColorGroup} already
	 * uses for {@link ColorTypes#AND_ID}/{@code ONLY_ID}. By default checking
	 * several finishes matches "has any of these" (OR); with
	 * {@code CardFinishes.AND_ID} checked, it is an <em>exact match</em>: a
	 * printing must offer every checked finish AND none of the unchecked
	 * ones - "Etched" + And matches only printings offering Etched alone,
	 * "Nonfoil" + "Foil" + And matches only printings offering exactly those
	 * two, etc. {@code notOp == and} is what turns each unchecked finish into
	 * an exclusion once And is on.
	 * <p>
	 * Finish's {@code AND_ID} is present in {@code map} for every filter
	 * update, holding {@code "true"} or {@code "false"} (unlike Color's own,
	 * never wired to a checkbox) - so this checks the value, not just
	 * {@code map.containsKey}, which would read as "on" either way.
	 */
	private Expr createFinishGroup(HashMap<String, String> map) {
		boolean and = "true".equals(map.get(CardFinishes.AND_ID));
		map.remove(CardFinishes.AND_ID);
		return createGroup(map, CardFinishes.getInstance(), !and, and);
	}

	private Expr createGroup(HashMap<String, String> map, ISearchableProperty sp, boolean orOp, boolean notOp) {
		FilterField ff = sp.getFilterField();
		return createGroup(map, sp, orOp, notOp, ff);
	}

	private Expr createGroup(HashMap<String, String> map, ISearchableProperty sp, boolean orOp, boolean notOp,
			FilterField ff) {
		Expr ands = Expr.EMPTY;
		Expr ors = Expr.EMPTY;

		for (String id : sp.getIds()) {
			String value = map.get(id);
			if (value == null || value.equals("false") || value.isEmpty()) {
				if (notOp) {
					Expr expr = ff.valueExpr(sp.getNameById(id));
					ands = ands.and(expr.not());
				}
			} else if (value.equals("true")) {
				Expr expr = ff.valueExpr(sp.getNameById(id));
				if (orOp) {
					ors = ors.or(expr);
				} else {
					ands = ands.and(expr);
				}
			} else
				throw new IllegalArgumentException();
		}

		// RD Fix color search... all the ORs must be in a global pair of parentheses
		// "Not" twice to get that result will minimal code changes
		Expr orsNot = Expr.EMPTY;
		Expr orsNotNot = Expr.EMPTY;
		orsNot = orsNot.or(ors.not());
		ors = orsNotNot.or(orsNot.not());

		return ors.and(ands);
	}

	/**
	 * sort field
	 *
	 * @param sortField
	 */
	public void setSortField(ICardField sortField, boolean accending) {
		sortOrder.setSortField(sortField, accending);
	}

	public SortOrder getSortOrder() {
		return this.sortOrder;
	}

	public void setSortOrder(SortOrder sortOrder) {
		this.sortOrder = sortOrder;
	}

	public ICardField getGroupField() {
		return groupOrder.getTop();
	}

	public GroupOrder getGroupOrder() {
		return groupOrder;
	}

	public boolean isGroupped() {
		return groupOrder.isGroupped();
	}

	/** Leaves out the second face of the two-faced cards, unless a copy is recorded on it. */
	public void setHideBackFaces(boolean hide) {
		this.hideBackFaces = hide;
	}

	private static boolean isHeld(IMagicCard card) {
		if (card instanceof MagicCardPhysical)
			return true;
		if (card instanceof MagicCard) {
			for (MagicCardPhysical copy : ((MagicCard) card).getAllPhysicalCards()) {
				if (copy.isOwn())
					return true;
			}
		}
		return false;
	}

	public boolean isFiltered(Object o) {
		if (hideBackFaces && o instanceof IMagicCard && CardFaces.isHiddenFace((IMagicCard) o, MagicCardFilter::isHeld))
			return true;
		if (this.root == Expr.TRUE)
			return false;
		boolean res = !this.root.evaluate(o);
		return res;
	}

	public void setNoSort() {
		sortOrder.clear();
	}

	public void setGroupFields(ICardField... fields) {
		groupOrder = new GroupOrder(fields);
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + groupOrder.hashCode();
		result = prime * result + 1237; // was the removed "only last set" option (always false)
		result = prime * result + root.hashCode();
		result = prime * result + ((sortOrder == null) ? 0 : sortOrder.hashCode());
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (!(obj instanceof MagicCardFilter))
			return false;
		MagicCardFilter other = (MagicCardFilter) obj;
		if (!groupOrder.equals(other.groupOrder))
			return false;
		if (!sortOrder.equals(other.sortOrder))
			return false;
		if (!root.equals(other.root))
			return false;
		return true;
	}

	public boolean equalsGroups(MagicCardFilter other) {
		if (this == other)
			return true;
		if (groupOrder.equals(other.groupOrder))
			return true;
		return false;
	}

	public ICard[] filterCards(Iterable<? extends ICard> childrenList) {
		long start = System.nanoTime();
		Collection<ICard> filteredList = new ArrayList<>();
		for (ICard elem : childrenList) {
			if (elem instanceof ICardGroup) {
				if (((ICardGroup) elem).size() != 0) {
					filteredList.add(elem);
				}
			} else if (!isFiltered(elem)) {
				filteredList.add(elem);
			}
		}
		if (TRACE_FILTER)
			MagicLogger.log("filter cards: " + filteredList.size() + " kept, " + (System.nanoTime() - start) / 1000000 + " ms");
		return filteredList.toArray(new ICard[filteredList.size()]);
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	public Collection removeSetDuplicates(Collection filteredList) {
		LinkedHashMap<String, IMagicCard> unique = new LinkedHashMap<>();
		for (Iterator<IMagicCard> iterator = filteredList.iterator(); iterator.hasNext();) {
			IMagicCard elem = iterator.next();
			if (elem instanceof MagicCard) {
				MagicCard card = (MagicCard) elem;
				IMagicCard old = unique.get(card.getName());
				if (old == null) {
					unique.put(card.getName(), card);
				} else {
					Edition oldE = old.getEdition();
					Edition newE = card.getEdition();
					if (oldE.getReleaseDate() != null && newE.getReleaseDate() != null) {
						if (oldE.getReleaseDate().before(newE.getReleaseDate())) {
							unique.put(card.getName(), card);
						}
						continue;
					}
					if (old.getGathererId() < card.getGathererId()) {
						unique.put(card.getName(), card);
					}
				}
			}
		}
		if (unique.size() > 0)
			return unique.values();
		return filteredList;
	}

	public void setNameGroupping(boolean nameGroupping) {
		this.nameGroupping = nameGroupping;
	}

	public boolean isNameGroupping() {
		return nameGroupping;
	}

	public void setGroupOrder(GroupOrder groupOrder) {
		if (this.groupOrder.equals(groupOrder))
			return;
		this.groupOrder = (GroupOrder) groupOrder.clone();
	}
}
