

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - added CsvImporterTest (regression test for the
 *                         "lineNum.separator" typo)
 *     Rémi Dutil (2026) - added DeckTextExtractorTest - built up over an
 *                         extended session (real-capture regression tests
 *                         for every site BrowseWebsiteDialog's "Browse
 *                         Website..." import supports) entirely through an
 *                         out-of-band javac/java scratchpad recipe, never
 *                         actually wired into this project's own Eclipse-
 *                         buildable suite until now - it never ran as part
 *                         of a normal AllLocalTests pass.
 *     Rémi Dutil (2026) - added ExportAppenderTest (printable sheet, append)
 *     Rémi Dutil (2026) - added PrintProxyHtmlExportDelegateTest
 *     Rémi Dutil (2026) - removed the Mtgo, MagicWorkstation, Shandalar, MTGStudio, ManaDeck and
 *                         ScryGlass import tests (formats no longer offered)
 *     Rémi Dutil (2026) - removed the tests of the deleted classic text importer
 *     Rémi Dutil (2026) - runs CsvExportOwnColumnsTest
 */

package com.reflexit.magiccards.core.exports;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;

import com.reflexit.magiccards.core.sync.TextPrinterTest;

@RunWith(Suite.class)
@SuiteClasses({ CsvImporterTest.class, TablePipedImportTest.class,
		ImportUtilsTest.class,
		PipedTableExportText.class, CsvExportDelegateTest.class, CsvExportOwnColumnsTest.class, CsvImportDelegateTest.class,
		ClassicExportDelegateTest.class, CustomExportDelegateTest.class,
		SideboardHelpHtmlExportDelegateTest.class, ExportAppenderTest.class, PrintProxyHtmlExportDelegateTest.class,
		TextPrinterTest.class, DeckTextExtractorTest.class
})
public class ExportImportSuite {
}
