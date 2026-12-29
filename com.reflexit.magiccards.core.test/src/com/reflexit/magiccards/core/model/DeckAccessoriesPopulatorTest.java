/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - covers(): is the extra list complete
 *     Rémi Dutil (2026) - replacedBy(): the count-0 entries an incoming card replaces
 *     Rémi Dutil (2026) - coverage(): missing and proxy only cards, instead of covers()
 *     Rémi Dutil (2026) - coverage(): the cards the deck does not need
 *     Rémi Dutil (2026) - a real card does not stand for the token of the same name
 *******************************************************************************/
package com.reflexit.magiccards.core.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import junit.framework.TestCase;

/**
 * What a refresh of a deck's accessories list does, without any store: which token is "the same
 * accessory" ({@code key}) and which entries are added or removed ({@code plan}). Works as plain
 * JUnit.
 */
public class DeckAccessoriesPopulatorTest extends TestCase {

	private static MagicCard token(String name, String power, String toughness) {
		MagicCard c = new MagicCard();
		c.setName(name);
		c.setPower(power);
		c.setToughness(toughness);
		return c;
	}

	private static MagicCardPhysical entry(MagicCard card, int count) {
		MagicCardPhysical p = new MagicCardPhysical(card, Location.valueOf("deck-extra"), true);
		p.setCount(count);
		return p;
	}

	private static Map<String, IMagicCard> needed(MagicCard... cards) {
		Map<String, IMagicCard> m = new LinkedHashMap<>();
		for (MagicCard c : cards)
			m.put(DeckAccessoriesPopulator.key(c), c);
		return m;
	}

	// ---- what the extra list lacks

	private static MagicCardPhysical proxy(MagicCard card, int count) {
		MagicCardPhysical p = entry(card, count);
		p.setProxy(true);
		return p;
	}

	public void testCoverageNamesTheMissingCards() {
		MagicCard beast = token("Beast", "3", "3");
		MagicCard treasure = token("Treasure", null, null);
		DeckAccessoriesPopulator.Coverage c = DeckAccessoriesPopulator
				.coverage(Arrays.asList(entry(beast, 1), entry(treasure, 0)), needed(beast, treasure));
		assertEquals(2, c.needed);
		assertEquals(Arrays.asList("Treasure"), c.missing);
		assertTrue(c.proxyOnly.isEmpty());
		assertEquals(Arrays.asList("Beast 3/3", "Treasure"),
				DeckAccessoriesPopulator.coverage(null, needed(beast, treasure)).missing);
	}

	public void testCoverageCountsTheProxyOnlyCards() {
		MagicCard beast = token("Beast", "3", "3");
		MagicCard treasure = token("Treasure", null, null);
		DeckAccessoriesPopulator.Coverage c = DeckAccessoriesPopulator.coverage(
				Arrays.asList(proxy(beast, 2), proxy(beast, 1), proxy(treasure, 4), entry(treasure, 1)),
				needed(beast, treasure));
		assertTrue(c.missing.isEmpty());
		assertEquals("a genuine copy is enough", Arrays.asList("Beast 3/3"), c.proxyOnly);
		assertEquals(3, c.proxies);
	}

	public void testCoverageOfADeckThatNeedsNothing() {
		DeckAccessoriesPopulator.Coverage c = DeckAccessoriesPopulator.coverage(null, needed());
		assertEquals(0, c.needed);
		assertTrue(c.missing.isEmpty());
		assertTrue(c.proxyOnly.isEmpty());
	}

	public void testCoverageListsTheCardsTheDeckDoesNotNeed() {
		MagicCard beast = token("Beast", "3", "3");
		MagicCard bear = token("Bear", "2", "2");
		MagicCard treasure = token("Treasure", null, null);
		DeckAccessoriesPopulator.Coverage c = DeckAccessoriesPopulator
				.coverage(Arrays.asList(entry(beast, 1), entry(bear, 1), entry(bear, 2), entry(treasure, 0)),
						needed(beast));
		assertEquals("listed once; a count-0 line is not there", Arrays.asList("Bear 2/2"), c.unneeded);
		assertTrue(c.missing.isEmpty());
	}

	// ---- which token is the same one

	public void testKeyIsNameAndPowerToughness() {
		assertEquals("beast|3/3", DeckAccessoriesPopulator.key(token("Beast", "3", "3")));
	}

	public void testKeyIgnoresCaseAndSpaces() {
		assertEquals(DeckAccessoriesPopulator.key(token("Beast", "3", "3")), DeckAccessoriesPopulator.key(token("  BEAST ", " 3", "3 ")));
	}

	public void testAnotherSizeIsAnotherAccessory() {
		assertFalse(DeckAccessoriesPopulator.key(token("Beast", "3", "3")).equals(DeckAccessoriesPopulator.key(token("Beast", "4", "4"))));
	}

	public void testEmblemsHaveNoPowerOrToughness() {
		assertEquals("emblem|/", DeckAccessoriesPopulator.key(token("Emblem", null, null)));
		assertEquals("|/", DeckAccessoriesPopulator.key(new MagicCard()));
	}

	// ---- adding

	public void testAMissingTokenIsAdded() {
		MagicCard beast = token("Beast", "3", "3");
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(new ArrayList<IMagicCard>(), needed(beast), false);
		assertEquals(Arrays.<IMagicCard> asList(beast), plan.add);
		assertTrue(plan.remove.isEmpty());
	}

	public void testATokenAlreadyListedIsNotAddedAgain() {
		MagicCard beast = token("Beast", "3", "3");
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(
				Arrays.asList(entry(token("Beast", "3", "3"), 0)), needed(beast), false);
		assertTrue(plan.add.isEmpty());
	}

	public void testCopiesOfAnotherPrintingCoverTheNeededToken() {
		// 2 Beasts the user owns cover the needed Beast: no new line
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(
				Arrays.asList(entry(token("Beast", "3", "3"), 2)), needed(token("Beast", "3", "3")), true);
		assertTrue(plan.add.isEmpty());
		assertTrue(plan.remove.isEmpty());
	}

	public void testANeededTokenOfAnotherSizeIsStillAdded() {
		MagicCard big = token("Beast", "4", "4");
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(
				Arrays.asList(entry(token("Beast", "3", "3"), 2)), needed(big), false);
		assertEquals(Arrays.<IMagicCard> asList(big), plan.add);
	}

	public void testSeveralNeededTokensKeepTheirOrder() {
		MagicCard a = token("Zombie", "2", "2");
		MagicCard b = token("Beast", "3", "3");
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(new ArrayList<IMagicCard>(), needed(a, b), false);
		assertEquals(Arrays.<IMagicCard> asList(a, b), plan.add);
	}

	// ---- removing

	public void testPopulateNeverRemoves() {
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(
				Arrays.asList(entry(token("Old", "1", "1"), 0)), needed(), false);
		assertTrue(plan.remove.isEmpty());
	}

	public void testRefreshRemovesACountZeroEntryTheDeckNoLongerNeeds() {
		MagicCardPhysical old = entry(token("Old", "1", "1"), 0);
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(Arrays.asList(old), needed(), true);
		assertEquals(Arrays.<IMagicCard> asList(old), plan.remove);
	}

	public void testAnEntryWithACountIsNeverRemovedWhateverTheDeckNeeds() {
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(
				Arrays.asList(entry(token("Old", "1", "1"), 3)), needed(), true);
		assertTrue(plan.remove.isEmpty());
	}

	public void testACountZeroLineNextToTheCopiesIsRemoved() {
		MagicCardPhysical zero = entry(token("Beast", "3", "3"), 0);
		MagicCardPhysical owned = entry(token("Beast", "3", "3"), 2);
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(Arrays.asList(zero, owned), needed(token("Beast", "3", "3")), true);
		assertEquals(Arrays.<IMagicCard> asList(zero), plan.remove);
		assertTrue(plan.add.isEmpty());
	}

	public void testNeededCountZeroEntryStaysAndIsNotAddedTwice() {
		MagicCardPhysical zero = entry(token("Beast", "3", "3"), 0);
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(Arrays.asList(zero), needed(token("Beast", "3", "3")), true);
		assertTrue(plan.remove.isEmpty());
		assertTrue(plan.add.isEmpty());
	}

	public void testTwoCountZeroLinesOfTheSameTokenKeepOne() {
		MagicCardPhysical first = entry(token("Beast", "3", "3"), 0);
		MagicCardPhysical second = entry(token("Beast", "3", "3"), 0);
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(Arrays.asList(first, second), needed(token("Beast", "3", "3")), true);
		assertEquals("the second line duplicates the first", Arrays.<IMagicCard> asList(second), plan.remove);
	}

	public void testRefreshAddsAndRemovesInOnePass() {
		MagicCardPhysical old = entry(token("Old", "1", "1"), 0);
		MagicCard fresh = token("Fresh", "2", "2");
		DeckAccessoriesPopulator.Plan plan = DeckAccessoriesPopulator.plan(Arrays.asList(old), needed(fresh), true);
		assertEquals(Arrays.<IMagicCard> asList(old), plan.remove);
		assertEquals(Arrays.<IMagicCard> asList(fresh), plan.add);
	}

	// ---- replaced by a card coming in

	public void testACountZeroEntryOfTheSameTokenIsReplaced() {
		MagicCardPhysical zero = entry(token("Copy", null, null), 0);
		assertEquals(Arrays.<IMagicCard> asList(zero), DeckAccessoriesPopulator.replacedBy(Arrays.asList(zero),
				Arrays.asList(token("Copy", null, null)), new ArrayList<IMagicCard>()));
	}

	public void testCopiesAndOtherTokensAreNotReplaced() {
		List<IMagicCard> listed = Arrays.<IMagicCard> asList(entry(token("Copy", null, null), 1),
				entry(token("Treasure", null, null), 0), entry(token("Beast", "4", "4"), 0));
		assertTrue(DeckAccessoriesPopulator.replacedBy(listed,
				Arrays.asList(token("Copy", null, null), token("Beast", "3", "3")), new ArrayList<IMagicCard>())
				.isEmpty());
	}

	public void testAKeptEntryIsNotReplaced() {
		MagicCardPhysical moved = entry(token("Copy", null, null), 0);
		MagicCardPhysical other = entry(token("Copy", null, null), 0);
		List<IMagicCard> res = DeckAccessoriesPopulator.replacedBy(Arrays.asList(moved, other), Arrays.asList(moved),
				Arrays.asList(moved));
		assertEquals(1, res.size());
		assertSame(other, res.get(0));
	}

	// ---- no deck

	public void testNoDeckMeansNothingToDo() {
		assertEquals(0, DeckAccessoriesPopulator.populate(null));
		int[] res = DeckAccessoriesPopulator.refresh(null);
		assertEquals(0, res[0]);
		assertEquals(0, res[1]);
		List<IMagicCard> none = new ArrayList<>();
		assertTrue(DeckAccessoriesPopulator.plan(none, needed(), true).add.isEmpty());
	}

	public void testChoosingByNamePrefersTheKindAskedFor() {
		MagicCard token = token("Twin", "1", "1");
		token.setType("Token Creature - Wizard");
		MagicCard card = token("Twin", "1", "1");
		card.setType("Creature - Wizard");
		List<MagicCard> both = Arrays.asList(token, card);
		assertEquals(Arrays.asList(card), DeckAccessoriesPopulator.ofKind(both, false));
		assertEquals(Arrays.asList(token), DeckAccessoriesPopulator.ofKind(both, true));
		assertEquals("only a token has the name", Arrays.asList(token),
				DeckAccessoriesPopulator.ofKind(Arrays.asList(token), false));
	}

	public void testARealCardDoesNotStandForTheToken() {
		MagicCard token = token("Twin", "1", "1");
		token.setType("Token Creature - Wizard");
		MagicCard card = token("Twin", "1", "1");
		card.setType("Creature - Wizard");
		assertEquals(Arrays.asList("Twin 1/1"),
				DeckAccessoriesPopulator.coverage(Arrays.asList(entry(card, 1)), needed(token)).missing);
		assertFalse(DeckAccessoriesPopulator.isSameCard(card, token));
	}
}
