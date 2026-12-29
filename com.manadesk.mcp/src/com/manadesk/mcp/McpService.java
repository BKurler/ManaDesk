/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - ManaDesk first in the instructions; readable settings for other AI apps
 *******************************************************************************/
package com.manadesk.mcp;

import java.io.File;
import java.io.IOException;
import java.net.BindException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.json.simple.JSONObject;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

import com.reflexit.magiccards.core.MagicLogger;

/** Starts and stops the MCP server of the running ManaDesk, and writes what an AI app needs to reach it. */
public final class McpService {
	private static McpHttpServer server;
	private static String problem;

	private McpService() {
	}

	/** Why the server could not start, or {@code null}. */
	public static synchronized String getProblem() {
		return problem;
	}

	public static synchronized boolean isRunning() {
		return server != null;
	}

	/** Stops the server, then starts it when the workspace's settings say so. */
	public static synchronized void apply(File workspace, ListDecksTool.Runner runner) {
		stop();
		problem = null;
		McpConfig config = McpConfig.load(workspace);
		if (!config.enabled)
			return;
		try {
			config.complete();
			config.save(workspace);
			String name = serverName(workspace);
			McpProtocol protocol = new McpProtocol(name, version(), instructions(workspace), tools(runner));
			server = new McpHttpServer(config.port, config.token, protocol);
		} catch (BindException e) {
			problem = "Port " + config.port + " is already used, possibly by another ManaDesk. Choose a new port.";
			MagicLogger.log(problem);
		} catch (IOException | RuntimeException e) {
			problem = "The MCP server could not start: " + e.getMessage();
			MagicLogger.log(e);
		}
	}

	public static synchronized void stop() {
		if (server != null) {
			server.stop();
			server = null;
		}
	}

	/** What the AI is told about the server. The workspace's folder is not part of it: the AI gets no path to look at. */
	static String instructions(File workspace) {
		return "ManaDesk, a Magic: The Gathering collection and deck manager (" + serverName(workspace) + "). "
				+ "Look in ManaDesk first, through these tools, for the user's decks and for card text, legality,"
				+ " prices and what the user owns. For what ManaDesk does not give, such as why a card is banned, use"
				+ " the internet. When creating or improving a deck, looking at existing decks online is welcome."
				+ " Do not look for, open or read ManaDesk's own files. The tools only read; they change nothing.";
	}

	private static List<McpTool> tools(ListDecksTool.Runner runner) {
		return Arrays.asList(new ListDecksTool(runner), new GetDeckTool(runner));
	}

	private static String version() {
		Bundle bundle = FrameworkUtil.getBundle(McpService.class);
		return bundle == null ? "0.0.0" : bundle.getVersion().toString();
	}

	/** Writes the Claude extension of the workspace. */
	public static void createExtension(File workspace, File target) throws IOException {
		McpExtension.write(workspace, target, version(), tools(null));
	}

	/** "manadesk-" and the workspace's folder name, so that several copies can be told apart. */
	public static String serverName(File workspace) {
		String folder = workspace.getAbsoluteFile().getName().toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
		return folder.isEmpty() ? "manadesk" : "manadesk-" + folder;
	}

	/**
	 * What an AI app needs to reach the server directly, in the "mcpServers" form many of them read. It holds the
	 * secret key of the workspace.
	 */
	public static String otherAppsSettings(File workspace, McpConfig config) {
		// written line by line: the user reads it, and it keeps this order
		return "{\n" //
				+ "  \"mcpServers\": {\n" //
				+ "    " + quoted(serverName(workspace)) + ": {\n" //
				+ "      \"type\": \"http\",\n" //
				+ "      \"url\": " + quoted("http://127.0.0.1:" + config.port + McpHttpServer.PATH) + ",\n" //
				+ "      \"headers\": { \"Authorization\": " + quoted("Bearer " + config.token) + " },\n" //
				// GitHub Copilot needs the list of tools it may use
				+ "      \"tools\": [\"*\"]\n" //
				+ "    }\n" //
				+ "  }\n" //
				+ "}\n";
	}

	private static String quoted(String value) {
		return "\"" + JSONObject.escape(value).replace("\\/", "/") + "\"";
	}
}
