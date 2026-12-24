/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - setContainersOnly()/setSideFilter(): folder-only and
 *                         one-side-only filters, for a "pick a destination
 *                         folder" picker (LocationPickerDialog)
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 */

package com.reflexit.magiccards.ui.preferences;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.jface.viewers.CheckboxTreeViewer;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.Locations;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.nav.CardOrganizer;
import com.reflexit.magiccards.core.model.nav.MagicDbContainter;
import com.reflexit.magiccards.core.model.nav.ModelRoot;
import com.reflexit.magiccards.ui.views.nav.CardsNavigatorContentProvider;
import com.reflexit.magiccards.ui.views.nav.CardsNavigatorLabelProvider;
import com.reflexit.magiccards.ui.views.nav.DeckFamilyViewerComparator;
import com.reflexit.magiccards.ui.widgets.CheckedTreeSelectionComposite;

public class LocationFilterPreferencePage extends PreferencePage implements IWorkbenchPreferencePage {
	private Composite panel;
	private TreeViewer treeViewer;
	private int mode;
	private boolean hideSideboards;
	private boolean containersOnly;
	private ModelRoot.Side sideFilter;
	private CardOrganizer top;

	/** Hide {@code -sideboard}/{@code -extra} collections from the tree (export picker). */
	public void setHideSideboards(boolean hide) {
		this.hideSideboards = hide;
	}

	/** Show only folders (Decks / Collections / user sub-folders), no decks or
	 *  collections themselves - for a "pick a destination folder" picker. */
	public void setContainersOnly(boolean containersOnly) {
		this.containersOnly = containersOnly;
	}

	/** Show only the given side's subtree (Decks or Collections) - "My Cards"
	 *  itself stays visible as the structural ancestor, but is not offered as a
	 *  pick since it belongs to neither side. */
	public void setSideFilter(ModelRoot.Side side) {
		this.sideFilter = side;
	}

	/**
	 * 
	 * @param mode
	 *            {@link SWT.SINGLE}, {@link SWT.MULTI}
	 */
	public LocationFilterPreferencePage(int mode) {
		setTitle("Location Filter");
		this.mode = mode;
	}

	@Override
	public void init(IWorkbench workbench) {
		// nothing
	}

	@Override
	public void setPreferenceStore(IPreferenceStore store) {
		super.setPreferenceStore(store);
		if (panel != null)
			initializeTree();
	}

	@Override
	public void noDefaultAndApplyButton() {
		super.noDefaultAndApplyButton();
	}

	@Override
	protected Control createContents(Composite parent) {
		this.panel = new Composite(parent, SWT.NONE);
		this.panel.setFont(parent.getFont());
		GridLayout layout = new GridLayout(3, false);
		layout.marginHeight = 0;
		layout.marginWidth = 0;
		this.panel.setLayout(layout);
		this.panel.setFont(parent.getFont());
		if ((mode & SWT.MULTI) != 0) {
			CheckedTreeSelectionComposite treeViewerComp = new CheckedTreeSelectionComposite(this.panel);
			this.treeViewer = treeViewerComp.getTreeViewer();
		} else {
			this.treeViewer = new TreeViewer(panel);
		}
		this.treeViewer.setLabelProvider(new CardsNavigatorLabelProvider());
		this.treeViewer.setContentProvider(new CardsNavigatorContentProvider());
		this.treeViewer.setComparator(new DeckFamilyViewerComparator(false));
		this.treeViewer.addFilter(new ViewerFilter() {
			@Override
			public boolean select(Viewer viewer, Object parentElement, Object element) {
				if (element instanceof MagicDbContainter)
					return false;
				return true;
			}
		});
		if (hideSideboards)
			this.treeViewer.addFilter(CardsNavigatorContentProvider
					.getFilter(CardsNavigatorContentProvider.FILTER_SIDEBOARDS));
		if (containersOnly)
			this.treeViewer.addFilter(CardsNavigatorContentProvider.getContainerFilter());
		if (sideFilter != null) {
			ModelRoot mroot = DataManager.getInstance().getModelRoot();
			this.treeViewer.addFilter(new ViewerFilter() {
				@Override
				public boolean select(Viewer viewer, Object parentElement, Object element) {
					if (!(element instanceof CardElement))
						return false;
					ModelRoot.Side s = mroot.sideOf((CardElement) element);
					// null (My Cards / root) is a pass-through ancestor - keep it so
					// the matching side's subtree stays reachable
					return s == null || s == sideFilter;
				}
			});
		}
		GridData gd = new GridData(SWT.FILL, SWT.FILL, true, true);
		gd.horizontalSpan = 3;
		gd.heightHint = 400;
		this.treeViewer.getControl().setLayoutData(gd);
		this.treeViewer.getControl().setFont(parent.getFont());
		initializeTree();
		treeViewer.getControl().setFocus();
		return this.panel;
	}

	@Override
	public void performDefaults() {
		IPreferenceStore store = getPreferenceStore();
		PreferenceInitializer.setToDefault(store);
		initializeTree();
		super.performDefaults();
	}

	private void initializeTree() {
		ModelRoot mroot = DataManager.getInstance().getModelRoot();
		top = mroot;
		this.treeViewer.setInput(mroot);
		treeViewer.expandAll();
		// load preferences
		load();
	}

	public void load() {
		initSelection(top);
	}

	public TreeViewer getViewer() {
		return treeViewer;
	}

	/**
	 * @param top
	 */
	private void initSelection(CardElement root) {
		String id = Locations.getInstance().getPrefConstant(root.getLocation());
		boolean checked = getPreferenceStore().getBoolean(id);
		if (checked) {
			setChecked(root, checked);
		} else if (root instanceof CardOrganizer) {
			for (Object element : ((CardOrganizer) root).getChildren()) {
				CardElement el = (CardElement) element;
				initSelection(el);
			}
		}
	}

	public void setChecked(CardElement root, boolean checked) {
		if (treeViewer instanceof CheckboxTreeViewer) {
			((CheckboxTreeViewer) treeViewer).setChecked(root, checked);
		} else {
			if (checked)
				treeViewer.setSelection(new StructuredSelection(root));
		}
	}

	@Override
	protected void performApply() {
		if (this.treeViewer == null)
			return;
		CardOrganizer root = (CardOrganizer) this.treeViewer.getInput();
		for (Object element : root.getChildren()) {
			CardElement el = (CardElement) element;
			applyElement(el);
		}
	}

	public boolean isChecked() {
		return treeViewer instanceof CheckboxTreeViewer;
	}

	public void loadPreferenceFromSelection(IStructuredSelection sel) {
		IPreferenceStore store = getPreferenceStore();
		PreferenceInitializer.setToDefault(store);
		for (Iterator<?> iterator = sel.iterator(); iterator.hasNext();) {
			CardElement el = (CardElement) iterator.next();
			String id = Locations.getInstance().getPrefConstant(el.getLocation());
			store.setValue(id, true);
		}
	}

	/**
	 * @param el
	 */
	private void applyElement(CardElement root) {
		boolean checked = false;
		if (isChecked()) {
			CheckboxTreeViewer box = (CheckboxTreeViewer) treeViewer;
			checked = box.getChecked(root) && !box.getGrayed(root);
		} else {
			IStructuredSelection sel = (IStructuredSelection) treeViewer.getSelection();
			for (Iterator<?> iterator = sel.iterator(); iterator.hasNext();) {
				CardElement el = (CardElement) iterator.next();
				if (el.equals(root)) {
					checked = true;
					break;
				}
			}
		}
		String id = Locations.getInstance().getPrefConstant(root.getLocation());
		IPreferenceStore store = getPreferenceStore();
		if (root instanceof CardOrganizer) {
			for (Object element : ((CardOrganizer) root).getChildren()) {
				CardElement el = (CardElement) element;
				applyElement(el);
			}
		} else {
			if (checked) {
				store.setValue(id, true);
			} else {
				store.setValue(id, false);
			}
		}
	}

	@Override
	public boolean performOk() {
		performApply();
		return true;
	}

	@Override
	protected IPreferenceStore doGetPreferenceStore() {
		throw new UnsupportedOperationException("Unspecified preference store");
	}

	public String getMemento() {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try {
			((PreferenceStore) getPreferenceStore()).save(out, "");
		} catch (IOException e) {
			// nope
		}
		return out.toString();
	}

	public void loadFromMemento(String ids) {
		ByteArrayInputStream in = new ByteArrayInputStream(ids.getBytes());
		try {
			((PreferenceStore) getPreferenceStore()).load(in);
		} catch (IOException e) {
			// not happening
		}
	}

	public boolean isEmptySelection() {
		if (isChecked()) {
			CheckboxTreeViewer box = (CheckboxTreeViewer) treeViewer;
			return box.getCheckedElements().length == 0;
		} else {
			return treeViewer.getSelection().isEmpty();
		}
	}

	/**
	 * The elements the user picked - the checked (not grayed) nodes in
	 * checkbox/MULTI mode, or the highlighted rows otherwise. A fully-checked
	 * folder is returned as-is (its children are not enumerated here).
	 */
	public java.util.List<CardElement> getCheckedElements() {
		java.util.List<CardElement> res = new java.util.ArrayList<>();
		if (treeViewer instanceof CheckboxTreeViewer) {
			CheckboxTreeViewer box = (CheckboxTreeViewer) treeViewer;
			for (Object o : box.getCheckedElements()) {
				if (o instanceof CardElement && !box.getGrayed(o))
					res.add((CardElement) o);
			}
		} else if (treeViewer.getSelection() instanceof IStructuredSelection) {
			for (Object o : ((IStructuredSelection) treeViewer.getSelection()).toList()) {
				if (o instanceof CardElement)
					res.add((CardElement) o);
			}
		}
		return res;
	}
}
