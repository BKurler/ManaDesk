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
package com.reflexit.magiccards.ui.utils;

import org.eclipse.swt.widgets.Display;

import com.reflexit.magiccards.core.MagicLogger;

/**
 * Diagnosis aid: when the UI thread stays blocked for more than a second, writes its stack trace to the
 * log (every two seconds while the freeze lasts), so the code that holds it up is named. Off by flipping
 * {@link #TRACE_STALL}.
 */
public class UiStallWatchdog {
	/** On by default (switched off before committing). */
	public static boolean TRACE_STALL = false;
	private static final long STALL_NANOS = 1_000_000_000L;
	private static final long REPEAT_NANOS = 2_000_000_000L;
	private static boolean started;

	private UiStallWatchdog() {
	}

	/** Call once, from the UI thread, when the workbench is up. */
	public static synchronized void start() {
		if (!TRACE_STALL || started)
			return;
		started = true;
		final Display display = Display.getCurrent();
		if (display == null)
			return;
		final Thread ui = display.getThread();
		Thread t = new Thread(() -> watch(display, ui), "UiStallWatchdog");
		t.setDaemon(true);
		t.start();
	}

	private static void watch(Display display, Thread ui) {
		final long[] beatRan = { System.nanoTime() };
		boolean pending = false;
		long sentAt = 0;
		long lastDump = 0;
		try {
			while (!display.isDisposed()) {
				long now = System.nanoTime();
				if (!pending) {
					pending = true;
					sentAt = now;
					lastDump = 0;
					final long sent = now;
					display.asyncExec(() -> {
						long ran = System.nanoTime();
						beatRan[0] = ran;
						if (ran - sent > STALL_NANOS)
							MagicLogger.log("[stall] UI thread was blocked for " + (ran - sent) / 1000000 + " ms");
					});
				} else if (beatRan[0] >= sentAt) {
					pending = false;
				} else if (now - sentAt > STALL_NANOS && (lastDump == 0 || now - lastDump > REPEAT_NANOS)) {
					lastDump = now;
					StringBuilder sb = new StringBuilder("[stall] UI thread blocked for " + (now - sentAt) / 1000000
							+ " ms so far, now in:");
					int n = 0;
					for (StackTraceElement e : ui.getStackTrace()) {
						sb.append("\n\tat ").append(e);
						if (++n >= 40)
							break;
					}
					MagicLogger.log(sb.toString());
				}
				Thread.sleep(100);
			}
		} catch (InterruptedException e) {
			// shutting down
		}
	}
}
