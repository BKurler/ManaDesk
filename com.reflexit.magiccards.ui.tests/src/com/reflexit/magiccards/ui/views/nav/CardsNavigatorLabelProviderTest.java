/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - readiness after the name
 *     Rémi Dutil (2026) - the marks alone in the Proxier and Buyer
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.nav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.reflexit.magiccards.core.model.Location;

/**
 * The deck trees show a sideboard with a leading "#" and an extra list with "~", like their tabs.
 * Plain JUnit (no display needed).
 */
public class CardsNavigatorLabelProviderTest {

	@Test
	public void testSideboardStartsWithHash() {
		Location deck = Location.createLocation("MyDeck");
		assertEquals("#MyDeck-sideboard", CardsNavigatorLabelProvider.prefixed("MyDeck-sideboard", deck.toSideboard()));
	}

	@Test
	public void testExtraStartsWithTilde() {
		Location deck = Location.createLocation("MyDeck");
		assertEquals("~MyDeck-extra", CardsNavigatorLabelProvider.prefixed("MyDeck-extra", deck.toExtra()));
	}

	@Test
	public void testADeckOrCollectionIsLeftAlone() {
		Location deck = Location.createLocation("MyDeck");
		assertEquals("MyDeck", CardsNavigatorLabelProvider.prefixed("MyDeck", deck));
	}

	@Test
	public void testPlanningTreesShowTheMarksOnly() {
		assertEquals("Modern Legal Ready", CardsNavigatorLabelProvider.tag("Modern Legal Ready", "Ready", false));
		assertEquals("Ready", CardsNavigatorLabelProvider.tag("Modern Legal Ready", "Ready", true));
		assertNull(CardsNavigatorLabelProvider.tag("Modern Legal", "", true));
	}

	@Test
	public void testReadinessGoesAfterTheName() {
		assertEquals("MyDeck [Modern Legal]", CardsNavigatorLabelProvider.label("MyDeck", "Modern Legal", false));
		assertEquals("MyDeck [Main Ready] (Active)", CardsNavigatorLabelProvider.label("MyDeck", "Main Ready", true));
	}

	@Test
	public void testNoReadinessLeavesTheNameAlone() {
		assertEquals("MyDeck", CardsNavigatorLabelProvider.label("MyDeck", null, false));
		assertEquals("MyDeck (Active)", CardsNavigatorLabelProvider.label("MyDeck", null, true));
	}

	@Test
	public void testNothingToPrefix() {
		assertNull(CardsNavigatorLabelProvider.prefixed(null, Location.createLocation("x").toSideboard()));
		assertEquals("name", CardsNavigatorLabelProvider.prefixed("name", null));
	}
}
