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

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IStatus;
import org.junit.After;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

/**
 * Characterization of {@link MagicLogger} inside the workbench: messages reach the core plug-in's log
 * ({@code Activator.getLog()}, the Error Log view) with these severities, plug-in id and codes. Written
 * before the deprecated core {@code Activator} is taken out of the logging path, so the replacement
 * (a log of the core bundle) must give the same entries.
 * <p>
 * Needs the OSGi runtime: skipped (Assume) in a plain JUnit run, runs as a JUnit Plug-in Test
 * ({@code AllCoreTests.launch}) or under Maven/Tycho. Entries it writes carry the marker
 * {@value #TAG} so they are easy to spot in the real Error Log.
 */
@SuppressWarnings("deprecation")
public class MagicLoggerLogServiceTest {
	static final String TAG = "[MagicLoggerLogServiceTest]";
	private final List<IStatus> seen = new ArrayList<>();
	private ILogListener listener;
	private boolean oldRcp;

	@Before
	public void setUp() {
		Assume.assumeNotNull(Activator.getDefault());
		oldRcp = MagicLogger.rcp;
		MagicLogger.rcp = true;
		listener = (status, plugin) -> {
			if (status.getMessage() != null && status.getMessage().contains(TAG))
				synchronized (seen) {
					seen.add(status);
				}
		};
		Activator.getDefault().getLog().addLogListener(listener);
	}

	@After
	public void tearDown() {
		if (listener != null)
			Activator.getDefault().getLog().removeLogListener(listener);
		MagicLogger.rcp = oldRcp;
		MagicLogger.setDebugging(false);
	}

	private IStatus single() throws InterruptedException {
		for (int i = 0; i < 100; i++) {
			synchronized (seen) {
				if (!seen.isEmpty()) {
					Assert.assertEquals("one entry expected: " + seen, 1, seen.size());
					return seen.get(0);
				}
			}
			Thread.sleep(50);
		}
		Assert.fail("nothing reached the core plug-in log");
		return null;
	}

	@Test
	public void logWritesAnErrorEntryWithThePluginId() throws Exception {
		MagicLogger.log(TAG + " a message");
		IStatus s = single();
		Assert.assertEquals(IStatus.ERROR, s.getSeverity());
		Assert.assertEquals(DataManager.ID, s.getPlugin());
		Assert.assertEquals(TAG + " a message", s.getMessage());
		Assert.assertNull(s.getException());
	}

	@Test
	public void infoWritesAnInfoEntry() throws Exception {
		MagicLogger.info(TAG + " started");
		IStatus s = single();
		Assert.assertEquals(IStatus.INFO, s.getSeverity());
		Assert.assertEquals(DataManager.ID, s.getPlugin());
		Assert.assertEquals(TAG + " started", s.getMessage());
	}

	@Test
	public void logThrowableWritesAnErrorEntryWithCodeOneAndTheException() throws Exception {
		Exception e = new IllegalStateException(TAG + " boom");
		MagicLogger.log(e);
		IStatus s = single();
		Assert.assertEquals(IStatus.ERROR, s.getSeverity());
		Assert.assertEquals(DataManager.ID, s.getPlugin());
		Assert.assertEquals(1, s.getCode());
		Assert.assertEquals(TAG + " boom", s.getMessage());
		Assert.assertSame(e, s.getException());
	}

	@Test
	public void debugWritesAnErrorEntryWhenDebuggingIsOn() throws Exception {
		MagicLogger.setDebugging(true);
		MagicLogger.debug(TAG + " details");
		IStatus s = single();
		// debug output is logged with ERROR severity so it always shows in the Error Log
		Assert.assertEquals(IStatus.ERROR, s.getSeverity());
		Assert.assertEquals(DataManager.ID, s.getPlugin());
		Assert.assertEquals(TAG + " details", s.getMessage());
	}

	@Test
	public void debugWritesNothingWhenDebuggingIsOff() throws Exception {
		MagicLogger.setDebugging(false);
		MagicLogger.debug(TAG + " hidden");
		Thread.sleep(300);
		synchronized (seen) {
			Assert.assertTrue(seen.toString(), seen.isEmpty());
		}
	}

	@Test
	public void stateLocationFileIsTheActivatorStateLocationInTheWorkbench() {
		Assert.assertEquals(Activator.getDefault().getStateLocation().toFile(), FileUtils.getStateLocationFile());
	}
}
