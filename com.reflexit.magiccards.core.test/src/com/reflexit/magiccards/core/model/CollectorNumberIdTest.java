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
package com.reflexit.magiccards.core.model;

import org.junit.Assert;
import org.junit.Test;

/** Plain JUnit: the fast collector-number parse keeps the results of the old exception / regex one. */
public class CollectorNumberIdTest {
	private static int id(String s) {
		return AbstractMagicCard.collectorNumberId(s);
	}

	@Test
	public void plainNumbers() {
		Assert.assertEquals(12, id("12"));
		Assert.assertEquals(0, id("0"));
		Assert.assertEquals(2147483647, id("2147483647"));
	}

	@Test
	public void leadingLetterAndSuffix() {
		Assert.assertEquals(5, id("A5"));
		Assert.assertEquals(12, id("12a"));
		Assert.assertEquals(12, id("12★"));
		Assert.assertEquals(7, id("B7s"));
	}

	@Test
	public void emptyAndNonNumeric() {
		Assert.assertEquals(0, id(null));
		Assert.assertEquals(0, id(""));
		Assert.assertEquals(0, id("abc"));
		Assert.assertEquals(0, id("★12"));
	}

	@Test
	public void oddShapesStillMatchTheOldParse() {
		Assert.assertEquals(0, id("12.5"));
		Assert.assertEquals(0, id("5-6"));
		Assert.assertEquals(0, id("12.a"));
		Assert.assertEquals(0, id("99999999999")); // too big for an int
	}
}
