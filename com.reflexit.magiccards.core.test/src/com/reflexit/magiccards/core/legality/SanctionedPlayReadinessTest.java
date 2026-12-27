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
import java.util.Collections;
import java.util.List;

import com.reflexit.magiccards.core.legality.SanctionedPlayReadiness.Level;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;

import junit.framework.TestCase;

/** The sanctioned play readiness rule, without any store. Works as plain JUnit. */
public class SanctionedPlayReadinessTest extends TestCase {

	private static List<IMagicCard> cards(boolean proxy, int count) {
		MagicCard base = new MagicCard();
		base.setName("Forest");
		MagicCardPhysical p = new MagicCardPhysical(base, Location.NO_WHERE);
		p.setCount(count);
		p.setProxy(proxy);
		return Collections.singletonList(p);
	}

	private static final List<IMagicCard> GENUINE = cards(false, 4);
	private static final List<IMagicCard> PROXY = cards(true, 4);

	public void testADeckThatIsNotLegalStopsThere() {
		assertEquals(Level.NOT_LEGAL, SanctionedPlayReadiness.level(false, true, GENUINE, GENUINE, () -> true));
	}

	public void testADeckYouDoNotHaveStopsAtLegal() {
		assertEquals(Level.LEGAL, SanctionedPlayReadiness.level(true, false, GENUINE, GENUINE, () -> true));
	}

	public void testAProxyInTheMainDeckStopsAtLegal() {
		assertEquals(Level.LEGAL, SanctionedPlayReadiness.level(true, true, PROXY, GENUINE, () -> true));
	}

	public void testAProxyInTheSideboardStopsAtMainReady() {
		assertEquals(Level.MAIN_READY, SanctionedPlayReadiness.level(true, true, GENUINE, PROXY, () -> true));
	}

	public void testAnIncompleteExtraListStopsAtMainAndSideReady() {
		assertEquals(Level.MAIN_SIDE_READY, SanctionedPlayReadiness.level(true, true, GENUINE, GENUINE, () -> false));
	}

	public void testEverythingReady() {
		assertEquals(Level.ALL_READY, SanctionedPlayReadiness.level(true, true, GENUINE, GENUINE, () -> true));
		assertEquals(Level.ALL_READY, SanctionedPlayReadiness.level(true, true, GENUINE, null, () -> true));
	}

	public void testAProxyLineAtCountZeroIsIgnored() {
		assertEquals(Level.ALL_READY,
				SanctionedPlayReadiness.level(true, true, cards(true, 0), Arrays.asList(), () -> true));
	}

	public void testNoFormatOrNoDeckHasNoLevel() {
		assertNull(SanctionedPlayReadiness.of(null, Format.MODERN));
		assertNull(SanctionedPlayReadiness.of(Location.createLocation("x"), null));
	}

	public void testSymbolsForTheNavigator() {
		assertEquals("Modern \u2717", Level.NOT_LEGAL.symbol(Format.MODERN));
		assertEquals("Modern \u2713", Level.LEGAL.symbol(Format.MODERN));
		assertEquals("Modern \u2713 \u2605", Level.MAIN_READY.symbol(Format.MODERN));
		assertEquals("Modern \u2713 \u2605\u2605", Level.MAIN_SIDE_READY.symbol(Format.MODERN));
		assertEquals("Modern \u2713 \u2605\u2605\u2605", Level.ALL_READY.symbol(Format.MODERN));
	}

	public void testReadinessWordsForTheLegalityTab() {
		assertNull(Level.NOT_LEGAL.readinessText());
		assertNull(Level.LEGAL.readinessText());
		assertEquals("Main Ready", Level.MAIN_READY.readinessText());
		assertEquals("Main and Side Ready", Level.MAIN_SIDE_READY.readinessText());
		assertEquals("Main, Side and Extra Ready", Level.ALL_READY.readinessText());
	}
}
