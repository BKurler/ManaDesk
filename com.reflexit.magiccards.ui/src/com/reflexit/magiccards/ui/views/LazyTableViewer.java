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
package com.reflexit.magiccards.ui.views;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;

import com.reflexit.magiccards.ui.views.columns.ColumnCollection;
import com.reflexit.magiccards.ui.views.model.ExpandContentProvider;

public class LazyTableViewer extends ExtendedTableViewer implements IMagicColumnViewer {
	public LazyTableViewer(Composite parent, ColumnCollection collection) {
		super(parent, SWT.FULL_SELECTION | SWT.MULTI | SWT.VIRTUAL | SWT.BORDER | SWT.H_SCROLL);
		setColumnCollection(collection);
	}

	@Override
	public void setSortColumn(int index, int direction) {
		int sortDirection = SWT.NONE;
		if (index >= 0) {
			if (direction == -1)
				sortDirection = SWT.DOWN;
			else if (direction == 1)
				sortDirection = SWT.UP;
		}
		setControlSortColumn(index, sortDirection);
	}

	@Override
	public void createContents() {
		super.createContents();
		setContentProvider(new ExpandContentProvider(true));
	}
}
