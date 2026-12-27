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

import java.util.concurrent.atomic.AtomicReference;

import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.PlatformUI;

import junit.framework.TestCase;

/** The display the background set icon loader draws on. Needs a running workbench (JUnit Plug-in Test). */
public class ImageCreatorDisplayTest extends TestCase {

	public void testBackgroundThreadGetsTheWorkbenchDisplay() throws Exception {
		AtomicReference<Display> found = new AtomicReference<>();
		AtomicReference<Display> own = new AtomicReference<>();
		Thread worker = new Thread(() -> {
			found.set(ImageCreator.getWorkbenchDisplay());
			own.set(Display.findDisplay(Thread.currentThread()));
		});
		worker.start();
		worker.join();
		assertNotNull(found.get());
		assertSame(PlatformUI.getWorkbench().getDisplay(), found.get());
		assertNull("no display may be created for the background thread", own.get());
	}
}
