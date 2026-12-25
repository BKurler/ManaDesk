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
package com.reflexit.magiccards.core.model.xml;

import java.io.File;

import junit.framework.TestCase;

import com.reflexit.magiccards.core.model.Location;

/**
 * A setting changed on a collection file that is not loaded yet must be kept and written: loading it later used to
 * replace the change with what the file held. Works on its own temporary file; works as plain JUnit.
 */
public class SingleFileCardStoragePropertiesTest extends TestCase {
	private File file;

	@Override
	protected void setUp() throws Exception {
		file = File.createTempFile("storage-properties", ".xml");
		// an empty collection file, as a new list gets one
		open().load();
	}

	@Override
	protected void tearDown() throws Exception {
		file.delete();
	}

	private SingleFileCardStorage open() {
		return new SingleFileCardStorage(file, Location.createLocation("storage-properties"));
	}

	private SingleFileCardStorage reopened() {
		SingleFileCardStorage storage = open();
		storage.load();
		return storage;
	}

	public void testUnsortedSetBeforeLoadIsKept() {
		SingleFileCardStorage storage = open();
		storage.setUnsorted(true);
		storage.load();
		assertTrue("kept in memory", storage.isUnsorted());
		assertTrue("written to the file", reopened().isUnsorted());
	}

	public void testTypeAndCommentSetBeforeLoadAreKept() {
		SingleFileCardStorage storage = open();
		storage.setType("deck");
		storage.setComment("kept");
		storage.load();
		assertEquals("deck", storage.getType());
		assertEquals("kept", storage.getComment());
		assertEquals("deck", reopened().getType());
		assertEquals("kept", reopened().getComment());
	}

	public void testChangingOneSettingBeforeLoadKeepsTheOthers() {
		reopened().setVirtual(true);
		SingleFileCardStorage storage = open();
		storage.setUnsorted(true);
		assertTrue(reopened().isVirtual());
		assertTrue(reopened().isUnsorted());
	}
}
