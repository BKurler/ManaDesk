/*
 * Contributors:
 *     Rémi Dutil (2026) - confirm before a copy turns virtual cards into
 *                         owned ones (OwnershipConfirmation)
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 */
package com.reflexit.magiccards.ui.commands;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.handlers.HandlerUtil;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.ui.dialogs.OwnershipConfirmation;

/**
 * Our sample handler extends AbstractHandler, an IHandler base class.
 *
 * @see org.eclipse.core.commands.IHandler
 * @see org.eclipse.core.commands.AbstractHandler
 */
public class AddToActiveDeckHandler extends AbstractHandler {
	/**
	 * The constructor.
	 */
	public AddToActiveDeckHandler() {
	}

	/**
	 * the command has been executed, so extract extract the needed information from the application
	 * context.
	 */
	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		IWorkbenchWindow window = HandlerUtil.getActiveWorkbenchWindowChecked(event);
		ISelection selection = window.getSelectionService().getSelection();
		if (selection.isEmpty() || !(selection instanceof IStructuredSelection)) {
			return null;
		}
		IStructuredSelection iss = (IStructuredSelection) selection;
		DataManager dm = DataManager.getInstance();
		ICardStore<IMagicCard> activeDeckHandler = DataManager.getCardHandler().getActiveStore();
		if (activeDeckHandler != null) {
			try {
				if (OwnershipConfirmation.confirmCopy(window.getShell(), iss.toList(), activeDeckHandler))
					dm.copyCards(DataManager.expandGroups(iss.toList()), activeDeckHandler);
			} catch (Exception e) {
				MessageDialog.openError(window.getShell(), "Error", e.getLocalizedMessage());
			}
		} else {
			MessageDialog.openError(window.getShell(), "Error",
					"No active deck, select an active deck by opening it");
		}
		return null;
	}
}
