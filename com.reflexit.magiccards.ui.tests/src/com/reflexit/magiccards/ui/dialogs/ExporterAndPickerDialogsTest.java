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
package com.reflexit.magiccards.ui.dialogs;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;

import com.reflexit.magiccards.core.exports.CustomExportDelegate;
import com.reflexit.magiccards.core.exports.ExporterSettings;
import com.reflexit.magiccards.core.exports.ImportExportFactory;
import com.reflexit.magiccards.core.exports.ReportType;
import com.reflexit.magiccards.core.model.abs.ICardField;

import junit.framework.TestCase;

/** The Exporter dialog of a hardcoded format and the two field pickers. Needs the workbench (JUnit Plug-in Test). */
public class ExporterAndPickerDialogsTest extends TestCase {
	private Shell parent;
	private Dialog dialog;

	@Override
	protected void setUp() {
		parent = new Shell();
	}

	@Override
	protected void tearDown() {
		if (dialog != null)
			dialog.close();
		parent.dispose();
	}

	private Shell open(Dialog d) {
		dialog = d;
		d.setBlockOnOpen(false);
		d.open();
		return d.getShell();
	}

	private static List<Control> all(Composite composite) {
		List<Control> found = new ArrayList<>();
		for (Control child : composite.getChildren()) {
			found.add(child);
			if (child instanceof Composite)
				found.addAll(all((Composite) child));
		}
		return found;
	}

	private static TableItem[] itemsOf(Shell shell) {
		for (Control control : all(shell))
			if (control instanceof Table)
				return ((Table) control).getItems();
		fail("no list of fields");
		return null;
	}

	private static List<String> buttons(Shell shell) {
		List<String> texts = new ArrayList<>();
		for (Control control : all(shell))
			if (control instanceof Button && (control.getStyle() & SWT.PUSH) != 0)
				texts.add(((Button) control).getText());
		return texts;
	}

	public void testFieldPickerHasATitleAndShowsTheTypes() {
		PreferenceStore store = new PreferenceStore();
		store.setValue(CustomExportDelegate.ROW_FIELDS, "COUNT,NAME");
		Shell shell = open(new MagicFieldSelectorDialog(parent, store));
		assertEquals("Choose Fields", shell.getText());
		for (TableItem item : itemsOf(shell)) {
			ICardField field = (ICardField) item.getData();
			assertEquals(field.getLabel() + " (" + ExporterSettings.fieldType(field) + ")", item.getText());
		}
	}

	public void testGroupPickerHasATitleAndNoTypes() {
		Shell shell = open(new MagicGroupsSelectoryDialog(parent, null));
		assertEquals("Choose Groups", shell.getText());
		for (TableItem item : itemsOf(shell))
			assertEquals(((ICardField) item.getData()).getLabel(), item.getText());
	}

	public void testAHardcodedFormatCanOnlyBeLookedAt() {
		ReportType builtIn = null;
		for (ReportType type : ImportExportFactory.getListExportTypes())
			if (!type.isCustom() && builtIn == null)
				builtIn = type;
		Shell shell = open(new EditExporterDialog(parent, builtIn));
		assertEquals("Configure Exporter", shell.getText());
		List<String> texts = buttons(shell);
		assertFalse("no OK: " + texts, texts.contains("OK"));
		assertTrue("Cancel: " + texts, texts.contains("Cancel"));
		assertFalse("no Preview button: " + texts, texts.contains("Preview"));
	}
}
