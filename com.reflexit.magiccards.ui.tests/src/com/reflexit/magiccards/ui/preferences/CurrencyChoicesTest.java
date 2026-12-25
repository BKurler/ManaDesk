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
package com.reflexit.magiccards.ui.preferences;

import com.reflexit.magiccards.core.sync.CurrencyConvertor;

import junit.framework.TestCase;

/** The "Show prices in:" list of the preferences. */
public class CurrencyChoicesTest extends TestCase {
	public void testSameAsSourceComesFirstWithAnEmptyValue() {
		String[] first = MagicPreferencePage.getCurrencyChoices()[0];
		assertEquals("Same as the price source", first[0]);
		assertEquals("", first[1]);
	}

	public void testEverySupportedCurrencyIsListed() {
		String[][] choices = MagicPreferencePage.getCurrencyChoices();
		assertEquals(CurrencyConvertor.getSupportedCurrencies().length + 1, choices.length);
		for (int i = 1; i < choices.length; i++)
			assertTrue(choices[i][0], choices[i][0].endsWith("(" + choices[i][1] + ")"));
	}
}
