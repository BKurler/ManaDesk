/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - display currency choice and rate precedence tests
 *******************************************************************************/
package com.reflexit.magiccards.core.sync;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Currency;

import junit.framework.TestCase;

/**
 * The currency.txt record parsing (CurrencyConvertor.load): "FROM_TO|rate|date" lines, the six letter
 * form, and the records that must be ignored. Uses pairs no other test relies on; reads a stream only,
 * never a file. Plain JUnit; offline (no rate is fetched since each pair asked for is loaded here).
 */
public class CurrencyConvertorLoadTest extends TestCase {
	private static void load(String text) throws IOException {
		CurrencyConvertor.load(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
	}

	private static double rate(String from, String to) {
		return CurrencyConvertor.getRate(Currency.getInstance(from), Currency.getInstance(to));
	}

	public void testLoadsUnderscoreRecords() throws IOException {
		// the file holds both directions of a pair, each one is a record of its own
		load("JPY_CHF|0.0065|08/08/2020 8:42pm\nCHF_JPY|153.5|08/08/2020 8:42pm\n");
		assertEquals(0.0065, rate("JPY", "CHF"), 1e-9);
		assertEquals(153.5, rate("CHF", "JPY"), 1e-9);
	}

	public void testLoadsSixLetterCode() throws IOException {
		load("GBPNOK|12.5|08/08/2020 8:42pm\n");
		assertEquals(12.5, rate("GBP", "NOK"), 1e-9);
	}

	public void testMissingDateIsAccepted() throws IOException {
		load("SEK_DKK|0.7\n");
		assertEquals(0.7, rate("SEK", "DKK"), 1e-9);
	}

	public void testBadRecordsAreIgnoredAndTheRestIsLoaded() throws IOException {
		load("not a record\n" + "|1.5|\n" + "NZD_AUD|0|08/08/2020 8:42pm\n" + "NZD_AUD|abc|08/08/2020 8:42pm\n"
				+ "PLN_HUF|70.0|08/08/2020 8:42pm\n");
		assertEquals(70.0, rate("PLN", "HUF"), 1e-9);
	}

	public void testEuroRatesWinOverASavedDirectRate() throws IOException {
		load("HKD_ZAR|99\nHKD_EUR|0.5\nEUR_ZAR|20\n");
		assertEquals(10.0, rate("HKD", "ZAR"), 1e-9);
	}

	public void testChosenCurrencyIsShownWhenItsRateIsKnown() throws IOException {
		load("MYR_EUR|0.2\nEUR_THB|36\n");
		assertEquals("THB", CurrencyConvertor.displayCurrency("THB", "MYR"));
		assertEquals("EUR", CurrencyConvertor.displayCurrency("EUR", "MYR"));
	}

	public void testSourceCurrencyWhenNothingIsChosenOrKnown() {
		assertEquals("EUR", CurrencyConvertor.displayCurrency("", "EUR"));
		assertEquals("USD", CurrencyConvertor.displayCurrency(null, "USD"));
		assertEquals("USD", CurrencyConvertor.displayCurrency("XXX", "USD")); // not offered
		assertEquals("IDR", CurrencyConvertor.displayCurrency("INR", "IDR")); // no rate
	}

	public void testSameCurrencyIsOne() {
		assertEquals(1.0, rate("USD", "USD"), 0.0);
	}
}
