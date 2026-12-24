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
package com.reflexit.magiccards.core;

import java.io.File;
import java.io.IOException;
import java.net.URL;

import junit.framework.TestCase;

/**
 * Characterization of the URL handling in {@code ChooseWorkspaceData.getPersistenceUrl} (rcp plug-in, which
 * has no test project): it builds a URL with the deprecated {@code File.toURL()}, appends a file name with
 * {@code new URL(base, name)} and turns the result back into a file with {@code new File(url.getFile())}.
 * <p>
 * These tests run the same steps on a folder whose name contains a space and pin down why
 * {@code toURL()} cannot be replaced by {@code toURI().toURL()} alone: the new URL is percent-encoded
 * ({@code %20}), and {@code new File(url.getFile())} would then point to a folder literally named
 * {@code a%20b}. A replacement must also read the file back with {@code new File(url.toURI())}.
 * Pure logic: plain JUnit, uses a temp folder it deletes.
 */
public class WorkspaceUrlConversionTest extends TestCase {
	private File dir;

	@Override
	protected void setUp() throws IOException {
		File tmp = File.createTempFile("manadesk", "");
		assertTrue(tmp.delete());
		dir = new File(tmp.getPath() + " url test");
		assertTrue(dir.mkdirs());
	}

	@Override
	protected void tearDown() {
		new File(dir, "workspace.xml").delete();
		dir.delete();
	}

	@SuppressWarnings("deprecation")
	public void testLegacyToUrlKeepsTheSpaceAndRoundTripsThroughGetFile() throws IOException {
		URL base = dir.toURL();
		assertTrue("legacy URL keeps the space: " + base, base.toString().contains(" "));
		URL file = new URL(base, "workspace.xml");
		assertEquals(new File(dir, "workspace.xml").getAbsolutePath(), new File(file.getFile()).getAbsolutePath());
	}

	public void testToUriUrlIsPercentEncoded() throws IOException {
		URL base = dir.toURI().toURL();
		assertTrue("encoded URL: " + base, base.toString().contains("%20"));
		assertFalse(base.toString().contains(" "));
	}

	public void testGetFileOnAnEncodedUrlPointsToTheWrongFolder() throws IOException {
		URL file = new URL(dir.toURI().toURL(), "workspace.xml");
		File wrong = new File(file.getFile());
		assertFalse("getFile() on an encoded URL must not be used as a path",
				new File(dir, "workspace.xml").getAbsolutePath().equals(wrong.getAbsolutePath()));
	}

	public void testEncodedUrlRoundTripsThroughUri() throws Exception {
		URL file = new URL(dir.toURI().toURL(), "workspace.xml");
		assertEquals(new File(dir, "workspace.xml").getAbsolutePath(), new File(file.toURI()).getAbsolutePath());
	}
}
