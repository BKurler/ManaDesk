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
package com.reflexit.magiccards.ui.views.nav;

import java.util.ArrayList;
import java.util.List;

import junit.framework.TestCase;

/** The navigator redraws deck readiness only once loading is over. */
public class CardsNavigatorViewTest extends TestCase {
	public void testRunsOnlyOnceLoaded() {
		List<String> log = new ArrayList<>();
		int[] polls = { 0 };
		CardsNavigatorView.runWhenLoaded(() -> {
			log.add("poll");
			return ++polls[0] == 3;
		}, () -> log.add("run"), 10_000, 1);
		assertEquals("[poll, poll, poll, run]", log.toString());
	}

	public void testRunsAfterTimeout() {
		int[] runs = { 0 };
		CardsNavigatorView.runWhenLoaded(() -> false, () -> runs[0]++, 20, 1);
		assertEquals(1, runs[0]);
	}
}
