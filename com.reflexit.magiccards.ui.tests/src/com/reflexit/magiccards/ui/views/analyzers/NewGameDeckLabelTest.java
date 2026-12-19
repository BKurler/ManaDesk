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
package com.reflexit.magiccards.ui.views.analyzers;

import junit.framework.TestCase;

/** The deck line of the New Game dialog: the name followed by the format in parentheses. Plain JUnit, in AllTests. */
public class NewGameDeckLabelTest extends TestCase {
	public void testFormatFollowsTheNameInParentheses() {
		assertEquals("Burn (Modern)", NewGameDialog.deckLabel("Burn", "Modern"));
	}

	public void testNoFormatNoParentheses() {
		assertEquals("Burn", NewGameDialog.deckLabel("Burn", null));
		assertEquals("Burn", NewGameDialog.deckLabel("Burn", ""));
		assertEquals("Burn", NewGameDialog.deckLabel("Burn", "  "));
	}
}
