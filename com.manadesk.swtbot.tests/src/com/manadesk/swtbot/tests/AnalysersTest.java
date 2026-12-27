/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - static members accessed in a static way (compilation warnings)
 *     Rémi Dutil (2026) - testManaFollowsACardChange: the page was emptied when a card changed
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;

import java.util.Collections;
import java.util.LinkedHashMap;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;
import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.ModelRoot;
import com.reflexit.magiccards.ui.dnd.CopySupport;
import com.reflexit.magiccards.ui.views.Presentation;
import com.reflexit.magiccards.ui.views.lib.DeckView;

@RunWith(SWTBotJunit4ClassRunner.class)
public class AnalysersTest extends AbstractSwtBotTest {
	private static LinkedHashMap<String, Integer> deck = new LinkedHashMap<>();
	public @Rule TemporaryFolder folder = new TemporaryFolder();
	public static boolean imported = false;

	@BeforeClass
	public static void deck() {
		deck.clear();
		add("Grixis Sojourners", 2);
		add("Jund Hackblade", 2);
		add("Firewild Borderpost", 1);
		add("Bant Sureblade", 1);
		add("Swamp", 10);
		add("Forest", 10);
	}

	@Override
	public void setUp() {
		super.setUp();
		importFromClipboard();
	}

	private static void add(String string, int count) {
		deck.put(string, count);
	}

	protected static String getImportData() {
		new AnalysersTest();
		deck();
		String res = "";
		for (String string : deck.keySet()) {
			res += deck.get(string) + " " + string + "\n";
		}
		return res;
	}

	public void importFromClipboard() {
		if (imported) {
			final ModelRoot container = DataManager.getInstance().getModelRoot();
			CardCollection col = container.findCardCollectionById("imported");
			DeckView.openCollection(col, null);
			return;
		}
		imported = true;
		removeAllDecks();
		syncExec(() -> CopySupport.runCopy(withSet(getImportData())));
		importDeckFromClipboard("imported");
		SWTBotMagicView deckView = bot.deck("imported");
		deckView.switchPresentation(Presentation.TREE);
		assertEquals("Grixis Sojourners", treeCell(getFirstRowInViewTree(deckView), "Name"));

	}

	@Test
	public void testMana() {
		SWTBotView deckView = bot.viewByTitle("imported");
		deckView.bot().cTabItem("Mana").activate();
		SWTBotTree tree = bot.tree(0);
		tree.getTreeItem("Mana Curve");
		SWTBotTreeItem two = tree.expandNode("Mana Curve", "2");
		SWTBotTreeItem node = two.getNode("Jund Hackblade");
		assertEquals("2", node.cell(1));
		assertEquals("33.3%", node.cell(2));
	}

	@Test
	public void testManaFollowsACardChange() {
		SWTBotView deckView = bot.viewByTitle("imported");
		deckView.bot().cTabItem("Mana").activate();
		SWTBotTree tree = bot.tree(0);
		waitForManaCurveCount(tree, "6");
		setCount("Jund Hackblade", 3);
		try {
			waitForManaCurveCount(tree, "7");
		} finally {
			setCount("Jund Hackblade", 2); // the other tests share this deck
		}
		waitForManaCurveCount(tree, "6");
	}

	/** Changes the number of copies in the deck, as an edit in another view does. */
	private static void setCount(String name, int count) {
		CardCollection col = DataManager.getInstance().getModelRoot().findCardCollectionById("imported");
		for (IMagicCard card : col.getStore()) {
			if (card instanceof MagicCardPhysical && name.equals(card.getName())) {
				((MagicCardPhysical) card).setCount(count);
				DataManager.getInstance().update(card, Collections.singleton(MagicCardField.COUNT));
				return;
			}
		}
		throw new AssertionError(name + " is not in the deck");
	}

	/** Waits until the first row of the tree is "Mana Curve" with that many cards. */
	private static void waitForManaCurveCount(final SWTBotTree tree, final String expected) {
		bot.waitUntil(new DefaultCondition() {
			private String row;

			@Override
			public boolean test() throws Exception {
				row = tree.rowCount() == 0 ? "no row" : tree.cell(0, 0) + " " + tree.cell(0, 1);
				return row.equals("Mana Curve " + expected);
			}

			@Override
			public String getFailureMessage() {
				return "the Mana tab shows '" + row + "' instead of 'Mana Curve " + expected + "'";
			}
		});
	}

	@Test
	public void testCreates() {
		SWTBotView deckView = bot.viewByTitle("imported");
		deckView.bot().cTabItem("Creatures").activate();
		SWTBotTree tree = bot.tree(0);
		SWTBotTreeItem creatures = tree.expandNode("Creature");
		// the analyser groups by the whole type line ("Creature \u2014 Zombie Ogre"), one node per type
		SWTBotTreeItem zombies = creatures.getNode(findNodeText(creatures, "Zombie Ogre"));
		assertEquals("2", zombies.cell(1));
		zombies.getNode("Grixis Sojourners");
	}

	/** The text of the child of this node that contains the given text (the exact label has a dash). */
	private static String findNodeText(SWTBotTreeItem parent, String part) {
		for (String name : parent.getNodes())
			if (name.contains(part))
				return name;
		throw new org.eclipse.swtbot.swt.finder.exceptions.WidgetNotFoundException(
				"No node containing '" + part + "' in " + parent.getNodes());
	}

	@Test
	public void testColors() {
		SWTBotView deckView = bot.viewByTitle("imported");
		deckView.bot().cTabItem("Colors").activate();
		SWTBotTree tree = bot.tree(0);
		SWTBotTreeItem two = tree.expandNode("Color", "Red-Green");
		SWTBotTreeItem node = two.getNode("Firewild Borderpost");
		assertEquals("1", node.cell(1));
		assertEquals("16.7%", node.cell(2));
	}

	@Test
	public void testLegality() {
		SWTBotView deckView = bot.viewByTitle("imported");
		deckView.bot().cTabItem("Legality").activate();
		SWTBotTree tree = bot.tree(0);
		SWTBotTreeItem two = tree.expandNode("Main Deck");
		SWTBotTreeItem node = two.getNode("Forest");
		assertEquals("10", node.cell(1));
		assertEquals("Standard", node.cell(3));
	}

	@Test
	public void testAbilities() {
		SWTBotView deckView = bot.viewByTitle("imported");
		deckView.bot().cTabItem("Abilities").activate();
		SWTBotTree tree = bot.tree(0);
		SWTBotTreeItem two = tree.expandNode("Ability", "Keyword Ability", "Haste");
		SWTBotTreeItem node = two.getNode("Jund Hackblade");
		assertEquals("2", node.cell(1));
		// the percentage depends on the abilities of every card of the real deck; the seeded cards
		// only carry the ones used here, so only the count is checked
	}
}
