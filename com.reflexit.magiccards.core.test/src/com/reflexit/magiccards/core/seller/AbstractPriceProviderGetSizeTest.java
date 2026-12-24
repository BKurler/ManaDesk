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
package com.reflexit.magiccards.core.seller;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCard;

import junit.framework.TestCase;

/**
 * Pins {@link AbstractPriceProvider#getSize(Iterable)}: it counts what the iterable yields, whether or not the
 * iterable is a collection. Pure logic: plain JUnit.
 */
public class AbstractPriceProviderGetSizeTest extends TestCase {
	private final AbstractPriceProvider provider = new AbstractPriceProvider("test");

	private static List<IMagicCard> cards(int n) {
		List<IMagicCard> list = new ArrayList<>();
		for (int i = 0; i < n; i++)
			list.add(new MagicCard());
		return list;
	}

	public void testEmptyIterableIsZero() {
		assertEquals(0, provider.getSize(new ArrayList<IMagicCard>()));
	}

	public void testCountsEveryElementOfACollection() {
		assertEquals(3, provider.getSize(cards(3)));
	}

	public void testCountsDuplicates() {
		MagicCard card = new MagicCard();
		List<IMagicCard> list = new ArrayList<>();
		list.add(card);
		list.add(card);
		assertEquals(2, provider.getSize(list));
	}

	public void testCountsAnIterableThatIsNotACollection() {
		final List<IMagicCard> list = cards(5);
		Iterable<IMagicCard> once = new Iterable<IMagicCard>() {
			@Override
			public Iterator<IMagicCard> iterator() {
				return list.iterator();
			}
		};
		assertEquals(5, provider.getSize(once));
	}

	public void testWalksTheIterableOnlyOnce() {
		final int[] calls = { 0 };
		final List<IMagicCard> list = cards(2);
		Iterable<IMagicCard> counting = new Iterable<IMagicCard>() {
			@Override
			public Iterator<IMagicCard> iterator() {
				calls[0]++;
				return list.iterator();
			}
		};
		assertEquals(2, provider.getSize(counting));
		assertEquals(1, calls[0]);
	}
}
