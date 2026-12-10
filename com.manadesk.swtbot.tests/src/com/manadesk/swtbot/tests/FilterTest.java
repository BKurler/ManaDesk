

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - renamed Magic Assistant references to ManaDesk
 */

package com.manadesk.swtbot.tests;

import static org.eclipse.swtbot.swt.finder.SWTBotAssert.assertMatchesRegex;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.ui.views.MagicDbView;

@RunWith(SWTBotJunit4ClassRunner.class)
public class FilterTest extends AbstractSwtBotTest {
	protected void assertHasType(String pattern, String viewId) {
		bot.viewById(viewId).setFocus();
		String str = cellByHeader(bot.table(), 0, "Type");
		assertMatchesRegex(pattern, str);
	}

	@Test
	public void testFilter() throws Exception {
		bot.viewByTitle("Scryfall Database").setFocus();
		trace("test: opening filter");
		openFilterShell();
		trace("test: filter open");
		bot.tabItem("Set Filter").activate();
		trace("test: tab activated");
		bot.treeInGroup("Select visible sets").getTreeItem("Alara Reborn").check();
		trace("test: clicking OK, shells = " + shellTitles());
		bot.button("OK").click();
		trace("test: OK clicked");
		bot.sleep(2000);
		assertMatchesRegex("Anathemancer", cellByHeader(bot.table(), 0, "Name"));
	}

	@Test
	public void testFilterType() throws Exception {
		bot.viewByTitle("Scryfall Database").setFocus();
		trace("test: opening filter");
		openFilterShell();
		trace("test: filter open");
		bot.tabItem("Main Filter").activate();
		trace("test: tab activated");
		bot.textWithLabel("Type").setText("Artifact");
		trace("test: clicking OK, shells = " + shellTitles());
		bot.button("OK").click();
		trace("test: OK clicked");
		bot.sleep(2000);
		assertHasType("Artifact.*", MagicDbView.ID);
	}

	@Test
	public void testFilterType2() throws Exception {
		bot.viewByTitle("Scryfall Database").setFocus();
		bot.table().unselect();
		bot.tree().unselect();
		trace("test: opening filter");
		openFilterShell();
		trace("test: filter open");
		bot.tabItem("Main Filter").activate();
		trace("test: tab activated");
		bot.checkBox("Artifact").select();
		bot.textWithLabel("Type").setText("Creature");
		trace("test: clicking OK, shells = " + shellTitles());
		bot.button("OK").click();
		trace("test: OK clicked");
		bot.sleep(1000);
		assertHasType("Artifact Creature.*", MagicDbView.ID);
	}
}