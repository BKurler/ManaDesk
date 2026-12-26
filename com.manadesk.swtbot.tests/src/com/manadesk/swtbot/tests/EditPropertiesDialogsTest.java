/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - "Boxed Deck" is answered when Boxed is ticked, no longer after OK
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCombo;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.CollectionType;
import com.reflexit.magiccards.core.model.nav.CardCollection;

/**
 * Edit Properties... of a deck and of a collection: what is set (boxed, description, default format, collection
 * type, unsorted) is kept and shown again when the dialog is reopened; Cancel keeps nothing. Runs as a JUnit
 * Plug-in Test (SwtBotTests.launch), in the {@link SwtBotMagicTests} suite.
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class EditPropertiesDialogsTest extends AbstractSwtBotTest {
	private static final String BOXED = "Boxed (physically pulled together)";
	private static final String UNSORTED = "Unsorted - keep the manual card order and do not merge identical cards";
	private static final String ELLIPSIS = "…";
	private static final String COLLECTION = "swtbotPropCol";
	private static final String DESCRIPTION = "swtbot description";

	@Before
	public void clean() {
		removeAllDecks();
		removeCollection();
	}

	@After
	public void cleanUp() {
		closeStrayDialogs();
		removeAllDecks();
		removeCollection();
	}

	private static void removeCollection() {
		CardCollection c = DataManager.getInstance().getModelRoot().findCardCollectionById(COLLECTION);
		if (c != null)
			c.remove();
	}

	private SWTBotShell openDeckProperties(String deck) {
		return openFromNavigatorMenu(navigatorNode("Decks", deck), "Edit Properties...", "Edit Deck");
	}

	private void ok(SWTBotShell dialog) {
		clickAsync(dialog.bot().button("OK"));
		bot.waitUntil(Conditions.shellCloses(dialog), 15000);
	}

	/** Ticking Boxed asks "Boxed Deck" right away: confirmed with its OK, the properties dialog stays open. */
	private void tickBoxed(SWTBotShell dialog, SWTBotCheckBox boxed) {
		boxed.click();
		bot.waitUntil(Conditions.shellIsActive("Boxed Deck"), 10000);
		SWTBotShell question = bot.shell("Boxed Deck");
		question.bot().button("OK").click();
		bot.waitUntil(Conditions.shellCloses(question), 10000);
		assertTrue("the properties dialog stays open", dialog.isOpen());
		assertTrue("Boxed stays ticked once confirmed", boxed.isChecked());
	}

	/** Boxed, the description and the default format of a deck are kept. */
	@Test
	public void testDeckPropertiesAreKept() {
		createDeck("propKeep");
		SWTBotShell dialog = openDeckProperties("propKeep");
		SWTBotCheckBox boxed = dialog.bot().checkBox(BOXED);
		assertTrue("Boxed is available for a virtual deck", boxed.isEnabled());
		if (!boxed.isChecked())
			tickBoxed(dialog, boxed);
		dialog.bot().textInGroup("Description").setText(DESCRIPTION);
		SWTBotCombo format = dialog.bot().comboBoxWithLabel("Default Format:");
		assertTrue("formats are offered", format.itemCount() > 1);
		format.setSelection(1);
		String chosen = format.getText();
		ok(dialog);

		dialog = openDeckProperties("propKeep");
		try {
			assertTrue("Boxed was kept", dialog.bot().checkBox(BOXED).isChecked());
			assertEquals("the description was kept", DESCRIPTION, dialog.bot().textInGroup("Description").getText());
			assertEquals("the default format was kept", chosen, dialog.bot().comboBoxWithLabel("Default Format:").getText());
		} finally {
			dialog.bot().button("Cancel").click();
			bot.waitUntil(Conditions.shellCloses(dialog), 10000);
		}
	}

	/** Cancel keeps nothing of what was typed. */
	@Test
	public void testCancelKeepsNothing() {
		createDeck("propCancel");
		SWTBotShell dialog = openDeckProperties("propCancel");
		SWTBotCheckBox boxed = dialog.bot().checkBox(BOXED);
		boolean before = boxed.isChecked();
		assertFalse("a new deck is not boxed", before);
		tickBoxed(dialog, boxed);
		dialog.bot().textInGroup("Description").setText(DESCRIPTION);
		dialog.bot().button("Cancel").click();
		bot.waitUntil(Conditions.shellCloses(dialog), 10000);

		dialog = openDeckProperties("propCancel");
		try {
			assertEquals("Boxed is unchanged", before, dialog.bot().checkBox(BOXED).isChecked());
			assertFalse("the description was not kept", DESCRIPTION.equals(dialog.bot().textInGroup("Description").getText()));
		} finally {
			dialog.bot().button("Cancel").click();
			bot.waitUntil(Conditions.shellCloses(dialog), 10000);
		}
	}

	/** A collection changes type (Standard to For Trade) and becomes Unsorted; both are shown again. */
	@Test
	public void testCollectionTypeAndUnsortedAreKept() {
		SWTBotShell wizard = openFromNavigatorMenu(navigatorNode("Collections"), "New Collection" + ELLIPSIS,
				"New Collection");
		wizard.bot().textWithLabel("Name:").setText(COLLECTION);
		wizard.bot().radio(CollectionType.STANDARD.getLabel()).click();
		wizard.bot().button("Finish").click();
		bot.waitUntil(Conditions.shellCloses(wizard), 5000);
		assertNotNull(DataManager.getInstance().getModelRoot().findCardCollectionById(COLLECTION));

		SWTBotShell dialog = openFromNavigatorMenu(navigatorNode("Collections", COLLECTION), "Edit Properties...",
				"Edit Collection");
		assertTrue("the current type is selected", dialog.bot().radio(CollectionType.STANDARD.getLabel()).isSelected());
		dialog.bot().radio(CollectionType.FOR_TRADE.getLabel()).click();
		SWTBotCheckBox unsorted = dialog.bot().checkBox(UNSORTED);
		if (unsorted.isEnabled() && !unsorted.isChecked())
			unsorted.click();
		boolean unsortedSet = unsorted.isChecked();
		ok(dialog);

		dialog = openFromNavigatorMenu(navigatorNode("Collections", COLLECTION), "Edit Properties...",
				"Edit Collection");
		try {
			assertTrue("the new type was kept", dialog.bot().radio(CollectionType.FOR_TRADE.getLabel()).isSelected());
			assertEquals("Unsorted was kept", unsortedSet, dialog.bot().checkBox(UNSORTED).isChecked());
		} finally {
			dialog.bot().button("Cancel").click();
			bot.waitUntil(Conditions.shellCloses(dialog), 10000);
		}
	}
}
