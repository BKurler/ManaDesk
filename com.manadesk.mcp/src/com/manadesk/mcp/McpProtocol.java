/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - trace of the time each tool takes
 *******************************************************************************/
package com.manadesk.mcp;

import java.util.ArrayList;
import java.util.List;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;

import com.reflexit.magiccards.core.MagicLogger;

/**
 * The part of the Model Context Protocol (modelcontextprotocol.io) that a server with tools needs, as JSON-RPC
 * messages in and out. It answers both kinds of client: those that start with {@code initialize} (up to version
 * 2025-11-25) and those from 2026-07-28, which send their version with every request and ask
 * {@code server/discover}. No state is kept between messages.
 */
public class McpProtocol {
	/** Trace flag: what each tool was asked, how long it took and the size of its answer. */
	static boolean TRACE_MCP_TIME = false;

	/** Versions that start with initialize, newest first. */
	static final String[] INITIALIZE_VERSIONS = { "2025-11-25", "2025-06-18", "2025-03-26", "2024-11-05" };
	/** The version that sends itself with every request. */
	static final String STATELESS_VERSION = "2026-07-28";

	static final String META_VERSION = "io.modelcontextprotocol/protocolVersion";
	static final String META_SERVER = "io.modelcontextprotocol/serverInfo";

	static final int PARSE_ERROR = -32700;
	static final int INVALID_REQUEST = -32600;
	static final int METHOD_NOT_FOUND = -32601;
	static final int INVALID_PARAMS = -32602;
	static final int UNSUPPORTED_VERSION = -32022;

	private final String serverName;
	private final String serverVersion;
	private final String instructions;
	private final List<McpTool> tools = new ArrayList<>();

	public McpProtocol(String serverName, String serverVersion, String instructions, List<McpTool> tools) {
		this.serverName = serverName;
		this.serverVersion = serverVersion;
		this.instructions = instructions;
		this.tools.addAll(tools);
	}

	/** An answer: the JSON to send back ({@code null} for a notification) and the HTTP status it goes with. */
	public static final class Reply {
		public final int status;
		public final String body;

		Reply(int status, String body) {
			this.status = status;
			this.body = body;
		}
	}

	@SuppressWarnings("unchecked")
	public Reply handle(String message) {
		Object parsed = JSONValue.parse(message);
		if (parsed == null)
			return error(400, null, PARSE_ERROR, "Parse error", null);
		if (!(parsed instanceof JSONObject))
			return error(400, null, INVALID_REQUEST, "Invalid request", null);
		JSONObject request = (JSONObject) parsed;
		Object id = request.get("id");
		Object method = request.get("method");
		if (id == null)
			return new Reply(202, null); // a notification: nothing to answer
		if (!(method instanceof String))
			return error(400, id, INVALID_REQUEST, "Invalid request", null);
		JSONObject params = object(request.get("params"));
		Object version = object(params.get("_meta")).get(META_VERSION);
		boolean stateless = version != null;
		if (stateless && !STATELESS_VERSION.equals(version)) {
			JSONObject data = new JSONObject();
			data.put("supported", supportedVersions());
			data.put("requested", version);
			return error(400, id, UNSUPPORTED_VERSION, "Unsupported protocol version", data);
		}
		JSONObject result;
		switch ((String) method) {
		case "initialize":
			result = initialize(params);
			break;
		case "ping":
			result = new JSONObject();
			break;
		case "server/discover":
			result = discover();
			break;
		case "tools/list":
			result = listTools();
			if (stateless)
				cacheable(result);
			break;
		case "tools/call":
			McpTool tool = tool(params.get("name"));
			if (tool == null)
				return error(200, id, INVALID_PARAMS, "Unknown tool: " + params.get("name"), null);
			result = call(tool, object(params.get("arguments")));
			break;
		default:
			return error(stateless ? 404 : 200, id, METHOD_NOT_FOUND, "Method not found: " + method, null);
		}
		if (stateless)
			result.put("resultType", "complete");
		JSONObject response = new JSONObject();
		response.put("jsonrpc", "2.0");
		response.put("id", id);
		response.put("result", result);
		return new Reply(200, response.toJSONString());
	}

	@SuppressWarnings("unchecked")
	private static JSONArray supportedVersions() {
		JSONArray versions = new JSONArray();
		versions.add(STATELESS_VERSION);
		for (String v : INITIALIZE_VERSIONS)
			versions.add(v);
		return versions;
	}

	@SuppressWarnings("unchecked")
	private JSONObject serverInfo() {
		JSONObject info = new JSONObject();
		info.put("name", serverName);
		info.put("version", serverVersion);
		return info;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject capabilities() {
		JSONObject capabilities = new JSONObject();
		capabilities.put("tools", new JSONObject());
		return capabilities;
	}

	@SuppressWarnings("unchecked")
	private JSONObject initialize(JSONObject params) {
		Object asked = params.get("protocolVersion");
		String version = INITIALIZE_VERSIONS[0];
		for (String v : INITIALIZE_VERSIONS) {
			if (v.equals(asked))
				version = v;
		}
		JSONObject result = new JSONObject();
		result.put("protocolVersion", version);
		result.put("capabilities", capabilities());
		result.put("serverInfo", serverInfo());
		result.put("instructions", instructions);
		return result;
	}

	@SuppressWarnings("unchecked")
	private JSONObject discover() {
		JSONObject result = new JSONObject();
		result.put("supportedVersions", supportedVersions());
		result.put("capabilities", capabilities());
		JSONObject meta = new JSONObject();
		meta.put(META_SERVER, serverInfo());
		result.put("_meta", meta);
		result.put("instructions", instructions);
		cacheable(result);
		return result;
	}

	@SuppressWarnings("unchecked")
	private static void cacheable(JSONObject result) {
		result.put("ttlMs", Integer.valueOf(0));
		result.put("cacheScope", "private");
	}

	@SuppressWarnings("unchecked")
	private JSONObject listTools() {
		JSONArray list = new JSONArray();
		for (McpTool tool : tools) {
			JSONObject entry = new JSONObject();
			entry.put("name", tool.name());
			entry.put("description", tool.description());
			entry.put("inputSchema", tool.inputSchema());
			list.add(entry);
		}
		JSONObject result = new JSONObject();
		result.put("tools", list);
		return result;
	}

	private McpTool tool(Object name) {
		for (McpTool tool : tools) {
			if (tool.name().equals(name))
				return tool;
		}
		return null;
	}

	@SuppressWarnings("unchecked")
	private static JSONObject call(McpTool tool, JSONObject arguments) {
		long start = System.nanoTime();
		String text;
		boolean failed = false;
		try {
			text = tool.call(arguments);
			if (TRACE_MCP_TIME)
				MagicLogger.log("MCP tool " + tool.name() + " " + arguments + ": " + (System.nanoTime() - start) / 1000000
						+ " ms, " + text.length() + " characters");
		} catch (Exception e) {
			MagicLogger.log(e);
			text = "ManaDesk could not do this: " + (e.getMessage() == null ? e.toString() : e.getMessage());
			failed = true;
		}
		JSONObject content = new JSONObject();
		content.put("type", "text");
		content.put("text", text);
		JSONArray contents = new JSONArray();
		contents.add(content);
		JSONObject result = new JSONObject();
		result.put("content", contents);
		result.put("isError", Boolean.valueOf(failed));
		return result;
	}

	private static JSONObject object(Object value) {
		return value instanceof JSONObject ? (JSONObject) value : new JSONObject();
	}

	@SuppressWarnings("unchecked")
	private static Reply error(int status, Object id, int code, String message, JSONObject data) {
		JSONObject error = new JSONObject();
		error.put("code", Integer.valueOf(code));
		error.put("message", message);
		if (data != null)
			error.put("data", data);
		JSONObject response = new JSONObject();
		response.put("jsonrpc", "2.0");
		response.put("id", id);
		response.put("error", error);
		return new Reply(status, response.toJSONString());
	}
}
