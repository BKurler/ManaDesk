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
package com.reflexit.magiccards.ui.preferences;

import org.eclipse.jface.viewers.CheckboxTreeViewer;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IWorkbench;

import com.reflexit.magiccards.ui.preferences.feditors.ColumnFieldEditor;
import com.reflexit.magiccards.ui.views.overview.DeckOverviewColumnCollection;
import com.reflexit.magiccards.ui.views.overview.DeckOverviewView;

/** "View: My Decks": the columns of the view and their order. */
public class DeckOverviewViewPreferencePage extends CardViewPreferencePage {
	public DeckOverviewViewPreferencePage() {
		super(GRID);
		setPreferenceStore(PreferenceInitializer.getLocalStore(DeckOverviewView.ID));
		setDescription("My Decks View Preferences");
	}

	@Override
	protected void createFieldEditors() {
		addField(new ColumnFieldEditor(PreferenceConstants.LOCAL_COLUMNS, "Visible Columns and Order",
				getFieldEditorParent(), new DeckOverviewColumnCollection()) {
			@Override
			protected CheckboxTreeViewer doCreateTreeViewer(Composite parent, int style) {
				CheckboxTreeViewer viewer = super.doCreateTreeViewer(parent, style);
				// the name alone: these columns have no card field to add after it
				viewer.setLabelProvider(new LabelProvider());
				return viewer;
			}
		});
	}

	@Override
	public void init(IWorkbench workbench) {
		// nothing to prepare
	}
}
