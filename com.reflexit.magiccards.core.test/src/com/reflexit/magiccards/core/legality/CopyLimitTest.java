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
package com.reflexit.magiccards.core.legality;

import java.util.Arrays;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Legality;
import com.reflexit.magiccards.core.model.LegalityMap;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.utils.CardStoreUtils;

import junit.framework.TestCase;

/** The copy limit and the restricted rule count a card over all its lines. Works as plain JUnit. */
public class CopyLimitTest extends TestCase {

	private static IMagicCard line(String name, int count, Legality legality, Format format) {
		MagicCard base = new MagicCard();
		base.setName(name);
		base.setType("Instant");
		base.setCost("{R}");
		base.setProperty(MagicCardField.LEGALITY, LegalityMap.EMPTY.put(format, legality));
		MagicCardPhysical p = new MagicCardPhysical(base, Location.NO_WHERE);
		p.setCount(count);
		return p;
	}

	private static IMagicCard allowing(String text, int count) {
		MagicCardPhysical p = (MagicCardPhysical) line("Rats", count, Legality.LEGAL, Format.MODERN);
		((MagicCard) p.getBase()).setOracleText(text);
		return p;
	}

	public void testACardMayAllowAnyNumber() {
		IMagicCard rats = allowing("Gets +1/+1.<br>A deck can have any number of cards named Rats.", 30);
		assertEquals("{}", Format.MODERN.copyErrors(Arrays.asList(rats)).toString());
		assertNull(Format.MODERN.validateCardCount(rats));
		assertEquals(0, CardStoreUtils.getMaxRepeats(Arrays.asList(rats)));
	}

	public void testACardMayAllowASetNumber() {
		String text = "A deck can have up to seven cards named Rats.";
		assertNull(Format.MODERN.validateCardCount(allowing(text, 7)));
		assertEquals("{Rats=Card count is 8 expected <= 7}",
				Format.MODERN.copyErrors(Arrays.asList(allowing(text, 4), allowing(text, 4))).toString());
		assertEquals("the format's limit does not apply", 0,
				CardStoreUtils.getMaxRepeats(Arrays.asList(allowing(text, 7))));
	}

	public void testCopiesOfSeveralLinesAddUp() {
		assertEquals("{Bolt=Card count is 8 expected <= 4}",
				Format.MODERN.copyErrors(Arrays.asList(line("Bolt", 4, Legality.LEGAL, Format.MODERN),
						line("Bolt", 4, Legality.LEGAL, Format.MODERN))).toString());
		assertEquals("{}", Format.MODERN.copyErrors(Arrays.asList(line("Bolt", 2, Legality.LEGAL, Format.MODERN),
				line("Bolt", 2, Legality.LEGAL, Format.MODERN))).toString());
	}

	public void testARestrictedCardIsOneInTheWholeDeck() {
		assertEquals("{Lotus=Restricted for Vintage. Only 1 Lotus is allowed}",
				Format.VINTAGE.copyErrors(Arrays.asList(line("Lotus", 1, Legality.RESTRICTED, Format.VINTAGE),
						line("Lotus", 1, Legality.RESTRICTED, Format.VINTAGE))).toString());
	}

	public void testSingletonCountsBothLists() {
		Format commander = Format.valueOf("Commander");
		assertEquals(1, commander.copyErrors(Arrays.asList(line("Sol Ring", 1, Legality.LEGAL, commander),
				line("Sol Ring", 1, Legality.LEGAL, commander))).size());
	}
}
