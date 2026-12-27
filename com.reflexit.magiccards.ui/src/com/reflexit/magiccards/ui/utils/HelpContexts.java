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
package com.reflexit.magiccards.ui.utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import org.eclipse.jface.dialogs.IDialogPage;
import org.eclipse.swt.widgets.Control;
import org.eclipse.ui.PlatformUI;

import com.reflexit.magiccards.ui.MagicUIActivator;

/**
 * What F1 opens in the dialogs, wizards and preference pages. The table is {@code help-contexts.properties}: a window's
 * class name and its context of the help plug-in's {@code contexts.xml}. A class without a line of its own uses the one
 * of its superclass. Dialogs call {@link #attach} on their shell; wizard and preference pages call {@link #attachPage}
 * when shown, and {@link #show} from {@code performHelp()}, where JFace sends their F1.
 */
public final class HelpContexts {
	private static final Properties TABLE = load();

	private HelpContexts() {
	}

	private static Properties load() {
		Properties table = new Properties();
		try (InputStream in = HelpContexts.class.getResourceAsStream("help-contexts.properties")) {
			if (in != null)
				table.load(in);
		} catch (IOException e) {
			MagicUIActivator.log(e);
		}
		return table;
	}

	/** The help context id of that kind of window, or {@code null} when it has none. */
	public static String contextFor(Class<?> window) {
		for (Class<?> c = window; c != null; c = c.getSuperclass()) {
			String context = TABLE.getProperty(c.getSimpleName());
			if (context != null)
				return MagicUIActivator.helpId(context);
		}
		return null;
	}

	/** Makes F1 on {@code control}, or on anything inside it, open the help of {@code window}. */
	public static void attach(Control control, Object window) {
		String context = contextFor(window.getClass());
		// the workspace chooser opens before the workbench exists, and with it the help system: no F1 there then
		if (context != null && PlatformUI.isWorkbenchRunning())
			PlatformUI.getWorkbench().getHelpSystem().setHelp(control, context);
	}

	/**
	 * For a preference or wizard page that is shown: gives its controls, and the window around them, the page's help
	 * context. The help panel follows the focus and looks the context up on the controls; {@code performHelp()} alone
	 * left it on "Click on any workbench part".
	 */
	public static void attachPage(IDialogPage page) {
		Control control = page.getControl();
		if (control == null)
			return;
		attach(control, page);
		attach(control.getShell(), page);
	}

	/** Opens the help of {@code page} now. */
	public static void show(Object page) {
		String context = contextFor(page.getClass());
		if (context != null)
			PlatformUI.getWorkbench().getHelpSystem().displayHelp(context);
	}
}
