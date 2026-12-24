/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - hookContext(): the key bindings context is also active while the cards (browser) have the focus
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 */

package com.reflexit.magiccards.ui.gallery;

import java.util.Collections;

import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.IDoubleClickListener;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Menu;

import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.views.IColumnSortAction;
import com.reflexit.magiccards.ui.views.IMagicColumnViewer;
import com.reflexit.magiccards.ui.views.SingleColumnTreeViewer;
import com.reflexit.magiccards.ui.views.columns.ColumnCollection;
import com.reflexit.magiccards.ui.views.columns.GroupColumn;
import com.reflexit.magiccards.ui.views.columns.MagicColumnCollection;

public class SplitGalleryViewer implements IMagicColumnViewer {
	private Composite control;
	protected Viewer galleryviewer;
	private SingleColumnTreeViewer viewer;

	private SashForm form;

	public SashForm getSashForm() {
		return form;
	}

	public Control getRightControl() {
		return galleryviewer.getControl();
	}

	public SplitGalleryViewer(Composite parent, String preferencePageId) {
		createContents(parent);
	}

	@Override
	public Control getControl() {
		return control;
	}

	public Control createContents(Composite parent) {
		// Composite comp = new Composite(parent, SWT.NONE);
		form = new SashForm(parent, SWT.HORIZONTAL);
		control = form;
		control.setLayout(new FillLayout());
		viewer = new SingleColumnTreeViewer(control);
		viewer.getTree().setHeaderVisible(false);
		galleryviewer = new BrowserGalleryViewer(control, SWT.NONE);

		galleryviewer.getControl().setFont(MagicUIActivator.getDefault().getFont());
		viewer.addSelectionChangedListener(new ISelectionChangedListener() {
			@Override
			public void selectionChanged(SelectionChangedEvent event) {
				IStructuredSelection ssel = (IStructuredSelection) event.getSelection();
				if (!ssel.isEmpty())
					galleryviewer.setInput(ssel.toList());
			}
		});
		form.setWeights(new int[] { 22, 78 });
		hookDragAndDrop();
		return control;
	}

	protected ColumnCollection doGetColumnCollection(String prefPageId) {
		return new MagicColumnCollection(prefPageId) {
			@Override
			protected GroupColumn createGroupColumn() {
				return new GroupColumn(true, true, false);
			}
		};
	}

	@Override
	public void dispose() {
		this.viewer.getLabelProvider().dispose();
		this.viewer.getControl().dispose();
		this.galleryviewer.getControl().dispose();
		this.galleryviewer = null;
	}

	@Override
	public ISelectionProvider getSelectionProvider() {
		return galleryviewer;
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
		return viewer;
	}

	@Override
	public void addDoubleClickListener(IDoubleClickListener doubleClickListener) {
		getStructuredViewer().addDoubleClickListener(doubleClickListener);
	}

	@Override
	public void hookDragAndDrop() {
		// no-op: gallery does not support DnD
	}

	@Override
	public void setSortColumn(int index, int direction) {
		viewer.setSortColumn(index, direction);
		getStructuredViewer().setComparator(null);
	}

	@Override
	public void setInput(Object input) {
		if (viewer == null || viewer.getControl().isDisposed())
			return;
		if (!(input instanceof IFilteredCardStore)) {
			viewer.setInput(input);
			return;
		}
		// Same dance as SplitViewer (the split-table): a store rebuild replaces
		// every CardGroup instance, so JFace can't keep the tree selection by
		// itself. Capture it, rebuild, then re-apply the SAME group object - that
		// re-fires selectionChanged so the gallery reloads fresh content while
		// the user's chosen scope (root "All", or a set/type group) is kept. If
		// nothing was selected, fall back to the root group.
		IStructuredSelection selection = (IStructuredSelection) viewer.getSelection();
		viewer.setSelection(new StructuredSelection());
		viewer.setInput(input);
		if (galleryviewer == null || this.galleryviewer.getControl().isDisposed())
			return;
		if (selection.isEmpty())
			selection = new StructuredSelection(((IFilteredCardStore<?>) input).getCardGroupRoot());
		viewer.setSelection(selection, true);
		// When the view isn't grouped the tree is collapsed out of the sash
		// (0x0). On GTK such a tree doesn't take a programmatic selection, so
		// no selectionChanged reached the gallery and it stayed empty - feed it
		// directly then (Windows selects fine, which fires the listener).
		if (viewer.getSelection().isEmpty())
			galleryviewer.setInput(Collections.singletonList(((IFilteredCardStore<?>) input).getCardGroupRoot()));
	}

	@Override
	public ColumnCollection getColumnsCollection() {
		return viewer.getColumnsCollection();
	}

	@Override
	public boolean hookContextMenu(MenuManager menuMgr) {
		Control gcontrol = galleryviewer.getControl();
		Menu menu = menuMgr.createContextMenu(gcontrol);
		gcontrol.setMenu(menu);
		return true;
	}

	@Override
	public void hookSortAction(IColumnSortAction sortAction) {
		// TODO Auto-generated method stub
	}

	@Override
	public void updateColumns(String preferenceValue) {
		// ignore
	}

	@Override
	public void refresh() {
		viewer.refresh();
	}

	@Override
	public void setLinesVisible(boolean grid) {
		viewer.setLinesVisible(grid);
	}

	@Override
	public int getSortDirection() {
		return 0;
	}

	@Override
	public String getColumnLayoutProperty() {
		return null;
	}

	@Override
	public void hookContext(String id) {
		viewer.hookContext(id);
		// the cards themselves (the browser) too: the keys of the menu (Insert, =, -...) work there
		galleryviewer.getControl().addFocusListener(new com.reflexit.magiccards.ui.widgets.ContextFocusListener(id));
	}
}
