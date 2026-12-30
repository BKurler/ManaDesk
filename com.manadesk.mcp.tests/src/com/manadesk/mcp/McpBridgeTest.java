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
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

import junit.framework.TestCase;

/**
 * Runs the extension's bridge against a real server. Needs Node: the {@code MANADESK_NODE} environment variable or
 * {@code node} on the path (VS Code's Code executable also works). Without it, nothing is checked.
 */
public class McpBridgeTest extends TestCase {
	private static final String PING = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";

	private McpHttpServer server;
	private File workspace;
	private File script;

	private static String node() {
		String node = System.getenv("MANADESK_NODE");
		return node == null ? "node" : node;
	}

	private static ProcessBuilder command(String... args) {
		ProcessBuilder builder = new ProcessBuilder(args);
		builder.environment().put("ELECTRON_RUN_AS_NODE", "1");
		return builder;
	}

	private static boolean hasNode() {
		try {
			Process p = command(node(), "--version").start();
			return p.waitFor(30, TimeUnit.SECONDS) && p.exitValue() == 0;
		} catch (IOException e) {
			return false;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return false;
		}
	}

	@Override
	protected void setUp() throws Exception {
		workspace = Files.createTempDirectory("mcp bridge ").toFile();
		script = new File(workspace, "bridge.js");
		try (InputStream in = McpExtension.class.getResourceAsStream("bridge.js")) {
			Files.copy(in, script.toPath(), StandardCopyOption.REPLACE_EXISTING);
		}
		server = new McpHttpServer(0, "secret",
				new McpProtocol("test", "1", "", Collections.singletonList(McpProtocolTest.tool(false))));
	}

	@Override
	protected void tearDown() throws Exception {
		server.stop();
		script.delete();
		McpConfig.file(workspace).delete();
		McpConfig.file(workspace).getParentFile().delete();
		workspace.delete();
	}

	private void configure(String token) throws IOException {
		McpConfig config = new McpConfig();
		config.port = server.getPort();
		config.token = token;
		config.save(workspace);
	}

	private String bridge(String messages) throws Exception {
		Process p = command(node(), script.getAbsolutePath(), workspace.getAbsolutePath())
				.redirectError(ProcessBuilder.Redirect.INHERIT).start();
		try (OutputStream out = p.getOutputStream()) {
			out.write(messages.getBytes(StandardCharsets.UTF_8));
		}
		String answer = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
		assertTrue(p.waitFor(30, TimeUnit.SECONDS));
		return answer;
	}

	public void testBridge() throws Exception {
		if (!hasNode()) {
			System.out.println("McpBridgeTest: no Node, bridge not checked");
			return;
		}
		configure("secret");
		String out = bridge("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}\n"
				+ "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\",\"params\":{\"name\":\"hello\"}}\n"
				+ PING + "\n");
		String[] lines = out.split("\n");
		assertEquals("none for the notification: " + out, 2, lines.length);
		assertTrue("in order, accents kept: " + out, lines[0].contains("hello é"));

		configure("not-the-key");
		assertTrue(bridge(PING + "\n").contains("another workspace"));

		configure("secret");
		server.stop();
		assertTrue(bridge(PING + "\n").contains("not running"));
	}
}
