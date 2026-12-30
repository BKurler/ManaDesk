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
 *     Rémi Dutil (2026) - a test copy is named as such
 *******************************************************************************/
package com.manadesk.mcp;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

/**
 * Writes the Claude extension of a workspace: a {@code .mcpb} file (a zip with a {@code manifest.json} and
 * {@code bridge.js}) that the user installs in the Claude app. It holds the workspace's folder, not its key.
 */
public final class McpExtension {
	public static final String SUFFIX = ".mcpb";
	static final String MANIFEST = "manifest.json";
	static final String BRIDGE = "server/bridge.js";

	private McpExtension() {
	}

	@SuppressWarnings("unchecked")
	static String manifest(File workspace, String version, List<McpTool> tools) {
		String name = McpService.serverName(workspace);
		JSONObject author = new JSONObject();
		author.put("name", "ManaDesk");
		JSONArray args = new JSONArray();
		args.add("${__dirname}/" + BRIDGE);
		args.add(workspace.getAbsolutePath());
		JSONObject command = new JSONObject();
		command.put("command", "node");
		command.put("args", args);
		JSONObject server = new JSONObject();
		server.put("type", "node");
		server.put("entry_point", BRIDGE);
		server.put("mcp_config", command);
		JSONArray list = new JSONArray();
		for (McpTool tool : tools) {
			JSONObject entry = new JSONObject();
			entry.put("name", tool.name());
			entry.put("description", tool.description());
			list.add(entry);
		}
		JSONObject root = new JSONObject();
		root.put("manifest_version", "0.3");
		root.put("name", name);
		boolean test = McpService.isTestCopy();
		root.put("display_name", (test ? "ManaDesk TEST - " : "ManaDesk - ") + workspace.getAbsoluteFile().getName());
		// three numbers only, without the build qualifier
		root.put("version", version.replaceFirst("^(\\d+\\.\\d+\\.\\d+).*", "$1"));
		root.put("description", (test ? McpService.TEST_NOTE : "")
				+ "Lets Claude read the decks of, and create new ones in, the ManaDesk workspace "
				+ workspace.getAbsoluteFile().getName() + ". ManaDesk must be running.");
		root.put("author", author);
		root.put("server", server);
		root.put("tools", list);
		// the running ManaDesk gives the tools: it may have more than those listed when the extension was made
		root.put("tools_generated", Boolean.TRUE);
		return root.toJSONString();
	}

	public static void write(File workspace, File target, String version, List<McpTool> tools) throws IOException {
		try (InputStream bridge = McpExtension.class.getResourceAsStream("bridge.js")) {
			if (bridge == null)
				throw new IOException("bridge.js not found");
			try (OutputStream out = Files.newOutputStream(target.toPath());
					ZipOutputStream zip = new ZipOutputStream(out)) {
				zip.putNextEntry(new ZipEntry(MANIFEST));
				zip.write(manifest(workspace, version, tools).getBytes(StandardCharsets.UTF_8));
				zip.closeEntry();
				zip.putNextEntry(new ZipEntry(BRIDGE));
				bridge.transferTo(zip);
				zip.closeEntry();
			}
		}
	}
}
