/*
 * Contributors:
 *     Rémi Dutil (2026) - created for ManaDesk: own-unique that ignores proxy copies
 *     Rémi Dutil (2026) - a card with 0 copies is not collected
 */
package com.reflexit.magiccards.core.model.aggr;

import com.reflexit.magiccards.core.model.AbstractMagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;

/**
 * Like {@link FieldOwnUniqueAggregator} but a card only counts as "one you have"
 * when at least one <b>genuine</b> owned copy exists - a proxy copy does not fill
 * the slot. A card owned as both genuine and proxy still counts once. An owned
 * entry of 0 copies does not count, as in the plain aggregator.
 */
public class FieldGenuineOwnUniqueAggregator extends FieldUniqueAggregator {
	public FieldGenuineOwnUniqueAggregator(MagicCardField field) {
		super(field);
	}

	@Override
	protected String getUniqueCardId(AbstractMagicCard card) {
		return card.hasGenuineOwnedCopy() ? super.getUniqueCardId(card) : null;
	}
}
