/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the page keeps its help context, so the help panel is not empty
 *******************************************************************************/
package com.reflexit.magiccards.ui.preferences;

import org.eclipse.jface.preference.BooleanFieldEditor;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.utils.HelpContexts;

/** "View: Card Navigator": what the tree shows after a deck's name. */
public class CardNavigatorViewPreferencePage extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {
	public CardNavigatorViewPreferencePage() {
		super(GRID);
		setPreferenceStore(MagicUIActivator.getDefault().getPreferenceStore());
	}

	@Override
	protected void createFieldEditors() {
		addField(new BooleanFieldEditor(PreferenceConstants.SHOW_DECK_COLORS, "Show deck colors",
				getFieldEditorParent()));
		addField(new BooleanFieldEditor(PreferenceConstants.SHOW_DECK_READINESS,
				"Show legality and sanctioned play readiness", getFieldEditorParent()));
	}

	@Override
	public void init(IWorkbench workbench) {
		// nothing to prepare
	}

	@Override
	public void setVisible(boolean visible) {
		super.setVisible(visible);
		if (visible)
			HelpContexts.attachPage(this);
	}

	@Override
	public void performHelp() {
		HelpContexts.show(this);
	}
}
