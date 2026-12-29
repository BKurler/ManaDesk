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
package com.reflexit.magiccards.ui.utils;

import java.util.List;

/** Where a tab that a stack does not have yet goes, so that it follows the default layout. */
public final class TabOrder {
	private TabOrder() {
	}

	/**
	 * @param order the ids of the zone's tabs, in their default order
	 * @param tabs  the ids of the stack's tabs now
	 * @param id    the tab to add
	 * @return its position: after the nearest tab that comes before it by default, else before the
	 *         nearest one that comes after it, else at the end
	 */
	public static int insertionIndex(List<String> order, List<String> tabs, String id) {
		int at = order.indexOf(id);
		if (at < 0)
			return tabs.size();
		for (int i = at - 1; i >= 0; i--) {
			int found = tabs.indexOf(order.get(i));
			if (found >= 0)
				return found + 1;
		}
		for (int i = at + 1; i < order.size(); i++) {
			int found = tabs.indexOf(order.get(i));
			if (found >= 0)
				return found;
		}
		return tabs.size();
	}
}
