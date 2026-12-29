/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - a mark per part, proxies and tooltip
 *     Rémi Dutil (2026) - the "?" mark of cards short of copies
 *******************************************************************************/
package com.reflexit.magiccards.core.legality;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator.Coverage;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.DeckNeeds;

import junit.framework.TestCase;

/** The sanctioned play readiness marks and texts, without any store. Works as plain JUnit. */
public class DeckReadinessTest extends TestCase {

	private static List<IMagicCard> cards(String name, boolean proxy, int count) {
		MagicCard base = new MagicCard();
		base.setName(name);
		MagicCardPhysical p = new MagicCardPhysical(base, Location.NO_WHERE);
		p.setCount(count);
		p.setProxy(proxy);
		return Collections.singletonList(p);
	}

	private static final List<IMagicCard> GENUINE = cards("Forest", false, 4);
	private static final List<IMagicCard> PROXY = cards("Forest", true, 4);

	/** An extra list for a deck that needs one token. */
	private static Coverage complete() {
		Coverage c = new Coverage();
		c.needed = 1;
		return c;
	}

	private static Coverage missing(String... names) {
		Coverage c = complete();
		c.needed = names.length;
		c.missing.addAll(Arrays.asList(names));
		return c;
	}

	private static Coverage proxyToken(int copies) {
		Coverage c = complete();
		c.proxyOnly.add("Beast 3/3");
		c.proxies = copies;
		return c;
	}

	private static DeckReadiness owned(List<IMagicCard> main, List<IMagicCard> side, Coverage extra) {
		return DeckReadiness.evaluate(Format.MODERN, null, true, main, side, () -> extra);
	}

	public void testADeckThatIsNotLegalStopsThere() {
		DeckReadiness r = DeckReadiness.evaluate(Format.MODERN, "Too few", true, GENUINE, GENUINE,
				() -> complete());
		assertEquals("Modern \u2717", r.symbol());
		assertNull(r.readinessText());
		assertNull(r.main());
		assertNull(r.side());
		assertNull(r.extra());
	}

	public void testADeckYouDoNotHaveGetsNoMarks() {
		DeckReadiness r = DeckReadiness.evaluate(Format.MODERN, null, false, PROXY, GENUINE, () -> complete());
		assertEquals("Modern \u2713", r.symbol());
		assertNull(r.readinessText());
		assertEquals("Modern: legal\nVirtual deck, not boxed: no readiness marks", r.tooltip());
	}

	public void testEverythingReady() {
		DeckReadiness r = owned(GENUINE, GENUINE, complete());
		assertEquals("Modern \u2713 \u2605\u2605\u2605", r.symbol());
		assertEquals("Main, Side and Extra Ready", r.readinessText());
		assertEquals("Modern: legal\nMain deck: \u2605 ready\nSideboard: \u2605 ready\nExtra list: \u2605 ready",
				r.tooltip());
		assertEquals("no sideboard", "Modern \u2713 \u2605\u2605\u2605", owned(GENUINE, null, complete()).symbol());
	}

	public void testADeckThatNeedsNothingSaysSo() {
		DeckReadiness r = owned(GENUINE, GENUINE, new Coverage());
		assertEquals("Modern \u2713 \u2605\u2605\u2605", r.symbol());
		assertTrue(r.tooltip(), r.tooltip().endsWith("\nExtra list: \u2605 nothing needed"));
	}

	public void testAProxyInTheMainDeckDoesNotStopTheOtherMarks() {
		DeckReadiness r = owned(PROXY, GENUINE, complete());
		assertEquals("Modern \u2713 P\u2605\u2605", r.symbol());
		assertEquals("Main, Side and Extra Ready (proxies: Main)", r.readinessText());
		assertTrue(r.tooltip(), r.tooltip().contains("\nMain deck: P 4 proxies (1 unique)\n"));
	}

	public void testAProxyInTheSideboard() {
		DeckReadiness r = owned(GENUINE, PROXY, complete());
		assertEquals("Modern \u2713 \u2605P\u2605", r.symbol());
		assertEquals("Main, Side and Extra Ready (proxies: Side)", r.readinessText());
	}

	public void testAProxyOnlyTokenMarksTheExtraList() {
		DeckReadiness r = owned(GENUINE, GENUINE, proxyToken(1));
		assertEquals("Modern \u2713 \u2605\u2605P", r.symbol());
		assertEquals("Main, Side and Extra Ready (proxies: Extra)", r.readinessText());
		assertTrue(r.tooltip(), r.tooltip().endsWith("\nExtra list: P 1 proxy (1 unique)"));
	}

	public void testAnIncompleteExtraListHasNoMark() {
		DeckReadiness r = owned(PROXY, PROXY, missing("Treasure"));
		assertEquals("Modern \u2713 PP", r.symbol());
		assertEquals("Main and Side Ready (proxies: Main, Side)", r.readinessText());
		assertTrue(r.tooltip(), r.tooltip().endsWith("\nExtra list: missing 1 card"));
	}

	public void testProxiesAreCountedByCardName() {
		List<IMagicCard> main = new ArrayList<>(cards("Forest", true, 4));
		main.addAll(cards("Forest", true, 2));
		main.addAll(cards("Shock", true, 1));
		main.addAll(cards("Opt", false, 4));
		String tip = owned(main, GENUINE, complete()).tooltip();
		assertTrue(tip, tip.contains("\nMain deck: P 7 proxies (2 unique)\n"));
	}

	public void testAProxyLineAtCountZeroIsIgnored() {
		assertEquals("Modern \u2713 \u2605\u2605\u2605",
				owned(cards("Forest", true, 0), GENUINE, complete()).symbol());
	}

	public void testMissingCardsAreCountedNotNamed() {
		String tip = owned(GENUINE, GENUINE, missing("A", "B", "C", "D", "E", "F", "G", "H")).tooltip();
		assertTrue(tip, tip.endsWith("\nExtra list: missing 8 cards"));
	}

	public void testTheUsualCardErrorIsNotRepeated() {
		DeckReadiness r = DeckReadiness.evaluate(Format.MODERN, "Not legal for " + Format.MODERN, true, GENUINE,
				GENUINE, () -> complete());
		assertEquals("Modern: not legal", r.tooltip());
		r = DeckReadiness.evaluate(Format.MODERN, "Too few cards", true, GENUINE, GENUINE, () -> complete());
		assertEquals("Modern: not legal\nToo few cards", r.tooltip());
	}

	public void testACardShortOfCopiesMarksThePartsUsingItWithAQuestionMark() {
		DeckNeeds.Shortage shortage = new DeckNeeds.Shortage("Shock");
		shortage.listed = 8;
		shortage.owned = 4;
		DeckReadiness r = DeckReadiness.evaluate(Format.MODERN, null, true, cards("Shock", false, 4), GENUINE,
				() -> complete(), null, () -> Collections.singletonMap("Shock", shortage));
		assertEquals("Modern \u2713 ?\u2605\u2605", r.symbol());
		assertEquals("? Not enough copies of: Shock", r.readinessText());
		assertEquals("Modern: legal\nMain deck: ? not enough copies\nSideboard: \u2605 ready\n"
				+ "Extra list: \u2605 ready\n? The boxed and owned decks list more copies than you own:\n"
				+ "  Shock: 8 listed, 4 owned", r.tooltip());
	}

	public void testNoFormatOrNoDeckHasNoReadiness() {
		assertNull(DeckReadiness.of(null, Format.MODERN));
		assertNull(DeckReadiness.of(Location.createLocation("x"), null));
	}
}
