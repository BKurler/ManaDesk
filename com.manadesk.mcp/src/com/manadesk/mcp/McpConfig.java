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
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.Properties;

/**
 * The MCP server settings of one workspace, in {@code <workspace>/mcp/mcp.properties}, so that each copy of
 * ManaDesk has its own port and secret key. The bridge of the Claude extension reads the same file.
 */
public class McpConfig {
	public static final String FOLDER = "mcp";
	public static final String FILE = "mcp.properties";

	public boolean enabled;
	/** 0 until a port was chosen. */
	public int port;
	public String token = "";

	public static File file(File workspace) {
		return new File(new File(workspace, FOLDER), FILE);
	}

	public static McpConfig load(File workspace) {
		McpConfig config = new McpConfig();
		File file = file(workspace);
		if (!file.isFile())
			return config;
		Properties p = new Properties();
		try (InputStream in = Files.newInputStream(file.toPath())) {
			p.load(in);
		} catch (IOException e) {
			return config;
		}
		config.enabled = Boolean.parseBoolean(p.getProperty("enabled"));
		config.token = p.getProperty("token", "");
		try {
			config.port = Integer.parseInt(p.getProperty("port", "0"));
		} catch (NumberFormatException e) {
			config.port = 0;
		}
		return config;
	}

	public void save(File workspace) throws IOException {
		File file = file(workspace);
		Files.createDirectories(file.getParentFile().toPath());
		Properties p = new Properties();
		p.setProperty("enabled", Boolean.toString(enabled));
		p.setProperty("port", Integer.toString(port));
		p.setProperty("token", token);
		try (OutputStream out = Files.newOutputStream(file.toPath())) {
			p.store(out, "ManaDesk MCP server of this workspace - the token is a secret");
		}
	}

	/** Gives a port and a secret key to a configuration that has none. */
	public void complete() throws IOException {
		if (port <= 0 || port > 65535)
			port = freePort();
		if (token.isEmpty())
			token = newToken();
	}

	public static int freePort() throws IOException {
		try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
			return socket.getLocalPort();
		}
	}

	static String newToken() {
		byte[] bytes = new byte[24];
		new SecureRandom().nextBytes(bytes);
		StringBuilder hex = new StringBuilder();
		for (byte b : bytes)
			hex.append(String.format("%02x", b & 0xff));
		return hex.toString();
	}
}
