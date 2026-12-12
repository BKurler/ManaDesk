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

import junit.framework.TestCase;

/** Pure logic (plain JUnit): which lists are updated row by row after a card change. */
public class InPlaceUpdateTest extends TestCase {
	public void testBigFlatListUpdatesInPlace() {
		assertTrue(AbstractMagicCardsListControl.canUpdateInPlace(125487, false, 1));
	}

	public void testSmallListIsRebuilt() {
		assertFalse(AbstractMagicCardsListControl.canUpdateInPlace(300, false, 1));
	}

	public void testGroupedListIsRebuilt() {
		assertFalse(AbstractMagicCardsListControl.canUpdateInPlace(125487, true, 1));
	}

	public void testManyChangesAreRebuilt() {
		assertFalse(AbstractMagicCardsListControl.canUpdateInPlace(125487, false, 500));
		assertFalse(AbstractMagicCardsListControl.canUpdateInPlace(125487, false, 0));
	}
}
