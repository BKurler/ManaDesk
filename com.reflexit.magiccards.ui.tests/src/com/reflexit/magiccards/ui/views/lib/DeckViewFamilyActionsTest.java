/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - added the tests of when an opening extra list is synced with its deck
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.lib;

import junit.framework.TestCase;

/** Open Sideboard / Open Extra are not offered while a game is played with the deck. Plain JUnit. */
public class DeckViewFamilyActionsTest extends TestCase {
	public void testOfferedWhenTheListExistsAndNoGame() {
		assertTrue(DeckView.familyActionEnabled(true, false));
	}

	public void testNotOfferedDuringAGame() {
		assertFalse(DeckView.familyActionEnabled(true, true));
	}

	public void testAnOpeningExtraListIsSyncedOnceTheDatabaseIsLoaded() {
		assertTrue(DeckView.canSyncExtra(true, 100));
	}

	public void testAnOpeningExtraListIsLeftAloneWithoutTheDatabase() {
		assertFalse(DeckView.canSyncExtra(false, 100));
		assertFalse(DeckView.canSyncExtra(true, 0));
	}

	public void testNeverOfferedWhenTheListDoesNotExist() {
		assertFalse(DeckView.familyActionEnabled(false, false));
		assertFalse(DeckView.familyActionEnabled(false, true));
	}
}
