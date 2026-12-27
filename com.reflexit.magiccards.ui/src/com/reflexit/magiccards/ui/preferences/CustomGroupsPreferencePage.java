/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - F1 opens the help of this window
 *     Rémi Dutil (2026) - the page keeps its help context, so the help panel is not empty
 *******************************************************************************/
package com.reflexit.magiccards.ui.preferences;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import com.reflexit.magiccards.core.model.GroupOrder;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.dialogs.MagicGroupsSelectoryDialog;
import com.reflexit.magiccards.ui.preferences.feditors.ListEditor2;
import com.reflexit.magiccards.ui.preferences.feditors.StringListFieldEditor;
import com.reflexit.magiccards.ui.utils.HelpContexts;

public class CustomGroupsPreferencePage extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {
	public static final String PREF_NAME = "custom.groups";
	private ListEditor2 listEditor;

	public CustomGroupsPreferencePage() {
		super(GRID);
		setPreferenceStore(PreferenceInitializer.getGlobalStore());
	}

	public List<GroupOrder> getCurrentValue() {
		ArrayList<GroupOrder> res = new ArrayList<>();
		String value = getPreferenceStore().getString(PREF_NAME);
		if (value == null || value.isEmpty())
			return res;
		String ids[] = value.split(",");
		for (String string : ids) {
			if (string.isEmpty())
				continue;
			res.add(new GroupOrder(string));
		}
		return res;
	}

	@Override
	protected void createFieldEditors() {
		final Composite parent = getFieldEditorParent();
		listEditor = new StringListFieldEditor(PREF_NAME, "Custom Groups", parent) {
			@Override
			protected String getNewInputObject() {
				String newType = createNewType();
				return newType;
			}

			@Override
			protected String editElement(String string) {
				return editType(string);
			}

			@Override
			protected void selectionChanged() {
				super.selectionChanged();
				String[] selection = list.getSelection();
				getEditButton().setEnabled(selection.length == 1);
				getRemoveButton().setEnabled(selection.length > 0);
			}
		};
		addField(listEditor);
	}

	protected String editType(String string) {
		MagicGroupsSelectoryDialog dialog = new MagicGroupsSelectoryDialog(getShell(), string);
		if (dialog.open() == Window.OK) {
			return dialog.getValue();
		}
		return null;
	}

	protected String createNewType() {
		MagicGroupsSelectoryDialog dialog = new MagicGroupsSelectoryDialog(getShell(), null);
		if (dialog.open() == Window.OK) {
			return dialog.getValue();
		}
		return null;
	}

	@Override
	public void init(IWorkbench workbench) {
		setPreferenceStore(MagicUIActivator.getDefault().getPreferenceStore());
	}

	@Override
	public boolean performOk() {
		MessageDialog.openInformation(getShell(), "Warning",
				"You have to restart the application for this preference to take effect");
		return super.performOk();
	}

	@Override
	public void performHelp() {
		HelpContexts.show(this);
	}

	@Override
	public void setVisible(boolean visible) {
		super.setVisible(visible);
		if (visible)
			HelpContexts.attachPage(this);
	}
}
