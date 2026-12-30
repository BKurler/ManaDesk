/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the extension says that ManaDesk generates its tools
 *******************************************************************************/
package com.manadesk.mcp;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.zip.ZipFile;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;

import junit.framework.TestCase;

/** The Claude extension written for a workspace. */
public class McpExtensionTest extends TestCase {
	private File folder;
	private File workspace;
	private File extension;

	@Override
	protected void setUp() throws Exception {
		folder = Files.createTempDirectory("mcp-extension").toFile();
		workspace = new File(folder, "My Cards");
		extension = new File(folder, "test" + McpExtension.SUFFIX);
		McpExtension.write(workspace, extension, "1.2.3.202612290000",
				Collections.singletonList(McpProtocolTest.tool(false)));
	}

	@Override
	protected void tearDown() throws Exception {
		extension.delete();
		folder.delete();
	}

	private static String read(ZipFile zip, String name) throws Exception {
		try (InputStream in = zip.getInputStream(zip.getEntry(name))) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	public void testManifest() throws Exception {
		try (ZipFile zip = new ZipFile(extension)) {
			JSONObject manifest = (JSONObject) JSONValue.parse(read(zip, McpExtension.MANIFEST));
			assertEquals("0.3", manifest.get("manifest_version"));
			assertEquals("manadesk-my-cards", manifest.get("name"));
			assertEquals("1.2.3", manifest.get("version"));
			assertNotNull(((JSONObject) manifest.get("author")).get("name"));
			assertEquals("hello",
					((JSONObject) ((JSONArray) manifest.get("tools")).get(0)).get("name"));
			JSONObject server = (JSONObject) manifest.get("server");
			assertEquals("node", server.get("type"));
			assertNotNull(zip.getEntry((String) server.get("entry_point")));
			JSONArray args = (JSONArray) ((JSONObject) server.get("mcp_config")).get("args");
			assertEquals("${__dirname}/" + McpExtension.BRIDGE, args.get(0));
			assertEquals(workspace.getAbsolutePath(), args.get(1));
		}
	}

	public void testTheToolsAreSaidToBeGenerated() throws Exception {
		try (ZipFile zip = new ZipFile(extension)) {
			JSONObject manifest = (JSONObject) JSONValue.parse(read(zip, McpExtension.MANIFEST));
			assertEquals(Boolean.TRUE, manifest.get("tools_generated"));
		}
	}

	public void testTheAiIsGivenNoFolderPath() throws Exception {
		assertFalse(McpService.instructions(workspace).contains(folder.getName()));
		try (ZipFile zip = new ZipFile(extension)) {
			JSONObject manifest = (JSONObject) JSONValue.parse(read(zip, McpExtension.MANIFEST));
			assertFalse(((String) manifest.get("description")).contains(folder.getName()));
		}
	}

	public void testHoldsTheBridgeAndNoKey() throws Exception {
		try (ZipFile zip = new ZipFile(extension)) {
			assertEquals(2, zip.size());
			assertTrue(read(zip, McpExtension.BRIDGE).contains("mcp.properties"));
			assertFalse(read(zip, McpExtension.MANIFEST).contains("token"));
		}
	}
}
