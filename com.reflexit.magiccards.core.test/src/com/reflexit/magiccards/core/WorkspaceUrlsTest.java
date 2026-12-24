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
 * Tests of {@link WorkspaceUrls} (the logic of the former {@code ChooseWorkspaceData.getPersistenceUrl}).
 * Pure logic: plain JUnit, works in a temp folder (with a space in its name) that it deletes.
 */
public class WorkspaceUrlsTest extends TestCase {
	private File base;

	@Override
	protected void setUp() throws IOException {
		File tmp = File.createTempFile("manadesk", "");
		assertTrue(tmp.delete());
		base = new File(tmp.getPath() + " ws test");
		assertTrue(base.mkdirs());
	}

	@Override
	protected void tearDown() {
		File sub = new File(base, "org.eclipse.ui.ide");
		new File(sub, "recent.xml").delete();
		sub.delete();
		base.delete();
	}

	@SuppressWarnings("deprecation")
	private URL baseUrl() throws IOException {
		return base.toURL(); // like the URLs Eclipse gives: not percent-encoded, keeps the space
	}

	public void testNullBaseGivesNull() {
		assertNull(WorkspaceUrls.findOrCreateFile(null, "org.eclipse.ui.ide", "recent.xml", true));
		assertNull(WorkspaceUrls.findOrCreateFileUrl(null, "org.eclipse.ui.ide", "recent.xml", true));
	}

	public void testMissingFolderWithoutCreateGivesNullAndCreatesNothing() throws IOException {
		assertNull(WorkspaceUrls.findOrCreateFile(baseUrl(), "org.eclipse.ui.ide", "recent.xml", false));
		assertFalse(new File(base, "org.eclipse.ui.ide").exists());
	}

	public void testMissingFileWithoutCreateGivesNull() throws IOException {
		assertTrue(new File(base, "org.eclipse.ui.ide").mkdir());
		assertNull(WorkspaceUrls.findOrCreateFile(baseUrl(), "org.eclipse.ui.ide", "recent.xml", false));
		assertFalse(new File(base, "org.eclipse.ui.ide/recent.xml").exists());
	}

	public void testCreateMakesTheFolderAndTheFile() throws IOException {
		File f = WorkspaceUrls.findOrCreateFile(baseUrl(), "org.eclipse.ui.ide", "recent.xml", true);
		assertNotNull(f);
		assertTrue(f.isFile());
		assertEquals(new File(new File(base, "org.eclipse.ui.ide"), "recent.xml").getAbsolutePath(),
				f.getAbsolutePath());
	}

	public void testExistingFileIsFoundWithoutCreate() throws IOException {
		File made = WorkspaceUrls.findOrCreateFile(baseUrl(), "org.eclipse.ui.ide", "recent.xml", true);
		File found = WorkspaceUrls.findOrCreateFile(baseUrl(), "org.eclipse.ui.ide", "recent.xml", false);
		assertEquals(made.getAbsolutePath(), found.getAbsolutePath());
	}

	public void testBaseUrlWithoutTrailingSlashReplacesItsLastSegment() throws IOException {
		// URL resolution rule the old code had too: the folder is a sibling of the last segment
		URL noSlash = new URL(baseUrl().toString().replaceAll("/$", ""));
		File f = WorkspaceUrls.findOrCreateFile(noSlash, "org.eclipse.ui.ide", "recent.xml", true);
		File parent = base.getParentFile();
		try {
			assertNotNull(f);
			assertEquals(new File(parent, "org.eclipse.ui.ide").getAbsolutePath(), f.getParentFile().getAbsolutePath());
		} finally {
			if (f != null) {
				f.delete();
				f.getParentFile().delete();
			}
		}
	}

	public void testUrlResultReadsBackToTheSameFileEvenWithASpace() throws Exception {
		URL url = WorkspaceUrls.findOrCreateFileUrl(baseUrl(), "org.eclipse.ui.ide", "recent.xml", true);
		assertNotNull(url);
		assertTrue(url.toString().contains("%20"));
		assertEquals(new File(new File(base, "org.eclipse.ui.ide"), "recent.xml").getAbsolutePath(),
				new File(url.toURI()).getAbsolutePath());
	}

	public void testUrlResultIsNullWhenThereIsNoFile() throws IOException {
		assertNull(WorkspaceUrls.findOrCreateFileUrl(baseUrl(), "org.eclipse.ui.ide", "recent.xml", false));
	}
}
