/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *     Rémi Dutil (2026) - renamed Magic Assistant references to ManaDesk
 *     Rémi Dutil (2026) - AddCommandsTest (Insert and Add to Active Collection)
 *     Rémi Dutil (2026) - DrawPageTableTest (game type asked first, End Turn for the active player)
 *     Rémi Dutil (2026) - BrowseWebsiteLiveTest (moved from the UI tests), last: it is long and needs the internet
 *******************************************************************************/
package com.manadesk.swtbot.tests;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;

import com.reflexit.magiccards.ui.MagicUIActivator;

@RunWith(Suite.class)
@Suite.SuiteClasses({ //
		//
		FilterTest.class, //
		CreateDeck.class, //
		RenameDeck.class, //
		ImportDeckTest.class, //
		GroupByCost.class, //
		OverwriteDeckCheck.class, //
		EnterDeck.class,//
		AnalysersTest.class, //
		GalleryTest.class, //
		NewAndImportDeckTest.class, //
		NavigatorWizardsTest.class, //
		DeckTabsTest.class, //
		PreferencePagesTest.class, //
		EditCardAndExportTypesTest.class, //
		ExportFilesTest.class, //
		DeleteAndBackupTest.class, //
		ExportOptionsTest.class, //
		EditPropertiesDialogsTest.class, //
		ExporterEditorTest.class, //
		NavigatorMoveToTest.class, //
		FieldSelectorDialogsTest.class, //
		EditSeveralCardsTest.class, //
		WebFavoritesPreferenceTest.class, //
		DrawPageTest.class, //
		DrawPageTableTest.class, //
		ViewsSmokeTest.class, //
		CardCountCommandsTest.class, //
		AddCommandsTest.class, //
		ProxierViewTest.class, //
		PresentationsAndGroupingTest.class, //
		MoveCopySplitTest.class, //
		QuickFilterAndFindTest.class, //
		CardFollowingViewsTest.class, //
		RcpMenusTest.class, //
		MonetizationTest.class, //
		BrowseWebsiteLiveTest.class, //
})
public class SwtBotMagicTests {
	{
		System.setProperty("junit.testing", "true");
		MagicUIActivator.TRACE_TESTING = true;
	}
}
