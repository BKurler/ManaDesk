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
package com.reflexit.magiccards.ui.utils;

import com.reflexit.magiccards.ui.dialogs.EditCardsPropertiesDialog;
import com.reflexit.magiccards.ui.dialogs.EditMagicCardPhysicalDialog;
import com.reflexit.magiccards.ui.dialogs.MagicGroupsSelectoryDialog;
import com.reflexit.magiccards.ui.dialogs.MaterializeDeckDialog;
import com.reflexit.magiccards.ui.preferences.DeckViewPreferencePage;

import junit.framework.TestCase;

/** Which help context a window gets: its own, else its superclass's. */
public class HelpContextsUiTest extends TestCase {
	private static final String HELP = "com.reflexit.magiccards.help.";

	public void testAWindowWithItsOwnLine() {
		assertEquals(HELP + "dlgmaterialize", HelpContexts.contextFor(MaterializeDeckDialog.class));
		assertEquals(HELP + "dlgeditcards", HelpContexts.contextFor(EditCardsPropertiesDialog.class));
	}

	public void testASubclassUsesItsSuperclass() {
		assertEquals(HELP + "dlgeditcards", HelpContexts.contextFor(EditMagicCardPhysicalDialog.class));
		assertEquals(HELP + "dlgfields", HelpContexts.contextFor(MagicGroupsSelectoryDialog.class));
		assertEquals(HELP + "prefs", HelpContexts.contextFor(DeckViewPreferencePage.class));
	}

	public void testAnUnknownWindowHasNone() {
		assertNull(HelpContexts.contextFor(Object.class));
	}
}
