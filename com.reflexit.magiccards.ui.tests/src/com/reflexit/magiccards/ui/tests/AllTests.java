/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - registered DeckExportPageSelectionTest
 *     Rémi Dutil (2026) - registered EditCardsPropertiesDialogFinishTest
 *     Rémi Dutil (2026) - registered DeckColumnCollectionTest
 *     Rémi Dutil (2026) - registered CollectorColumnCollectionTest and InstancesColumnCollectionTest
 *     Rémi Dutil (2026) - registered DigitalColumnTest, DigitalBlockMessageTest
 *     Rémi Dutil (2026) - registered CardsNavigatorLabelProviderTest
 *     Rémi Dutil (2026) - registered CardsNavigatorContentProviderTest
 *     Rémi Dutil (2026) - registered CardsNavigatorViewTest
 *     Rémi Dutil (2026) - registered EditCardsPropertiesDialogImageTest
 *     Rémi Dutil (2026) - registered BrowseWebsiteLiveTest, by explicit
 *                         request - unlike every other test here, it needs a
 *                         live network connection and a real display, and
 *                         re-checks DeckTextExtractor's own real-site parsing
 *                         against today's actual pages rather than a frozen
 *                         fixture (see that class' own header) - a normal run
 *                         of this suite now takes noticeably longer and can
 *                         fail for reasons outside this codebase (a site's
 *                         own layout changing, no network access).
 *     Rémi Dutil (2026) - moved BrowseWebsiteLiveTest from its own
 *                         com.reflexit.magiccards.ui.web package (mirroring
 *                         BrowseWebsiteDialog's own main-plugin package) into
 *                         this one, alongside AllTests itself - it doesn't
 *                         cleanly mirror any single main-code class the way
 *                         EditCardsPropertiesDialogFinishTest/
 *                         DeckExportPageSelectionTest do (it spans
 *                         BrowseWebsiteDialog, WebFavoritesStore and
 *                         DeckTextExtractor), same as the other tests
 *                         already here with no explicit import
 *                         (UnsortedCopyPositionTest, PrintOrderSortTest, ...).
 *     Rémi Dutil (2026) - registered ForTradeCountColumnTest, ForTradeImportNoteTest, PreviewPopulatedColumnsTest
 *     Rémi Dutil (2026) - registered DeclaredLanguageOrderTest, ErrorTextOrderTest, MismatchPickTest, PreviewTableViewerSortTest, PreviewCommentColumnTest
 *     Rémi Dutil (2026) - registered GalleryHtmlBuilderTest, ProgressColumnTest, ContentProvidersTest, ColumnCollectionTest, UtilsTest, ImageCacheTest, StatusDotsTest, SymbolRendererTest, MagicCardTransferTest and MagicDeckTransferTest (moved from the former ui.tests module)
 *     Rémi Dutil (2026) - registered UpdateSiteOverrideTest
 *     Rémi Dutil (2026) - registered UnsortActionDefaultOrderTest
 *     Rémi Dutil (2026) - registered PreferenceInitializerSaveNowTest and ExportDeckSortTest
 *     Rémi Dutil (2026) - registered UpdateDbHandlerUpToDateTest
 *     Rémi Dutil (2026) - registered KeyBindingsTest, ScreenShotRegionTest, CardDescViewReloadTest
 *     Rémi Dutil (2026) - registered CurrencyChoicesTest, RedrawPricesTest
 *     Rémi Dutil (2026) - registered InPlaceUpdateTest
 *     Rémi Dutil (2026) - registered AddToLibraryHandlerTest
 *     Rémi Dutil (2026) - registered TableTopLayoutTest, TableTopViewerTest, DrawPageRulesTest, DrawTableLayoutTest and NewGameDialogTest
 *     Rémi Dutil (2026) - registered EditionsCompositeFilteredTreeTest, ColumnFieldEditorFilteredTreeTest, SimpleTableViewerNoSorterTest
 *     Rémi Dutil (2026) - registered MaterializeDeckDialogTest
 *     Rémi Dutil (2026) - registered HelpContextsUiTest
 *     Rémi Dutil (2026) - registered ExportDeckJobTest
 *     Rémi Dutil (2026) - registered ExporterAndPickerDialogsTest
 *     Rémi Dutil (2026) - registered ImageCreatorDisplayTest, ImportPageClosedTest; moved BrowseWebsiteLiveTest to the SWTBot tests
 *     Rémi Dutil (2026) - registered WorkspaceChooserDependenciesTest
 *     Rémi Dutil (2026) - registered DeckOverviewColumnsTest
 *     Rémi Dutil (2026) - CardSelectionSourceTest added
 */

package com.reflexit.magiccards.ui.tests;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;

import com.reflexit.magiccards.ui.actions.UnsortActionDefaultOrderTest;
import com.reflexit.magiccards.ui.commands.KeyBindingsTest;
import com.reflexit.magiccards.ui.commands.AddToLibraryHandlerTest;
import com.reflexit.magiccards.ui.commands.ScreenShotRegionTest;
import com.reflexit.magiccards.ui.views.card.CardDescViewReloadTest;
import com.reflexit.magiccards.ui.views.InPlaceUpdateTest;
import com.reflexit.magiccards.ui.commands.UpdateDbHandlerUpToDateTest;
import com.reflexit.magiccards.ui.preferences.PreferenceInitializerSaveNowTest;
import com.reflexit.magiccards.ui.views.analyzers.ExportDeckSortTest;
import com.reflexit.magiccards.ui.dnd.MagicCardTransferTest;
import com.reflexit.magiccards.ui.gallery.GalleryHtmlBuilderTest;
import com.reflexit.magiccards.ui.views.nav.MagicDeckTransferTest;
import com.reflexit.magiccards.ui.utils.ImageCacheTest;
import com.reflexit.magiccards.ui.utils.ImageCreatorDisplayTest;
import com.reflexit.magiccards.ui.utils.StatusDotsTest;
import com.reflexit.magiccards.ui.utils.SymbolRendererTest;
import com.reflexit.magiccards.ui.utils.UtilsTest;
import com.reflexit.magiccards.ui.view.model.ContentProvidersTest;
import com.reflexit.magiccards.ui.views.columns.ColumnCollectionTest;
import com.reflexit.magiccards.ui.views.collector.ProgressColumnTest;
import com.reflexit.magiccards.ui.dialogs.EditCardsPropertiesDialogFinishTest;
import com.reflexit.magiccards.ui.dialogs.EditCardsPropertiesDialogImageTest;
import com.reflexit.magiccards.ui.dialogs.EditDeckPropertiesDialogBoxedTest;
import com.reflexit.magiccards.ui.dialogs.MaterializeDeckDialogTest;
import com.reflexit.magiccards.ui.dialogs.ExporterAndPickerDialogsTest;
import com.reflexit.magiccards.ui.utils.HelpContextsUiTest;
import com.reflexit.magiccards.ui.views.nav.CardsNavigatorContentProviderTest;
import com.reflexit.magiccards.ui.views.nav.CardsNavigatorLabelProviderTest;
import com.reflexit.magiccards.ui.views.nav.CardsNavigatorViewTest;
import com.reflexit.magiccards.ui.preferences.CurrencyChoicesTest;
import com.reflexit.magiccards.ui.preferences.DigitalBlockMessageTest;
import com.reflexit.magiccards.ui.views.RedrawPricesTest;
import com.reflexit.magiccards.ui.views.columns.DigitalColumnTest;
import com.reflexit.magiccards.ui.views.columns.ForTradeCountColumnTest;
import com.reflexit.magiccards.ui.exportWizards.DeckExportPageSelectionTest;
import com.reflexit.magiccards.ui.exportWizards.DeclaredLanguageOrderTest;
import com.reflexit.magiccards.ui.exportWizards.ErrorTextOrderTest;
import com.reflexit.magiccards.ui.exportWizards.ForTradeImportNoteTest;
import com.reflexit.magiccards.ui.exportWizards.MismatchPickTest;
import com.reflexit.magiccards.ui.exportWizards.PreviewCommentColumnTest;
import com.reflexit.magiccards.ui.exportWizards.PreviewPopulatedColumnsTest;
import com.reflexit.magiccards.ui.exportWizards.PreviewTableViewerSortTest;
import com.reflexit.magiccards.ui.exportWizards.ImportNameDiagnosisTest;
import com.reflexit.magiccards.ui.exportWizards.ImportPageClosedTest;
import com.reflexit.magiccards.ui.view.model.RootTreeViewerContentProviderTest;
import com.reflexit.magiccards.ui.view.model.TreeViewerContentProviderTest;
import com.reflexit.magiccards.ui.widgets.ContextAssistTest;
import com.reflexit.magiccards.ui.views.SimpleTableViewerNoSorterTest;
import com.reflexit.magiccards.ui.views.editions.EditionsCompositeFilteredTreeTest;
import com.reflexit.magiccards.ui.preferences.feditors.ColumnFieldEditorFilteredTreeTest;
import com.reflexit.magiccards.ui.views.ViewSettingsTest;
import com.reflexit.magiccards.ui.views.lib.ListViewSettingsTest;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayoutTest;
import com.reflexit.magiccards.ui.views.tabletop.TableTopViewerTest;
import com.reflexit.magiccards.ui.views.analyzers.DrawPageRulesTest;
import com.reflexit.magiccards.ui.views.analyzers.DrawTableLayoutTest;
import com.reflexit.magiccards.ui.views.analyzers.NewGameDialogTest;
import com.reflexit.magiccards.ui.views.analyzers.NewGameDeckLabelTest;
import com.reflexit.magiccards.ui.views.tabletop.TableTopStackTest;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLibrarySearchTest;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayoutStackInvariantsTest;
import com.reflexit.magiccards.ui.views.tabletop.TableTopCanvasStackTest;
import com.reflexit.magiccards.ui.views.tabletop.TableTopSingleRowTest;
import com.reflexit.magiccards.ui.views.tabletop.TableTopHandFitTest;
import com.reflexit.magiccards.ui.views.tabletop.TableTopButtonsAlignTest;
import com.reflexit.magiccards.ui.views.tabletop.TableTopTurnMarkTest;
import com.reflexit.magiccards.ui.views.lib.DeckViewFamilyActionsTest;
import com.reflexit.magiccards.ui.views.analyzers.DrawPageStackRulesTest;
import com.reflexit.magiccards.ui.views.LastUsedDestinationTest;
import com.reflexit.magiccards.ui.jobs.ExportDeckJobTest;
import com.reflexit.magiccards.ui.views.CardSelectionSourceTest;

@RunWith(Suite.class)
@SuiteClasses({ TreeViewerContentProviderTest.class, RootTreeViewerContentProviderTest.class,
		UnsortedCopyPositionTest.class, ImportNameDiagnosisTest.class, ImportPageClosedTest.class, DeclaredLanguageOrderTest.class, ErrorTextOrderTest.class,
		MismatchPickTest.class, PreviewTableViewerSortTest.class, PreviewCommentColumnTest.class, PreviewPopulatedColumnsTest.class,
		PrintOrderSortTest.class,
		PrintingsColumnCollectionTest.class, InstanceLocationSortTest.class, DeckExportPageSelectionTest.class,
		EditCardsPropertiesDialogFinishTest.class, EditCardsPropertiesDialogImageTest.class, EditDeckPropertiesDialogBoxedTest.class, MaterializeDeckDialogTest.class, HelpContextsUiTest.class, ExporterAndPickerDialogsTest.class, DeckColumnCollectionTest.class, CollectorColumnCollectionTest.class, InstancesColumnCollectionTest.class, ViewSettingsTest.class, ListViewSettingsTest.class, ContextAssistTest.class,
		EditionsCompositeFilteredTreeTest.class, SimpleTableViewerNoSorterTest.class, ColumnFieldEditorFilteredTreeTest.class,
		DigitalColumnTest.class, ForTradeCountColumnTest.class, ForTradeImportNoteTest.class, DigitalBlockMessageTest.class, CardsNavigatorLabelProviderTest.class,
		CardsNavigatorContentProviderTest.class, CardsNavigatorViewTest.class,
		GalleryHtmlBuilderTest.class, ProgressColumnTest.class, ContentProvidersTest.class, ColumnCollectionTest.class, UtilsTest.class,
		ImageCacheTest.class, ImageCreatorDisplayTest.class, StatusDotsTest.class, SymbolRendererTest.class, MagicCardTransferTest.class,
		MagicDeckTransferTest.class,
		UpdateSiteOverrideTest.class, UnsortActionDefaultOrderTest.class,
		PreferenceInitializerSaveNowTest.class, ExportDeckSortTest.class, UpdateDbHandlerUpToDateTest.class, KeyBindingsTest.class, ScreenShotRegionTest.class, AddToLibraryHandlerTest.class, CardDescViewReloadTest.class, InPlaceUpdateTest.class, CurrencyChoicesTest.class, RedrawPricesTest.class,
		TableTopLayoutTest.class, TableTopViewerTest.class, DrawPageRulesTest.class, DrawTableLayoutTest.class, NewGameDialogTest.class, NewGameDeckLabelTest.class, TableTopStackTest.class, TableTopLibrarySearchTest.class, TableTopLayoutStackInvariantsTest.class, TableTopCanvasStackTest.class, TableTopSingleRowTest.class, TableTopHandFitTest.class, TableTopButtonsAlignTest.class, TableTopTurnMarkTest.class, DeckViewFamilyActionsTest.class, DrawPageStackRulesTest.class, LastUsedDestinationTest.class, ExportDeckJobTest.class,
		WorkspaceChooserDependenciesTest.class, com.reflexit.magiccards.ui.views.overview.DeckOverviewColumnsTest.class,
 CardSelectionSourceTest.class })
public class AllTests {
}
