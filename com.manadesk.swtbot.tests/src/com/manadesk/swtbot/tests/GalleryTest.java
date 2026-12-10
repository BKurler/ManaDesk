package com.manadesk.swtbot.tests;

import static org.eclipse.swtbot.swt.finder.SWTBotAssert.assertMatchesRegex;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;

@RunWith(SWTBotJunit4ClassRunner.class)
public class GalleryTest extends AbstractSwtBotTest {
	protected void assertHasType(String pattern, String viewId) {
		bot.viewById(viewId).setFocus();
		String str = cellByHeader(bot.table(), 0, "Type");
		assertMatchesRegex(pattern, str);
	}

	@Test
	public void testFilterType() throws Exception {
		SWTBotMagicView gallery = bot.gallery();
		gallery.setFocus();
		trace("test: opening filter");
		openFilterShell();
		trace("test: filter open");
		bot.tabItem("Main Filter").activate();
		trace("test: tab activated");
		bot.textWithLabel("Type").setText("Planeswalker");
		trace("test: clicking OK, shells = " + shellTitles());
		bot.button("OK").click();
		trace("test: OK clicked");
		// assertHasType("Planeswalker.*", MagicDbView.ID);
	}

}