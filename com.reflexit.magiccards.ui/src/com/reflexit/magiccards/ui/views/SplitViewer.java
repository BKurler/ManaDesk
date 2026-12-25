/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - removed commented-out code
 *******************************************************************************/
/*
 * Contributors:
 *     Rémi Dutil (2026) - the table part keeps the model's whole sort (no one-column viewer comparator)
 *     Rémi Dutil (2026) - doGetColumnCollection(): drop Sideboard/Extra/Date/
 *                         User Price/Ownership/Count/Location/Condition/
 *                         Proxy/Comment/Special/For Trade - this is the
 *                         split-tree presentation's column set, used by the
 *                         Scryfall Database view; every one of these is a
 *                         single-copy attribute that can differ across every
 *                         deck/collection a card is owned in, so a single
 *                         value per row here would be misleading
 *     Rémi Dutil (2026) - moved that filtering into a real, named class
 *                         (MagicDbColumnCollection, see its own header) - it
 *                         used to live in an anonymous MagicColumnCollection
 *                         subclass defined inline here, invisible to
 *                         MagicDbViewPreferencePage, whose "Visible Columns
 *                         and Order" list built its own separate, unfiltered
 *                         collection and kept offering every one of these
 *                         columns regardless
 *     Rémi Dutil (2026) - takes the column set of the list it shows: a deck, a
 *                         collection or My Cards in the split-tree presentation
 *                         used the Scryfall Database's columns (no Count,
 *                         Ownership, Condition...), so its table did not share the
 *                         columns of the same list shown as a table
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - replaced the deprecated setSorter(null) with setComparator(null)
 *     Rémi Dutil (2026) - commented-out code removed; debug output behind a trace flag
 */
package com.reflexit.magiccards.ui.views;

import java.util.List;

import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.IDoubleClickListener;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;

import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.abs.ICardGroup;
import com.reflexit.magiccards.core.model.storage.ArrayCardStorage;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.ui.utils.SelectionProviderIntermediate;
import com.reflexit.magiccards.ui.views.columns.ColumnCollection;
import com.reflexit.magiccards.ui.views.columns.MagicDbColumnCollection;
import com.reflexit.magiccards.ui.views.model.ExpandContentProvider;
import com.reflexit.magiccards.ui.views.model.ISizeContentProvider;

public class SplitViewer implements IMagicColumnViewer {
	/** Trace flag: selection changes of the split view. */
	static boolean TRACE_SELECTION = false;

	private ExtendedTreeViewer treeviewer;
	private ExtendedTableViewer viewer;
	private SelectionProviderIntermediate selProvider;
	private int expansionLevel = 3;
	private IFilteredCardStore<?> fstore;
	private Composite main;

	private SashForm form;

	public SashForm getSashForm() {
		return form;
	}

	public Control getRightControl() {
		return viewer.getControl();
	}

	/** The columns of the list this viewer shows; null: the Scryfall Database's own set. */
	private final ColumnCollection givenColumns;

	public SplitViewer(Composite parent, String id) {
		this(parent, id, null);
	}

	/** @param columns the column set of the list shown (a deck's, a collection's...), so the table
	 *        part shows the same columns, in the same shared layout, as that list's table view */
	public SplitViewer(Composite parent, String id, ColumnCollection columns) {
		this.givenColumns = columns;
		main = (Composite) createContents(parent, id);
	}

	@Override
	public Control getControl() {
		return main;
	}

	public Control createContents(Composite parent, String id) {
		form = new SashForm(parent, SWT.HORIZONTAL);
		Composite comp = form;
		treeviewer = new SingleColumnTreeViewer(comp) {
			@Override
			public IStructuredSelection translateSelection(IStructuredSelection selection, int level) {
				return super.translateSelection(selection, expansionLevel);
			}
		};
		viewer = new SimpleTableViewer(comp, doGetColumnCollection(id)) {
			/** The model already sorts the rows by every level of the list's sort; a viewer comparator would keep one. */
			@Override
			protected boolean sortsInViewer() {
				return false;
			}
		};
		viewer.getTable().setLayoutData(null);
		viewer.setComparator(null);
		viewer.setContentProvider(new ExpandContentProvider(true));
		viewer.getControl().setLayoutData(null);
		treeviewer.addSelectionChangedListener(new ISelectionChangedListener() {
			@Override
			public void selectionChanged(SelectionChangedEvent event) {
				IStructuredSelection ssel = (IStructuredSelection) event.getSelection();
				if (TRACE_SELECTION)
					MagicLogger.log("selection changed " + ssel);
				List<?> root = ssel.toList();
				if (!ssel.isEmpty()) {
					viewer.setSelection(new StructuredSelection());
					viewer.setInput(root);
				} else {
					int size = ((ISizeContentProvider) treeviewer.getContentProvider()).getSize(fstore);
					if (size == 0 && fstore != null) {
						viewer.setInput(new ArrayCardStorage<>(new Object[0], fstore.getLocation()));
					}
				}
			}
		});
		selProvider = new SelectionProviderIntermediate() {
			@Override
			public void setSelection(ISelection selection) {
				SplitViewer.this.setSelection(selection);
			}
		};
		selProvider.addDelegate(treeviewer);
		selProvider.addDelegate(viewer);
		form.setLayout(new FillLayout());
		form.setWeights(new int[] { 22, 78 });
		return form;
	}

	public void setSelection(ISelection selection) {
		if (treeviewer == null)
			return;
		if (viewer == null)
			return;
		if (selection instanceof StructuredSelection) {
			if (selection.isEmpty()) {
				treeviewer.setSelection(selection, false);
				viewer.setSelection(selection, false);
			} else {
				viewer.setSelection(selection, true);
				if (viewer.getSelection().isEmpty()) {
					// it was not there, so re-select element in the tree
					treeviewer.setSelection(selection, true);
					viewer.setSelection(selection, true);
				}
			}
		}

	}

	public boolean supportsGroupping(boolean groupped) {
		return true;
	};

	/** A real, named class (see its own header) instead of an anonymous one
	 *  here - {@link com.reflexit.magiccards.ui.preferences.MagicDbViewPreferencePage}'s
	 *  "Visible Columns and Order" list needs the exact same column set, and
	 *  an anonymous class defined inline here would be invisible to it. */
	protected ColumnCollection doGetColumnCollection(String prefPageId) {
		if (givenColumns != null)
			return givenColumns;
		return new MagicDbColumnCollection(prefPageId);
	}

	@Override
	public void dispose() {
		viewer.getControl().dispose();
		viewer.getLabelProvider().dispose();
		treeviewer.getLabelProvider().dispose();
		treeviewer.getControl().dispose();
	}

	@Override
	public ISelectionProvider getSelectionProvider() {
		return selProvider;
	}

	@Override
	public ColumnViewer getViewer() {
		return viewer;
	}

	@Override
	public ColumnViewer getColumnViewer() {
		return viewer;
	}

	public StructuredViewer getStructuredViewer() {
		return treeviewer;
	}

	@Override
	public void addDoubleClickListener(IDoubleClickListener doubleClickListener) {
		getStructuredViewer().addDoubleClickListener(doubleClickListener);
	}

	protected void createContentMenu() {
		Control control = getStructuredViewer().getControl();
		control.setMenu(viewer.getMenuManager().createContextMenu(control));
	}

	@Override
	public void hookDragAndDrop() {
		viewer.hookDragAndDrop();
		treeviewer.hookDragAndDrop();
	}

	@Override
	public void setInput(Object input) {
		if (treeviewer == null || this.treeviewer.getControl().isDisposed())
			return;
		if (viewer == null || this.viewer.getControl().isDisposed())
			return;
		if (input instanceof IFilteredCardStore) {
			fstore = (IFilteredCardStore<?>) input;
			IStructuredSelection selection = (IStructuredSelection) treeviewer.getSelection();
			treeviewer.setSelection(new StructuredSelection());
			treeviewer.setInput(input);
			expansionLevel = 3;
			if (fstore.getFilter().getGroupField() == MagicCardField.TYPE)
				expansionLevel = 5;
			treeviewer.expandToLevel(expansionLevel - 1);
			if (selection.isEmpty()) {
				ICardGroup group = fstore.getCardGroupRoot();
				selection = new StructuredSelection(group);
				treeviewer.setSelection(selection, true);
			} else {
				treeviewer.setSelection(selection, true);
			}
		}
	}

	@Override
	public boolean hookContextMenu(MenuManager menuMgr) {
		return viewer.hookContextMenu(menuMgr);
	}

	@Override
	public void hookSortAction(IColumnSortAction sortAction) {
		viewer.hookSortAction(sortAction);
	}

	@Override
	public void refresh() {
		treeviewer.refresh(true);
		viewer.refresh(true);
	}

	@Override
	public void setLinesVisible(boolean grid) {
		viewer.setLinesVisible(grid);
		treeviewer.setLinesVisible(grid);
	}

	@Override
	public void hookContext(String id) {
		viewer.hookContext(id);
	}

	@Override
	public ColumnCollection getColumnsCollection() {
		return viewer.getColumnsCollection();
	}

	@Override
	public void updateColumns(String preferenceValue) {
		viewer.updateColumns(preferenceValue);
	}

	@Override
	public void setSortColumn(int index, int direction) {
		viewer.setSortColumn(index, direction);
	}

	@Override
	public int getSortDirection() {
		return viewer.getSortDirection();
	}

	@Override
	public String getColumnLayoutProperty() {
		return viewer.getColumnLayoutProperty();
	}

	@Override
	public void setColumnLayoutListener(Runnable listener) {
		viewer.setColumnLayoutListener(listener);
		treeviewer.setColumnLayoutListener(listener);
	}
}
