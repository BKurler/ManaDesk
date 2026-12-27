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
package com.reflexit.magiccards.ui.exportWizards;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

import junit.framework.TestCase;

/** The import page is not updated by its background format detection once the wizard is closed or has moved on. Needs a display. */
public class ImportPageClosedTest extends TestCase {
	private Display display;
	private Shell shell;
	private boolean wanted = true;
	private int runs;

	@Override
	protected void setUp() {
		display = Display.getDefault();
		shell = new Shell(display, SWT.NONE);
	}

	@Override
	protected void tearDown() {
		shell.dispose();
	}

	public void testRunsWhileOpen() {
		AbstractCardListImportPage.runWhileOpen(display, shell, () -> wanted, () -> runs++);
		assertEquals(1, runs);
	}

	public void testSkippedOnceClosed() {
		shell.dispose();
		AbstractCardListImportPage.runWhileOpen(display, shell, () -> wanted, () -> runs++);
		assertEquals(0, runs);
	}

	public void testClosedBeforeTheUiThreadGetsToIt() throws Exception {
		Thread job = new Thread(() -> AbstractCardListImportPage.runWhileOpen(display, shell, () -> wanted, () -> runs++));
		job.start();
		// the job now waits for the UI thread, this one: close the wizard first
		while (job.getState() != Thread.State.WAITING && job.getState() != Thread.State.TIMED_WAITING && job.isAlive())
			Thread.sleep(5);
		shell.dispose();
		while (job.isAlive())
			if (!display.readAndDispatch())
				Thread.sleep(5);
		assertEquals(0, runs);
	}

	public void testSkippedWhenNoLongerWanted() {
		wanted = false; // the next page is shown, or "Empty" was chosen
		AbstractCardListImportPage.runWhileOpen(display, shell, () -> wanted, () -> runs++);
		assertEquals(0, runs);
	}

	public void testNoControlYet() {
		AbstractCardListImportPage.runWhileOpen(display, null, () -> wanted, () -> runs++);
		assertEquals(0, runs);
	}
}
