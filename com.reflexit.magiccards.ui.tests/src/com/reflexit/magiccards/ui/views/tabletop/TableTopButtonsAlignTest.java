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

import java.util.EnumSet;
import java.util.List;

import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Box;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Region;

import junit.framework.TestCase;

/**
 * The three big buttons (Untap/Upkeep, Draw, End Turn) are level with the top of the library card, so that all three
 * fit, also in the low table of two tables top and bottom. Plain JUnit.
 */
public class TableTopButtonsAlignTest extends TestCase {
	private static final int[] WIDTHS = { 700, 900, 1200, 1900 };
	private static final int[] HEIGHTS = { 300, 330, 380, 440, 600, 900 };

	public void testUntapButtonIsLevelWithTheTopOfTheLibraryCard() {
		for (int w : WIDTHS)
			for (int h : HEIGHTS)
				for (boolean top : new boolean[] { false, true }) {
					Region lib = TableTopLayout.find(
							TableTopLayout.regions(w, h, EnumSet.noneOf(Zone.class), false, top), Zone.LIBRARY, true);
					Box untap = TableTopLayout.nextTurnButton(lib);
					String what = w + "x" + h + " top=" + top;
					assertNotNull(what, untap);
					assertEquals(what, TableTopLayout.pileCard(lib).y, untap.y);
				}
	}

	public void testAllThreeButtonsFitInTheLowTables() {
		for (int w : WIDTHS)
			for (int h : HEIGHTS)
				for (boolean top : new boolean[] { false, true }) {
					for (boolean single : new boolean[] { false, true }) {
						List<Region> regions = single ? TableTopLayout.regions(w, h, EnumSet.noneOf(Zone.class), false, top, true, 0)
								: TableTopLayout.regions(w, h, EnumSet.noneOf(Zone.class), false, top);
						Region lib = TableTopLayout.find(regions, Zone.LIBRARY, true);
						String what = w + "x" + h + " top=" + top + " single=" + single;
						Box untap = TableTopLayout.nextTurnButton(lib);
						Box draw = TableTopLayout.drawButton(lib);
						Box end = TableTopLayout.endTurnButton(lib);
						assertNotNull(what + " untap", untap);
						assertNotNull(what + " draw", draw);
						assertNotNull(what + " end turn", end);
					}
				}
	}

	public void testTheButtonsAreStackedFromTheTopWithoutOverlap() {
		Region lib = TableTopLayout.find(TableTopLayout.regions(1200, 330, EnumSet.noneOf(Zone.class), false, true),
				Zone.LIBRARY, true);
		Box a = TableTopLayout.nextTurnButton(lib);
		Box b = TableTopLayout.drawButton(lib);
		Box c = TableTopLayout.endTurnButton(lib);
		assertTrue(a.y + a.height <= b.y);
		assertTrue(b.y + b.height <= c.y);
		assertEquals(a.x, b.x);
		assertEquals(b.x, c.x);
		assertTrue(c.y + c.height <= lib.box.y + lib.box.height);
	}
}
