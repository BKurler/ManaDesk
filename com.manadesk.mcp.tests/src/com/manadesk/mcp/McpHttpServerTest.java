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

import java.net.BindException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Collections;

import junit.framework.TestCase;

/** A real server on a free local port. */
public class McpHttpServerTest extends TestCase {
	private static final String PING = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";

	private McpHttpServer server;

	@Override
	protected void setUp() throws Exception {
		McpProtocol protocol = new McpProtocol("test", "1", "",
				Collections.singletonList(McpProtocolTest.tool(false)));
		server = new McpHttpServer(0, "secret", protocol);
	}

	@Override
	protected void tearDown() throws Exception {
		server.stop();
	}

	private int post(String authorization, String origin) throws Exception {
		HttpRequest.Builder request = HttpRequest
				.newBuilder(URI.create("http://127.0.0.1:" + server.getPort() + McpHttpServer.PATH))
				.POST(HttpRequest.BodyPublishers.ofString(PING));
		if (authorization != null)
			request.header("Authorization", authorization);
		if (origin != null)
			request.header("Origin", origin);
		return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString()).statusCode();
	}

	public void testKeyAndOrigin() throws Exception {
		assertEquals(200, post("Bearer secret", null));
		assertEquals(200, post("Bearer secret", "http://localhost:3000"));
		assertEquals(401, post(null, null));
		assertEquals(401, post("Bearer wrong", null));
		assertEquals(403, post("Bearer secret", "https://example.com"));
	}

	public void testGetIsRefused() throws Exception {
		HttpRequest request = HttpRequest
				.newBuilder(URI.create("http://127.0.0.1:" + server.getPort() + McpHttpServer.PATH))
				.header("Authorization", "Bearer secret").build();
		assertEquals(405, HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString()).statusCode());
	}

	public void testTakenPort() throws Exception {
		try {
			new McpHttpServer(server.getPort(), "other", null).stop();
			fail("the port is taken");
		} catch (BindException expected) {
			// expected
		}
	}
}
