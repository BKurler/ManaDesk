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
package com.reflexit.magiccards.core.model.storage;

import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.unittesting.CardGenerator;

import junit.framework.TestCase;

/**
 * Pins how an {@link AbstractFilteredCardStore} follows its card store: once updated it listens
 * to the store (a change marks it for refresh), and when released it stops listening.
 * Plain JUnit test (no Eclipse runtime).
 */
public class AbstractFilteredCardStoreListenerTest extends TestCase {
	private MemoryFilteredCardStore<MagicCardPhysical> fstore;

	@Override
	protected void setUp() {
		fstore = new MemoryFilteredCardStore<>();
		fstore.update();
	}

	private void release() {
		fstore.dispose();
	}

	private void changeTheCardStore() {
		fstore.getCardStore().add(CardGenerator.generatePhysicalCardWithValues());
	}

	public void testAnUpdatedStoreIsNotMarkedForRefresh() {
		fstore.update();
		assertFalse(fstore.isRefreshRequired());
	}

	public void testAChangeInTheCardStoreMarksTheFilteredStoreForRefresh() {
		fstore.update();
		assertFalse(fstore.isRefreshRequired());
		changeTheCardStore();
		assertTrue(fstore.isRefreshRequired());
	}

	public void testUpdateInstallsTheListenerOnlyOnce() {
		fstore.update();
		fstore.update();
		fstore.update();
		changeTheCardStore();
		assertTrue(fstore.isRefreshRequired());
		fstore.update();
		assertFalse(fstore.isRefreshRequired());
		// a second removal would be needed if update() had registered the listener twice
		release();
		fstore.setRefreshRequired(false);
		changeTheCardStore();
		assertFalse(fstore.isRefreshRequired());
	}

	public void testAReleasedStoreIsNoLongerNotifiedByTheCardStore() {
		fstore.update();
		release();
		changeTheCardStore();
		assertFalse(fstore.isRefreshRequired());
	}

	public void testReleasingTwiceIsHarmless() {
		fstore.update();
		release();
		release();
		changeTheCardStore();
		assertFalse(fstore.isRefreshRequired());
	}

	public void testUpdateAfterReleaseListensAgain() {
		fstore.update();
		release();
		fstore.update();
		fstore.setRefreshRequired(false);
		changeTheCardStore();
		assertTrue(fstore.isRefreshRequired());
	}
}
