/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *     Rémi Dutil (2026) - added MagicCardImageUrlTest
 *     Rémi Dutil (2026) - added the coverage-gap tests (ReportType delegate loading, currency load, GatherHelper, expandGroups, DbFileCardStore.getCards)
 *     Rémi Dutil (2026) - re-enabled a commented-out test
 *     Rémi Dutil (2026) - added SingleFileCardStoragePropertiesTest
 *     Rémi Dutil (2026) - added SanctionedPlayReadinessTest, SanctionedPlayReadinessDeckTest and CopyLimitTest
 *     Rémi Dutil (2026) - SanctionedPlayReadiness tests are now DeckReadinessTest and DeckReadinessDeckTest
 *******************************************************************************/

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - added WebUtilsTest.
 *     Rémi Dutil (2026) - added FormatTest (format shapes + Commander color
 *                         identity rule) - it was never registered.
 *     Rémi Dutil (2026) - registered nine tests that existed but never ran
 *                         (Condition, Finish, Proxy, set rename, storage, SVG, two imports).
 *     Rémi Dutil (2026) - added ReportTypeTest, CardStoreUtilsStatsTest, EditionTest and
 *                         EditionsAliasesTest, ParseScryFallSetsRecordTest and
 *                         DbMultiFileCardStoreHandlerTest, ProgressMonitorTest, CardGroupStructureTest,
 *                         SortOrderStateTest, MagicCardComparatorFieldsTest, FormatValidationTest and
 *                         DeckAccessoriesDbTest, CardCacheTest, ScryfallRulingsTest, ScryfallBulkCacheTest,
 *                         DeckAccessoriesPopulatorTest, SvgRasterizerRenderTest,
 *                         SymbolConverterTest, CachedFileTest and EditionFileCacheTest.
 *     Rémi Dutil (2026) - registered SortOrderNewestFirstTest and LocationNavigatorOrderTest
 *     Rémi Dutil (2026) - registered CollectorNumberIdTest
 *     Rémi Dutil (2026) - registered TestFileUtilsFormatterTagsTest
 *     Rémi Dutil (2026) - registered AbstractFilteredCardStoreListenerTest
 *     Rémi Dutil (2026) - registered AbstractPriceProviderGetSizeTest
 *     Rémi Dutil (2026) - removed WorkspaceUrlConversionTest (its subject, the legacy workspace file code, is gone)
 *     Rémi Dutil (2026) - registered DeckMaterializerTest
 *     Rémi Dutil (2026) - registered ColumnsCsvExportDelegateTest
 *     Rémi Dutil (2026) - registered ExporterSettingsTest
 *     Rémi Dutil (2026) - registered DeckProxiesTest, DeckOverviewTest and DeckOverviewDeckTest
 *     Rémi Dutil (2026) - registered CardFacesDbTest
 */

package com.reflexit.magiccards.core.test;

import junit.framework.JUnit4TestAdapter;
import junit.framework.Test;
import junit.framework.TestSuite;

import org.junit.runner.RunWith;
import org.junit.runners.AllTests;

import com.reflexit.magiccards.core.DataManagerTest;
import com.reflexit.magiccards.core.FileUtilsTest;
import com.reflexit.magiccards.core.exports.ExportImportSuite;
import com.reflexit.magiccards.core.model.AbilitiesTest;
import com.reflexit.magiccards.core.model.CardFacesTest;
import com.reflexit.magiccards.core.model.CardGroupTest;
import com.reflexit.magiccards.core.model.DeckAccessoriesTest;
import com.reflexit.magiccards.core.model.CollectorNumberIdTest;
import com.reflexit.magiccards.core.model.CollectorNumberTest;
import com.reflexit.magiccards.core.model.ColorsTest;
import com.reflexit.magiccards.core.model.EditionsTest;
import com.reflexit.magiccards.core.model.GrouppingPerformanceTest;
import com.reflexit.magiccards.core.model.LegalityMapTest;
import com.reflexit.magiccards.core.model.MagicCardComparatorTest;
import com.reflexit.magiccards.core.model.MagicCardFilterTest;
import com.reflexit.magiccards.core.model.MagicCardImageUrlTest;
import com.reflexit.magiccards.core.model.MagicCardListTest;
import com.reflexit.magiccards.core.model.MagicCardTest;
import com.reflexit.magiccards.core.model.MagicCardTest_failure_1;
import com.reflexit.magiccards.core.model.MagicCardTest_failure_2;
import com.reflexit.magiccards.core.model.PlayingDeckTest;
import com.reflexit.magiccards.core.model.PlayingDeckStartTest;
import com.reflexit.magiccards.core.model.PlayingDeckSharedStackTest;
import com.reflexit.magiccards.core.model.MagicCardGameRulesTest;
import com.reflexit.magiccards.core.model.SortOrderTest;
import com.reflexit.magiccards.core.model.nav.CardElementTest;
import com.reflexit.magiccards.core.model.nav.NewCardCollectionSettingsTest;
import com.reflexit.magiccards.core.model.nav.CardOrganizerTest;
import com.reflexit.magiccards.core.model.storage.AbstractFilteredCardStoreListenerTest;
import com.reflexit.magiccards.core.model.storage.AbstractFilteredCardStoreTest;
import com.reflexit.magiccards.core.model.storage.CardCollectionStoreObjectTest;
import com.reflexit.magiccards.core.model.storage.CollectionStoreTest;
import com.reflexit.magiccards.core.model.storage.DbMultiFileCardStoreTest;
import com.reflexit.magiccards.core.model.storage.DeckStoreTest;
import com.reflexit.magiccards.core.model.storage.MultiFileCollectionStoreTest;
import com.reflexit.magiccards.core.model.utils.CardStoreUtilsTest;
import com.reflexit.magiccards.core.sync.AccessoryExtractorTest;
import com.reflexit.magiccards.core.sync.ScryfallBulkSplitTest;
import com.reflexit.magiccards.core.sync.WebUtilsTest;
import com.reflexit.magiccards.core.exports.BuyListFormatTest;
import com.reflexit.magiccards.core.model.nav.DeckMaterializerTest;
import com.reflexit.magiccards.core.model.nav.DeckNeedsTest;
import com.reflexit.magiccards.core.seller.PriceSourcesTest;
import com.reflexit.magiccards.core.model.utils.SearchStringTokenizerTest;
import com.reflexit.magiccards.core.xml.MagicXmlHandlerTest;


@RunWith(AllTests.class)
public class AllLocalTests {
	public static Test suite() {
		TestSuite suite = new TestSuite("Test for com.reflexit.magiccards.core.test.local");
		// $JUnit-BEGIN$
		// import
		suite.addTest(new JUnit4TestAdapter(ExportImportSuite.class));
		// core
		suite.addTestSuite(MagicCardTest.class);
		suite.addTestSuite(MagicCardTest_failure_1.class);
		suite.addTestSuite(MagicCardTest_failure_2.class);
		suite.addTestSuite(DbMultiFileCardStoreTest.class);
		suite.addTestSuite(MultiFileCollectionStoreTest.class);
		suite.addTestSuite(CardOrganizerTest.class);
		suite.addTestSuite(AbstractFilteredCardStoreTest.class);
		suite.addTestSuite(AbstractFilteredCardStoreListenerTest.class);
		suite.addTestSuite(DeckStoreTest.class);
		suite.addTestSuite(CardCollectionStoreObjectTest.class);
		suite.addTestSuite(CollectionStoreTest.class);
		suite.addTestSuite(MagicCardFilterTest.class);
		suite.addTestSuite(CardFacesTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.CardFacesDbTest.class);
		suite.addTestSuite(MagicCardImageUrlTest.class);
		suite.addTestSuite(MagicXmlHandlerTest.class);
		suite.addTestSuite(DataManagerTest.class);
		suite.addTestSuite(NewCardCollectionSettingsTest.class);
		suite.addTestSuite(FileUtilsTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.locale.NLSLocalTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.monitor.SubProgressAccountingTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.MagicLoggerTest.class);
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.MagicLoggerLogServiceTest.class));
		suite.addTestSuite(CardTextNL1Test.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.xml.SingleFileCardStoragePropertiesTest.class);
		suite.addTestSuite(CardElementTest.class);
		suite.addTestSuite(CardGroupTest.class);
		suite.addTest(new JUnit4TestAdapter(ColorsTest.class));
		suite.addTest(new JUnit4TestAdapter(CollectorNumberTest.class));
		suite.addTest(new JUnit4TestAdapter(CollectorNumberIdTest.class));
		suite.addTestSuite(SortOrderTest.class);
		suite.addTestSuite(SearchStringTokenizerTest.class);
		suite.addTest(new JUnit4TestAdapter(CardStoreUtilsTest.class));
		suite.addTestSuite(MagicCardComparatorTest.class);
		suite.addTestSuite(LegalityMapTest.class);
		suite.addTestSuite(AbilitiesTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.CardTraitsTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.ExtendedColorIdentityTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.CardTypesProposalsTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.ScryfallReferenceTest.class);
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.sync.ScryfallCardFactsTest.class));
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.sync.ScryfallFacesTest.class));
		suite.addTest(new JUnit4TestAdapter(MagicCardListTest.class));
		suite.addTest(new JUnit4TestAdapter(PlayingDeckTest.class));
		suite.addTest(new JUnit4TestAdapter(PlayingDeckStartTest.class));
		suite.addTest(new JUnit4TestAdapter(PlayingDeckSharedStackTest.class));
		suite.addTest(new JUnit4TestAdapter(MagicCardGameRulesTest.class));
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.model.GameCountersTest.class));
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.model.PlayerMarkersTest.class));
		suite.addTest(new JUnit4TestAdapter(ScryfallBulkSplitTest.class));
		suite.addTest(new JUnit4TestAdapter(AccessoryExtractorTest.class));
		suite.addTest(new JUnit4TestAdapter(WebUtilsTest.class));
		suite.addTest(new JUnit4TestAdapter(BuyListFormatTest.class));
		suite.addTestSuite(DeckNeedsTest.class);
		suite.addTestSuite(DeckMaterializerTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.nav.CollectionTypeTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.IssueReportTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.ManaBoxCsvTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.DeckBoxCsvTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.CockatriceTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.MoxfieldTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.DeckstatsTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.TappedOutCsvTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.ArchidektTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.SetCodePriorityTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.ImportLanguageResolveTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.LanguageMarkTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.ExportTypeOrderTest.class);
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.exports.ColumnsCsvExportDelegateTest.class));
		suite.addTestSuite(com.reflexit.magiccards.core.exports.ExporterSettingsTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.ReportTypeDelegateLoadingTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.CurrencyConvertorLoadTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.GatherHelperTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.DataManagerExpandGroupsTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.storage.DbFileCardStoreGetCardsTest.class);
		suite.addTest(new JUnit4TestAdapter(PriceSourcesTest.class));
		suite.addTestSuite(com.reflexit.magiccards.core.seller.AbstractPriceProviderGetSizeTest.class);
		suite.addTest(new JUnit4TestAdapter(DeckAccessoriesTest.class));
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.model.LocationExtraTest.class));
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.model.LocationNavigatorOrderTest.class));
		suite.addTestSuite(com.reflexit.magiccards.core.legality.FormatTest.class);
		// editions
		suite.addTestSuite(EditionsTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.DigitalCardsTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.DigitalRulesTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.DigitalViewsTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.exports.ImportForceKindTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.nav.DeckFormatInheritTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.EditionComingSoonTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.ParseScryFallSetsTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.xml.HiddenDigitalCardsTest.class);
		// fields and storage that were never registered
		suite.addTestSuite(com.reflexit.magiccards.core.model.CardConditionTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.CardFinishTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.CardProxyTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.ForTradeRulesTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.SetRenameLinkTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.storage.CollectionCardStoreTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.xml.SingleFileCardStorageFinishConversionTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.SvgRasterizerTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.SvgRasterizerRenderTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.SymbolConverterTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.CachedFileTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.EditionFileCacheTest.class);
		// imports that were never registered
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.exports.FreeformImportTest.class));
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.exports.MagicAssistantCsvImportTest.class));
		// deck statistics
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.model.utils.CardStoreUtilsStatsTest.class));
		// editions and the set list
		suite.addTestSuite(com.reflexit.magiccards.core.model.EditionTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.EditionsAliasesTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.ParseScryFallSetsRecordTest.class);
		// card database store
		suite.addTestSuite(com.reflexit.magiccards.core.model.storage.DbMultiFileCardStoreHandlerTest.class);
		// progress, groups and sorting
		suite.addTestSuite(com.reflexit.magiccards.core.monitor.ProgressMonitorTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.CardGroupStructureTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.SortOrderStateTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.SortOrderNewestFirstTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.MagicCardComparatorFieldsTest.class);
		// legality and deck accessories
		suite.addTestSuite(com.reflexit.magiccards.core.legality.FormatValidationTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.legality.CopyLimitTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.legality.DeckReadinessTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.legality.DeckReadinessDeckTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.model.DeckProxiesTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.legality.DeckOverviewTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.legality.DeckOverviewDeckTest.class);
		suite.addTest(new JUnit4TestAdapter(com.reflexit.magiccards.core.model.DeckAccessoriesDbTest.class));
		suite.addTestSuite(com.reflexit.magiccards.core.model.DeckAccessoriesPopulatorTest.class);
		// test-data helper: formatter tags in comments
		suite.addTestSuite(TestFileUtilsFormatterTagsTest.class);
		// image cache and rulings (file: addresses, no web)
		suite.addTestSuite(com.reflexit.magiccards.core.sync.CardCacheTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.ScryfallRulingsTest.class);
		suite.addTestSuite(com.reflexit.magiccards.core.sync.ScryfallBulkCacheTest.class);
		// import format detection
		suite.addTestSuite(com.reflexit.magiccards.core.exports.ReportTypeTest.class);
		// the pictures of the help pages
		suite.addTestSuite(HelpImagesTest.class);
		// what F1 opens
		suite.addTestSuite(HelpContextsTest.class);
		// Perf
		suite.addTestSuite(GrouppingPerformanceTest.class);
		// $JUnit-END$
		return suite;
	}
}
