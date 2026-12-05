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

package com.reflexit.magiccards.ui.tests;

import java.util.ArrayList;
import java.util.List;

import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.ui.views.columns.AbstractColumn;
import com.reflexit.magiccards.ui.views.collector.CollectorColumnCollection;

import junit.framework.TestCase;

/**
 * The Collector view lists printings: like Printings it must not offer the card
 * face columns, and it has no per-copy columns, but it keeps the printing facts
 * and its own progress / own-count columns.
 */
public class CollectorColumnCollectionTest extends TestCase {

	private CollectorColumnCollection cc;

	@Override
	protected void setUp() {
		cc = new CollectorColumnCollection();
	}

	/** The card face is the same on every printing / copy, so Printings, Collector and Instances leave it out. */
	private static final MagicCardField[] CARD_FACE = { MagicCardField.COST, MagicCardField.TYPE,
			MagicCardField.POWER, MagicCardField.TOUGHNESS, MagicCardField.ORACLE, MagicCardField.TEXT,
			MagicCardField.COLOR, MagicCardField.CTYPE, MagicCardField.COLOR_IDENTITY,
			MagicCardField.COLOR_IDENTITY_EXTENDED, MagicCardField.PRODUCED_MANA, MagicCardField.LEGALITY };

	private List<ICardField> fields() {
		List<ICardField> res = new ArrayList<>();
		for (AbstractColumn c : cc.getColumns())
			res.add(c.getDataField());
		return res;
	}

	public void testDropsTheCardFace() {
		List<ICardField> f = fields();
		for (MagicCardField face : CARD_FACE)
			assertFalse(face + " is the same on every printing / copy", f.contains(face));
	}

	public void testKeepsPrintingAndProgressColumns() {
		List<ICardField> f = fields();
		for (MagicCardField k : new MagicCardField[] { MagicCardField.NAME, MagicCardField.SET, MagicCardField.COLLNUM,
				MagicCardField.RARITY, MagicCardField.FINISH, MagicCardField.ARTIST, MagicCardField.LANG,
				MagicCardField.SET_RELEASE, MagicCardField.GATHERERID, MagicCardField.TCGID, MagicCardField.ID,
				MagicCardField.PRICE, MagicCardField.DBPRICE })
			assertTrue(k + " stays in Collector", f.contains(k));
		for (String name : new String[] { "Progress", "Progress4", "Own Count", "Own Unique", "Own Total" })
			assertNotNull(name, cc.getColumn(name));
	}

	public void testHasNoPerCopyColumns() {
		List<ICardField> f = fields();
		for (MagicCardField k : new MagicCardField[] { MagicCardField.COUNT, MagicCardField.LOCATION,
				MagicCardField.OWNERSHIP, MagicCardField.CONDITION, MagicCardField.PROXY, MagicCardField.COMMENT,
				MagicCardField.SPECIAL, MagicCardField.FORTRADECOUNT, MagicCardField.SIDEBOARD, MagicCardField.EXTRA,
				MagicCardField.DATE })
			assertFalse(k + " is per copy", f.contains(k));
	}

	public void testSavedCardFaceColumnsAreIgnored() {
		// a layout saved by an older version that showed Type / Cost
		cc.updateColumnsFromPropery("Name,Type,Cost,Set");
		assertNull(cc.getColumn(MagicCardField.TYPE));
		assertNull(cc.getColumn(MagicCardField.COST));
		assertTrue(cc.getColumn(MagicCardField.SET).isVisible());
	}
}
