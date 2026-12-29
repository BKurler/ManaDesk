/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *******************************************************************************/
/*
 * Contributors:
 *     Rémi Dutil (2026) - Disband moves only the owned cards to the main
 *                         collection (a virtual card cannot be moved into a
 *                         non-virtual list); virtual cards are deleted.
 *                         The confirmation names the right kind ("collection"
 *                         / "deck") and its typos are fixed.
 *     Rémi Dutil (2026) - a collection holding a protected deck's cards cannot be deleted
 */
package com.reflexit.magiccards.ui.commands;

import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.handlers.HandlerUtil;

import com.reflexit.magiccards.core.model.nav.ProtectedCopies;
import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.nav.CardOrganizer;
import com.reflexit.magiccards.core.model.nav.ModelRoot;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.xml.SingleFileCardStorage;

public class DeleteHandler extends AbstractHandler {
	/*
	 * (non-Javadoc)
	 *
	 * @see org.eclipse.core.commands.IHandler#execute(org.eclipse.core.commands. ExecutionEvent)
	 */
	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		IWorkbenchWindow window = HandlerUtil.getActiveWorkbenchWindowChecked(event);
		ISelection selection = window.getSelectionService().getSelection();
		if (selection.isEmpty() || !(selection instanceof IStructuredSelection)) {
			return null;
		}
		IStructuredSelection iss = (IStructuredSelection) selection;
		remove(iss);
		return null;
	}

	public static void remove(IStructuredSelection sel) {
		if (sel.isEmpty())
			return;
		ArrayList<CardElement> toBeRemoved = new ArrayList<>();
		for (Iterator<?> iterator = sel.iterator(); iterator.hasNext();) {
			CardElement el = (CardElement) iterator.next();
			if (isApplicable(el))
				toBeRemoved.add(el);
		}
		if (toBeRemoved.size() == 0)
			return;
		int sum = 0;
		for (Iterator<?> iterator = toBeRemoved.iterator(); iterator.hasNext();) {
			CardElement el = (CardElement) iterator.next();
			sum += getOwnCount(el);
			// if we delete a deck we also delete its sideboard and accessories list
			// (not true the other way round)
			if (!el.getLocation().isSideboard() && !el.getLocation().isExtra())
				for (CardElement rel : el.getRelatedElements())
					sum += getOwnCount(rel);
		}
		if (toBeRemoved.size() == 1) {
			CardElement el = toBeRemoved.get(0);
			if (sum > 0) {
				String kind = isDeck(el) ? "deck" : "collection";
				MessageDialog dialog = new MessageDialog(getShell(), "Removal Confirmation", null, "Deleting "
						+ el.getName() + " will also PERMANENTLY delete " + sum + " owned cards from this " + kind
						+ ". You can choose to disband this " + kind
						+ " instead, which will move its owned cards to the main collection (then the " + kind
						+ " will be removed).", MessageDialog.WARNING,
						new String[] { "Disband", "Delete", "Cancel" }, 0);
				int result = dialog.open();
				performOperation(toBeRemoved, result);
			} else {
				if (!MessageDialog.openQuestion(getShell(), "Removal Confirmation",
						"Are you sure you want to delete " + el.getName() + "?")) {
					return;
				}
				performOperation(toBeRemoved, 1); // remove
			}
		} else {
			if (sum == 0) {
				if (!MessageDialog.openQuestion(getShell(), "Removal Confirmation",
						"Are you sure you want to delete these " + toBeRemoved.size() + " elements?")) {
					return;
				}
				performOperation(toBeRemoved, 1);
			} else {
				MessageDialog dialog = new MessageDialog(getShell(), "Removal Confirmation", null,
						"You are about to delete " + toBeRemoved.size() + " decks / collections. "
								+ "This will also PERMANENTLY delete " + sum + " owned cards from them. "
								+ "You can choose to disband them instead, which will move their owned cards to the main collection"
								+ " (then they will be removed).",
						MessageDialog.WARNING, new String[] { "Disband", "Delete", "Cancel" }, 0);
				int result = dialog.open();
				performOperation(toBeRemoved, result);
			}
		}
	}

	private static void performOperation(ArrayList<CardElement> toBeRemoved, int result) {
		if (toBeRemoved.isEmpty())
			return;

		SingleFileCardStorage storage = null;
		CardElement first = toBeRemoved.get(0);
		File file = first.getFile();
		Location loc = first.getLocation();

		// On reconstruit le storage temporairement pour bloquer l'auto-save
		if (file != null && loc != null)
			storage = new SingleFileCardStorage(file, loc, false); // false = ne pas charger

		if (storage != null)
			storage.beginSuppressSave();

		try {
			if (result == 0) { // disband
				for (CardElement el : toBeRemoved) {
					disbandle(el);
					if (!el.getLocation().isSideboard() && !el.getLocation().isExtra())
						for (CardElement rel : el.getRelatedElements())
							disbandle(rel);
				}
			} else if (result == 1 && !refuseProtected(toBeRemoved)) { // remove
				for (CardElement el : toBeRemoved) {
					remove(el);
					if (!el.getLocation().isSideboard() && !el.getLocation().isExtra())
						for (CardElement rel : el.getRelatedElements())
							remove(rel);
				}
			}
		} finally {
			if (storage != null)
				storage.endSuppressSave();
		}
	}

	/** Deleting a collection must not delete the copies a protected deck needs. */
	private static boolean refuseProtected(List<CardElement> toBeRemoved) {
		List<IMagicCard> lost = new ArrayList<>();
		for (CardElement el : toBeRemoved)
			if (el instanceof CardCollection && !isDeck(el)) {
				((CardCollection) el).open();
				for (IMagicCard card : ((CardCollection) el).getStore())
					lost.add(card);
			}
		String veto = ProtectedCopies.removeVeto(lost);
		if (veto != null)
			MessageDialog.openInformation(getShell(), "Cannot Remove", veto);
		return veto != null;
	}

	private static boolean isDeck(CardElement el) {
		return el instanceof CardCollection && ((CardCollection) el).isDeck();
	}

	private static int getOwnCount(CardElement el) {
		int ownCount = 0;
		if (el instanceof CardCollection) {
			((CardCollection) el).open();
			ICardStore<IMagicCard> store = ((CardCollection) el).getStore();
			for (IMagicCard card : store) {
				if (card instanceof MagicCardPhysical) {
					ownCount += ((MagicCardPhysical) card).getOwnCount();
				}
			}
		}
		return ownCount;
	}

	private static void disbandle(CardElement el) {
		if (el instanceof CardCollection) {
			ModelRoot root = getModelRoot();
			if (el != root.getDefaultLib()) {
				ICardStore<IMagicCard> store = ((CardCollection) el).getStore();
				ArrayList<IMagicCard> cards = new ArrayList<>(store.size());
				// only owned cards go to the main collection - a virtual card cannot
				// be moved into a non-virtual list (OwnershipRules), it is deleted
				// with its deck / collection
				for (IMagicCard card : store) {
					if (card instanceof MagicCardPhysical && ((MagicCardPhysical) card).isOwn())
						cards.add(card);
				}
				if (!cards.isEmpty())
					DataManager.getInstance().moveCards(cards, root.getDefaultLib().getStore());
			}
		}
		remove(el);
	}

	protected static ModelRoot getModelRoot() {
		return DataManager.getInstance().getModelRoot();
	}

	public static void remove(CardElement f) {
		if (f != null && isApplicable(f))
			f.remove();
	}

	protected static boolean isApplicable(CardElement f) {
		ModelRoot root = getModelRoot();
		if (f == root.getDefaultLib()) {
			info("'" + f + "' is a special collection which cannot be renamed or moved. "
					+ "Move the cards from it using multi-select if you need to.");
			return false;
		}
		if (f instanceof CardOrganizer) {
			if (f == root.getDeckContainer() || f == root.getCollectionsContainer()) {
				info("This is special container which cannot be removed");
				return false;
			}
			if (((CardOrganizer) f).hasChildren()) {
				info("Cannot remove container - not empty. Remove all children elements first");
				return false;
			}
		}
		if (f.getParent() == root) {
			return false;
		}
		return true;
	}

	public static void info(final String msg) {
		PlatformUI.getWorkbench().getDisplay().syncExec(new Runnable() {
			@Override
			public void run() {
				MessageDialog.openInformation(getShell(), "Cannot Remove", msg);
			}
		});
	}

	protected static Shell getShell() {
		Shell shell = null;
		try {
			shell = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell();
		} catch (Exception e) {
			shell = new Shell();
		}
		return shell;
	}
}
