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
package com.manadesk.mcp.ui;

import java.io.File;

import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import com.manadesk.mcp.McpConfig;
import com.manadesk.mcp.McpHttpServer;
import com.manadesk.mcp.McpService;

/**
 * What an AI app needs to reach the server of this workspace: each value for the apps that have a form, and the
 * whole text for those that read a configuration file. The secret key is hidden until asked for; copying always
 * gives the real one.
 */
class McpSettingsDialog extends Dialog {
	static final String HIDDEN = "********";

	private final String name;
	private final String url;
	private final String token;
	private final String file;
	private Text key;
	private Text fileText;

	McpSettingsDialog(Shell shell, File workspace, McpConfig config) {
		super(shell);
		name = McpService.serverName(workspace);
		url = "http://127.0.0.1:" + config.port + McpHttpServer.PATH;
		token = config.token;
		file = McpService.otherAppsSettings(workspace, config);
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText("Settings for other AI apps");
	}

	@Override
	protected boolean isResizable() {
		return true;
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		Composite grid = new Composite(area, SWT.NONE);
		grid.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		GridLayout layout = new GridLayout(3, false);
		layout.marginWidth = 0;
		layout.marginHeight = 0;
		grid.setLayout(layout);

		note(grid, "If your app has a form, copy these values into it:");
		row(grid, "Name", name, name);
		row(grid, "Type", "Streamable HTTP", null);
		row(grid, "URL", url, url);
		row(grid, "Header name", "Authorization", "Authorization");
		key = row(grid, "Header value", "", "Bearer " + token);

		note(grid, "If your app reads a configuration file, use this text. It is written as GitHub Copilot reads"
				+ " it; other apps may name some settings differently.");
		fileText = new Text(grid, SWT.MULTI | SWT.BORDER | SWT.READ_ONLY | SWT.H_SCROLL | SWT.V_SCROLL);
		GridData data = new GridData(SWT.FILL, SWT.FILL, true, true, 2, 1);
		data.heightHint = convertHeightInCharsToPixels(12);
		fileText.setLayoutData(data);
		copyButton(grid, file).setLayoutData(new GridData(SWT.FILL, SWT.TOP, false, false));

		Button show = new Button(grid, SWT.CHECK);
		show.setText("Show the key");
		show.setLayoutData(new GridData(SWT.BEGINNING, SWT.CENTER, false, false, 3, 1));
		show.addListener(SWT.Selection, e -> showKey(show.getSelection()));
		note(grid, "The key gives access to this workspace: do not share it.");
		showKey(false);
		return area;
	}

	private void showKey(boolean show) {
		key.setText(masked("Bearer " + token, token, show));
		fileText.setText(masked(file, token, show));
	}

	/** The text as shown: without the secret key unless asked for. */
	static String masked(String text, String token, boolean show) {
		return show || token == null || token.isEmpty() ? text : text.replace(token, HIDDEN);
	}

	private void note(Composite grid, String value) {
		Label label = new Label(grid, SWT.WRAP);
		label.setText(value);
		GridData data = new GridData(SWT.FILL, SWT.TOP, true, false, 3, 1);
		data.widthHint = convertWidthInCharsToPixels(70);
		label.setLayoutData(data);
	}

	/** A label, a value that can be selected, and a button that copies it when there is something to copy. */
	private Text row(Composite grid, String label, String value, String copied) {
		new Label(grid, SWT.NONE).setText(label);
		Text text = new Text(grid, SWT.BORDER | SWT.READ_ONLY);
		text.setText(value);
		GridData data = new GridData(SWT.FILL, SWT.CENTER, true, false);
		data.widthHint = convertWidthInCharsToPixels(50);
		text.setLayoutData(data);
		if (copied == null)
			new Label(grid, SWT.NONE);
		else
			copyButton(grid, copied);
		return text;
	}

	private Button copyButton(Composite grid, String value) {
		Button button = new Button(grid, SWT.PUSH);
		button.setText("Copy");
		button.addListener(SWT.Selection, e -> {
			Clipboard clipboard = new Clipboard(button.getDisplay());
			try {
				clipboard.setContents(new Object[] { value }, new Transfer[] { TextTransfer.getInstance() });
			} finally {
				clipboard.dispose();
			}
		});
		return button;
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, IDialogConstants.OK_ID, IDialogConstants.CLOSE_LABEL, true);
	}
}
