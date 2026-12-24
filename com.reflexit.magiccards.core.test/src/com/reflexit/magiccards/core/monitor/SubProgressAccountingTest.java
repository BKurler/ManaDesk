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
package com.reflexit.magiccards.core.monitor;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.SubMonitor;

import junit.framework.TestCase;

/**
 * Characterization of the way ManaDesk hands a share of a progress monitor to a nested task with the
 * deprecated {@code SubProgressMonitor}: the two booster wizards ({@code parent.beginTask(.., 10)},
 * {@code worked(1)}, a child with 7 of the 10, {@code worked(1)}), the update-database job (a child with 75
 * of 100 handed to the download) and the software-update check (a child with 50 of 100).
 * Written first against the deprecated {@code SubProgressMonitor} (all but the overshoot case passed
 * unchanged), then run against {@code SubMonitor}, which replaced it: same share of the parent per child,
 * a single {@code beginTask} on the parent, the same sub-task text and the same cancel behavior. The
 * parent's own total differs (SubMonitor scales it), so progress is compared as a fraction.
 * Pure logic: plain JUnit or JUnit Plug-in Test.
 */
public class SubProgressAccountingTest extends TestCase {

	/** Records what reaches the parent monitor. */
	static class Recorder implements IProgressMonitor {
		final List<String> begun = new ArrayList<>();
		final List<String> subTasks = new ArrayList<>();
		final List<String> taskNames = new ArrayList<>();
		double worked;
		int total;
		int done;
		boolean canceled;

		@Override
		public void beginTask(String name, int totalWork) {
			begun.add(name);
			total = totalWork;
		}

		@Override
		public void done() {
			done++;
		}

		@Override
		public void internalWorked(double work) {
			worked += work;
		}

		@Override
		public boolean isCanceled() {
			return canceled;
		}

		@Override
		public void setCanceled(boolean value) {
			canceled = value;
		}

		@Override
		public void setTaskName(String name) {
			taskNames.add(name);
		}

		@Override
		public void subTask(String name) {
			subTasks.add(name);
		}

		@Override
		public void worked(int work) {
			internalWorked(work);
		}
	}

	/** The monitor an owner starts its task on: begins the task once, with its total (as ManaDesk does). */
	static SubMonitor owner(Recorder parent, String name, int total) {
		return SubMonitor.convert(parent, name, total);
	}

	/** The nested monitor for a share of the owner's work. */
	static IProgressMonitor child(SubMonitor owner, int ticks) {
		return owner.newChild(ticks);
	}

	/** Share of the parent's task done, 0..1 (the parent's total differs between the two monitors). */
	static double progress(Recorder parent) {
		return parent.worked / parent.total;
	}

	/** What a wizard's populateLibrary does with its share: begin, a few steps, then done. */
	private static void populate(IProgressMonitor monitor, int steps) {
		monitor.beginTask("Generating", 10);
		monitor.worked(1);
		for (int i = 0; i < steps; i++) {
			monitor.worked(1);
		}
		monitor.done();
	}

	public void testWizardPatternGivesTheChildExactlyItsShare() {
		// BoosterGeneratorWizard.doFinish: beginTask(10), worked(1), child 7, worked(1), done
		Recorder parent = new Recorder();
		SubMonitor owner = owner(parent, "Creating deck", 10);
		owner.worked(1);
		populate(child(owner, 7), 9);
		owner.worked(1);
		assertEquals(0.9, progress(parent), 1e-9);
		parent.done(); // the owning method ends the original monitor, as the wizards do
		assertEquals(1, parent.begun.size());
		assertEquals("Creating deck", parent.begun.get(0));
		assertEquals(1, parent.done);
	}

	public void testChildThatStopsEarlyIsToppedUpByDone() {
		Recorder parent = new Recorder();
		SubMonitor owner = owner(parent, "Creating deck", 10);
		IProgressMonitor c = child(owner, 7);
		c.beginTask("Generating", 10);
		c.worked(3);
		assertEquals(0.21, progress(parent), 1e-9); // 3 of 10 of the 7 ticks
		c.done();
		assertEquals(0.7, progress(parent), 1e-9); // done() hands over the rest of the share
	}

	/**
	 * The one behavior that differs from SubProgressMonitor, which did not cap a child reporting more work
	 * than it announced (25 of 10 ticks gave the parent 1.75 of its task, i.e. an overflowing bar).
	 * SubMonitor stops at the child's share.
	 */
	public void testChildThatOvershootsIsCappedToItsShare() {
		Recorder parent = new Recorder();
		SubMonitor owner = owner(parent, "Creating deck", 10);
		IProgressMonitor c = child(owner, 7);
		c.beginTask("Generating", 10);
		c.worked(25);
		assertEquals(0.7, progress(parent), 1e-9);
	}

	public void testChildBeginTaskIsNotForwardedAsAParentBeginTask() {
		Recorder parent = new Recorder();
		SubMonitor owner = owner(parent, "Creating deck", 10);
		IProgressMonitor c = child(owner, 7);
		c.beginTask("Generating", 10);
		assertEquals("the parent's task is begun once, by its owner", 1, parent.begun.size());
	}

	public void testChildSubTaskReachesTheParentSubTask() {
		Recorder parent = new Recorder();
		SubMonitor owner = owner(parent, "Updating card database", 100);
		IProgressMonitor c = child(owner, 75);
		c.beginTask("Downloading", 4);
		c.subTask("Reading cards");
		assertTrue("a sub-task text reaches the parent: " + parent.subTasks,
				parent.subTasks.toString().contains("Reading cards"));
	}

	public void testUpdateJobPatternAddsUpTo100() {
		// UpdateDbHandler: worked(10) backup, child 75 for the download, worked(10), worked(5)
		Recorder parent = new Recorder();
		SubMonitor owner = owner(parent, "Updating card database", 100);
		owner.worked(10);
		IProgressMonitor c = child(owner, 75);
		c.beginTask("Download", 200);
		for (int i = 0; i < 200; i++) {
			c.worked(1);
		}
		c.done();
		owner.worked(10);
		owner.worked(5);
		assertEquals(1.0, progress(parent), 1e-9);
	}

	public void testSoftwareUpdateCheckPattern() {
		// ApplicationWorkbenchWindowAdvisor: beginTask(100), the p2 check gets a child of 50
		Recorder parent = new Recorder();
		SubMonitor owner = owner(parent, "Checking for application updates...", 100);
		IProgressMonitor c = child(owner, 50);
		c.beginTask("", 1); // p2 sets its own sizes; an empty-named task must not fail
		c.worked(1);
		c.done();
		assertEquals(0.5, progress(parent), 1e-9);
		assertEquals(1, parent.begun.size());
	}

	public void testCancelOnTheParentIsSeenByTheChild() {
		Recorder parent = new Recorder();
		SubMonitor owner = owner(parent, "Creating deck", 10);
		IProgressMonitor c = child(owner, 7);
		assertFalse(c.isCanceled());
		parent.setCanceled(true);
		assertTrue(c.isCanceled());
	}

	public void testCancelOnTheChildReachesTheParent() {
		Recorder parent = new Recorder();
		SubMonitor owner = owner(parent, "Creating deck", 10);
		IProgressMonitor c = child(owner, 7);
		c.setCanceled(true);
		assertTrue(parent.isCanceled());
	}

	public void testChildDoneDoesNotCallParentDone() {
		Recorder parent = new Recorder();
		SubMonitor owner = owner(parent, "Creating deck", 10);
		IProgressMonitor c = child(owner, 7);
		c.beginTask("Generating", 10);
		c.done();
		assertEquals("only the owner of the parent ends it", 0, parent.done);
	}
}
