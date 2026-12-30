/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - tools may create
 *******************************************************************************/
package com.manadesk.mcp;

import org.json.simple.JSONObject;

/** One function ManaDesk offers to an AI app. A tool may read or create, never change what exists. */
public interface McpTool {
	String name();

	String description();

	/** The JSON Schema of the arguments. */
	JSONObject inputSchema();

	/** Runs the tool and returns its answer as text. An exception is reported to the AI app as a tool error. */
	String call(JSONObject arguments) throws Exception;
}
