/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - a card with 0 copies is not collected
 *******************************************************************************/
package com.reflexit.magiccards.core.model.aggr;

import com.reflexit.magiccards.core.model.AbstractMagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;

public class FieldOwnUniqueAggregator extends FieldUniqueAggregator {
	public FieldOwnUniqueAggregator(MagicCardField field) {
		super(field);
	}

	@Override
	protected String getUniqueCardId(AbstractMagicCard card) {
		if (card.getOwnCount() <= 0) // an entry of 0 copies is not owned
			return null;
		return super.getUniqueCardId(card);
	}
}
