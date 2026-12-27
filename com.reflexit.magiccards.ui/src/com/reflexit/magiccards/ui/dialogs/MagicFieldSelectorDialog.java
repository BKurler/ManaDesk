/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - F1 opens the help of this window
 *     Rémi Dutil (2026) - window title; each field shows its type
 *******************************************************************************/
package com.reflexit.magiccards.ui.dialogs;

import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;

import com.reflexit.magiccards.core.exports.CustomExportDelegate;
import com.reflexit.magiccards.ui.preferences.feditors.MagicFieldFieldEditor;
import com.reflexit.magiccards.ui.utils.HelpContexts;

public class MagicFieldSelectorDialog extends Dialog {
	private MagicFieldFieldEditor columnFieldEditor;
	private PreferenceStore store;

	public MagicFieldSelectorDialog(Shell parentShell, PreferenceStore store) {
		super(parentShell);
		setShellStyle(getShellStyle() | SWT.RESIZE);
		this.store = store;
	}

	protected void setPreferenceStore(PreferenceStore store) {
		this.store = store;
	}

	public PreferenceStore getPreferenceStore() {
		return store;
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Control area = super.createDialogArea(parent);
		Composite columns = new Composite((Composite) area, SWT.NONE);
		columnFieldEditor = new MagicFieldFieldEditor(getPreferenceId(), getLabelText(), columns);
		columnFieldEditor.setShowTypes(isShowTypes());
		columnFieldEditor.setPreferenceStore(store);
		columnFieldEditor.load();
		GridData listData = new GridData(GridData.FILL_HORIZONTAL);
		listData.heightHint = 200;
		columnFieldEditor.getListControl(columns).setLayoutData(listData);
		return area;
	}

	/** The type matters to the one who writes a format: %d takes numbers only. */
	protected boolean isShowTypes() {
		return true;
	}

	protected String getTitle() {
		return "Choose Fields";
	}

	protected String getPreferenceId() {
		return CustomExportDelegate.ROW_FIELDS;
	}

	protected String getLabelText() {
		return "Visible Columns and Order";
	}

	@Override
	protected void okPressed() {
		columnFieldEditor.store();
		super.okPressed();
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(getTitle());
		HelpContexts.attach(shell, this);
	}
}
