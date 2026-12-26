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
package com.reflexit.magiccards.ui.dialogs;

import java.io.File;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.swt.graphics.PaletteData;
import org.eclipse.swt.widgets.Display;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.DeckMaterializer;
import com.reflexit.magiccards.core.model.nav.DeckMaterializer.Plan;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.magiccards.core.sync.CardCache;
import com.reflexit.unittesting.TestFileUtils;

import junit.framework.TestCase;

/** Opens the real Materialize window (JUnit Plug-in Test: it needs the workbench display). */
public class MaterializeDeckDialogTest extends TestCase {
	static final String CARD_ID = "8b069e6a-2c0e-4fc9-8e19-08bf1245a6c0"; // Mystic Decree
	private DataManager dm;
	private CardCollection deck;
	private CardCollection binder;
	private CardCollection box;

	@Override
	protected void setUp() throws Exception {
		MaterializeDeckDialog.previewImages = false; // no image download in a test
		TestFileUtils.resetDb();
		dm = DataManager.getInstance();
		deck = create("materializeUiDeck", true, true);
		deck.getStorageInfo().setBoxed(true);
		binder = create("materializeUiBinder", false, false);
		box = create("materializeUiBox", false, false);
	}

	@Override
	protected void tearDown() throws Exception {
		deck.remove();
		binder.remove();
		box.remove();
		MaterializeDeckDialog.previewImages = true;
		super.tearDown();
	}

	private CardCollection create(String name, boolean isDeck, boolean virtual) {
		CardCollection cc = dm.getModelRoot().getDeckContainer().addDeck(name, false, virtual);
		IStorageInfo info = cc.getStorageInfo();
		info.setVirtual(virtual);
		info.setType(isDeck ? IStorageInfo.DECK_TYPE : IStorageInfo.COLLECTION_TYPE);
		return cc;
	}

	private void add(CardCollection cc, int count, boolean own) {
		MagicCardPhysical c = new MagicCardPhysical(dm.getMagicDBStore().getCard(CARD_ID), cc.getLocation());
		c.setOwn(own);
		c.setCount(count);
		dm.add(c);
	}

	private static MaterializeDeckDialog open(Plan plan) {
		MaterializeDeckDialog dialog = new MaterializeDeckDialog(Display.getDefault().getActiveShell(), plan);
		dialog.setBlockOnOpen(false);
		dialog.open();
		return dialog;
	}

	public void testMaterializeIsEnabledOnlyWhenEveryCardIsCovered() {
		add(deck, 2, false);
		add(binder, 2, true);
		add(box, 2, true);
		Plan plan = DeckMaterializer.plan(deck);
		MaterializeDeckDialog dialog = open(plan);
		try {
			assertFalse("two places to take from: left to the user",
					dialog.isMaterializeEnabled());
		} finally {
			dialog.close();
		}
		plan.chooseRemaining();
		dialog = open(plan);
		try {
			assertTrue(dialog.isMaterializeEnabled());
		} finally {
			dialog.close();
		}
	}

	public void testMissingCardDisablesMaterialize() {
		add(deck, 2, false);
		add(binder, 1, true);
		MaterializeDeckDialog dialog = open(DeckMaterializer.plan(deck));
		try {
			assertFalse(dialog.isMaterializeEnabled());
		} finally {
			dialog.close();
		}
	}

	/** The report tells what each list loses, with its count before and after. */
	public void testMovedTextGivesTheCountsOfEachList() {
		add(deck, 2, false);
		add(binder, 5, true);
		Plan plan = DeckMaterializer.plan(deck);
		plan.chooseRemaining();
		String text = MaterializeDeckDialog.movedText(plan);
		assertTrue(text, text.contains("materializeUiBinder - collection: 2 cards (it had 5, now 3)"));
		assertFalse("nothing taken from it", text.contains("materializeUiBox"));
	}

	/** The preview reads the picture from the card's address into the cache file, then from that file. */
	public void testImageDataIsReadFromTheCardsPicture() throws Exception {
		File picture = File.createTempFile("materialize", ".png");
		MagicCard card = new MagicCard();
		card.setCardId("materialize-test-picture");
		card.setName("Picture");
		card.setSet("Materialize Test Set");
		File cached = null;
		try {
			ImageLoader loader = new ImageLoader();
			loader.data = new ImageData[] { new ImageData(7, 9, 24, new PaletteData(0xFF0000, 0xFF00, 0xFF)) };
			loader.save(picture.getPath(), SWT.IMAGE_PNG);
			card.set(MagicCardField.IMAGE_URL, picture.toURI().toURL().toString());
			ImageData data = MaterializeDeckDialog.imageData(card);
			cached = CardCache.downloadAndSaveImage(card, false, false);
			assertNotNull(data);
			assertEquals(7, data.width);
			assertEquals(9, data.height);
		} finally {
			picture.delete();
			if (cached != null)
				cached.delete();
		}
	}

	public void testNoImageDataForACardWithoutPicture() {
		MagicCard card = new MagicCard();
		card.setCardId("materialize-test-no-picture");
		card.setName("No picture");
		card.setSet("Materialize Test Set");
		assertNull(MaterializeDeckDialog.imageData(card));
	}

	public void testSummaryText() {
		assertEquals("2 of 2 cards selected. Ready to materialize.", MaterializeDeckDialog.summaryText(2, 2, 0, 0));
		assertEquals("0 of 1 card selected.", MaterializeDeckDialog.summaryText(1, 0, 0, 0));
		assertEquals("2 of 3 cards selected, 1 of them a proxy.", MaterializeDeckDialog.summaryText(3, 2, 1, 0));
		assertTrue(MaterializeDeckDialog.summaryText(3, 1, 0, 2).contains("2 missing"));
	}

	public void testWhyMaterializeIsGreyed() {
		assertNull(EditDeckPropertiesDialog.materializeVeto(true, true, true, false));
		assertNotNull(EditDeckPropertiesDialog.materializeVeto(false, true, true, false));
		assertNotNull(EditDeckPropertiesDialog.materializeVeto(true, false, false, false));
		assertTrue(EditDeckPropertiesDialog.materializeVeto(true, true, false, false).contains("Boxed"));
		assertTrue(EditDeckPropertiesDialog.materializeVeto(true, true, true, true).contains("read only"));
	}
}
