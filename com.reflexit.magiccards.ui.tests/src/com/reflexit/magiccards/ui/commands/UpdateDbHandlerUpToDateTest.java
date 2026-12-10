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

package com.reflexit.magiccards.ui.commands;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * {@link UpdateDbHandler#isUpToDate} - when the manual "Update Card Database" may say "already up to date".
 * The case that was wrong: the startup pre-download marks a newer card file current without rebuilding the
 * database, which was then still reported as up to date. A plain JUnit test (no Eclipse runtime needed), run
 * in the {@code AllTests} suite of this fragment (AllUiTests.launch).
 */
public class UpdateDbHandlerUpToDateTest {
	private static final String MARKER = "2026-12-06T09:03:00.000+00:00";
	private static final String OLDER = "2026-12-05T09:03:00.000+00:00";

	/** Everything in order: the database was built from the local card file, which is Scryfall's current one. */
	private static boolean base() {
		return UpdateDbHandler.isUpToDate(false, true, false, 5, 5, MARKER, MARKER, false, 800, 800);
	}

	@Test
	public void testCurrentDatabaseIsUpToDate() {
		assertTrue(base());
	}

	@Test
	public void testNewerCardFileDownloadedAtStartupIsNotUpToDate() {
		// the pre-download fetched the card file of MARKER, the database was built from OLDER's
		assertFalse(UpdateDbHandler.isUpToDate(false, true, false, 5, 5, OLDER, MARKER, false, 800, 800));
	}

	@Test
	public void testUnknownOriginIsNotUpToDate() {
		// a database built before the origin was recorded: rebuild once rather than claim it is current
		assertFalse(UpdateDbHandler.isUpToDate(false, true, false, 5, 5, "", MARKER, false, 800, 800));
		assertFalse(UpdateDbHandler.isUpToDate(false, true, false, 5, 5, null, MARKER, false, 800, 800));
	}

	@Test
	public void testCardFileWithoutMarkerIsNotUpToDate() {
		assertFalse(UpdateDbHandler.isUpToDate(false, true, false, 5, 5, MARKER, null, false, 800, 800));
		assertFalse(UpdateDbHandler.isUpToDate(false, true, false, 5, 5, "", null, false, 800, 800));
	}

	@Test
	public void testScryfallHasNewerData() {
		assertFalse(UpdateDbHandler.isUpToDate(false, true, true, 5, 5, MARKER, MARKER, false, 800, 800));
	}

	@Test
	public void testNoLocalCardFile() {
		assertFalse(UpdateDbHandler.isUpToDate(false, false, false, 5, 5, MARKER, MARKER, false, 800, 800));
	}

	@Test
	public void testImportedFileWaitingToBeParsed() {
		assertFalse(UpdateDbHandler.isUpToDate(true, true, false, 5, 5, MARKER, MARKER, false, 800, 800));
	}

	@Test
	public void testParserNewerThanTheLastBuild() {
		assertFalse(UpdateDbHandler.isUpToDate(false, true, false, 4, 5, MARKER, MARKER, false, 800, 800));
	}

	@Test
	public void testEmptyDatabase() {
		assertFalse(UpdateDbHandler.isUpToDate(false, true, false, 5, 5, MARKER, MARKER, true, 800, 0));
	}

	@Test
	public void testSetsMissingFromTheDatabase() {
		// up to 10 sets may be missing (a set Scryfall dropped); more means a damaged database
		assertTrue(UpdateDbHandler.isUpToDate(false, true, false, 5, 5, MARKER, MARKER, false, 800, 790));
		assertFalse(UpdateDbHandler.isUpToDate(false, true, false, 5, 5, MARKER, MARKER, false, 800, 789));
		// no set count recorded yet: nothing to compare with
		assertTrue(UpdateDbHandler.isUpToDate(false, true, false, 5, 5, MARKER, MARKER, false, 0, 3));
	}
}
