/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the format of a deck in parentheses after its name
 *     Rémi Dutil (2026) - F1 opens the help of this window
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.analyzers;

import java.util.List;

import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;

import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.ui.utils.HelpContexts;

/**
 * The New Game dialog of the Draw tab: a game alone, or against another deck (any deck, open or not), and how the two
 * tables are put on the screen.
 */
final class NewGameDialog extends Dialog {
	private final String message;
	private final List<CardCollection> decks;
	private final CardCollection preselected;
	private final DrawTableLayout.Arrangement initialArrangement;
	private Button solo;
	private Button against;
	private Table list;
	private Combo layout;
	/** the deck chosen to play against, or null for a game alone (valid once the dialog is closed with OK) */
	CardCollection opponent;
	DrawTableLayout.Arrangement arrangement;

	NewGameDialog(Shell parent, String message, List<CardCollection> decks, CardCollection preselected,
			DrawTableLayout.Arrangement arrangement) {
		super(parent);
		this.message = message;
		this.decks = decks;
		this.preselected = preselected;
		this.initialArrangement = arrangement;
		this.arrangement = arrangement;
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		HelpContexts.attach(shell, this);
		shell.setText("New Game");
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		Label text = new Label(area, SWT.WRAP);
		text.setText(message);
		GridData td = new GridData(SWT.FILL, SWT.TOP, true, false);
		td.widthHint = convertHorizontalDLUsToPixels(260);
		text.setLayoutData(td);
		solo = new Button(area, SWT.RADIO);
		solo.setText("Play alone");
		against = new Button(area, SWT.RADIO);
		against.setText("Play against another deck (its counters, tokens and markers are shared)");
		against.setEnabled(!decks.isEmpty());
		list = new Table(area, SWT.BORDER | SWT.SINGLE | SWT.V_SCROLL);
		GridData ld = new GridData(SWT.FILL, SWT.FILL, true, true);
		ld.horizontalIndent = 20;
		ld.heightHint = list.getItemHeight() * 8;
		list.setLayoutData(ld);
		for (CardCollection deck : decks) {
			TableItem item = new TableItem(list, SWT.NONE);
			item.setText(deckLabel(deck.getName(), deck.getDefaultFormat()));
			item.setData(deck);
		}
		Composite row = new Composite(area, SWT.NONE);
		GridLayout rl = new GridLayout(2, false);
		rl.marginWidth = 0;
		rl.marginLeft = 20;
		row.setLayout(rl);
		new Label(row, SWT.NONE).setText("Tables:");
		layout = new Combo(row, SWT.READ_ONLY);
		layout.setItems(DrawTableLayout.Arrangement.labels());
		layout.select(initialArrangement.ordinal());
		boolean vs = preselected != null && decks.contains(preselected);
		solo.setSelection(!vs);
		against.setSelection(vs);
		if (vs)
			list.setSelection(decks.indexOf(preselected));
		else if (!decks.isEmpty())
			list.setSelection(0);
		against.addListener(SWT.Selection, e -> syncEnabled());
		solo.addListener(SWT.Selection, e -> syncEnabled());
		syncEnabled();
		return area;
	}

	/** "Name (Format)": the deck name followed by its format, when it has one. */
	static String deckLabel(String name, String format) {
		return format == null || format.trim().isEmpty() ? name : name + " (" + format.trim() + ")";
	}

	private void syncEnabled() {
		boolean vs = against.getSelection();
		list.setEnabled(vs);
		layout.setEnabled(vs);
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, IDialogConstants.OK_ID, "Start", true);
		createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, false);
	}

	@Override
	protected void okPressed() {
		opponent = null;
		if (against.getSelection() && list.getSelectionCount() == 1)
			opponent = (CardCollection) list.getSelection()[0].getData();
		arrangement = DrawTableLayout.Arrangement.values()[Math.max(0, layout.getSelectionIndex())];
		super.okPressed();
	}
}
