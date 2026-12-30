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
 *     Rémi Dutil (2026) - create_deck and create_collection
 *     Rémi Dutil (2026) - search_help and get_help
 *     Rémi Dutil (2026) - search_cards and get_cards
 *     Rémi Dutil (2026) - collections, check_deck, get_needs, list_sets
 *     Rémi Dutil (2026) - a copy run from Eclipse is a separate "test" server
 *******************************************************************************/
package com.manadesk.mcp;

import java.io.File;
import java.io.IOException;
import java.net.BindException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.json.simple.JSONObject;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

import com.reflexit.magiccards.core.MagicLogger;

/** Starts and stops the MCP server of the running ManaDesk, and writes what an AI app needs to reach it. */
public final class McpService {
	private static McpHttpServer server;
	private static String problem;
	private static boolean testCopy;

	/** Put before what the AI reads of a test copy, so that it keeps to the user's everyday ManaDesk. */
	static final String TEST_NOTE = "TEST copy of ManaDesk: use it only when the user asks for the test ManaDesk;"
			+ " otherwise use the other ManaDesk server. ";

	private McpService() {
	}

	/** A test copy (run from Eclipse) has its own server name, and tells the AI to use it only when asked. */
	public static synchronized void setTestCopy(boolean test) {
		testCopy = test;
	}

	public static synchronized boolean isTestCopy() {
		return testCopy;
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
		return (isTestCopy() ? TEST_NOTE : "")
				+ "ManaDesk, a Magic: The Gathering collection and deck manager (" + serverName(workspace) + "). "
				+ "Look in ManaDesk first, through these tools, for the user's decks and for card text, legality,"
				+ " prices and what the user owns. For what ManaDesk does not give, such as why a card is banned, use"
				+ " the internet. ManaDesk keeps its own copy of the card database, which it calls the Scryfall Database: a"
				+ " question about it, or about the Scryfall database, is answered from ManaDesk first (search_cards"
				+ " without criteria counts its cards and printings), not from Scryfall's website."
				+ " When creating or improving a deck, looking at existing decks online is welcome."
				+ " Before analysing, comparing or creating decks, read the help page " + HelpTool.GUIDE + " with get_help."
				+ " For how many cards the user owns, or their value, use the copies totals of search_cards with scope"
				+ " owned; do not add up collections. When it gives digitalCopies, mention them apart, as digital:"
				+ " they are not physical cards and are not in the genuine or proxy totals."
				+ " When you give a price, say its currency and price source, as the answer names them."
				+ " When you create a deck or wishlist, give it a description summing up the user's request."
				+ " Always show where information comes from: say which facts are from ManaDesk and mark what is from the web"
				+ " (with its address) or from your own knowledge. ManaDesk keeps no card rulings; get_cards gives the"
				+ " address where they are read."
				+ " Do not look for, open or read ManaDesk's own files. The tools read, and can create new virtual decks and"
				+ " wishlists when the user asks; they never change or delete what exists."
				+ " The user does not want an AI to change what exists by any other way either: when asked for such a"
				+ " change, do not control the ManaDesk window or the computer and do not edit files; say that the user"
				+ " can make it in ManaDesk, or offer to create a changed copy under a new name.";
	}

	static List<McpTool> tools(ListDecksTool.Runner runner) {
		List<McpTool> tools = Arrays.asList(new ListDecksTool(runner), new GetDeckTool(runner),
				new SearchCardsTool(runner), new GetCardsTool(runner),
				new CollectionTool(runner, true), new CollectionTool(runner, false), new CheckDeckTool(runner),
				new GetNeedsTool(runner), new ListSetsTool(runner),
				new SetCompletionTool(runner),
				new CreateListTool(runner, true), new CreateListTool(runner, false),
				new HelpTool(HelpPages.installed(), true), new HelpTool(HelpPages.installed(), false));
		// said on each tool too: some AI apps do not pass the server's instructions on
		return isTestCopy() ? tools.stream().map(McpService::testTool).collect(Collectors.toList()) : tools;
	}

	private static McpTool testTool(McpTool tool) {
		return new McpTool() {
			@Override
			public String name() {
				return tool.name();
			}

			@Override
			public String description() {
				return TEST_NOTE + tool.description();
			}

			@Override
			public JSONObject inputSchema() {
				return tool.inputSchema();
			}

			@Override
			public String call(JSONObject arguments) throws Exception {
				return tool.call(arguments);
			}
		};
	}

	private static String version() {
		Bundle bundle = FrameworkUtil.getBundle(McpService.class);
		return bundle == null ? "0.0.0" : bundle.getVersion().toString();
	}

	/** Writes the Claude extension of the workspace. */
	public static void createExtension(File workspace, File target) throws IOException {
		McpExtension.write(workspace, target, version(), tools(null));
	}

	/**
	 * "manadesk-" (or "manadesk-test-") and the workspace's folder name, so that several copies can be told apart.
	 */
	public static String serverName(File workspace) {
		String folder = workspace.getAbsoluteFile().getName().toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
		String prefix = isTestCopy() ? "manadesk-test" : "manadesk";
		return folder.isEmpty() ? prefix : prefix + "-" + folder;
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
