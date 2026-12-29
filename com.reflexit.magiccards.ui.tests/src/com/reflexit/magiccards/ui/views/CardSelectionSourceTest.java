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

import com.reflexit.magiccards.ui.views.proxier.ProxierView;

import junit.framework.TestCase;

/** Which views the card views (Card Info, Printings...) follow. */
public class CardSelectionSourceTest extends TestCase {
	public void testProxierAndMarkedViewsAreCardSources() {
		assertTrue(ICardSelectionView.isCardSource(new ProxierView()));
		assertTrue(ICardSelectionView.isCardSource(new ICardSelectionView() {
		}));
	}

	public void testOtherPartsAreNot() {
		assertFalse(ICardSelectionView.isCardSource(new Object()));
		assertFalse(ICardSelectionView.isCardSource(null));
	}
}
