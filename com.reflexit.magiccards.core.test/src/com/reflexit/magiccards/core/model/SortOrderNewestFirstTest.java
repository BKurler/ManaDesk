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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.unittesting.CardGenerator;

import junit.framework.TestCase;

/**
 * "Unsorted (newest first)": a {@link SortOrder} with no column sort that shows the entry order
 * backwards. Covers the flag itself (copy, equality, the text saved in the preferences, what
 * clears it) and its effect on {@link CardGroup#getChildren()}. Pure logic; works as plain JUnit.
 */
public class SortOrderNewestFirstTest extends TestCase {

	// ---- the flag

	public void testOldestFirstIsTheDefault() {
		SortOrder order = new SortOrder();
		assertFalse(order.isNewestFirst());
		assertEquals("", order.getStringValue());
	}

	public void testNewestFirstIsStillAnEmptySort() {
		SortOrder order = new SortOrder();
		order.setNewestFirst(true);
		assertTrue(order.isNewestFirst());
		assertTrue("no column sort", order.isEmpty());
		assertEquals(SortOrder.NEWEST_TOKEN + "/", order.getStringValue());
	}

	public void testSavedTextRoundTrip() {
		SortOrder order = new SortOrder();
		order.setNewestFirst(true);
		SortOrder back = SortOrder.valueOf(order.getStringValue());
		assertTrue(back.isNewestFirst());
		assertTrue(back.isEmpty());
		assertEquals(order, back);
		assertFalse(SortOrder.valueOf("").isNewestFirst());
		assertFalse(SortOrder.valueOf(null).isNewestFirst());
	}

	public void testNewestFirstIsIgnoredWhenAColumnSortIsSaved() {
		SortOrder back = SortOrder.valueOf("NAME^/" + SortOrder.NEWEST_TOKEN + "/");
		assertFalse(back.isNewestFirst());
		assertTrue(back.hasSortField(MagicCardField.NAME));
	}

	public void testAColumnSortReplacesIt() {
		SortOrder order = new SortOrder();
		order.setNewestFirst(true);
		order.setSortField(MagicCardField.COST, true);
		assertFalse(order.isNewestFirst());
		assertEquals("COST^/", order.getStringValue());
	}

	public void testClearGoesBackToOldestFirst() {
		SortOrder order = new SortOrder();
		order.setNewestFirst(true);
		order.clear();
		assertFalse(order.isNewestFirst());
		assertEquals("", order.getStringValue());
	}

	public void testSettingItClearsTheColumnSort() {
		SortOrder order = new SortOrder();
		order.setSortField(MagicCardField.COST, true);
		order.setNewestFirst(true);
		assertTrue(order.isEmpty());
		assertTrue(order.isNewestFirst());
		order.setNewestFirst(false);
		assertFalse(order.isNewestFirst());
	}

	public void testCopyAndEquality() {
		SortOrder a = new SortOrder();
		SortOrder b = new SortOrder();
		assertEquals(a, b);
		a.setNewestFirst(true);
		assertFalse("the flag counts, a list must reload when it changes", a.equals(b));
		assertFalse(a.hashCode() == b.hashCode());
		b.setFrom(a);
		assertTrue(b.isNewestFirst());
		assertEquals(a, b);
		assertEquals(a.hashCode(), b.hashCode());
	}

	// ---- the effect on a group

	private CardGroup groupOfThree() {
		CardGroup group = new CardGroup(MagicCardField.RARITY, Rarity.COMMON);
		for (int i = 0; i < 3; i++) {
			MagicCardPhysical card = CardGenerator.generatePhysicalCardWithValues();
			card.setCount(1);
			card.setOwn(true);
			group.add(card);
		}
		return group;
	}

	private List<ICard> children(CardGroup group, SortOrder order) {
		MagicCardFilter filter = new MagicCardFilter();
		filter.setSortOrder(order);
		group.setFilter(filter);
		return new ArrayList<>(Arrays.asList(group.getChildren()));
	}

	public void testGroupShowsTheEntryOrderBackwards() {
		CardGroup group = groupOfThree();
		List<ICard> oldestFirst = children(group, new SortOrder());
		assertEquals(3, oldestFirst.size());
		SortOrder newest = new SortOrder();
		newest.setNewestFirst(true);
		List<ICard> newestFirst = children(group, newest);
		List<ICard> expected = new ArrayList<>(oldestFirst);
		Collections.reverse(expected);
		assertEquals(expected, newestFirst);
	}

	public void testAColumnSortWinsOverTheFlag() {
		CardGroup group = groupOfThree();
		SortOrder byName = new SortOrder();
		byName.setSortField(MagicCardField.NAME, true);
		List<ICard> sorted = children(group, byName);
		SortOrder flagThenName = new SortOrder();
		flagThenName.setNewestFirst(true);
		flagThenName.setSortField(MagicCardField.NAME, true); // clears the flag
		assertEquals(sorted, children(group, flagThenName));
	}
}
