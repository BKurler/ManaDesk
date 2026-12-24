/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - replaced the deprecated Activator use (log, state location, version) by the core bundle
 *******************************************************************************/
package com.reflexit.magiccards.core;

import org.eclipse.core.runtime.ILog;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.Status;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

public class MagicLogger {
	private static TimerTracer tracer;
	static boolean rcp = false;
	private static boolean debugging;
	static {
		tracer = new TimerTracer();
		if (System.getProperty("eclipse.home.location") != null) {
			rcp = true;
		}
		if (System.getProperty("magic.tracing") != null) {
			TimerTracer.setTracing(true);
		}
		if (System.getProperty("magic.debugging") != null) {
			debugging = true;
		}
	}

	/** The log of the core bundle (the Error Log view), or null when not running under OSGi. */
	private static ILog bundleLog() {
		Bundle bundle = FrameworkUtil.getBundle(MagicLogger.class);
		return bundle == null ? null : Platform.getLog(bundle);
	}

	public static void log(String message) {
		if (rcp == false) {
			System.err.println("Log: " + message);
		} else {
			ILog log = bundleLog();
			if (log == null)
				System.err.println(message);
			else
				log.log(new Status(IStatus.ERROR, DataManager.ID, message));
		}
	}

	public static void info(String message) {
		if (rcp == false) {
			System.err.println("Info: " + message);
		} else {
			ILog log = bundleLog();
			if (log == null)
				System.out.println(message);
			else
				log.log(new Status(IStatus.INFO, DataManager.ID, message));
		}
	}

	public static void log(Throwable e) {
		if (rcp == false) {
			e.printStackTrace(System.err);
		} else {
			ILog log = bundleLog();
			if (log == null)
				e.printStackTrace();
			else
				log.log(new Status(IStatus.ERROR, DataManager.ID, 1, e.getMessage(), e));
		}
	}

	public static void setDebugging(boolean trace) {
		debugging = trace;
	}

	public static void debug(String message) {
		if (!debugging)
			return;
		if (rcp == false) {
			System.err.println("Debug: " + message);
		} else {
			ILog log = bundleLog();
			if (log == null)
				System.err.println("Debug: " + message);
			else
				log.log(new Status(IStatus.ERROR, DataManager.ID, message));
		}
	}

	public static void trace(String message) {
		tracer.trace("-", message);
	}

	public static void trace(String key, String message) {
		tracer.trace(key, message);
	}

	public static void setTracing(boolean trace) {
		TimerTracer.setTracing(trace);
	}

	public static void traceStart(String string) {
		tracer.traceStart(string);
	}

	public static void traceEnd(String string) {
		tracer.traceEnd(string);
	}

	public static TimerTracer getTracer() {
		return tracer;
	}
}
