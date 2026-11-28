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

package com.reflexit.magiccards.ui.tests;

import java.io.File;
import java.net.URI;

import com.manadesk.p2.UpdateSiteOverride;

import junit.framework.TestCase;

/**
 * {@link UpdateSiteOverride} - the {@code -Dma.repo} update site a developer can give to test the self-update
 * with a folder (such as the product's {@code target/repository}) instead of the web site. Pure logic, no
 * workbench needed; it lives here because it runs as a JUnit Plug-in Test (the p2 plug-in is a dependency).
 */
public class UpdateSiteOverrideTest extends TestCase {
	private String saved;

	@Override
	protected void setUp() {
		saved = System.getProperty(UpdateSiteOverride.PROPERTY);
	}

	@Override
	protected void tearDown() {
		if (saved == null) {
			System.clearProperty(UpdateSiteOverride.PROPERTY);
		} else {
			System.setProperty(UpdateSiteOverride.PROPERTY, saved);
		}
	}

	public void testNothingWhenNotSetOrBlank() {
		assertNull(UpdateSiteOverride.parse(null));
		assertNull(UpdateSiteOverride.parse(""));
		assertNull(UpdateSiteOverride.parse("   "));
		assertNull(UpdateSiteOverride.parse("\"\""));
		System.clearProperty(UpdateSiteOverride.PROPERTY);
		assertNull(UpdateSiteOverride.current());
	}

	public void testAnAddressIsKeptAndEndsWithASlash() {
		assertEquals(URI.create("https://example.com/updates/"), UpdateSiteOverride.parse("https://example.com/updates"));
		assertEquals(URI.create("https://example.com/updates/"), UpdateSiteOverride.parse(" https://example.com/updates/ "));
		assertEquals(URI.create("file:/C:/Dev/repo/"), UpdateSiteOverride.parse("file:/C:/Dev/repo"));
		assertEquals(URI.create("FTP://host/x/"), UpdateSiteOverride.parse("FTP://host/x"));
	}

	public void testAFolderBecomesAFileAddress() {
		File folder = new File(System.getProperty("java.io.tmpdir"), "manadesk-update-site-test");
		URI expected = URI.create(folder.toURI().toString().replaceAll("/*$", "/"));
		assertEquals(expected, UpdateSiteOverride.parse(folder.getAbsolutePath()));
		assertEquals("file", UpdateSiteOverride.parse(folder.getAbsolutePath()).getScheme());
	}

	public void testQuotesAreIgnored() {
		assertEquals(URI.create("https://example.com/u/"), UpdateSiteOverride.parse("\"https://example.com/u\""));
		File folder = new File(System.getProperty("java.io.tmpdir"), "manadesk-update-site-test");
		assertEquals(UpdateSiteOverride.parse(folder.getAbsolutePath()),
				UpdateSiteOverride.parse("\"" + folder.getAbsolutePath() + "\""));
	}

	public void testAnUnusableValueGivesNothing() {
		assertNull(UpdateSiteOverride.parse("http://exa mple.com/x"));
	}

	public void testTheSystemPropertyIsRead() {
		System.setProperty(UpdateSiteOverride.PROPERTY, "https://example.com/site");
		assertEquals(URI.create("https://example.com/site/"), UpdateSiteOverride.current());
	}
}
