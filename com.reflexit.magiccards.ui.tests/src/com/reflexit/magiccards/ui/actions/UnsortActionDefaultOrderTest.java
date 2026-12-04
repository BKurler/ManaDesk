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
package com.reflexit.magiccards.ui.actions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.Test;

import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.SortOrder;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.ui.preferences.PreferenceInitializer;

/**
 * "Default order" (Scryfall Database, My Cards, Gallery, Collector, Printings, Instances): the
 * Unsort entry restores the list's default sort - a chain of columns - instead of showing the
 * meaningless entry order, and the Unsort button is only enabled when the list is not already in
 * that order. A list without a default chain keeps the plain Unsort (or, for Printings and
 * Instances, a "Default order" that just clears the sort). Plain JUnit (no workbench needed),
 * also runs as a JUnit Plug-in Test.
 */
public class UnsortActionDefaultOrderTest {
	private static final ICardField[] NAME_SET = { MagicCardField.NAME, MagicCardField.SET };

	@Test
	public void testTheChainIsSavedMainColumnFirst() {
		assertEquals("NAME^/SET_RELEASE^/SET^/COLLNUM^/", UnsortAction.defaultSortString(PreferenceInitializer.DB_DEFAULT_SORT));
		assertEquals("LOCATION^/NAME^/SET_RELEASE^/SET^/COLLNUM^/",
				UnsortAction.defaultSortString(PreferenceInitializer.LIB_DEFAULT_SORT));
		assertEquals("SET^/COLLNUM^/", UnsortAction.defaultSortString(PreferenceInitializer.COLLECTOR_DEFAULT_SORT));
	}

	@Test
	public void testSavedChainIsReadBack() {
		// the stored default is the one the list reads at startup
		for (ICardField[] chain : new ICardField[][] { PreferenceInitializer.DB_DEFAULT_SORT,
				PreferenceInitializer.LIB_DEFAULT_SORT, PreferenceInitializer.COLLECTOR_DEFAULT_SORT }) {
			SortOrder read = SortOrder.valueOf(UnsortAction.defaultSortString(chain));
			assertTrue(UnsortAction.isDefaultSort(read, chain));
			assertEquals(chain[0], read.peek().getField());
		}
	}

	@Test
	public void testDefaultSortNeedsTheWholeChainAscending() {
		SortOrder o = new SortOrder();
		assertFalse(UnsortAction.isDefaultSort(o, NAME_SET));
		UnsortAction.applyDefaultSort(o, NAME_SET);
		assertTrue(UnsortAction.isDefaultSort(o, NAME_SET));
		o.setSortField(MagicCardField.NAME, false);
		assertFalse("descending is not the default", UnsortAction.isDefaultSort(o, NAME_SET));
		UnsortAction.applyDefaultSort(o, NAME_SET);
		o.setSortField(MagicCardField.SET, true); // set moves to the top
		assertFalse("another main column is not the default", UnsortAction.isDefaultSort(o, NAME_SET));
		UnsortAction.applyDefaultSort(o, NAME_SET);
		o.setSortField(MagicCardField.CMC, true);
		assertFalse("an extra level is not the default", UnsortAction.isDefaultSort(o, NAME_SET));
	}

	@Test
	public void testNoDefaultChainMeansEmptyOrder() {
		SortOrder o = new SortOrder();
		assertTrue(UnsortAction.isDefaultSort(o, null));
		o.setNewestFirst(true);
		assertFalse("newest first is not the default of a plain list", UnsortAction.isDefaultSort(o, null));
		o.clear();
		o.setSortField(MagicCardField.NAME, true);
		assertFalse(UnsortAction.isDefaultSort(o, null));
	}

	@Test
	public void testApplyDefaultSortReplacesWhateverWasThere() {
		SortOrder o = new SortOrder();
		o.setSortField(MagicCardField.SET, false);
		o.setSortField(MagicCardField.CMC, true);
		UnsortAction.applyDefaultSort(o, NAME_SET);
		assertTrue(UnsortAction.isDefaultSort(o, NAME_SET));
		assertEquals(MagicCardField.NAME, o.peek().getField());
		assertTrue(o.isAccending(MagicCardField.NAME));
		assertTrue(o.isAccending(MagicCardField.SET));
		UnsortAction.applyDefaultSort(o, null);
		assertTrue(o.isEmpty());
	}

	@Test
	public void testActionSortsByTheDefaultChainAndReportsIt() {
		SortOrder o = new SortOrder();
		o.setSortField(MagicCardField.SET, false);
		AtomicReference<SortOrder> got = new AtomicReference<>();
		UnsortAction a = new UnsortAction(o, null, got::set, NAME_SET, true);
		assertEquals(UnsortAction.DEFAULT_ORDER, a.getText());
		assertTrue(a.getToolTipText().contains("name, then set"));
		a.run();
		assertNotNull("the callback is told", got.get());
		assertTrue(UnsortAction.isDefaultSort(got.get(), NAME_SET));
		assertTrue(UnsortAction.isDefaultSort(o, NAME_SET));
	}

	@Test
	public void testModelDefaultIsLabelledAndClearsTheSort() {
		// Printings, Instances: the default order comes from the model, no column sort
		SortOrder o = new SortOrder();
		o.setSortField(MagicCardField.SET, false);
		UnsortAction a = new UnsortAction(o, null, x -> {
		}, null, true);
		assertEquals(UnsortAction.DEFAULT_ORDER, a.getText());
		a.run();
		assertTrue(o.isEmpty());
		assertTrue(UnsortAction.isDefaultSort(o, null));
	}

	@Test
	public void testActionWithoutDefaultIsThePlainUnsort() {
		SortOrder o = new SortOrder();
		o.setSortField(MagicCardField.SET, false);
		UnsortAction a = new UnsortAction(o, null, x -> {
		}, null, false);
		assertEquals("Unsort", a.getText());
		a.run();
		assertTrue(o.isEmpty());
	}
}
