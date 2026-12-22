/*
 * Contributors:
 *     Rémi Dutil (2026) - confirm before a copy turns virtual cards into
 *                         owned ones (OwnershipConfirmation)
 *     Rémi Dutil (2026) - Insert on an owned card (My Cards) adds one more copy, with the same finish,
 *                         condition, comment, special tags... (count 1), instead of trying to copy the
 *                         owned card (which the ownership rules refuse)
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 */
package com.reflexit.magiccards.ui.commands;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.handlers.HandlerUtil;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicException;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.ui.dialogs.OwnershipConfirmation;

/**
 * Our sample handler extends AbstractHandler, an IHandler base class.
 *
 * @see org.eclipse.core.commands.IHandler
 * @see org.eclipse.core.commands.AbstractHandler
 */
public class AddToLibraryHandler extends AbstractHandler {
	/**
	 * The constructor.
	 */
	public AddToLibraryHandler() {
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
		CardCollection defaultLib = dm.getModelRoot().getDefaultLib();
		if (!OwnershipConfirmation.confirmCopy(window.getShell(), iss.toList(), defaultLib.getStore()))
			return null;
		try {
			dm.copyCards(cardsToAdd(DataManager.expandGroups(iss.toList())), defaultLib.getStore());
		} catch (MagicException e) {
			MessageDialog.openError(window.getShell(), "Error", e.getMessage());
		}
		return null;
	}

	/**
	 * "Add" is not "copy": an owned copy selected in My Cards cannot be copied into the
	 * Main collection (it would be counted twice), so it stands for one more card like it:
	 * same printing and same finish, condition, comment, special tags... but a single copy.
	 * Database cards and virtual copies are left as they are.
	 */
	static List<IMagicCard> cardsToAdd(Collection<? extends IMagicCard> cards) {
		List<IMagicCard> out = new ArrayList<>(cards.size());
		for (IMagicCard card : cards) {
			if (card instanceof MagicCardPhysical && ((MagicCardPhysical) card).isOwn())
				out.add(anotherCopy((MagicCardPhysical) card));
			else
				out.add(card);
		}
		return out;
	}

	/** A one-copy, not-yet-owned twin of {@code owned}; the destination decides its ownership. */
	private static MagicCardPhysical anotherCopy(MagicCardPhysical owned) {
		MagicCardPhysical twin = new MagicCardPhysical(owned, owned.getLocation());
		twin.setCount(1);
		twin.setOwn(false);
		twin.setDate(new java.util.Date());
		return twin;
	}
}
