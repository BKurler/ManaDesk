/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - no columns are passed to the wizard: the exporter decides them
 *******************************************************************************/
package com.reflexit.magiccards.ui.exportWizards;

import java.io.File;

import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.wizard.Wizard;
import org.eclipse.ui.IExportWizard;
import org.eclipse.ui.IWorkbench;

public class DeckExportWizard extends Wizard implements IExportWizard {
	private DeckExportPage mainPage;

	public DeckExportWizard() {
	}

	@Override
	public void addPages() {
		addPage(mainPage);
	}

	@Override
	public boolean performFinish() {
		mainPage.saveWidgetValues();
		boolean save = mainPage.saveFile();
		if (save)
			return true;
		return false;
	}

	public File getFile() {
		final String fileName = mainPage.getFileName();
		return new File(fileName);
	}

	@Override
	public void init(IWorkbench workbench, IStructuredSelection selection) {
		setWindowTitle("Export"); // NON-NLS-1
		setNeedsProgressMonitor(true);
		setForcePreviousAndNextButtons(true);
		mainPage = new DeckExportPage("Export", selection);
	}
}
