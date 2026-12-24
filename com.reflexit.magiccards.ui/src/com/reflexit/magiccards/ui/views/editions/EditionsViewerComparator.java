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
package com.reflexit.magiccards.ui.views.editions;

import java.util.Comparator;

import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerComparator;

public class EditionsViewerComparator extends ViewerComparator {
	private EditionsComparator comparator;

	public EditionsViewerComparator() {
		super();
		comparator = EditionsComparator.getComparator(EditionField.NAME, false);
	}

	@Override
	@SuppressWarnings({ "rawtypes", "unchecked" })
	protected Comparator getComparator() {
		return comparator;
	}

	public void setOrder(EditionField field, boolean asc) {
		comparator = EditionsComparator.getComparator(field, asc);
	}

	@Override
	@SuppressWarnings("unchecked")
	public int compare(Viewer viewer, Object e1, Object e2) {
		return getComparator().compare(e1, e2);
	}
}
