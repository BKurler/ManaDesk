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

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/** The columns the Full CSV exporter chooses itself, when none are given to it. */
public class CsvExportOwnColumnsTest extends AbstarctExportTest {
	@Test
	public void testOwnColumnsIncludeTheSideboard() {
		CsvExportDelegate exporter = new CsvExportDelegate();
		exporter.setReportType(ImportExportFactory.createReportType("test"));
		exporter.setColumns(null);
		run(exporter);
		List<String> header = Arrays.asList(lines[0].split(","));
		assertTrue(header.toString(), header.containsAll(Arrays.asList("NAME", "COUNT", "SIDEBOARD")));
	}
}
