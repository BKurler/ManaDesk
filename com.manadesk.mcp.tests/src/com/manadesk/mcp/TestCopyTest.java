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

import junit.framework.TestCase;

/** A copy run from Eclipse shows up in the AI apps as a separate "test" server. */
public class TestCopyTest extends TestCase {
	private final File workspace = new File("x", "Main");
	private boolean before;

	@Override
	protected void setUp() {
		before = McpService.isTestCopy();
	}

	@Override
	protected void tearDown() {
		McpService.setTestCopy(before);
	}

	public void testAnInstalledCopyHasNoTestMark() {
		McpService.setTestCopy(false);
		assertEquals("manadesk-main", McpService.serverName(workspace));
		assertFalse(McpService.instructions(workspace).contains("TEST"));
		for (McpTool tool : McpService.tools(null))
			assertFalse(tool.name(), tool.description().contains("TEST copy"));
		assertFalse(McpExtension.manifest(workspace, "1.0.0", McpService.tools(null)).contains("TEST"));
	}

	public void testATestCopyIsNamedAndSaysWhenToUseIt() {
		McpService.setTestCopy(true);
		assertEquals("manadesk-test-main", McpService.serverName(workspace));
		assertTrue(McpService.instructions(workspace).startsWith(McpService.TEST_NOTE));
		for (McpTool tool : McpService.tools(null))
			assertTrue(tool.name(), tool.description().startsWith(McpService.TEST_NOTE));
		String manifest = McpExtension.manifest(workspace, "1.0.0", McpService.tools(null));
		assertTrue(manifest.contains("\"name\":\"manadesk-test-main\""));
		assertTrue(manifest.contains("ManaDesk TEST - Main"));
	}
}
