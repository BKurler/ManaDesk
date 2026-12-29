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
import java.io.IOException;

import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import com.reflexit.magiccards.core.FileUtils;
import com.manadesk.mcp.McpConfig;
import com.manadesk.mcp.McpExtension;
import com.manadesk.mcp.McpService;
import com.reflexit.magiccards.ui.utils.HelpContexts;

/** Turns the MCP server of this workspace on and off, and gives what an AI app needs to reach it. */
public class McpPreferencePage extends PreferencePage implements IWorkbenchPreferencePage {
	private Button enabled;
	private Label status;
	private Button newPort;
	private Button createExtension;
	private Button copySettings;

	@Override
	public void init(IWorkbench workbench) {
		noDefaultButton();
	}

	@Override
	protected Control createContents(Composite parent) {
		Composite area = new Composite(parent, SWT.NONE);
		area.setLayout(new GridLayout());
		text(area, "Lets an AI app on this computer read your decks so that you can ask it about them. It can only read: it changes nothing. What it reads is sent to the AI service that app"
				+ " uses. ManaDesk must be running while you chat.");
		enabled = new Button(area, SWT.CHECK);
		enabled.setText("Enable the MCP server for this workspace");
		enabled.setSelection(McpConfig.load(FileUtils.getWorkspace()).enabled);
		status = text(area, "");
		newPort = button(area, "Use another port", this::changePort);
		createExtension = button(area, "Create Claude extension...", this::createExtension);
		copySettings = button(area, "Copy settings for other AI apps", this::copySettings);
		refresh();
		return area;
	}

	private static Label text(Composite parent, String value) {
		Label label = new Label(parent, SWT.WRAP);
		label.setText(value);
		GridData data = new GridData(SWT.FILL, SWT.TOP, true, false);
		data.widthHint = convertWidth(label);
		label.setLayoutData(data);
		return label;
	}

	/** About 70 characters of the label's font, so that wrapping does not depend on the platform. */
	private static int convertWidth(Label label) {
		org.eclipse.swt.graphics.GC gc = new org.eclipse.swt.graphics.GC(label);
		try {
			return (int) (gc.getFontMetrics().getAverageCharacterWidth() * 70);
		} finally {
			gc.dispose();
		}
	}

	private static Button button(Composite parent, String value, Runnable action) {
		Button button = new Button(parent, SWT.PUSH);
		button.setText(value);
		button.addListener(SWT.Selection, e -> action.run());
		return button;
	}

	private void refresh() {
		boolean running = McpService.isRunning();
		McpConfig config = McpConfig.load(FileUtils.getWorkspace());
		String problem = McpService.getProblem();
		if (running)
			status.setText("Running on port " + config.port + " as \""
					+ McpService.serverName(FileUtils.getWorkspace()) + "\".");
		else
			status.setText(problem != null ? problem : "Not running.");
		newPort.setEnabled(config.enabled);
		createExtension.setEnabled(running);
		copySettings.setEnabled(running);
		status.getParent().layout();
	}

	private boolean save(McpConfig config) {
		File workspace = FileUtils.getWorkspace();
		try {
			config.save(workspace);
		} catch (IOException e) {
			MessageDialog.openError(getShell(), "AI assistant", "Cannot save the settings: " + e.getMessage());
			return false;
		}
		McpUi.apply();
		refresh();
		return true;
	}

	@Override
	public boolean performOk() {
		if (enabled == null)
			return true;
		McpConfig config = McpConfig.load(FileUtils.getWorkspace());
		if (config.enabled == enabled.getSelection())
			return true;
		config.enabled = enabled.getSelection();
		return save(config);
	}

	private void changePort() {
		McpConfig config = McpConfig.load(FileUtils.getWorkspace());
		try {
			config.port = McpConfig.freePort();
		} catch (IOException e) {
			MessageDialog.openError(getShell(), "AI assistant", "No free port: " + e.getMessage());
			return;
		}
		save(config);
	}

	private void createExtension() {
		File workspace = FileUtils.getWorkspace();
		FileDialog dialog = new FileDialog(getShell(), SWT.SAVE);
		dialog.setText("Create Claude extension");
		dialog.setFileName(McpService.serverName(workspace) + McpExtension.SUFFIX);
		dialog.setFilterExtensions(new String[] { "*" + McpExtension.SUFFIX });
		dialog.setOverwrite(true);
		String chosen = dialog.open();
		if (chosen == null)
			return;
		if (!chosen.endsWith(McpExtension.SUFFIX))
			chosen += McpExtension.SUFFIX;
		try {
			McpService.createExtension(workspace, new File(chosen));
		} catch (IOException e) {
			MessageDialog.openError(getShell(), "AI assistant", "Cannot create the extension: " + e.getMessage());
			return;
		}
		MessageDialog.openInformation(getShell(), "Claude extension created", "Saved as " + chosen + "\n\n"
				+ "In the Claude app, open Settings > Desktop app > Extensions > Manage > Advanced settings >"
				+ " Install Extension... and choose this file.\n\n"
				+ "Claude then warns that the extension gets access to everything on your computer: it says so for an"
				+ " extension you install from a file, which runs as a program on your computer. The one ManaDesk"
				+ " makes only reads the server settings of this workspace and talks to ManaDesk. Through it, the AI"
				+ " can only ask for your decks and their cards. The Claude app may"
				+ " have its own access to files, which ManaDesk does not control.");
	}

	private void copySettings() {
		File workspace = FileUtils.getWorkspace();
		String settings = McpService.otherAppsSettings(workspace, McpConfig.load(workspace));
		Clipboard clipboard = new Clipboard(getShell().getDisplay());
		try {
			clipboard.setContents(new Object[] { settings }, new Transfer[] { TextTransfer.getInstance() });
		} finally {
			clipboard.dispose();
		}
		MessageDialog.openInformation(getShell(), "Settings copied",
				"Paste them into the MCP configuration file of your AI app.\n\n"
						+ "They hold the secret key of this workspace: do not share them.");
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
