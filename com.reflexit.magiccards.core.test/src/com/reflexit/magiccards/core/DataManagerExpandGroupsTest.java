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
package com.reflexit.magiccards.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import com.reflexit.magiccards.core.model.CardGroup;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.unittesting.CardGenerator;

import junit.framework.TestCase;

/** DataManager.expandGroups: groups (also nested) are replaced by the cards they hold. Plain JUnit. */
public class DataManagerExpandGroupsTest extends TestCase {
	private static MagicCard card() {
		return CardGenerator.generateRandomCard();
	}

	public void testPlainCardsAreKept() {
		MagicCard a = card(), b = card();
		Collection<IMagicCard> res = DataManager.expandGroups(Arrays.asList(a, b));
		assertEquals(Arrays.asList(a, b), new ArrayList<Object>(res));
	}

	public void testGroupsAreExpandedNested() {
		MagicCard a = card(), b = card(), c = card();
		CardGroup inner = new CardGroup(MagicCardField.NAME, "inner");
		inner.add(b);
		CardGroup outer = new CardGroup(MagicCardField.SET, "outer");
		outer.add(a);
		outer.addToSubGroup("inner", c);
		List<Object> in = new ArrayList<>();
		in.add(outer);
		Collection<IMagicCard> res = DataManager.expandGroups(in);
		assertTrue(res.contains(a));
		assertTrue(res.contains(c));
		for (Object o : res)
			assertFalse("no group left: " + o, o instanceof CardGroup);
	}

	public void testEmptyGivesEmpty() {
		assertTrue(DataManager.expandGroups(new ArrayList<Object>()).isEmpty());
	}

	public void testExpandIntoGivenCollection() {
		MagicCard a = card();
		List<Object> into = new ArrayList<>();
		Collection<?> res = DataManager.expandGroups(into, Arrays.asList(a));
		assertSame(into, res);
		assertEquals(1, into.size());
	}
}
