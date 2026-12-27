/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - window title
 *******************************************************************************/
package com.reflexit.magiccards.ui.dialogs;

import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.widgets.Shell;

import com.reflexit.magiccards.core.model.GroupOrder;

public class MagicGroupsSelectoryDialog extends MagicFieldSelectorDialog {
	public MagicGroupsSelectoryDialog(Shell parentShell, String value) {
		super(parentShell, null);
		setPreferenceStore(new PreferenceStore());
		if (value != null) {
			String gvalue = value.replace(',', '/');
			GroupOrder groupOrder = new GroupOrder(gvalue);
			String key = groupOrder.getKey();
			getPreferenceStore().setDefault(getPreferenceId(), key.replace('/', ','));
		}
	}

	@Override
	protected boolean isShowTypes() {
		return false; // grouping has no format to write
	}

	@Override
	protected String getTitle() {
		return "Choose Groups";
	}

	@Override
	protected String getLabelText() {
		return "Group By Fields and Order";
	}

	public String getValue() {
		String value = getPreferenceStore().getString(getPreferenceId());
		String gvalue = value.replace(',', '/');
		return gvalue;
	}
}
