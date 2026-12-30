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
package com.manadesk.mcp;

import java.util.Arrays;
import java.util.Collections;

import org.json.simple.JSONObject;

import com.reflexit.magiccards.core.model.DigitalSupport;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;

import junit.framework.TestCase;

/** Folders and digital lists, as the tools take them. */
public class FoldersTest extends TestCase {
	private boolean enabled;

	@Override
	protected void setUp() {
		enabled = DigitalSupport.isEnabled();
	}

	@Override
	protected void tearDown() {
		DigitalSupport.setEnabled(enabled);
	}

	public void testPaths() {
		assertEquals(Arrays.asList("Modern", "Budget"), Folders.split(" Modern\\Budget "));
		assertEquals(Arrays.asList("Modern", "Budget"), Folders.split("/Modern/Budget/"));
		assertEquals(Collections.emptyList(), Folders.split(null));
		assertNull(Folders.problem(Folders.split("Modern\\Budget")));
		assertNotNull(Folders.problem(Folders.split("Modern\\..")));
		assertNotNull(Folders.problem(Folders.split("a:b")));
	}

	public void testInFolder() {
		assertTrue(Folders.isIn("Modern", null));
		assertTrue(Folders.isIn("Modern\\Budget", "modern"));
		assertTrue(Folders.isIn("Modern\\Budget", "Modern/Budget"));
		assertFalse(Folders.isIn("Modern Old", "Modern"));
		assertFalse(Folders.isIn("", "Modern"));
	}

	@SuppressWarnings("unchecked")
	public void testDigitalNeedsThePreference() {
		JSONObject arguments = new JSONObject();
		DigitalSupport.setEnabled(false);
		assertFalse(CreateListTool.digital(arguments));
		arguments.put("digital", Boolean.TRUE);
		try {
			CreateListTool.digital(arguments);
			fail("not enabled");
		} catch (IllegalArgumentException expected) {
			// refused
		}
		DigitalSupport.setEnabled(true);
		assertTrue(CreateListTool.digital(arguments));
	}

	public void testThePrintingOfADigitalList() {
		MagicCard paper = new MagicCard();
		paper.setName("Bolt");
		MagicCard arena = new MagicCard();
		arena.setName("Bolt");
		arena.set(MagicCardField.DIGITAL, "true");
		assertSame(paper, CreateListTool.pick(Arrays.asList(arena, paper), null, null, null));
		assertSame(arena, CreateListTool.pick(Arrays.asList(paper, arena), null, null, null, true));
	}
}
