/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - sort by the PROXY flag
 *     Rémi Dutil (2026) - sort by LOCATION in the Cards Navigator's order (sideboard, extra after their deck)
 *     Rémi Dutil (2026) - PROXY: a copy without the flag (null) is a genuine copy and sorts first,
 *                         it was treated as a missing value and sorted after the proxies
 *     Rémi Dutil (2026) - typed generics and removed unused code to fix compilation warnings
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - removed the disabled original colour-type sort
 */
package com.reflexit.magiccards.core.model;

import java.util.Comparator;

import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardField;

public class MagicCardComparator implements Comparator<Object> {
	/** Trace flag: mana value sort comparisons. */
	static boolean TRACE_SORT = false;
	private ICardField field;
	private boolean accending;

	public MagicCardComparator(ICardField sortField, boolean accending) {
		if (sortField == null)
			throw new NullPointerException();
		this.field = sortField;
		this.accending = accending;
	}

	public void reverse() {
		accending = !accending;
	}

	public ICardField getField() {
		return field;
	}

	public boolean isAccending() {
		return accending;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((field == null) ? 0 : field.hashCode());
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		MagicCardComparator other = (MagicCardComparator) obj;
		if (field == null) {
			if (other.field != null)
				return false;
		} else if (!field.equals(other.field))
			return false;
		return true;
	}

	@Override
	public int compare(Object o1, Object o2) {
		if (o1 == o2)
			return 0;
		if (o1 instanceof ICard && o2 instanceof ICard) {
			ICard c1 = (ICard) o1;
			ICard c2 = (ICard) o2;
			return compare(c1, c2);
		}
		return 0;
	}

	public int compare(ICard c1, ICard c2) {
		if (c1 == c2)
			return 0;
		int dir = accending ? 1 : -1;
		// Order strictly by this sort field's value, whether the operands are
		// cards or CardGroups (a loose card sits among sibling groups after
		// removeSingleNameGroups() dissolves a one-card name group). Do NOT
		// discriminate on class here: doing so per-field makes the comparator
		// non-transitive and, because this field outranks NAME, shoves the lone
		// card clear across its group - relocating a card that must not move.
		// Keeping groups and loose cards apart is a *final* tie-break and now
		// lives in SortOrder.compare().
		int d = compare(c1, c2, field);
		if (d != 0)
			return dir * d;
		return 0;
	}

	@SuppressWarnings("unchecked")
	protected int compare(ICard c1, ICard c2, ICardField sort) {
		Object a1 = c1.get(sort);
		Object a2 = c2.get(sort);
		if (sort == MagicCardField.PROXY) {
			// a genuine copy has no PROXY value at all (null): it is not "missing", it is a
			// copy that is not a proxy, and it goes first
			return Boolean.compare(isProxyValue(a1), isProxyValue(a2));
		}
		// NOTE: a CardGroup returns "*" for a field whose members disagree. We
		// deliberately compare that "*" as a plain string - it sorts low and,
		// crucially, CONSISTENTLY. An earlier "if either side is a colliding
		// group, return 0" guard broke transitivity (pair A/B decided by field
		// N, pairs A/G and B/G by field N+1 -> cycles -> TimSort throws
		// "Comparison method violates its general contract").
		if (a1 == null && a2 == null)
			return 0;
		int d = 0;
		if (a1 == null) {
			d = 1;
		} else if (a2 == null) {
			d = -1;
		} else {
			boolean generic = true;
			if (sort instanceof MagicCardField) {
				generic = false;
				switch ((MagicCardField) sort) {
				case COST: {
					// RD Sort by "cost" directly to provide a more useful sorting
					int i1 = Colors.getColorSort((String) a1);
					int i2 = Colors.getColorSort((String) a2);
					d = i1 - i2;
					break;
				}
				case COLOR: {
					// RD Sort color like Color Identity
					String co1 = (String) a1;
					String co2 = (String) a2;
					d = Colors.getColorType((String) a1).compareTo(Colors.getColorType((String) a2));
					if (d == 0) {
						int i1 = Colors.getColorSort(co1);
						int i2 = Colors.getColorSort(co2);
						d = i1 - i2;
					}
					break;
				}
				case CMC: {
					if (a1 instanceof Integer && a2 instanceof Integer) {
						d = (Integer) a1 - (Integer) a2;
					} else {
						a1 = String.valueOf(a1);
						a2 = String.valueOf(a2);
						d = ((String) a1).compareTo((String) a2);
					}
					if (d == 0) {
						d = compare(c1, c2, MagicCardField.CTYPE);
					}
					if (d == 0) {
						d = compare(c1, c2, MagicCardField.COST);
					}
					if (TRACE_SORT)
						MagicLogger.log("cms sort " + c1 + ":" + a1 + " vs " + c2 + ":" + a2 + " = " + d);
					break;
				}
				case CTYPE: {
					String ct1 = (String) a1;
					String ct2 = (String) a2;
					d = ct1.compareTo(ct2);
					if (d != 0) {
						if (ct1.equals("costless")) // RD Costless are now just lands
							d = -1;
						else if (ct2.equals("costless"))
							d = 1;
					}
					break;
				}
				case COLOR_IDENTITY: {
					String co1 = (String) a1;
					String co2 = (String) a2;
					d = Colors.getColorType((String) a1).compareTo(Colors.getColorType((String) a2));
					if (d == 0) {
						int i1 = Colors.getColorSort(co1);
						int i2 = Colors.getColorSort(co2);
						d = i1 - i2;
					}
					break;
				}
				case POWER:
				case TOUGHNESS:
					if (a1 != a2) {
						float f1 = AbstractMagicCard.convertFloat((String) a1);
						float f2 = AbstractMagicCard.convertFloat((String) a2);
						d = Float.compare(f1, f2);
					}
					break;
				case RARITY:
					if (a1 != a2) {
						d = Rarity.compare((String) a1, (String) a2);
					}
					break;
				case CONDITION:
					if (a1 != a2) {
						d = CardCondition.compare((CardCondition) a1, (CardCondition) a2);
					}
					break;
				case COLLNUM:
					if (a1 != a2) {
						d = ((IMagicCard) c1).getCollectorNumberId() - ((IMagicCard) c2).getCollectorNumberId();
						if (d == 0)
							generic = true;
					}
					break;
				case LOCATION:
					// the Cards Navigator's order: a deck's sideboard and extra list follow the deck
					if (a1 instanceof Location && a2 instanceof Location)
						d = ((Location) a1).compareNavigatorOrder((Location) a2);
					else
						generic = true;
					break;
				case LEGALITY:
					if (a1 != a2) {
						Format fo1 = ((LegalityMap) a1).getFirstLegal();
						Format fo2 = ((LegalityMap) a2).getFirstLegal();
						if (fo1 == null && fo2 != null)
							d = 1;
						else if (fo2 == null && fo1 != null)
							d = -1;
						else if (fo1 == null && fo2 == null)
							d = 0;
						else if (fo2 != null && fo1 != null)
							d = fo1.ordinal() - fo2.ordinal();
					}
					break;
				default:
					generic = true;
					break;
				}
			}
			if (a1 != a2 && d == 0) {
				if (generic) {
					if (a1 instanceof Comparable) {
						d = ((Comparable<Object>) a1).compareTo(a2);
					}
				}
			}
		}
		if (d == 0) { // secondary key
			if (sort == MagicCardField.OWN_COUNT) {
				if (c1 instanceof MagicCardPhysical && c2 instanceof MagicCardPhysical) {
					d = ((MagicCardPhysical) c1).getOwnTotal() - ((MagicCardPhysical) c2).getOwnTotal();
				}
			}
		}
		return d;
	}

	private static boolean isProxyValue(Object value) {
		return Boolean.TRUE.equals(value) || "true".equals(value);
	}

	@Override
	public String toString() {
		return field.name() + (accending ? "^" : "v");
	}
}