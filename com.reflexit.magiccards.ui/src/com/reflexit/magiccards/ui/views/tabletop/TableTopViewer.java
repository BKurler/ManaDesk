/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the cards of the table include the shared stack
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - findItem(): the search of the default menu item, testable on every platform
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.tabletop;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.DoubleClickEvent;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredContentProvider;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Widget;

import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.core.model.storage.PlayingDeck;
import com.reflexit.magiccards.ui.views.IColumnSortAction;
import com.reflexit.magiccards.ui.views.IMagicViewer;

/**
 * Plugs the {@link TableTopCanvas} in a list page, in place of a table: the input is the {@link PlayingDeck} (or a
 * list of {@link MagicCardGame}), the selection is the selected {@link MagicCardGame}s.
 */
public class TableTopViewer extends StructuredViewer implements IMagicViewer {
	private final TableTopCanvas canvas;
	private Supplier<String> defaultActionText;

	public TableTopViewer(Composite parent) {
		canvas = new TableTopCanvas(parent);
		// JFace wants a content provider before an input; the canvas reads the cards itself
		setContentProvider(new IStructuredContentProvider() {
			@Override
			public Object[] getElements(Object inputElement) {
				return cardsOf(inputElement).toArray();
			}
		});
		canvas.setSelectionListener(() -> {
			SelectionChangedEvent event = new SelectionChangedEvent(this, getSelection());
			fireSelectionChanged(event);
			firePostSelectionChanged(event);
		});
		canvas.setDoubleClickListener(() -> fireDoubleClick(new DoubleClickEvent(this, getSelection())));
	}

	public TableTopCanvas getCanvas() {
		return canvas;
	}

	/** The zones shown spread out in a strip, besides their pile. */
	public void setExpandedZones(Set<Zone> zones) {
		canvas.setExpandedZones(zones);
	}

	@Override
	public Control getControl() {
		return canvas;
	}

	@Override
	protected void inputChanged(Object newInput, Object oldInput) {
		// no content provider: the canvas takes the cards from the input itself
		refresh();
	}

	@Override
	public void refresh() {
		if (canvas.isDisposed())
			return;
		canvas.setCards(cardsOf(getInput()));
		if (getInput() instanceof PlayingDeck) {
			PlayingDeck deck = (PlayingDeck) getInput();
			canvas.setOwnerFunction(c -> deck.ownerOf(c).getPlayerNumber());
		}
		if (getInput() instanceof PlayingDeck)
			canvas.setMarkers(((PlayingDeck) getInput()).getMarkers(), ((PlayingDeck) getInput()).getMarkerCards());
	}

	static List<MagicCardGame> cardsOf(Object input) {
		List<MagicCardGame> res = new ArrayList<>();
		Collection<?> all = null;
		if (input instanceof PlayingDeck)
			all = ((PlayingDeck) input).getTableCards();
		else if (input instanceof Collection)
			all = (Collection<?>) input;
		if (all != null) {
			for (Object o : all) {
				if (o instanceof MagicCardGame)
					res.add((MagicCardGame) o);
			}
		}
		return res;
	}

	// ---- StructuredViewer

	@Override
	protected Widget doFindInputItem(Object element) {
		return null;
	}

	@Override
	protected Widget doFindItem(Object element) {
		return null;
	}

	@Override
	protected void doUpdateItem(Widget item, Object element, boolean fullMap) {
		// nothing: the canvas draws from the model
	}

	@Override
	protected List<?> getSelectionFromWidget() {
		return canvas.getRevealedSelection(); // the other views do not see a card of the library pile
	}

	@Override
	protected void internalRefresh(Object element) {
		refresh();
	}

	@Override
	public void reveal(Object element) {
		// everything is always on the screen
	}

	@Override
	@SuppressWarnings("rawtypes")
	protected void setSelectionToWidget(List l, boolean reveal) {
		canvas.setSelectedCards(l);
	}

	// ---- IMagicViewer

	@Override
	public ISelectionProvider getSelectionProvider() {
		return this;
	}

	@Override
	public Viewer getViewer() {
		return this;
	}

	@Override
	public boolean hookContextMenu(MenuManager menuMgr) {
		if (canvas.isDisposed())
			return false;
		Menu menu = menuMgr.createContextMenu(canvas);
		// the item of the double-click action is shown in bold, as in any menu
		menu.addListener(SWT.Show, e -> markDefaultItem(menu));
		canvas.setMenu(menu);
		return true;
	}

	/** Sets the text of the menu action that a double click does (it can change with the selection), or none. */
	public void setDefaultActionText(Supplier<String> text) {
		this.defaultActionText = text;
	}

	private void markDefaultItem(Menu menu) {
		// does nothing on Linux: SWT has no default menu item on GTK
		menu.setDefaultItem(findItem(menu, defaultActionText == null ? null : defaultActionText.get()));
	}

	/** The item with this text, whatever its mnemonic (&) and its shortcut (after a tab), or null. */
	static MenuItem findItem(Menu menu, String wanted) {
		if (wanted != null) {
			for (MenuItem item : menu.getItems()) {
				String t = item.getText();
				int tab = t.indexOf('\t');
				if (tab >= 0)
					t = t.substring(0, tab);
				if (t.replace("&", "").equals(wanted.replace("&", ""))) {
					return item;
				}
			}
		}
		return null;
	}

	@Override
	public void hookSortAction(IColumnSortAction sortAction) {
		// the cards are not sorted
	}

	@Override
	public void setLinesVisible(boolean grid) {
		// no grid
	}

	@Override
	public void hookDragAndDrop() {
		// the cards move through the menu
	}

	@Override
	public void hookContext(String id) {
		// no key bindings of the tables here
	}

	@Override
	public void dispose() {
		if (!canvas.isDisposed())
			canvas.dispose();
	}
}
