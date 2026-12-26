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
package com.reflexit.magiccards.core.test;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import junit.framework.TestCase;

/**
 * Every F1 leads somewhere: each context of the UI's {@code help-contexts.properties} is in the help plug-in's
 * {@code contexts.xml}, and each topic there is a page (and anchor) that exists. The files are read from the projects
 * next to this one: tests run from this project's folder.
 */
public class HelpContextsTest extends TestCase {
	private static final File HELP = new File("../com.reflexit.magiccards.help");
	private static final File TABLE = new File(
			"../com.reflexit.magiccards.ui/src/com/reflexit/magiccards/ui/utils/help-contexts.properties");

	private static String read(File file) throws IOException {
		return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
	}

	/** Context id to the XML inside its element. */
	private static Map<String, String> contexts() throws IOException {
		Map<String, String> res = new HashMap<>();
		Matcher m = Pattern.compile("<context id=\"([^\"]+)\">(.*?)</context>", Pattern.DOTALL)
				.matcher(read(new File(HELP, "contexts.xml")));
		while (m.find())
			assertNull("context twice: " + m.group(1), res.put(m.group(1), m.group(2)));
		return res;
	}

	public void testEveryWindowHasAContext() throws IOException {
		Properties table = new Properties();
		try (InputStream in = Files.newInputStream(TABLE.toPath())) {
			table.load(in);
		}
		assertFalse(table.isEmpty());
		Map<String, String> contexts = contexts();
		for (String window : table.stringPropertyNames())
			assertTrue("no context '" + table.getProperty(window) + "' for " + window,
					contexts.containsKey(table.getProperty(window)));
	}

	public void testEveryTopicExists() throws IOException {
		Pattern topic = Pattern.compile("<topic href=\"([^\"#]+)(?:#([^\"]+))?\"");
		for (Map.Entry<String, String> context : contexts().entrySet()) {
			Matcher m = topic.matcher(context.getValue());
			int topics = 0;
			while (m.find()) {
				topics++;
				File page = new File(HELP, m.group(1));
				assertTrue(context.getKey() + ": no page " + m.group(1), page.isFile());
				if (m.group(2) != null)
					assertTrue(context.getKey() + ": no anchor " + m.group(2) + " in " + m.group(1),
							read(page).contains("id=\"" + m.group(2) + "\""));
			}
			assertTrue(context.getKey() + " has no topic", topics > 0);
		}
	}
}
