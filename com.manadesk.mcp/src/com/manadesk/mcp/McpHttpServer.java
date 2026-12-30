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

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.reflexit.magiccards.core.MagicLogger;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * The web service AI apps talk to (MCP over HTTP). It listens on this computer only (127.0.0.1), needs the
 * workspace's secret key, and refuses requests that come from a web page.
 */
public class McpHttpServer {
	/** Trace flag: each request received and its status. */
	static boolean TRACE_MCP = false;

	public static final String PATH = "/mcp";
	private static final int MAX_REQUEST = 1024 * 1024;

	private final HttpServer server;
	private final ExecutorService executor;
	private final McpProtocol protocol;
	private final String token;

	/** Starts listening; throws {@link java.net.BindException} when the port is taken. */
	public McpHttpServer(int port, String token, McpProtocol protocol) throws IOException {
		this.protocol = protocol;
		this.token = token;
		this.server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
		this.executor = Executors.newFixedThreadPool(2, r -> {
			Thread t = new Thread(r, "ManaDesk MCP");
			t.setDaemon(true);
			return t;
		});
		server.setExecutor(executor);
		server.createContext(PATH, this::serve);
		server.start();
	}

	public int getPort() {
		return server.getAddress().getPort();
	}

	public void stop() {
		server.stop(0);
		executor.shutdownNow();
	}

	private void serve(HttpExchange exchange) throws IOException {
		try {
			McpProtocol.Reply reply = answer(exchange);
			byte[] body = reply.body == null ? null : reply.body.getBytes(StandardCharsets.UTF_8);
			if (body != null)
				exchange.getResponseHeaders().set("Content-Type", "application/json");
			exchange.sendResponseHeaders(reply.status, body == null ? -1 : body.length);
			if (body != null) {
				try (OutputStream out = exchange.getResponseBody()) {
					out.write(body);
				}
			}
			if (TRACE_MCP)
				MagicLogger.log("MCP " + exchange.getRequestMethod() + " -> " + reply.status);
		} catch (RuntimeException e) {
			MagicLogger.log(e);
			exchange.sendResponseHeaders(500, -1);
		} finally {
			exchange.close();
		}
	}

	private McpProtocol.Reply answer(HttpExchange exchange) throws IOException {
		if (!isLocalOrigin(exchange.getRequestHeaders().getFirst("Origin")))
			return new McpProtocol.Reply(403, null);
		if (!isAuthorized(exchange.getRequestHeaders().getFirst("Authorization"), token))
			return new McpProtocol.Reply(401, null);
		if (!"POST".equals(exchange.getRequestMethod()))
			return new McpProtocol.Reply(405, null);
		byte[] bytes;
		try (InputStream in = exchange.getRequestBody()) {
			bytes = in.readNBytes(MAX_REQUEST + 1);
		}
		if (bytes.length > MAX_REQUEST)
			return new McpProtocol.Reply(413, null);
		String request = new String(bytes, StandardCharsets.UTF_8);
		if (TRACE_MCP)
			MagicLogger.log("MCP request: " + request);
		return protocol.handle(request);
	}

	/** AI apps send no Origin; a web page always does, and only a local one is accepted. */
	static boolean isLocalOrigin(String origin) {
		return origin == null || origin.matches("https?://(localhost|127\\.0\\.0\\.1)(:\\d+)?");
	}

	static boolean isAuthorized(String header, String token) {
		if (header == null || token.isEmpty())
			return false;
		return MessageDigest.isEqual(header.getBytes(StandardCharsets.UTF_8),
				("Bearer " + token).getBytes(StandardCharsets.UTF_8));
	}
}
