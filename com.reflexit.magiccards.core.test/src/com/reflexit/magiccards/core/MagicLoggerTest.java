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
package com.reflexit.magiccards.core;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import junit.framework.TestCase;

/**
 * Characterization of {@link MagicLogger} outside the workbench (no log service): everything goes to
 * {@code System.err} with a prefix. Written before the deprecated core {@code Activator} is taken out of
 * the logging path. Forces {@code MagicLogger.rcp} to false for each test and restores it, so it gives the
 * same result as a plain JUnit run or as a JUnit Plug-in Test. See {@link MagicLoggerLogServiceTest} for
 * the workbench side. Pure logic.
 */
public class MagicLoggerTest extends TestCase {
	private PrintStream oldErr;
	private ByteArrayOutputStream err;
	private boolean oldRcp;

	@Override
	protected void setUp() {
		oldRcp = MagicLogger.rcp;
		MagicLogger.rcp = false;
		oldErr = System.err;
		err = new ByteArrayOutputStream();
		System.setErr(new PrintStream(err, true));
	}

	@Override
	protected void tearDown() {
		System.setErr(oldErr);
		MagicLogger.rcp = oldRcp;
		MagicLogger.setDebugging(false);
	}

	private String output() {
		return err.toString();
	}

	public void testLogPrintsPrefixedMessageOnErr() {
		MagicLogger.log("something happened");
		assertEquals("Log: something happened", output().trim());
	}

	public void testInfoPrintsPrefixedMessageOnErr() {
		MagicLogger.info("started");
		assertEquals("Info: started", output().trim());
	}

	public void testLogThrowablePrintsTheStackTraceOnErr() {
		MagicLogger.log(new IllegalStateException("boom"));
		assertTrue(output(), output().startsWith("java.lang.IllegalStateException: boom"));
		assertTrue(output(), output().contains("testLogThrowablePrintsTheStackTraceOnErr"));
	}

	public void testDebugIsSilentUnlessDebuggingIsOn() {
		MagicLogger.setDebugging(false);
		MagicLogger.debug("quiet");
		assertEquals("", output());
	}

	public void testDebugPrintsWhenDebuggingIsOn() {
		MagicLogger.setDebugging(true);
		MagicLogger.debug("details");
		assertEquals("Debug: details", output().trim());
	}
}
