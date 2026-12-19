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

import java.util.ArrayList;
import java.util.List;

import junit.framework.TestCase;

import com.reflexit.magiccards.ui.views.AbstractCardsView.Destination;

/** The last used Move / Copy / Split && move destination is listed first (plain JUnit). */
public class LastUsedDestinationTest extends TestCase {
	private static List<Destination> list(String... ids) {
		List<Destination> res = new ArrayList<>();
		for (String id : ids)
			res.add(new Destination(id, "label " + id, null));
		return res;
	}

	private static String ids(List<Destination> l) {
		StringBuilder sb = new StringBuilder();
		for (Destination d : l)
			sb.append(d.id);
		return sb.toString();
	}

	public void testLastUsedMovesToTopOthersKeepOrder() {
		assertEquals("cabd", ids(AbstractCardsView.lastUsedFirst(list("a", "b", "c", "d"), "c")));
	}

	public void testLastUsedIsTagged() {
		List<Destination> l = AbstractCardsView.lastUsedFirst(list("a", "b"), "b");
		assertEquals("label b (last used)", l.get(0).label);
		assertEquals("label a", l.get(1).label);
	}

	public void testCopyIndependentFromMoveAndSplitMove() {
		AbstractCardsView.rememberDestination("m", AbstractCardsView.DeckMenuKind.MOVE);
		AbstractCardsView.rememberDestination("c", AbstractCardsView.DeckMenuKind.COPY);
		assertEquals("m", AbstractCardsView.lastDestinationId(AbstractCardsView.DeckMenuKind.MOVE));
		assertEquals("m", AbstractCardsView.lastDestinationId(AbstractCardsView.DeckMenuKind.SPLIT_MOVE));
		assertEquals("c", AbstractCardsView.lastDestinationId(AbstractCardsView.DeckMenuKind.COPY));
		AbstractCardsView.rememberDestination("s", AbstractCardsView.DeckMenuKind.SPLIT_MOVE);
		assertEquals("s", AbstractCardsView.lastDestinationId(AbstractCardsView.DeckMenuKind.MOVE));
		assertEquals("c", AbstractCardsView.lastDestinationId(AbstractCardsView.DeckMenuKind.COPY));
	}

	public void testNoLastUsedKeepsOrder() {
		assertEquals("abc", ids(AbstractCardsView.lastUsedFirst(list("a", "b", "c"), null)));
	}

	public void testClosedLastUsedKeepsOrder() {
		assertEquals("abc", ids(AbstractCardsView.lastUsedFirst(list("a", "b", "c"), "z")));
	}

	public void testAlreadyFirst() {
		assertEquals("abc", ids(AbstractCardsView.lastUsedFirst(list("a", "b", "c"), "a")));
	}
}
