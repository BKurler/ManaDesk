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
package com.reflexit.magiccards.core.model.events;

import java.util.Set;

import com.reflexit.magiccards.core.model.abs.CardList;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardField;

public class CardEventUpdate extends CardEvent {
	public CardEventUpdate(Object source, CardList<? extends ICard> data, Set<? extends ICardField> mask) {
		super(source, UPDATE, data, mask);
	}

	public CardEventUpdate(Object source, ICard data, Set<? extends ICardField> mask) {
		super(source, UPDATE, new CardList<ICard>(data), mask);
	}

	@SuppressWarnings("unchecked")
	public CardList<? extends ICard> getCardList() {
		return (CardList<? extends ICard>) getData();
	}

	@SuppressWarnings("unchecked")
	public Set<? extends ICardField> getMask() {
		return (Set<? extends ICardField>) getExtra();
	}
}
