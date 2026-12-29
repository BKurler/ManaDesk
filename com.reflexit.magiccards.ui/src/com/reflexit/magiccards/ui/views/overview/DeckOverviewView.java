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
package com.reflexit.magiccards.ui.views.overview;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.preference.IPersistentPreferenceStore;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerComparator;
import org.eclipse.jface.window.ToolTip;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.BusyIndicator;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.part.ViewPart;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.legality.DeckOverview;
import com.reflexit.magiccards.core.model.events.ICardEventListener;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.actions.ShowPreferencesAction;
import com.reflexit.magiccards.ui.preferences.PreferenceConstants;
import com.reflexit.magiccards.ui.preferences.PreferenceInitializer;
import com.reflexit.magiccards.ui.utils.StatusDots;
import com.reflexit.magiccards.ui.utils.WaitUtils;
import com.reflexit.magiccards.ui.views.lib.DeckView;
import com.reflexit.magiccards.ui.views.lib.LibraryEventListener;

/**
 * All the decks side by side: legality, readiness, what replacing their proxies
 * takes and their value. A deck opens with a double click.
 */
public class DeckOverviewView extends ViewPart {
	public static final String ID = "com.reflexit.magiccards.ui.views.overview.DeckOverviewView";

	private static final int REFRESH_DELAY_MS = 500;
	private static final long LOAD_TIMEOUT_MS = 120_000;
	private static final long LOAD_POLL_MS = 200;

	private Composite top;
	private Label summary;
	private TableViewer viewer;
	private final DeckOverviewColumnCollection columns = new DeckOverviewColumnCollection();
	/** The view's own columns and sort, edited here and on its preference page. */
	private IPersistentPreferenceStore settings;
	private IPropertyChangeListener settingsListener;
	/** True while the view saves its columns: nothing to rebuild then. */
	private boolean saving;
	private DeckColumn sortColumn = DeckColumn.DECK;
	private boolean ascending = true;
	/** True while the columns are (re)created: their events are not the user's. */
	private boolean building;
	/** The cards are read and linked to the database. */
	private volatile boolean loaded;
	/** Something changed while the view was not shown. */
	private boolean stale = true;

	private final LibraryEventListener cardListener = new LibraryEventListener();
	/** Relinking the cards, as after a database update, is announced on the card database only. */
	private final ICardEventListener databaseListener = event -> scheduleRefresh();
	private IPropertyChangeListener preferenceListener;
	private IPartListener2 partListener;
	/** One instance each: {@code timerExec} then postpones it, so a burst of events runs it once. */
	private final Runnable delayedRefresh = this::refresh;
	private final Runnable delayedSave = () -> PreferenceInitializer.saveNow(settings);

	private static IPreferenceStore preferences() {
		return MagicUIActivator.getDefault().getPreferenceStore();
	}

	@Override
	public void createPartControl(Composite parent) {
		top = new Composite(parent, SWT.NONE);
		GridLayout gl = new GridLayout();
		gl.marginHeight = 0;
		gl.marginWidth = 0;
		top.setLayout(gl);
		PlatformUI.getWorkbench().getHelpSystem().setHelp(top, MagicUIActivator.helpId("viewdeckoverview"));

		summary = new Label(top, SWT.WRAP);
		summary.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		summary.setText("Loading...");

		viewer = new TableViewer(top, SWT.FULL_SELECTION | SWT.SINGLE);
		Table table = viewer.getTable();
		table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		table.setHeaderVisible(true);
		table.setLinesVisible(true);
		table.setFont(MagicUIActivator.getDefault().getFont());
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		viewer.setComparator(new ViewerComparator() {
			@Override
			public int compare(Viewer v, Object a, Object b) {
				int res = sortColumn.comparator().compare((DeckOverview) a, (DeckOverview) b);
				return ascending ? res : -res;
			}
		});
		ColumnViewerToolTipSupport.enableFor(viewer, ToolTip.NO_RECREATE);

		settings = PreferenceInitializer.getLocalStore(ID);
		readSort();
		createColumns();
		settingsListener = event -> {
			if (saving || table.isDisposed())
				return;
			table.getDisplay().asyncExec(this::applySettings);
		};
		settings.addPropertyChangeListener(settingsListener);
		viewer.addDoubleClickListener(event -> openSelected());
		getSite().setSelectionProvider(viewer);
		createMenus();
		follow();
	}

	// ------------------------------------------------------------ columns

	private void createColumns() {
		Table table = viewer.getTable();
		building = true;
		table.setRedraw(false);
		try {
			while (table.getColumnCount() > 0)
				table.getColumn(0).dispose();
			table.setSortColumn(null);
			GC gc = new GC(table);
			gc.setFont(table.getFont());
			int charWidth = Math.max(1, gc.textExtent("0").x);
			for (DeckOverviewColumnCollection.Column shown : columns
					.visible(settings.getString(PreferenceConstants.LOCAL_COLUMNS))) {
				DeckColumn column = shown.column;
				// as narrow as the title and the usual cell allow, with room for the margins and the sort arrow
				int width = shown.getUserWidth() > 0 ? shown.getUserWidth()
						: Math.max((column.chars + 2) * charWidth, gc.textExtent(column.title).x + 3 * charWidth);
				createColumn(column, width);
			}
			gc.dispose();
		} finally {
			table.setRedraw(true);
			building = false;
		}
	}

	private void createColumn(DeckColumn column, int width) {
		TableViewerColumn viewerColumn = new TableViewerColumn(viewer, column.numeric ? SWT.RIGHT : SWT.LEFT);
		TableColumn widget = viewerColumn.getColumn();
		widget.setText(column.title);
		widget.setWidth(width);
		widget.setMoveable(true);
		widget.setData(column);
		viewerColumn.setLabelProvider(labelProvider(column));
		widget.addListener(SWT.Selection, event -> sortBy(column));
		widget.addListener(SWT.Resize, event -> columnsChanged());
		widget.addListener(SWT.Move, event -> columnsChanged());
		if (column == sortColumn) {
			viewer.getTable().setSortColumn(widget);
			viewer.getTable().setSortDirection(ascending ? SWT.UP : SWT.DOWN);
		}
	}

	private static ColumnLabelProvider labelProvider(DeckColumn column) {
		return new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return column.text((DeckOverview) element);
			}

			@Override
			public String getToolTipText(Object element) {
				return column.tooltip((DeckOverview) element);
			}

			@Override
			public Image getImage(Object element) {
				if (column != DeckColumn.DECK)
					return null;
				DeckOverview deck = (DeckOverview) element;
				return StatusDots.decorate("icons/obj16/ideck16.png", deck.virtual, deck.readOnly, false, deck.boxed,
						deck.digital);
			}

			@Override
			public Color getForeground(Object element) {
				if (column != DeckColumn.LEGAL)
					return null;
				DeckOverview.Status status = ((DeckOverview) element).status();
				return status == DeckOverview.Status.NO_FORMAT ? null
						: Display.getDefault().getSystemColor(
								status == DeckOverview.Status.LEGAL ? SWT.COLOR_DARK_GREEN : SWT.COLOR_RED);
			}
		};
	}

	/** Keeps the order and widths the user chose. */
	private void columnsChanged() {
		if (building)
			return;
		Table table = viewer.getTable();
		List<DeckColumn> shown = new ArrayList<>();
		List<Integer> widths = new ArrayList<>();
		for (int index : table.getColumnOrder()) {
			TableColumn widget = table.getColumn(index);
			shown.add((DeckColumn) widget.getData());
			widths.add(widget.getWidth());
		}
		save(PreferenceConstants.LOCAL_COLUMNS,
				columns.rearranged(settings.getString(PreferenceConstants.LOCAL_COLUMNS), shown, widths));
		table.getDisplay().timerExec(REFRESH_DELAY_MS, delayedSave);
	}

	private void save(String key, String value) {
		saving = true;
		try {
			settings.setValue(key, value);
		} finally {
			saving = false;
		}
	}

	/** The columns or sort were changed on the preference page. */
	private void applySettings() {
		if (viewer.getTable().isDisposed())
			return;
		readSort();
		createColumns();
		viewer.refresh();
	}

	private void sortBy(DeckColumn column) {
		ascending = column != sortColumn || !ascending;
		sortColumn = column;
		for (TableColumn widget : viewer.getTable().getColumns())
			if (widget.getData() == column)
				viewer.getTable().setSortColumn(widget);
		viewer.getTable().setSortDirection(ascending ? SWT.UP : SWT.DOWN);
		save(PreferenceConstants.SORT_ORDER, column.id + (ascending ? ":up" : ":down"));
		PreferenceInitializer.saveNow(settings);
		viewer.refresh();
	}

	private void readSort() {
		String[] sort = settings.getString(PreferenceConstants.SORT_ORDER).split(":");
		DeckColumn column = DeckColumn.byId(sort[0]);
		sortColumn = column == null ? DeckColumn.DECK : column;
		ascending = sort.length < 2 || !"down".equals(sort[1]);
	}

	// ------------------------------------------------------------ actions

	private void createMenus() {
		Action refresh = new Action("Refresh") {
			@Override
			public void run() {
				refresh();
			}
		};
		refresh.setImageDescriptor(MagicUIActivator.getImageDescriptor("icons/clcl16/refresh.gif"));
		Action showPreferences = new ShowPreferencesAction(() -> ID);
		getViewSite().getActionBars().getToolBarManager().add(refresh);
		getViewSite().getActionBars().getToolBarManager().add(showPreferences);
		getViewSite().getActionBars().getMenuManager().add(refresh);
		getViewSite().getActionBars().getMenuManager().add(showPreferences);

		MenuManager rowMenu = new MenuManager();
		rowMenu.setRemoveAllWhenShown(true);
		rowMenu.addMenuListener(manager -> {
			if (!viewer.getSelection().isEmpty()) {
				manager.add(new Action("Open (Activate)") {
					@Override
					public void run() {
						openSelected();
					}
				});
				manager.add(new Separator());
			}
			manager.add(refresh);
			manager.add(showPreferences);
		});
		// a column header offers the preferences, as in the card tables
		MenuManager headerMenu = new MenuManager();
		headerMenu.add(showPreferences);
		Table table = viewer.getTable();
		Menu onRows = rowMenu.createContextMenu(table);
		Menu onHeader = headerMenu.createContextMenu(table);
		table.addListener(SWT.MenuDetect, event -> {
			Point at = table.getDisplay().map(null, table, new Point(event.x, event.y));
			int headerTop = table.getClientArea().y;
			boolean header = at.y >= headerTop && at.y < headerTop + table.getHeaderHeight();
			table.setMenu(header ? onHeader : onRows);
		});
		table.setMenu(onRows);
		table.addDisposeListener(event -> {
			onRows.dispose();
			onHeader.dispose();
		});
	}

	private void openSelected() {
		Object first = ((IStructuredSelection) viewer.getSelection()).getFirstElement();
		if (first != null && ((DeckOverview) first).element != null)
			DeckView.openCollection(((DeckOverview) first).element, null);
	}

	// ------------------------------------------------------------ refresh

	private void follow() {
		cardListener.setEventHandler(event -> scheduleRefresh());
		DataManager.getInstance().getMagicDBStore().addListener(databaseListener);
		preferenceListener = event -> {
			if (PreferenceConstants.PRICE_PROVIDER.equals(event.getProperty())
					|| PreferenceConstants.CURRENCY.equals(event.getProperty()))
				scheduleRefresh();
		};
		preferences().addPropertyChangeListener(preferenceListener);
		partListener = new IPartListener2() {
			@Override
			public void partVisible(IWorkbenchPartReference ref) {
				if (stale && ref.getPart(false) == DeckOverviewView.this)
					scheduleRefresh();
			}
		};
		getSite().getPage().addPartListener(partListener);
		cardListener.init(getViewSite(), () -> {
			WaitUtils.waitForCondition(DataManager::isDbFullyLoaded, LOAD_TIMEOUT_MS, LOAD_POLL_MS);
			loaded = true;
			scheduleRefresh();
		});
	}

	/** Safe from any thread. */
	private void scheduleRefresh() {
		Display display = PlatformUI.getWorkbench().getDisplay();
		if (!display.isDisposed())
			display.asyncExec(() -> display.timerExec(REFRESH_DELAY_MS, delayedRefresh));
	}

	/** Reads the decks again - later when the view is hidden, as this checks every deck. */
	private void refresh() {
		if (viewer == null || viewer.getTable().isDisposed() || !loaded)
			return;
		IWorkbenchPage page = getSite().getPage();
		if (!page.isPartVisible(this)) {
			stale = true;
			return;
		}
		stale = false;
		BusyIndicator.showWhile(viewer.getTable().getDisplay(), () -> show(DeckOverview.report()));
	}

	private void show(DeckOverview.Report report) {
		Object selected = ((IStructuredSelection) viewer.getSelection()).getFirstElement();
		Location keep = selected == null ? null : ((DeckOverview) selected).location;
		viewer.setInput(report.decks);
		for (DeckOverview deck : report.decks) {
			if (deck.location.equals(keep)) {
				viewer.setSelection(new StructuredSelection(deck));
				break;
			}
		}
		summary.setText(summary(report));
		top.layout(true);
	}

	/** The legality of all decks, and what replacing all their proxies takes. */
	static String summary(DeckOverview.Report report) {
		if (report.decks.isEmpty())
			return "No decks yet.";
		List<String> parts = new ArrayList<>();
		parts.add(report.legal + " legal");
		parts.add(report.notLegal + " not legal");
		if (report.noFormat > 0)
			parts.add(report.noFormat + " without a format");
		String res = count(report.decks.size(), "deck") + ": " + String.join(", ", parts) + ".";
		if (report.proxies == 0)
			return res + "  No proxies.";
		res += "  " + (report.proxies == 1 ? "1 proxy" : report.proxies + " proxies") + " in "
				+ count(report.decksWithProxies, "deck") + ".";
		if (report.toBuyForAll == 0)
			return res + "  You own enough real cards to replace them all at once.";
		return res + "  To replace them all at once: buy " + count(report.toBuyForAll, "card") + " ("
				+ DeckColumn.money(report.costForAll) + ").";
	}

	private static String count(int n, String word) {
		return n + " " + word + (n == 1 ? "" : "s");
	}

	@Override
	public void setFocus() {
		viewer.getTable().setFocus();
	}

	@Override
	public void dispose() {
		if (preferenceListener != null) {
			preferences().removePropertyChangeListener(preferenceListener);
			DataManager.getInstance().getMagicDBStore().removeListener(databaseListener);
			cardListener.dispose();
			getSite().getPage().removePartListener(partListener);
		}
		if (settingsListener != null) {
			settings.removePropertyChangeListener(settingsListener);
			PreferenceInitializer.saveNow(settings);
		}
		super.dispose();
	}
}
