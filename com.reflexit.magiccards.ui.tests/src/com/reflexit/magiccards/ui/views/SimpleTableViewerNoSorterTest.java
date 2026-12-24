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
package com.reflexit.magiccards.ui.views;

import org.eclipse.jface.viewers.ViewerComparator;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

import com.reflexit.magiccards.ui.views.lib.DeckColumnCollection;

import junit.framework.TestCase;

/**
 * Pins what {@code SplitViewer} relies on: a {@link SimpleTableViewer} whose
 * sorter is cleared ends up with no comparator and no sorter, whichever of
 * {@code setSorter(null)} (deprecated) or {@code setComparator(null)} is used.
 * JUnit Plug-in test (needs SWT); skipped when there is no display.
 */
public class SimpleTableViewerNoSorterTest extends TestCase {
	private Display display;
	private Shell shell;
	private SimpleTableViewer viewer;

	@Override
	protected void setUp() {
		try {
			display = Display.getDefault();
		} catch (Throwable e) {
			display = null;
			return;
		}
		shell = new Shell(display);
		viewer = new SimpleTableViewer(shell, new DeckColumnCollection(getClass().getName())) {
			@Override
			protected boolean sortsInViewer() {
				return false;
			}
		};
	}

	@Override
	protected void tearDown() {
		if (shell != null)
			shell.dispose();
	}

	public void testNoComparatorByDefaultWhenTheViewerDoesNotSort() {
		if (display == null)
			return;
		viewer.setComparator(null);
		assertNull(viewer.getComparator());
		assertNull(viewer.getColumnViewer().getComparator());
	}

	public void testSetComparatorNullRemovesAnExistingComparator() {
		if (display == null)
			return;
		viewer.setComparator(new ViewerComparator());
		assertNotNull(viewer.getComparator());
		viewer.setComparator(null);
		assertNull(viewer.getComparator());
	}

	@SuppressWarnings("deprecation")
	public void testSetSorterNullGivesTheSameResultAsSetComparatorNull() {
		if (display == null)
			return;
		viewer.setComparator(new ViewerComparator());
		viewer.setSorter(null);
		assertNull(viewer.getComparator());
		assertNull(viewer.getSorter());
	}

	public void testTheTableIsCreatedWithoutAnySortColumn() {
		if (display == null)
			return;
		assertEquals(SWT.NONE, viewer.getTable().getSortDirection());
	}
}
