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
package com.reflexit.magiccards.core.sync;

import java.net.MalformedURLException;
import java.net.URL;

import junit.framework.TestCase;

/** The internal "Flip" link of the card description: the card id is put in the link and read back. Plain JUnit. */
public class GatherHelperTest extends TestCase {
	public void testIdRoundTrip() {
		URL url = GatherHelper.createImageDetailURL("8b069e6a-2c0e-4fc9-8e19-08bf1245a6c0");
		assertEquals("8b069e6a-2c0e-4fc9-8e19-08bf1245a6c0", GatherHelper.extractCardIdFromURL(url));
	}

	public void testNumericAndUnderscoreIds() {
		assertEquals("12345", GatherHelper.extractCardIdFromURL(GatherHelper.createImageDetailURL("12345")));
		assertEquals("a_b-9", GatherHelper.extractCardIdFromURL(GatherHelper.createImageDetailURL("a_b-9")));
	}

	public void testIdIsFoundAmongOtherParameters() throws MalformedURLException {
		URL url = new URL("http://example.com/x?a=1&multiverseid=abc-1&b=2");
		assertEquals("abc-1", GatherHelper.extractCardIdFromURL(url));
	}

	public void testNoIdGivesNull() throws MalformedURLException {
		assertNull(GatherHelper.extractCardIdFromURL(new URL("http://example.com/x?other=1")));
	}
}
