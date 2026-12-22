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
package com.reflexit.mtgtournament.core.tests;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import junit.framework.TestCase;

/**
 * Pure-logic test (plain JUnit): the "// @formatter:off/on" markers that protect test data from the Eclipse
 * formatter must not end up in the data read back by {@link TestFileUtils#extractComments}.
 */
public class TestFileUtilsFormatterTagsTest extends TestCase {
	private static StringBuilder[] extract(String source, String testName) throws IOException {
		return TestFileUtils.extractComments(testName, 1, new ByteArrayInputStream(source.getBytes(StandardCharsets.UTF_8)));
	}

	public void testBlockCommentWithTagsAroundIt() throws IOException {
		String src = "\t// @formatter:off\n" + "\t/*-\n" + "\t<a/>\n" + "\t<b/>\n" + "\t */\n" + "\t// @formatter:on\n"
				+ "\t@Test\n" + "\tpublic void test1() {\n";
		StringBuilder[] res = extract(src, "test1");
		assertEquals(1, res.length);
		assertEquals("<a/>\n<b/>\n", res[0].toString());
	}

	public void testLineCommentsWithTagsAroundThem() throws IOException {
		String src = "\t// @formatter:off\n" + "\t//<a/>\n" + "\t// @formatter:on\n" + "\tpublic void test1() {\n";
		assertEquals("<a/>\n", extract(src, "test1")[0].toString());
	}

	public void testOtherLineCommentsAreStillData() throws IOException {
		String src = "// @formatter:offensive text\n" + "public void test1() {\n";
		assertEquals(" @formatter:offensive text\n", extract(src, "test1")[0].toString());
	}
}
