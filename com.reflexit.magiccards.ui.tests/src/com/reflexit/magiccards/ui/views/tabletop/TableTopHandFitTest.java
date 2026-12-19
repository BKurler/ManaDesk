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
package com.reflexit.magiccards.ui.views.tabletop;

import java.util.List;

import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Box;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Slot;

import junit.framework.TestCase;

/** The cards of the hand are a little smaller when that avoids the overlap, so that every cost shows. Plain JUnit. */
public class TableTopHandFitTest extends TestCase {
	private static final Box AREA = new Box(0, 0, 700, 200);

	private static int height(List<Slot> s) {
		return s.get(0).box.height;
	}

	private static boolean overlaps(List<Slot> s) {
		for (int i = 1; i < s.size(); i++)
			if (s.get(i).box.x < s.get(i - 1).box.x + s.get(i - 1).box.width)
				return true;
		return false;
	}

	public void testFewCardsKeepTheFullSize() {
		List<Slot> hand = TableTopLayout.handSlots(AREA, new boolean[3], 1000);
		assertEquals(height(TableTopLayout.slots(AREA, new boolean[3], 1, 1000)), height(hand));
		assertFalse(overlaps(hand));
	}

	public void testSevenCardsAreSmallerButDoNotOverlap() {
		boolean[] t = new boolean[7];
		int full = height(TableTopLayout.slots(AREA, t, 1, 1000));
		List<Slot> plain = TableTopLayout.slots(AREA, t, 1, 1000);
		assertTrue("the plain row overlaps", overlaps(plain));
		List<Slot> hand = TableTopLayout.handSlots(AREA, t, 1000);
		assertFalse(overlaps(hand));
		assertTrue(height(hand) < full);
	}

	public void testNeverSmallerThanTheFloor() {
		boolean[] t = new boolean[40];
		int full = height(TableTopLayout.slots(AREA, t, 1, 1000));
		List<Slot> hand = TableTopLayout.handSlots(AREA, t, 1000);
		assertTrue(height(hand) >= (int) (full * TableTopLayout.HAND_MIN_SHRINK) - 1);
		assertTrue(overlaps(hand)); // too many: they overlap again
		Slot last = hand.get(39);
		assertTrue(last.box.x + last.box.width <= AREA.width);
	}

	public void testReducesTheOverlapAtLeast() {
		boolean[] t = new boolean[12];
		List<Slot> plain = TableTopLayout.slots(AREA, t, 1, 1000);
		List<Slot> hand = TableTopLayout.handSlots(AREA, t, 1000);
		int stepPlain = plain.get(1).box.x - plain.get(0).box.x;
		int stepHand = hand.get(1).box.x - hand.get(0).box.x;
		int widthPlain = plain.get(0).box.width;
		int widthHand = hand.get(0).box.width;
		assertTrue("visible part of a card: " + (widthHand - stepHand) + " vs " + (widthPlain - stepPlain),
				widthHand - stepHand <= widthPlain - stepPlain);
	}

	public void testEmptyAndSingle() {
		assertTrue(TableTopLayout.handSlots(AREA, new boolean[0], 1000).isEmpty());
		assertEquals(1, TableTopLayout.handSlots(AREA, new boolean[1], 1000).size());
	}

	public void testRespectsTheMaximumHeight() {
		List<Slot> hand = TableTopLayout.handSlots(AREA, new boolean[2], 90);
		assertTrue(height(hand) <= 90);
	}

	public void testKeepsTheOrder() {
		List<Slot> hand = TableTopLayout.handSlots(AREA, new boolean[7], 1000);
		for (int i = 0; i < hand.size(); i++)
			assertEquals(i, hand.get(i).index);
		for (int i = 1; i < hand.size(); i++)
			assertTrue(hand.get(i).box.x > hand.get(i - 1).box.x);
	}
}
