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
import com.reflexit.magiccards.ui.views.instances.InstancesColumnCollection;

import junit.framework.TestCase;

/**
 * The Instances view lists your copies of one card: the printing facts and every
 * per-copy column, but not the card face, and not the card-level flags Digital and
 * EDHREC Rank. Traits stays, as in Printings.
 */
public class InstancesColumnCollectionTest extends TestCase {

	private InstancesColumnCollection cc;

	@Override
	protected void setUp() {
		cc = new InstancesColumnCollection("test.instances.page");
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

	public void testDropsCardLevelFlags() {
		List<ICardField> f = fields();
		assertFalse("Digital", f.contains(MagicCardField.DIGITAL));
		assertFalse("EDHREC Rank", f.contains(MagicCardField.EDHREC_RANK));
		assertTrue("Traits stays", f.contains(MagicCardField.TRAITS));
	}

	public void testKeepsEveryPerCopyColumn() {
		List<ICardField> f = fields();
		for (MagicCardField k : new MagicCardField[] { MagicCardField.COUNT, MagicCardField.LOCATION,
				MagicCardField.OWNERSHIP, MagicCardField.CONDITION, MagicCardField.FINISH, MagicCardField.PROXY,
				MagicCardField.COMMENT, MagicCardField.PRICE, MagicCardField.SPECIAL, MagicCardField.FORTRADECOUNT,
				MagicCardField.SIDEBOARD, MagicCardField.EXTRA, MagicCardField.DATE })
			assertTrue(k + " stays in Instances", f.contains(k));
	}

	public void testKeepsPrintingFacts() {
		List<ICardField> f = fields();
		for (MagicCardField k : new MagicCardField[] { MagicCardField.NAME, MagicCardField.SET, MagicCardField.COLLNUM,
				MagicCardField.RARITY, MagicCardField.ARTIST, MagicCardField.LANG, MagicCardField.SET_RELEASE,
				MagicCardField.GATHERERID, MagicCardField.TCGID, MagicCardField.ID, MagicCardField.DBPRICE })
			assertTrue(k + " stays in Instances", f.contains(k));
	}

	public void testIdIsThePreferencePageId() {
		assertEquals("test.instances.page", cc.getId());
	}
}
