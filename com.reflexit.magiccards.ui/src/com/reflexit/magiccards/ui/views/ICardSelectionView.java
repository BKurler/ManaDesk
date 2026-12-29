/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *******************************************************************************/
package com.reflexit.magiccards.ui.views;

/**
 * A view that is not a card list ({@link AbstractCardsView}) but publishes the
 * card of its selected row (the Proxier, the Buyer): Card Info, Printings,
 * Instances and Rulings follow its selection.
 */
public interface ICardSelectionView {
	/** Whether the card views follow the selection of {@code part}. */
	static boolean isCardSource(Object part) {
		return part instanceof AbstractCardsView || part instanceof ICardSelectionView;
	}
}
