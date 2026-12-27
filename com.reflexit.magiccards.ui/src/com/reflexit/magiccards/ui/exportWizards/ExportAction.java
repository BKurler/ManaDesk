/**
 * $QNXLicenseC$
 *
 * Created by: Elena Laskavaia
 * Created on: 13-Feb-07
 * Last modified by: $Author: elaskavaia $
 */

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - the export no longer takes the columns of the list
 */

package com.reflexit.magiccards.ui.exportWizards;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.window.Window;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.internal.IWorkbenchGraphicConstants;
import org.eclipse.ui.internal.WorkbenchImages;


/**
 * Action to create Export Wizard from buttons and menus
 */
public class ExportAction extends Action implements ISelectionChangedListener {
	public final static String ID = ExportAction.class.getName();
	private IStructuredSelection selection;

	public ExportAction(IStructuredSelection selection) {
		this();
		selectionChanged(selection);
	}

	@SuppressWarnings("restriction") // internal workbench API, no public equivalent
	public ExportAction() {
		super("Export...");
		setId(ID);
		setToolTipText("Export data to a file");
		setImageDescriptor(WorkbenchImages
				.getImageDescriptor(IWorkbenchGraphicConstants.IMG_ETOOL_EXPORT_WIZ));
	}

	@Override
	public void run() {
		IStructuredSelection selection = getStructuredSelection();
		if (!canExport(selection))
			return;
		runOpenWizard(selection);
	}

	public IStructuredSelection getStructuredSelection() {
		return selection;
	}

	private boolean canExport(final IStructuredSelection selection) {
		return true;
	}

	private boolean runOpenWizard(final IStructuredSelection selection) {
		DeckExportWizard wizard = new DeckExportWizard();
		wizard.init(PlatformUI.getWorkbench(), selection);
		WizardDialog dialog = new WizardDialog(PlatformUI.getWorkbench().getActiveWorkbenchWindow()
				.getShell(), wizard);
		dialog.create();
		dialog.getShell().setText(wizard.getWindowTitle());
		int result = dialog.open();
		// opening the generated file(s) is handled by the wizard page itself,
		// gated by its "Automatically open the generated file(s)" checkbox
		return result == Window.OK;
	}

	public void dispose() {
		// nothing to do
	}

	public void selectionChanged(IStructuredSelection selection) {
		this.selection = selection;
	}

	@Override
	public void selectionChanged(SelectionChangedEvent event) {
		if (event.getSelection() instanceof IStructuredSelection) {
			selectionChanged((IStructuredSelection) event.getSelection());
		}
	}
}
