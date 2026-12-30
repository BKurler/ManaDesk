/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - a group total no longer adds a price for copies in a digital list
 *******************************************************************************/
package com.reflexit.magiccards.core.model.aggr;

import java.util.Iterator;

import com.reflexit.magiccards.core.model.AbstractMagicCard;
import com.reflexit.magiccards.core.model.CardGroup;
import com.reflexit.magiccards.core.model.DigitalRules;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardField;

public class AbstractFloatCountAggregator extends AbstractFloatAggregator {
	public AbstractFloatCountAggregator(ICardField field) {
		super(field);
	}

	/** The value of those copies; a copy in a digital deck or collection has none, as its empty column shows. */
	private float total(AbstractMagicCard card) {
		return DigitalRules.hasNoValue(card) ? 0f : getFloat(card) * card.getCount();
	}

	@Override
	public Object visitIterable(Iterable<?> group, Object data) {
		float sum = 0;
		for (Iterator<?> iterator = group.iterator(); iterator.hasNext();) {
			ICard card = (ICard) iterator.next();
			float x;
			if (card instanceof CardGroup)
				x = getFloat(card);
			else
				x = total((AbstractMagicCard) card);
			sum += x;
		}
		return sum;
	}

	@Override
	public Object visit(ICard card, Object data) {
		if (card instanceof CardGroup)
			return visitIterable((CardGroup) card, data);
		if (card instanceof AbstractMagicCard)
			return total((AbstractMagicCard) card);
		return null;
	}
}
