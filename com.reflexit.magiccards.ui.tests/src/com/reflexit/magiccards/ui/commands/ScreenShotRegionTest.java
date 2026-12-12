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
package com.reflexit.magiccards.ui.commands;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.junit.Test;

/**
 * The region the screenshot dialog selects with the mouse: whichever way it is dragged, the rectangle is the one
 * between the two corners. Pure logic (SWT geometry classes only), so it also runs as a plain JUnit test.
 */
public class ScreenShotRegionTest {
	@Test
	public void testDragDownRight() {
		assertEquals(new Rectangle(10, 20, 30, 40), ScreenShotDialog.region(new Point(10, 20), 40, 60));
	}

	@Test
	public void testDragUpLeft() {
		assertEquals(new Rectangle(40, 60, 30, 40), ScreenShotDialog.region(new Point(70, 100), 40, 60));
	}

	@Test
	public void testDragUpRight() {
		assertEquals(new Rectangle(10, 5, 50, 15), ScreenShotDialog.region(new Point(10, 20), 60, 5));
	}

	@Test
	public void testNoMoveIsEmpty() {
		assertTrue(ScreenShotDialog.region(new Point(10, 20), 10, 20).isEmpty());
	}
}
