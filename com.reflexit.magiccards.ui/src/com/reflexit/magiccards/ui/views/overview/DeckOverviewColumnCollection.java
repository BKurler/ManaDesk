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

import com.reflexit.magiccards.ui.views.columns.AbstractColumn;
import com.reflexit.magiccards.ui.views.columns.ColumnCollection;

/**
 * The Deck Overview's columns, for the column preferences every view uses
 * (shown or hidden, order and widths). A row is a deck, not a card, so a
 * column has no card field.
 */
public class DeckOverviewColumnCollection extends ColumnCollection {

	static final class Column extends AbstractColumn {
		final DeckColumn column;

		Column(DeckColumn column) {
			super(null);
			this.column = column;
		}

		@Override
		public String getColumnName() {
			return column.title;
		}

		/** 0: the view sizes it from the font. */
		@Override
		public int getColumnWidth() {
			return 0;
		}
	}

	@Override
	protected void createColumns(List<AbstractColumn> columns) {
		for (DeckColumn column : DeckColumn.values())
			columns.add(new Column(column));
	}

	/** The saved form of the columns shown out of the box. */
	public static String defaultLayout() {
		StringBuilder res = new StringBuilder();
		for (DeckColumn column : DeckColumn.values()) {
			if (res.length() > 0)
				res.append(',');
			res.append(column.defaultVisible ? "" : "-").append(column.title);
		}
		return res.toString();
	}

	/** The shown columns of a saved layout, in order, with their widths (0: not set). */
	List<Column> visible(String layout) {
		updateColumnsFromPropery(layout);
		List<Column> res = new ArrayList<>();
		for (int index : getColumnsOrder()) {
			Column column = (Column) getColumn(index);
			if (column.isVisible())
				res.add(column);
		}
		return res;
	}

	/**
	 * The layout to save after columns were moved or resized in the table.
	 *
	 * @param layout the saved layout
	 * @param shown  the table's columns, left to right
	 * @param widths their widths
	 * @return the new layout; a hidden column keeps its place
	 */
	String rearranged(String layout, List<DeckColumn> shown, List<Integer> widths) {
		updateColumnsFromPropery(layout);
		int[] order = getColumnsOrder();
		int next = 0;
		for (int i = 0; i < order.length; i++) {
			// DeckColumn's order is the order the columns are created in
			if (((Column) getColumn(order[i])).isVisible() && next < shown.size())
				order[i] = shown.get(next++).ordinal();
		}
		setColumnOrder(order);
		for (int i = 0; i < shown.size(); i++)
			getColumn(shown.get(i).ordinal()).setUserWidth(widths.get(i));
		return getColumnLayoutProperty();
	}
}
