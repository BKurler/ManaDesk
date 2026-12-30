/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - McpSettingsDialogTest, CreateListToolTest, HelpToolTest, SearchCardsToolTest, MoreToolsTest
 *     Rémi Dutil (2026) - McpToolsEndToEndTest
 *******************************************************************************/
package com.manadesk.mcp.tests;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;

import com.manadesk.mcp.GetDeckToolTest;
import com.manadesk.mcp.HelpToolTest;
import com.manadesk.mcp.SearchCardsToolTest;
import com.manadesk.mcp.MoreToolsTest;
import com.manadesk.mcp.ListDecksToolTest;
import com.manadesk.mcp.CreateListToolTest;
import com.manadesk.mcp.McpBridgeTest;
import com.manadesk.mcp.McpConfigTest;
import com.manadesk.mcp.McpExtensionTest;
import com.manadesk.mcp.McpHttpServerTest;
import com.manadesk.mcp.McpProtocolTest;
import com.manadesk.mcp.ui.McpSettingsDialogTest;

@RunWith(Suite.class)
@SuiteClasses({ McpProtocolTest.class, McpHttpServerTest.class, McpConfigTest.class, McpExtensionTest.class,
		McpBridgeTest.class, ListDecksToolTest.class, com.manadesk.mcp.McpToolsEndToEndTest.class,
		GetDeckToolTest.class, McpSettingsDialogTest.class,
		CreateListToolTest.class, com.manadesk.mcp.FoldersTest.class, com.manadesk.mcp.CompletionAndDetailsTest.class, HelpToolTest.class, SearchCardsToolTest.class, MoreToolsTest.class,
		com.manadesk.mcp.TestCopyTest.class })
public class AllMcpTests {
}
