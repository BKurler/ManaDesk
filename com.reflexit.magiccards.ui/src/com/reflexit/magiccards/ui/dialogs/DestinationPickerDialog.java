/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - F1 opens the help of this window
 *******************************************************************************/
package com.reflexit.magiccards.ui.dialogs;

import java.util.List;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import com.reflexit.magiccards.ui.utils.HelpContexts;

/**
 * Keyboard counterpart of the "Move to / Copy to / Split && move to" context submenus: lists the
 * open decks and collections (the same ones, in the same order), the ones that cannot receive
 * the selected cards are greyed with the reason and cannot be selected.
 */
public class DestinationPickerDialog extends TitleAreaDialog {
	private final String title;
	private final String message;
	private final List<String> labels;
	private final List<String> vetoes;
	private Table table;
	private int selected = -1;

	/**
	 * @param labels
	 *            one label per open deck / collection
	 * @param vetoes
	 *            same size as {@code labels}: {@code null} for a valid destination, otherwise why
	 *            it is not
	 */
	public DestinationPickerDialog(Shell parent, String title, String message, List<String> labels,
			List<String> vetoes) {
		super(parent);
		this.title = title;
		this.message = message;
		this.labels = labels;
		this.vetoes = vetoes;
	}

	@Override
	protected void configureShell(Shell newShell) {
		super.configureShell(newShell);
		HelpContexts.attach(newShell, this);
		newShell.setText(title);
	}

	@Override
	protected boolean isResizable() {
		return true;
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		setTitle(title);
		setMessage(labels.isEmpty() ? "No open decks or collections." : message);
		Composite body = new Composite(area, SWT.NONE);
		body.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		body.setLayout(new org.eclipse.swt.layout.GridLayout());
		table = new Table(body, SWT.BORDER | SWT.SINGLE | SWT.FULL_SELECTION);
		GridData gd = new GridData(SWT.FILL, SWT.FILL, true, true);
		gd.widthHint = 400;
		gd.heightHint = 10 * table.getItemHeight();
		table.setLayoutData(gd);
		int first = -1;
		for (int i = 0; i < labels.size(); i++) {
			TableItem item = new TableItem(table, SWT.NONE);
			String veto = vetoes.get(i);
			if (veto == null) {
				item.setText(labels.get(i));
				if (first < 0)
					first = i;
			} else {
				item.setText(labels.get(i) + " - " + veto);
				item.setForeground(table.getDisplay().getSystemColor(SWT.COLOR_WIDGET_NORMAL_SHADOW));
			}
		}
		table.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				onSelection();
			}

			@Override
			public void widgetDefaultSelected(SelectionEvent e) {
				if (selectedValid() >= 0)
					okPressed();
			}
		});
		if (first >= 0)
			table.setSelection(first);
		return area;
	}

	@Override
	protected Control createContents(Composite parent) {
		Control c = super.createContents(parent);
		onSelection();
		if (table != null)
			table.setFocus();
		return c;
	}

	/** @return the index of the selected row when it is a valid destination, else -1 */
	private int selectedValid() {
		int i = table.getSelectionIndex();
		return i >= 0 && vetoes.get(i) == null ? i : -1;
	}

	private void onSelection() {
		int i = table.getSelectionIndex();
		if (i >= 0 && vetoes.get(i) != null) {
			// greyed rows cannot be selected: say why, keep nothing selected
			table.deselectAll();
			setErrorMessage("\"" + labels.get(i) + "\" cannot be chosen: " + vetoes.get(i) + ".");
		} else {
			setErrorMessage(null);
		}
		if (getButton(IDialogConstants.OK_ID) != null)
			getButton(IDialogConstants.OK_ID).setEnabled(selectedValid() >= 0);
	}

	@Override
	protected void okPressed() {
		selected = selectedValid();
		if (selected < 0)
			return;
		super.okPressed();
	}

	/** @return the index (in the {@code labels} list) of the chosen destination, -1 if none */
	public int getSelectedIndex() {
		return selected;
	}
}
