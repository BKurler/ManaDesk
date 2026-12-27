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
package com.reflexit.magiccards.core.exports;

import java.util.Date;
import java.util.Properties;

import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.unittesting.CardGenerator;

import junit.framework.TestCase;

/** The list names and the read-only settings of the hardcoded export formats. */
public class ExporterSettingsTest extends TestCase {
	private static ReportType type(String label, Class<?> delegate) {
		return ImportExportFactory.createReportType(label, "csv", false, null, delegate.getName());
	}

	/** The type shown in the field chooser is the one of the values a card really gives. */
	public void testFieldTypesMatchTheValuesOfACard() {
		MagicCardPhysical card = CardGenerator.generatePhysicalCardWithValues();
		for (ICardField field : MagicCardField.allFields()) {
			Object value = card.get(field);
			if (value == null)
				continue;
			String expected = value instanceof Integer ? "Number" : value instanceof Float ? "Decimal"
					: value instanceof Boolean ? "Yes/No" : value instanceof Date ? "Date" : "Text";
			assertEquals(field.toString(), expected, ExporterSettings.fieldType(field));
		}
		assertEquals("Text", ExporterSettings.fieldType(MagicCardField.POWER));
		assertEquals("Text", ExporterSettings.fieldType(MagicCardField.TOUGHNESS));
	}

	public void testHardcodedFormatsAreMarkedAndFoundBack() {
		ReportType type = type("settings test csv", CsvExportDelegate.class);
		assertEquals("settings test csv (Hardcoded)", ExporterSettings.listLabel(type));
		assertSame(type, ExporterSettings.byListLabel("settings test csv (Hardcoded)"));
		assertSame(type, ExporterSettings.byListLabel("settings test csv"));
		assertNull(ExporterSettings.byListLabel("no such format (Hardcoded)"));
	}

	public void testCustomFormatsAreNotMarked() {
		ReportType type = ImportExportFactory.createReportType("settings test custom");
		type.setCustom(true);
		assertEquals("settings test custom", ExporterSettings.listLabel(type));
	}

	public void testCsvSettingsComeFromTheFormat() {
		Properties p = ExporterSettings.describe(type("settings test scsv", ScsvExportDelegate.class),
				"NAME;SET\r\nAbandon Hope;Tempest\r\n");
		assertEquals("Separated with Quotes", p.getProperty(CustomExportDelegate.ROW_FORMAT_TYPE));
		assertEquals(";", p.getProperty(CustomExportDelegate.ROW_FORMAT));
		assertEquals("NAME;SET", p.getProperty(CustomExportDelegate.HEADER));
		assertEquals("NAME, SET", p.getProperty(CustomExportDelegate.ROW_FIELDS));
		assertEquals("csv", p.getProperty(ReportType.EXT_PROP));
	}

	public void testShownColumnsFormatHasNoFixedFields() {
		Properties p = ExporterSettings.describe(type("settings test columns", ColumnsCsvExportDelegate.class),
				"COUNT,NAME\n");
		assertEquals(ExporterSettings.SHOWN_COLUMNS, p.getProperty(CustomExportDelegate.ROW_FIELDS));
		assertEquals("", p.getProperty(CustomExportDelegate.HEADER));
	}

	public void testOtherFormatsAreBuiltIn() {
		Properties p = ExporterSettings.describe(type("settings test cod", CockatriceExportDelegate.class), "<?xml");
		assertEquals(ExporterSettings.BUILT_IN_METHOD, p.getProperty(CustomExportDelegate.ROW_FORMAT_TYPE));
		assertEquals("", p.getProperty(CustomExportDelegate.ROW_FIELDS));
		assertEquals("", p.getProperty(CustomExportDelegate.HEADER));
	}
}
