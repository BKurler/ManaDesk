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

import java.util.Collections;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;

import junit.framework.TestCase;

public class McpProtocolTest extends TestCase {
	static McpTool tool(final boolean fail) {
		return new McpTool() {
			@Override
			public String name() {
				return "hello";
			}

			@Override
			public String description() {
				return "Says hello";
			}

			@SuppressWarnings("unchecked")
			@Override
			public JSONObject inputSchema() {
				JSONObject schema = new JSONObject();
				schema.put("type", "object");
				return schema;
			}

			@Override
			public String call(JSONObject arguments) throws Exception {
				if (fail)
					throw new IllegalStateException("not now");
				return "hello é";
			}
		};
	}

	private final McpProtocol protocol = new McpProtocol("test", "1", "Read only", Collections.singletonList(tool(false)));

	private static final String META = "\"_meta\":{\"io.modelcontextprotocol/protocolVersion\":\"2026-07-28\","
			+ "\"io.modelcontextprotocol/clientCapabilities\":{}}";

	private static String request(String method, String params) {
		return "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"" + method + "\",\"params\":{" + params + "}}";
	}

	private static JSONObject result(McpProtocol.Reply reply) {
		assertEquals(200, reply.status);
		JSONObject response = (JSONObject) JSONValue.parse(reply.body);
		assertEquals(Long.valueOf(7), response.get("id"));
		return (JSONObject) response.get("result");
	}

	private static long errorCode(McpProtocol.Reply reply) {
		return (Long) ((JSONObject) ((JSONObject) JSONValue.parse(reply.body)).get("error")).get("code");
	}

	public void testInitializeAnswersTheAskedVersion() {
		JSONObject result = result(protocol.handle(request("initialize", "\"protocolVersion\":\"2025-06-18\"")));
		assertEquals("2025-06-18", result.get("protocolVersion"));
		assertEquals("test", ((JSONObject) result.get("serverInfo")).get("name"));
		assertTrue(((JSONObject) result.get("capabilities")).containsKey("tools"));
	}

	public void testInitializeAnswersItsNewestToAnUnknownVersion() {
		JSONObject result = result(protocol.handle(request("initialize", "\"protocolVersion\":\"1999-01-01\"")));
		assertEquals("2025-11-25", result.get("protocolVersion"));
	}

	public void testListAndCall() {
		JSONObject list = result(protocol.handle(request("tools/list", "")));
		assertEquals("hello", ((JSONObject) ((JSONArray) list.get("tools")).get(0)).get("name"));
		assertFalse(list.containsKey("resultType"));
		JSONObject call = result(protocol.handle(request("tools/call", "\"name\":\"hello\"")));
		assertEquals("hello é", ((JSONObject) ((JSONArray) call.get("content")).get(0)).get("text"));
		assertEquals(Boolean.FALSE, call.get("isError"));
	}

	public void testStatelessClient() {
		JSONObject discover = result(protocol.handle(request("server/discover", META)));
		assertEquals("complete", discover.get("resultType"));
		assertTrue(((JSONArray) discover.get("supportedVersions")).contains("2026-07-28"));
		JSONObject list = result(protocol.handle(request("tools/list", META)));
		assertEquals("complete", list.get("resultType"));
		assertEquals("private", list.get("cacheScope"));
		assertTrue(list.containsKey("ttlMs"));
		assertEquals(404, protocol.handle(request("resources/list", META)).status);
	}

	public void testUnsupportedStatelessVersion() {
		McpProtocol.Reply reply = protocol.handle(
				request("tools/list", "\"_meta\":{\"io.modelcontextprotocol/protocolVersion\":\"2099-01-01\"}"));
		assertEquals(400, reply.status);
		assertEquals(-32022, errorCode(reply));
	}

	public void testNotificationGetsNoAnswer() {
		McpProtocol.Reply reply = protocol.handle("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}");
		assertEquals(202, reply.status);
		assertNull(reply.body);
	}

	public void testErrors() {
		assertEquals(-32700, errorCode(protocol.handle("{not json")));
		assertEquals(-32600, errorCode(protocol.handle("[]")));
		assertEquals(-32601, errorCode(protocol.handle(request("nothing", ""))));
		assertEquals(-32602, errorCode(protocol.handle(request("tools/call", "\"name\":\"absent\""))));
	}

	public void testFailingToolIsAToolError() {
		McpProtocol failing = new McpProtocol("test", "1", "", Collections.singletonList(tool(true)));
		JSONObject result = result(failing.handle(request("tools/call", "\"name\":\"hello\"")));
		assertEquals(Boolean.TRUE, result.get("isError"));
		assertTrue(result.toJSONString().contains("not now"));
	}
}
