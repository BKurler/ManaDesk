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

import junit.framework.TestCase;

/**
 * ReportType creates its import/export delegate from a class name (plugin.xml) the first time it is asked,
 * keeps it, and gives null for a name that cannot be loaded. Plain JUnit.
 */
public class ReportTypeDelegateLoadingTest extends TestCase {
	public void testExportDelegateLoadedFromClassName() {
		ReportType t = ImportExportFactory.createReportType("loading-test export", "csv", false);
		t.setExportDelegate(CsvExportDelegate.class.getName());
		IExportDelegate<?> d = t.getExportDelegate();
		assertTrue(d instanceof CsvExportDelegate);
		assertSame("created once, then kept", d, t.getExportDelegate());
	}

	public void testImportDelegateLoadedFromClassName() {
		ReportType t = ImportExportFactory.createReportType("loading-test import", "csv", false);
		t.setImportDelegate(CsvImportDelegate.class.getName());
		IImportDelegate d = t.getImportDelegate();
		assertTrue(d instanceof CsvImportDelegate);
		assertSame("created once, then kept", d, t.getImportDelegate());
	}

	public void testDelegateObjectIsReturnedAsIs() {
		ReportType t = ImportExportFactory.createReportType("loading-test object", "csv", false);
		CsvExportDelegate e = new CsvExportDelegate();
		t.setExportDelegate(e);
		assertSame(e, t.getExportDelegate());
		CsvImportDelegate i = new CsvImportDelegate();
		t.setImportDelegate(i);
		assertSame(i, t.getImportDelegate());
	}

	public void testUnknownClassNameGivesNull() {
		ReportType t = ImportExportFactory.createReportType("loading-test unknown", "csv", false);
		t.setExportDelegate("no.such.Delegate");
		t.setImportDelegate("no.such.Delegate");
		assertNull(t.getExportDelegate());
		assertNull(t.getImportDelegate());
	}

	public void testNoDelegateGivesNull() {
		ReportType t = ImportExportFactory.createReportType("loading-test none", "csv", false);
		assertNull(t.getExportDelegate());
		assertNull(t.getImportDelegate());
	}
}
