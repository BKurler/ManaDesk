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

import java.io.File;
import java.nio.file.Files;
import java.util.Comparator;
import java.util.stream.Stream;


import org.json.simple.JSONObject;
import org.json.simple.JSONValue;

import junit.framework.TestCase;

/** The settings of a workspace and the name AI apps see. */
public class McpConfigTest extends TestCase {
	private File workspace;

	@Override
	protected void setUp() throws Exception {
		workspace = Files.createTempDirectory("My Cards (2) ").toFile();
	}

	@Override
	protected void tearDown() throws Exception {
		try (Stream<java.nio.file.Path> paths = Files.walk(workspace.toPath())) {
			paths.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
		}
	}

	public void testOffByDefault() {
		McpConfig config = McpConfig.load(workspace);
		assertFalse(config.enabled);
		assertEquals(0, config.port);
		assertEquals("", config.token);
	}

	public void testSaveAndLoad() throws Exception {
		McpConfig config = new McpConfig();
		config.enabled = true;
		config.complete();
		config.save(workspace);
		McpConfig read = McpConfig.load(workspace);
		assertTrue(read.enabled);
		assertEquals(config.port, read.port);
		assertEquals(config.token, read.token);
		assertEquals(48, read.token.length());
		assertFalse(read.token.equals(McpConfig.newToken()));
	}

	public void testServerName() {
		assertEquals("manadesk-main", McpService.serverName(new File("x", "Main")));
		assertTrue(McpService.serverName(workspace).startsWith("manadesk-my-cards-2-"));
	}

	public void testSettingsForOtherApps() {
		McpConfig config = new McpConfig();
		config.port = 1234;
		config.token = "abc";
		String settings = McpService.otherAppsSettings(workspace, config);
		JSONObject servers = (JSONObject) ((JSONObject) JSONValue.parse(settings)).get("mcpServers");
		JSONObject entry = (JSONObject) servers.get(McpService.serverName(workspace));
		assertEquals("http", entry.get("type"));
		assertEquals("http://127.0.0.1:1234/mcp", entry.get("url"));
		assertEquals("Bearer abc", ((JSONObject) entry.get("headers")).get("Authorization"));
		assertTrue(settings, settings.contains("http://127.0.0.1"));
	}
}
