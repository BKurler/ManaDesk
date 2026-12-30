/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - trace of the time spent on the UI thread
 *     Rémi Dutil (2026) - a copy run from Eclipse is a test server
 *******************************************************************************/
package com.manadesk.mcp.ui;

import org.eclipse.core.runtime.Platform;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.PlatformUI;

import com.reflexit.magiccards.core.FileUtils;
import com.reflexit.magiccards.core.MagicLogger;
import com.manadesk.mcp.McpService;

/** The workbench side of the MCP server: starts it, and runs its tools on the UI thread. */
public final class McpUi {
	/** Trace flag: how long each tool holds the UI thread. */
	static boolean TRACE_MCP_UI_THREAD = false;

	private McpUi() {
	}

	/** Starts, restarts or stops the server as the workspace's settings say. */
	public static void apply() {
		// development mode: ManaDesk was launched from Eclipse, not installed
		McpService.setTestCopy(Platform.inDevelopmentMode());
		McpService.apply(FileUtils.getWorkspace(), task -> {
			Display display = PlatformUI.getWorkbench().getDisplay();
			String[] result = new String[1];
			Exception[] failure = new Exception[1];
			display.syncExec(() -> {
				long start = System.nanoTime();
				try {
					result[0] = task.call();
				} catch (Exception e) {
					failure[0] = e;
				}
				if (TRACE_MCP_UI_THREAD)
					MagicLogger.log("MCP held the UI thread " + (System.nanoTime() - start) / 1000000 + " ms");
			});
			if (failure[0] != null)
				throw failure[0];
			return result[0];
		});
	}

	/** Once the workbench is up. */
	public static void startup() {
		try {
			apply();
		} catch (RuntimeException e) {
			MagicLogger.log(e); // never stop ManaDesk from starting
		}
	}
}
