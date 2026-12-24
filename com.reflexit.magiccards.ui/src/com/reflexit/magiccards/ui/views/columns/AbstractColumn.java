/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.columns;

import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.IMagicCardPhysical;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.core.model.abs.ICardGroup;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.ui.MagicUIActivator;

public abstract class AbstractColumn extends ColumnLabelProvider {
	protected final ICardField dataIndex;
	protected int columnIndex = -1;
	protected int userwidth;
	private boolean visible = true;

	public int getColumnIndex() {
		return columnIndex;
	}

	public void setColumnIndex(int columnIndex) {
		this.columnIndex = columnIndex;
	}

	public AbstractColumn(ICardField dataIndex) {
		this.dataIndex = dataIndex;
		this.userwidth = getColumnWidth();
	}

	public abstract String getColumnName();

	@Override
	public String getText(Object element) {
		if (!visible)
			return "";
		return getActualText(element);
	}

	protected String getActualText(Object element) {
		if (element instanceof ICardGroup) {
			ICardGroup group = (ICardGroup) element;
			if (group.isTransient() && group != group.getFirstCard()) {
				return getActualText(group.getFirstCard());
			}
		}
		if (element instanceof ICard) {
			ICard card = (ICard) element;
			try {
				ICardField field = getDataField();
				Object value = card.get(field);
				if (value == null)
					return "";
				return value.toString();
			} catch (ArrayIndexOutOfBoundsException e) {
				return "n/a";
			}
		}
		return "";
	}

	public String getColumnTooltip() {
		return getColumnFullName();
	}

	public int getColumnWidth() {
		return 100;
	}

	public ICardField getDataField() {
		return this.dataIndex;
	}

	public ICardField getSortField() {
		return getDataField();
	}

	public String getColumnFullName() {
		return getColumnName();
	}

	/**
	 * @param viewer
	 * @return
	 */
	public EditingSupport getEditingSupport(ColumnViewer viewer) {
		return null;
	}

	public int getUserWidth() {
		return userwidth;
	}

	public void setUserWidth(int width) {
		this.userwidth = width;
	}

	public boolean isVisible() {
		return visible;
	}

	/**
	 * Hidden columns (width 0, see the column layout) are not computed: JFace
	 * refreshes every column of a row, and for a group row several columns
	 * aggregate every card in the group (color identity, legality...), which
	 * kept the UI busy for seconds when the Collector (all ~115k printings)
	 * opened. Showing a column again goes through updateColumns() and a
	 * viewer refresh, which fills it in.
	 */
	@Override
	public void update(ViewerCell cell) {
		if (!visible) {
			cell.setText("");
			cell.setImage(null);
			return;
		}
		super.update(cell);
	}

	public void setVisible(boolean visible) {
		this.visible = visible;
	}

	public void updateOnEdit(final ColumnViewer viewer, IMagicCard card) {
		Object input = viewer.getInput();
		if (input instanceof IFilteredCardStore) {
			// update
			((IFilteredCardStore<?>) input).getCardStore().reindex();
			DataManager.getInstance().update(card, null);
		} else {
			// update
			viewer.refresh(true);
		}
	}

	@Override
	public Color getBackground(Object element) {
		// if (element instanceof ICardGroup) {
		// return
		// Display.getDefault().getSystemColor(SWT.COLOR_TITLE_BACKGROUND_GRADIENT);
		// }
		boolean own = false;
		if (element instanceof IMagicCardPhysical) {
			own = ((IMagicCardPhysical) element).isOwn();
		} else if (element instanceof MagicCard) {
			// a card database row: "own" when you own at least one copy of it
			own = ((MagicCard) element).getOwnCount() > 0;
		}
		return MagicUIActivator.getDefault().getBgColor(own);
	}

	@Override
	public String toString() {
		return getColumnName();
	}

	@Override
	public Image getImage(Object element) {
		return null;
	}

	protected void setElementValue(Object element, Object value) {
		DataManager.getInstance().setField((MagicCardPhysical) element, getDataField(), value);
	}

	protected boolean canEditElement(Object element) {
		return element instanceof MagicCardPhysical;
	}

	protected String getElementValue(Object element) {
		return getText(element);
	}

	public EditingSupport getGenericEditingSupport(final ColumnViewer viewer) {
		return new EditingSupport(viewer) {
			@Override
			protected boolean canEdit(Object element) {
				if (canEditElement(element))
					return true;
				else
					return false;
			}

			@Override
			protected CellEditor getCellEditor(Object element) {
				Composite viewerControl = (Composite) viewer.getControl();
				return getElementCellEditor(viewerControl);
			}

			@Override
			protected Object getValue(Object element) {
				if (canEdit(element)) {
					return getElementValue(element);
				}
				return null;
			}

			@Override
			protected void setValue(Object element, Object value) {
				if (canEdit(element)) {
					setElementValue(element, value);
				}
			}
		};
	}

	protected CellEditor getElementCellEditor(Composite viewerControl) {
		TextCellEditor editor = new TextCellEditor(viewerControl, SWT.NONE);
		return editor;
	}
}
