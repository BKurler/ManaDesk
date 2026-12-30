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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;

import junit.framework.TestCase;

/** ManaDesk's help as the AI reads it. */
public class HelpToolTest extends TestCase {
	private final Map<String, String> files = new HashMap<>();
	private HelpPages help;

	@Override
	protected void setUp() {
		files.put("toc.xml", "<toc><topic label=\"Decks\" href=\"html/decks/boxed.html\">"
				+ "<topic label=\"Boxed Decks\" href=\"html/decks/boxed.html\"/>"
				+ "<topic label=\"Proxies\" href=\"html/plan/proxies.html\"/></topic></toc>");
		files.put("html/decks/boxed.html", "<html><head><title>x</title></head><body><!-- note -->"
				+ "<h1>Boxed decks</h1><p>In a box &amp; sleeved. See <a href=\"../plan/proxies.html#a\">proxies</a>.</p>"
				+ "<ul><li>one</li></ul></body></html>");
		files.put("html/plan/proxies.html", "<body><h1>Proxies</h1><p>A printed card.</p></body>");
		files.put("html/secret.html", "not in the table of contents");
		help = new HelpPages(files::get);
	}

	public void testPagesOnce() {
		List<HelpPages.Page> pages = help.pages();
		assertEquals(2, pages.size());
		assertEquals("decks/boxed", pages.get(0).id);
		assertEquals("Boxed Decks", pages.get(0).title);
	}

	public void testPlainText() {
		String text = help.text("decks/boxed");
		assertTrue(text, text.startsWith("# Boxed decks"));
		assertTrue(text, text.contains("In a box & sleeved."));
		assertTrue(text, text.contains("proxies [help page plan/proxies]"));
		assertTrue(text, text.contains("- one"));
		assertFalse(text, text.contains("note") || text.contains("<"));
	}

	public void testOnlyPagesOfTheTableOfContents() {
		assertNull(help.text("secret"));
		assertNull(help.text("../toc"));
		try {
			JSONObject arguments = new JSONObject();
			arguments.put("page", "secret");
			new HelpTool(help, false).call(arguments);
			fail("not a help page");
		} catch (IllegalArgumentException expected) {
			// refused
		}
	}

	public void testSearch() {
		assertEquals("plan/proxies", help.search("proxies", 8).get(0).id);
		assertEquals("decks/boxed", help.search("sleeved box", 8).get(0).id);
		assertTrue(help.search("zzz", 8).isEmpty());
		JSONObject result = (JSONObject) JSONValue.parse(new HelpTool(help, true).call(new JSONObject()));
		assertEquals(2, ((JSONArray) result.get("pages")).size());
	}
}
