/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - testFilterType checks the cards the Gallery shows
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.results.Result;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.manadesk.swtbot.model.SWTBotMagicView;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.ui.gallery.GalleryPreferencePage;
import com.reflexit.magiccards.ui.gallery.GalleryView;
import com.reflexit.magiccards.ui.preferences.PreferenceInitializer;

@RunWith(SWTBotJunit4ClassRunner.class)
public class GalleryTest extends AbstractSwtBotTest {
	/** The seeded artifacts; the other seeded cards are creatures and lands. */
	private static final Set<String> ARTIFACTS = new TreeSet<String>(
			Arrays.asList("Esper Cormorants", "Filigree Angel", "Firewild Borderpost"));

	/** The Gallery keeps its own filter: the other tests must not see this one. */
	@After
	public void clearGalleryFilter() {
		PreferenceInitializer.setToDefault(PreferenceInitializer.getFilterStore(GalleryPreferencePage.getId()));
	}

	@Test
	public void testFilterType() throws Exception {
		SWTBotMagicView gallery = bot.gallery();
		gallery.setFocus();
		waitForGallery(gallery, "Anathemancer", true); // a creature: shown until the filter is set
		trace("test: opening filter");
		openFilterShell();
		trace("test: filter open");
		bot.tabItem("Main Filter").activate();
		trace("test: tab activated");
		bot.textWithLabel("Type").setText("Artifact");
		trace("test: clicking OK, shells = " + shellTitles());
		bot.button("OK").click();
		trace("test: OK clicked");
		waitForGallery(gallery, "Anathemancer", false);

		Set<String> names = new TreeSet<String>();
		for (IMagicCard card : galleryCards(gallery)) {
			String type = card.getType();
			assertEquals(card.getName() + " is shown but is a " + type, true, type.contains("Artifact"));
			names.add(card.getName());
		}
		assertEquals("all the seeded artifacts are shown", true, names.containsAll(ARTIFACTS));
	}

	/** The cards the Gallery shows, after its filter. */
	private List<IMagicCard> galleryCards(SWTBotMagicView gallery) {
		final GalleryView view = (GalleryView) gallery.getViewReference().getView(false);
		return UIThreadRunnable.syncExec(new Result<List<IMagicCard>>() {
			@Override
			public List<IMagicCard> run() {
				List<IMagicCard> cards = new java.util.ArrayList<IMagicCard>();
				for (Object card : view.getFilteredStore())
					cards.add((IMagicCard) card);
				return cards;
			}
		});
	}

	/** The Gallery loads in the background: waits until it shows, or no longer shows, the card. */
	private void waitForGallery(final SWTBotMagicView gallery, final String name, final boolean shown) {
		bot.waitUntil(new DefaultCondition() {
			@Override
			public boolean test() {
				List<IMagicCard> cards = galleryCards(gallery);
				boolean found = false;
				for (IMagicCard card : cards)
					found |= name.equals(card.getName());
				return !cards.isEmpty() && found == shown;
			}

			@Override
			public String getFailureMessage() {
				return "the Gallery " + (shown ? "does not show " : "still shows ") + name + " (or is empty)";
			}
		}, 10000);
	}
}
