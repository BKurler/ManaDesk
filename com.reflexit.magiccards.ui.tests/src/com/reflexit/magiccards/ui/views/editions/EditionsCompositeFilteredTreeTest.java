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
package com.reflexit.magiccards.ui.views.editions;

import org.eclipse.jface.viewers.CheckboxTreeViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.dialogs.FilteredTree;
import org.eclipse.ui.dialogs.PatternFilter;

import junit.framework.TestCase;

/**
 * Characterization of the {@code FilteredTree} inside {@link EditionsComposite} (the set list of the
 * Editions filter and preference pages), written before the deprecated 4-argument
 * {@code FilteredTree(Composite, int, PatternFilter, boolean)} constructor is replaced and before
 * {@code CheckboxTreeViewer.setAllChecked} is. Values are not hard-coded (they depend on the edition
 * list): every check compares the tree with itself before and after.
 * <p>
 * Runs as a JUnit Plug-in Test only ({@code AllUiTests.launch}): {@code FilteredTree} needs the
 * workbench. The test skips itself when no Display is available.
 */
public class EditionsCompositeFilteredTreeTest extends TestCase {
	private Display display;
	private Shell shell;
	private EditionsComposite composite;

	@Override
	protected void setUp() {
		try {
			display = Display.getDefault();
		} catch (Throwable e) {
			display = null; // no display here
			return;
		}
		shell = new Shell(display);
		shell.setLayout(new FillLayout());
		composite = new EditionsComposite(shell, SWT.CHECK | SWT.BORDER | SWT.V_SCROLL, true);
		composite.initialize();
		shell.setSize(500, 600);
		shell.open();
	}

	@Override
	protected void tearDown() {
		if (shell != null && !shell.isDisposed())
			shell.dispose();
	}

	private Tree tree() {
		return ((TreeViewer) composite.getViewer()).getTree();
	}

	private FilteredTree filteredTree() {
		Control c = tree();
		while (c != null && !(c instanceof FilteredTree))
			c = c.getParent();
		return (FilteredTree) c;
	}

	private TreeViewer viewer() {
		return (TreeViewer) composite.getViewer();
	}

	private PatternFilter patternFilter() {
		for (ViewerFilter f : viewer().getFilters())
			if (f instanceof PatternFilter)
				return (PatternFilter) f;
		fail("no PatternFilter on the tree viewer");
		return null;
	}

	private Text filterText() {
		return filteredTree().getFilterControl();
	}

	public void testTheTreeIsACheckboxViewerInsideAFilteredTree() {
		if (display == null)
			return;
		TreeViewer viewer = (TreeViewer) composite.getViewer();
		assertTrue(viewer instanceof CheckboxTreeViewer);
		FilteredTree ft = filteredTree();
		assertNotNull("the tree sits inside a FilteredTree", ft);
		assertSame(viewer, ft.getViewer());
		assertTrue(ft.getFilterControl() instanceof Text);
		assertTrue(tree().getItemCount() > 0);
	}

	public void testSelectAllChecksEveryRowAndDeselectAllClearsThem() {
		if (display == null)
			return;
		composite.setPreferenceStore(null); // the branch that checks the tree itself (setAllChecked)
		composite.selectAll();
		Tree t = tree();
		assertTrue(t.getItemCount() > 0);
		for (TreeItem item : t.getItems())
			assertTrue("checked: " + item.getText(), item.getChecked());
		composite.deselectAll();
		for (TreeItem item : t.getItems())
			assertFalse("unchecked: " + item.getText(), item.getChecked());
	}

	public void testSetAllCheckedReachesNestedItems() {
		if (display == null)
			return;
		Tree t = new Tree(shell, SWT.CHECK);
		TreeItem root = new TreeItem(t, SWT.NONE);
		TreeItem child = new TreeItem(root, SWT.NONE);
		TreeItem grand = new TreeItem(child, SWT.NONE);
		EditionsComposite.setAllChecked(t.getItems(), true);
		assertTrue(root.getChecked());
		assertTrue(child.getChecked());
		assertTrue(grand.getChecked());
		EditionsComposite.setAllChecked(t.getItems(), false);
		assertFalse(root.getChecked());
		assertFalse(child.getChecked());
		assertFalse(grand.getChecked());
		t.dispose();
	}

	public void testFilterTextHidesNonMatchingRowsAndClearingRestoresThem() throws Exception {
		if (display == null)
			return;
		final int all = tree().getItemCount();
		assertTrue(all > 1);
		// the pattern is set directly: the filter box applies it from a delayed job, which is not what is tested here
		patternFilter().setPattern("zzzqqqxxxwww");
		viewer().refresh();
		assertEquals("rows left after a pattern that matches nothing", 0, tree().getItemCount());
		patternFilter().setPattern(null);
		viewer().refresh();
		assertEquals("rows after the pattern is cleared", all, tree().getItemCount());
	}

	public void testFilterTextKeepsTheMatchingRow() throws Exception {
		if (display == null)
			return;
		final int all = tree().getItemCount();
		final String name = tree().getItem(0).getText();
		patternFilter().setPattern(name);
		viewer().refresh();
		Tree t = tree();
		assertTrue("rows left: " + t.getItemCount() + " of " + all, t.getItemCount() > 0 && t.getItemCount() <= all);
		boolean found = false;
		for (TreeItem item : t.getItems())
			found |= item.getText().equals(name);
		assertTrue("the matching row is gone", found);
	}

	/** Not a Composite child check: the FilteredTree is built once, inside the composite. */
	public void testOnlyOneFilterBoxIsCreated() {
		if (display == null)
			return;
		int count = countFilteredTrees(composite);
		assertEquals(1, count);
	}

	private static int countFilteredTrees(Composite c) {
		int n = c instanceof FilteredTree ? 1 : 0;
		for (Control child : c.getChildren())
			if (child instanceof Composite)
				n += countFilteredTrees((Composite) child);
		return n;
	}
}
