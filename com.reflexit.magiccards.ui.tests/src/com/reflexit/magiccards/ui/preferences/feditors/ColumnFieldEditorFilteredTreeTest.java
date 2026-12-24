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
package com.reflexit.magiccards.ui.preferences.feditors;

import org.eclipse.jface.viewers.CheckboxTreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.dialogs.FilteredTree;

import com.reflexit.magiccards.ui.views.lib.DeckColumnCollection;

import junit.framework.TestCase;

/**
 * Characterization of the {@code FilteredTree} behind {@link ColumnFieldEditor} (the "Visible Columns
 * and Order" lists of the view preferences), written before the deprecated 4-argument
 * {@code FilteredTree(Composite, int, PatternFilter, boolean)} constructor is replaced: the viewer must
 * stay a {@code CheckboxTreeViewer} created through the overridden {@code doCreateTreeViewer}, inside a
 * {@code FilteredTree} with a filter box. Runs as a JUnit Plug-in Test only ({@code AllUiTests.launch}):
 * {@code FilteredTree} needs the workbench. Skips itself when no Display is available.
 */
public class ColumnFieldEditorFilteredTreeTest extends TestCase {
	private Shell shell;
	private ColumnFieldEditor editor;

	@Override
	protected void setUp() {
		Display display;
		try {
			display = Display.getDefault();
		} catch (Throwable e) {
			return; // no display here
		}
		shell = new Shell(display);
		shell.setLayout(new GridLayout());
		Composite parent = new Composite(shell, SWT.NONE);
		parent.setLayout(new GridLayout()); // CheckedTreeEditor.createControl() reads the parent's GridLayout
		editor = new ColumnFieldEditor("test.column.editor.filtered.tree", "Columns", parent,
				new DeckColumnCollection(getClass().getName()));
	}

	@Override
	protected void tearDown() {
		if (shell != null && !shell.isDisposed())
			shell.dispose();
	}

	private FilteredTree filteredTree() {
		Composite c = editor.getTreeViewer().getTree();
		while (c != null && !(c instanceof FilteredTree))
			c = c.getParent();
		return (FilteredTree) c;
	}

	public void testTheViewerIsACheckboxTreeViewerInsideAFilteredTree() {
		if (shell == null)
			return;
		CheckboxTreeViewer viewer = editor.getTreeViewer();
		assertNotNull(viewer);
		FilteredTree ft = filteredTree();
		assertNotNull("the tree sits inside a FilteredTree", ft);
		assertSame(viewer, ft.getViewer());
	}

	public void testTheFilterBoxIsATextControl() {
		if (shell == null)
			return;
		assertTrue(filteredTree().getFilterControl() instanceof Text);
	}

	public void testTheTreeKeepsItsStyleFlags() {
		if (shell == null)
			return;
		int style = editor.getTreeViewer().getTree().getStyle();
		assertTrue("multi selection", (style & SWT.MULTI) != 0);
		assertTrue("checkboxes", (style & SWT.CHECK) != 0);
		assertTrue("border", (style & SWT.BORDER) != 0);
	}
}
