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
 *     Rémi Dutil 2026 - updated for ManaDesk creation and Eclipse 2.0 migration
 */
package com.reflexit.magiccards.ui.views.columns;

import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Item;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.ui.utils.SymbolRenderer;

public class CostColumn extends AbstractImageColumn {
	public CostColumn() {
		super(MagicCardField.COST, "Cost");
	}

	@Override
	public Image getActualImage(Object element) {
		if (element instanceof IMagicCard) {
			return SymbolRenderer.buildCostImage(((IMagicCard) element).getCost());
		}
		return null;
	}

	@Override
	public ICardField getSortField() {
		return MagicCardField.CMC;
	}

	@Override
	public String getText(Object element) {
		if (element instanceof IMagicCard) {
			return getFullCost((IMagicCard) element, cannotPaintImage);
		}
		return null;
	}

	@Override
	public String getToolTipText(Object element) {
		if (element instanceof IMagicCard) {
			return getFullCost((IMagicCard) element, true);
		}
		return null;
	}

	protected String getFullCost(IMagicCard element, boolean withColors) {
		String cmc = String.valueOf(element.get(MagicCardField.CMC));
		String cost = element.getCost();
		if (cost == null)
			cost = "";
		if (cost.equals("*"))
			return cost;
		if (withColors) {
			return cost + " = " + cmc;
		}
		return cmc;
	}

	@Override
	public int getColumnWidth() {
		return 100;
	}

	@Override
	public void handlePaintEvent(Event event) {
		if (event.index == this.columnIndex) { // cost
			Item item = (Item) event.item;
			Object row = item.getData();
			if (!(row instanceof IMagicCard))
				return;
			Rectangle bounds = getBounds(event);
			int x = bounds.x; // bug in gtk?
			int y = event.y;
			GC gc = event.gc;
			String text = getText(row);
			int tx = x + event.width;
			if (text != null) {
				tx = x + bounds.width - gc.textExtent(text).x - 5;
				gc.drawText(text, tx, y + 1, true);
			}
			Image costImage = getActualImage(row);
			if (costImage != null) {
				gc.setClipping(x, y, tx - x, event.height);
				gc.drawImage(costImage, x, y + 1);
			}
		}
	}
}
