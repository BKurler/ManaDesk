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

import java.io.File;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.abs.ICardField;

/** The "Columns CSV" formats: the columns given by the screen, and nothing else. */
public class ColumnsCsvExportDelegateTest extends AbstarctExportTest {
	private static final ICardField[] COLUMNS = { MagicCardField.COUNT, MagicCardField.NAME, MagicCardField.SET };

	private void export(ColumnsCsvExportDelegate exporter) {
		exporter.setReportType(ImportExportFactory.createReportType("test"));
		exporter.setColumns(COLUMNS);
		run(exporter);
	}

	@Test
	public void testExportsTheGivenColumnsInTheirOrder() {
		export(new ColumnsCsvExportDelegate());
		assertEquals("COUNT,NAME,SET", lines[0]);
		assertEquals(4, lines.length);
		assertTrue(lines[1], lines[1].contains(card1.getName()));
	}

	@Test
	public void testSemicolonVariant() {
		export(new ColumnsScsvExportDelegate());
		assertEquals("COUNT;NAME;SET", lines[0]);
	}

	@Test
	public void testOnlyListScreensOfferThem() {
		// registered here: a plain JUnit run has no plug-in registry, so none of the built-in formats
		ReportType type = ImportExportFactory.createReportType("columns test format");
		type.setExportDelegate(new ColumnsCsvExportDelegate());
		try {
			assertTrue(!ImportExportFactory.getExportTypes().contains(type));
			assertTrue(ImportExportFactory.getListExportTypes().contains(type));
		} finally {
			ImportExportFactory.remove(type.getLabel());
		}
	}

	@Test
	public void testNoSideboardOrExtraCanBeAdded() {
		assertTrue(!new ColumnsCsvExportDelegate().isMultipleLocationSupported());
		assertTrue(!new ColumnsScsvExportDelegate().isMultipleLocationSupported());
	}

	@Test
	public void testFixedExampleUsesTheSeparator() {
		assertTrue(new ColumnsCsvExportDelegate().getExample().startsWith("COUNT,NAME,SET,"));
		String example = new ColumnsScsvExportDelegate().getExample();
		assertTrue(example, example.startsWith("COUNT;NAME;SET;"));
	}

	/** The lists keep ManaDesk's own formats in the order plugin.xml registers them. */
	@Test
	public void testListedRightBelowTheMinimumFormats() throws Exception {
		// read from the file, which works with and without the Eclipse runtime; tests run from their project's folder
		File plugin = new File("../com.reflexit.magiccards.core/plugin.xml");
		NodeList formats = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(plugin)
				.getElementsByTagName("deckFormat");
		StringBuilder labels = new StringBuilder("|");
		for (int i = 0; i < formats.getLength(); i++) {
			Element format = (Element) formats.item(i);
			if (format.hasAttribute("exportDelegate") && !Boolean.parseBoolean(format.getAttribute("application")))
				labels.append(format.getAttribute("label")).append('|');
		}
		String all = labels.toString();
		assertTrue(all, all.contains("|ManaDesk Minimum CSV Semicolon|ManaDesk Columns CSV|"
				+ "ManaDesk Columns CSV Semicolon|"));
	}
}
