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
package com.manadesk.mcp.ui;

import junit.framework.TestCase;

/** The secret key is not on screen unless asked for. */
public class McpSettingsDialogTest extends TestCase {
	public void testTheKeyIsHidden() {
		assertEquals("Bearer " + McpSettingsDialog.HIDDEN, McpSettingsDialog.masked("Bearer s3cret", "s3cret", false));
	}

	public void testTheKeyIsShownWhenAsked() {
		assertEquals("Bearer s3cret", McpSettingsDialog.masked("Bearer s3cret", "s3cret", true));
	}

	public void testNoKey() {
		assertEquals("text", McpSettingsDialog.masked("text", "", false));
	}
}
