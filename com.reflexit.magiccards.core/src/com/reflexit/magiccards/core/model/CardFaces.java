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
package com.reflexit.magiccards.core.model;

import java.util.function.Predicate;

/**
 * Cards with two faces (transform, adventure, split...): the database holds one entry for each face, but only the
 * front one is a card that can be collected.
 */
public final class CardFaces {
	private CardFaces() {
	}

	/**
	 * Whether this entry is the second face of a card. It is linked to its front face; a letter in the collector
	 * number alone is not enough (old sets number their art variants 1a, 1b).
	 */
	public static boolean isBackFace(IMagicCard card) {
		return card.getFlipId() != null && card.getSide() == 1;
	}

	/** Whether a list of the cards to collect leaves this entry out: a second face the user holds no copy of. */
	public static boolean isHiddenFace(IMagicCard card, Predicate<IMagicCard> held) {
		return isBackFace(card) && !held.test(card);
	}
}
