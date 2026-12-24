/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *******************************************************************************/
package com.reflexit.magiccards.core.model.aggr;

import java.util.HashSet;

import com.reflexit.magiccards.core.model.AbstractMagicCard;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;

public class FieldUniqueAggregator extends AbstractIntTransAggregator {
	public FieldUniqueAggregator(MagicCardField field) {
		super(field);
	}

	@Override
	@SuppressWarnings("unchecked")
	protected Object visitAbstractMagicCard(AbstractMagicCard card, Object data) {
		if (data == null)
			return 1;
		HashSet<String> uniq = (HashSet<String>) data;
		String cardId = getUniqueCardId(card);
		if (cardId != null) {
			uniq.add(cardId);
			return 0;
		}
		return 0;
	}

	protected String getUniqueCardId(AbstractMagicCard card) {
		MagicCard base = card.getBase();
		String cardId = base.getEnglishCardId();
		if (cardId == null)
			cardId = base.getCardId();
		return cardId;
	}

	@Override
	protected Object pre(Object group) {
		return new HashSet<String>();
	}

	@Override
	@SuppressWarnings("unchecked")
	protected Object post(Object data) {
		if (data == null)
			return null;
		HashSet<String> uniq = (HashSet<String>) data;
		return uniq.size();
	}
}
