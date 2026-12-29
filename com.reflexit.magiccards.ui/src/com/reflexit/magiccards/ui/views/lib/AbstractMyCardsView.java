/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - Shift+Delete is its own command (deleteNoConfirm, "Delete Without Confirmation")
 *    Alena Laskavaia - initial API and implementation
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed DataManager.add/remove/moveCards (generic collection and store parameters)
 *     Rémi Dutil (2026) - typed generics and removed unused code to fix compilation warnings
 *     Rémi Dutil (2026) - removed the disabled Buy cards menu entry
 *******************************************************************************/

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - keyboard commands: Ctrl+T M / C / S / P and Alt+Enter
 *                         (chooseDestination(), CMD_* ids)
 *     Rémi Dutil (2026) - dropped the per-set "Update cards of selected set(s)"
 *                         action and its UpdateMultipleSetsJob
 *     Rémi Dutil (2026) - allowsMultipleFinishesPerRow() hook, threaded into
 *                         the MyCardsFilterDialog it builds: false by default
 *                         (a My Cards row is a single owned copy with one
 *                         Finish); CollectorView overrides it to true
 *     Rémi Dutil (2026) - removeSelected(): now asks for confirmation before
 *                         deleting the selection, regardless of how many
 *                         cards are selected - Shift+Delete skips it,
 *                         matching Delete's own previous unconfirmed-by-
 *                         default behavior for users who explicitly opt
 *                         into the fast path. The Shift check itself lives
 *                         in DeleteCardAction#isShiftHeld() - see that
 *                         class' own header. dispose() now also disposes
 *                         the delete action, releasing the Display-level
 *                         key filter isShiftHeld() relies on
 *     Rémi Dutil (2026) - getCardFilterDialog(): wires setOnApply() so the
 *                         filter dialog's OK/Apply actually refresh this
 *                         view - see CardFilterDialog#performApply()'s own
 *                         comment
 *     Rémi Dutil (2026) - splitMoveToDeck: debug probe (traceState) of the
 *                         list's selection / scroll before and after the
 *                         Split dialog, behind DEBUG (off).
 *     Rémi Dutil (2026) - changeSelectedOwnerShip() skips cards whose list
 *                         does not allow that ownership (OwnershipRules); Copy to greys a
 *                         non-virtual destination when owned cards are selected;
 *                         Move / Split & move / Copy to confirm before virtual
 *                         cards become Own (OwnershipConfirmation)
 *     Rémi Dutil (2026) - Delete is refused in an owned (non-virtual) deck
 *     Rémi Dutil (2026) - an owned (non-virtual) deck is greyed as a Copy to
 *                         destination, and as a Move to one for virtual cards
 *     Rémi Dutil (2026) - isCopyOnly() / copyMenuLabel() / fillCopyContextAction(): a view that copies but cannot edit (the Collector)
 *     Rémi Dutil (2026) - the export no longer takes the columns of the list
 *     Rémi Dutil (2026) - splitting off a protected deck's card to a deck is refused before the split
 *     Rémi Dutil (2026) - a protected deck's card cannot be deleted
 *     Rémi Dutil (2026) - nothing can be deleted from the Accessories tab
 */

package com.reflexit.magiccards.ui.views.lib;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;

import com.reflexit.magiccards.core.model.nav.ProtectedCopies;
import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicException;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.OwnershipRules;
import com.reflexit.magiccards.core.model.events.CardEvent;
import com.reflexit.magiccards.core.model.events.ICardEventListener;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.ui.views.analyzers.AccessoriesPage;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.actions.DeleteCardAction;
import com.reflexit.magiccards.ui.dialogs.CardFilterDialog;
import com.reflexit.magiccards.ui.dialogs.EditMagicCardPhysicalDialog;
import com.reflexit.magiccards.ui.dialogs.MyCardsFilterDialog;
import com.reflexit.magiccards.ui.dialogs.OwnershipConfirmation;
import com.reflexit.magiccards.ui.dialogs.SplitDialog;
import com.reflexit.magiccards.ui.exportWizards.ExportAction;
import com.reflexit.magiccards.ui.views.AbstractGroupPageCardsView;
import com.reflexit.magiccards.ui.views.AbstractMagicCardsListControl;
import com.reflexit.magiccards.ui.views.IViewPage;
import com.reflexit.magiccards.ui.views.ViewPageGroup;

public abstract class AbstractMyCardsView extends AbstractGroupPageCardsView implements ICardEventListener {
	private final DataManager DM = DataManager.getInstance();
	private DeleteCardAction delete;
	private Action deleteNoConfirm;
	/** Set while Shift+Delete runs removeSelected(): that removal skips its confirmation. */
	private boolean skipRemoveConfirmation;
	private Action split;
	private Action edit;
	private ExportAction export;
	private MenuManager moveToDeckMenu;
	private MenuManager splitMoveToDeckMenu;
	private MenuManager addToDeck;
	private IDeckAction copyToDeck;
	private LibraryEventListener eventListener = new LibraryEventListener();
	/** "Update cards of selected set(s)" - also used by the Collector view's slimmed-down menu. */

	/** Flip to {@code true} for a console trace of move / remove / next-selection. */
	private static final boolean DEBUG = false;

	private static void trace(String msg) {
		if (DEBUG)
			System.out.println("[myCards] " + msg);
	}

	@Override
	protected ViewPageGroup createPageGroup() {
		return new ViewPageGroup(this::preActivate, this::postActivate);
	}

	@Override
	protected void makeActions() {

		super.makeActions();
		ISharedImages sharedImages = PlatformUI.getWorkbench().getSharedImages();
		this.delete = new DeleteCardAction(this::removeSelected);
		this.delete.setImageDescriptor(sharedImages.getImageDescriptor(ISharedImages.IMG_TOOL_DELETE));
		this.deleteNoConfirm = new Action("Delete Without Confirmation") {
			@Override
			public void run() {
				skipRemoveConfirmation = true;
				try {
					removeSelected();
				} finally {
					skipRemoveConfirmation = false;
				}
			}
		};
		this.split = new Action("Split Pile...") {
			@Override
			public void run() {
				splitSelected();
			}
		};

		this.edit = new Action("Edit Card...") {

			@Override
			public void run() {
				editSelected();
			}

		};

		this.chooseMove = new Action("Choose...") {
			@Override
			public void run() {
				chooseDestination(DeckMenuKind.MOVE);
			}
		};
		this.chooseCopy = new Action("Choose...") {
			@Override
			public void run() {
				chooseDestination(DeckMenuKind.COPY);
			}
		};
		this.chooseSplitMove = new Action("Choose...") {
			@Override
			public void run() {
				chooseDestination(DeckMenuKind.SPLIT_MOVE);
			}
		};
		this.moveToDeckMenu = new MenuManager("Move to");
		this.moveToDeckMenu.setRemoveAllWhenShown(true);
		this.moveToDeckMenu.addMenuListener(new IMenuListener() {
			@Override
			public void menuAboutToShow(IMenuManager manager) {
				if (!vetoIfSourceReadOnly(manager)) {
					fillDeckMenu(manager, moveToDeck, DeckMenuKind.MOVE);
					manager.add(new Separator());
					manager.add(chooseMove);
				}
			}
		});
		this.splitMoveToDeckMenu = new MenuManager("Split && move to");
		this.splitMoveToDeckMenu.setRemoveAllWhenShown(true);
		this.splitMoveToDeckMenu.addMenuListener(new IMenuListener() {
			@Override
			public void menuAboutToShow(IMenuManager manager) {
				fillSplitMoveMenu(manager);
			}
		});
		this.addToDeck = new MenuManager(copyMenuLabel());
		this.addToDeck.setRemoveAllWhenShown(true);
		this.addToDeck.addMenuListener(new IMenuListener() {
			@Override
			public void menuAboutToShow(IMenuManager manager) {
				fillDeckMenu(manager, copyToDeck, DeckMenuKind.COPY);
				manager.add(new Separator());
				manager.add(chooseCopy);
			}
		});
		this.export = createExportAction();
		copyToDeck = new IDeckAction() {
			@Override
			public void run(String id) {
				IFilteredCardStore<IMagicCard> fstore = DataManager.getCardHandler().getCardCollectionFilteredStore(id);
				ISelection selection = getSelectionProvider().getSelection();
				if (selection instanceof IStructuredSelection) {
					IStructuredSelection sel = (IStructuredSelection) selection;
					if (!sel.isEmpty()
							&& OwnershipConfirmation.confirmCopy(getShell(), sel.toList(), fstore.getCardStore())) {
						try {
							DM.copyCards(DataManager.expandGroups(sel.toList()), fstore.getCardStore());
						} catch (MagicException e) {
							MessageDialog.openError(getShell(), "Error", e.getMessage());
						}
					}
				}
			}
		};

	}

	protected ExportAction createExportAction() {
		return new ExportAction(new StructuredSelection());
	}

	/** Command ids (plug-in.xml): the keys are Ctrl+T M / C / S / P and Alt+Enter (stock Properties). */
	public static final String CMD_MOVE_TO = "com.reflexit.magiccards.ui.commands.moveTo";
	public static final String CMD_COPY_TO = "com.reflexit.magiccards.ui.commands.copyTo";
	public static final String CMD_SPLIT_MOVE_TO = "com.reflexit.magiccards.ui.commands.splitMoveTo";
	public static final String CMD_SPLIT = "com.reflexit.magiccards.ui.commands.split";
	public static final String CMD_EDIT = "org.eclipse.ui.file.properties";
	public static final String CMD_DELETE_NO_CONFIRM = "com.reflexit.magiccards.ui.commands.deleteNoConfirm";

	private Action chooseMove;
	private Action chooseCopy;
	private Action chooseSplitMove;

	protected IDeckAction moveToDeck = new IDeckAction() {
		@Override
		public void run(String id) {
			try {
				ISelection selection = getSelectionProvider().getSelection();
				if (!(selection instanceof IStructuredSelection))
					return;
				IStructuredSelection sel = (IStructuredSelection) selection;
				if (sel.isEmpty())
					return;

				Object first = sel.getFirstElement();
				@SuppressWarnings("unchecked")
				ICardStore<IMagicCard> srcStore = (ICardStore<IMagicCard>) getFilteredStore().getCardStore();
				trace("moveToDeck id=" + id + " selection=" + sel.toList());
				trace("moveToDeck src location=" + (first instanceof MagicCardPhysical
						? ((MagicCardPhysical) first).getLocation() : "?")
						+ " srcStore=" + System.identityHashCode(srcStore) + " size=" + srcStore.size()
						+ " containsSelected=" + srcStore.contains((com.reflexit.magiccards.core.model.IMagicCard) first));

				ICardStore<?> destStore = DataManager.getCardHandler().getCardCollectionFilteredStore(id).getCardStore();
				if (!OwnershipConfirmation.confirmMove(getShell(), sel.toList(), destStore))
					return;

				// Before the move (which removes these cards from this view) ask
				// the list control to select the following row afterwards.
				IViewPage page = getActivePage();
				if (page instanceof AbstractMagicCardsListControl)
					((AbstractMagicCardsListControl) page).selectNeighbourAfterRemoval(sel.toList());

				// Everything below is exactly as before the "select next" feature.
				ICardStore<IMagicCard> cardStore = DataManager.getCardHandler().getCardCollectionFilteredStore(id).getCardStore();
				boolean res = DM.moveCards(DataManager.expandGroups(sel.toList()), cardStore);
				trace("moveToDeck DM.moveCards -> " + res + " ; srcStore size=" + srcStore.size()
						+ " stillContainsSelected=" + srcStore.contains((com.reflexit.magiccards.core.model.IMagicCard) first));
			} catch (MagicException e) {
				MessageDialog.openError(getShell(), "Error", e.getMessage());
			}
		}
	};

	/**
	 * Move only a subset of a single pile to another deck / collection. Uses the
	 * same split logic ({@link DataManager#split}) and the same dialog as
	 * "Split Pile...", but the dialog spells out how many cards move and how many
	 * stay. Only offered when exactly one pile of 2+ cards is selected.
	 */
	protected IDeckAction splitMoveToDeck = new IDeckAction() {
		@Override
		public void run(String id) {
			try {
				MagicCardPhysical pile = singleSplittablePile();
				if (pile == null)
					return;
				int count = pile.getCount();
				IViewPage page = getActivePage();
				AbstractMagicCardsListControl control = page instanceof AbstractMagicCardsListControl
						? (AbstractMagicCardsListControl) page : null;
				trace("splitMoveToDeck id=" + id + " pile=" + pile + " count=" + count);
				if (control != null)
					control.traceState("splitMove before dialog");
				int move = SplitDialog.askMoveCount(getShell(), count);
				if (control != null)
					control.traceState("splitMove after dialog (move=" + move + ")");
				if (move <= 0 || move >= count)
					return;
				// split follows the move rule - confirm before splitting
				ICardStore<?> destStore = DataManager.getCardHandler().getCardCollectionFilteredStore(id).getCardStore();
				if (!OwnershipConfirmation.confirmMove(getShell(), Collections.singletonList(pile), destStore))
					return;
				// before the split, which would stay even when the move is refused
				String veto = ProtectedCopies.moveVeto(pile, move, destStore);
				if (veto != null)
					throw new MagicException(veto);
				List<IMagicCard> toMove = DM.splitCards(Collections.singletonList((IMagicCard) pile), move);
				if (toMove.isEmpty())
					return;
				ICardStore<IMagicCard> cardStore = DataManager.getCardHandler().getCardCollectionFilteredStore(id).getCardStore();
				DM.moveCards(toMove, cardStore);
			} catch (MagicException e) {
				MessageDialog.openError(getShell(), "Error", e.getMessage());
			}
		}
	};

	/**
	 * @return the selected pile when the selection is exactly one
	 *         {@link MagicCardPhysical} holding more than one card, else
	 *         {@code null}
	 */
	private MagicCardPhysical singleSplittablePile() {
		ISelection selection = getSelectionProvider().getSelection();
		if (!(selection instanceof IStructuredSelection))
			return null;
		IStructuredSelection sel = (IStructuredSelection) selection;
		if (sel.size() != 1)
			return null;
		Object o = sel.getFirstElement();
		if (!(o instanceof MagicCardPhysical))
			return null;
		MagicCardPhysical mcp = (MagicCardPhysical) o;
		return mcp.getCount() > 1 ? mcp : null;
	}

	private void fillSplitMoveMenu(IMenuManager manager) {
		if (vetoIfSourceReadOnly(manager))
			return;
		if (singleSplittablePile() == null) {
			Action ac = new Action("Select a single pile of 2+ cards") {
			};
			ac.setEnabled(false);
			manager.add(ac);
			return;
		}
		fillDeckMenu(manager, splitMoveToDeck, DeckMenuKind.SPLIT_MOVE);
		manager.add(new Separator());
		manager.add(chooseSplitMove);
	}

	/**
	 * Keyboard route of the Move to / Copy to / Split && move to submenus (Ctrl+T M, C, S): the
	 * destination comes from the location picker, then the same action as the submenu entry runs.
	 */
	void chooseDestination(DeckMenuKind kind) {
		ktrace("chooseDestination called: " + kind);
		try {
			chooseDestination0(kind);
		} catch (Throwable e) {
			// never fail silently: a keyboard command that dies shows nothing at all
			MagicUIActivator.log(e);
			MessageDialog.openError(getShell(), "Error", String.valueOf(e));
		}
	}

	private void chooseDestination0(DeckMenuKind kind) {
		ISelection selection = getSelectionProvider().getSelection();
		ktrace("chooseDestination " + kind + " selection=" + (selection == null ? "null" : selection.getClass().getSimpleName()
				+ (selection instanceof IStructuredSelection ? " size=" + ((IStructuredSelection) selection).size() : "")));
		if (kind != DeckMenuKind.COPY && warnIfSourceReadOnly())
			return;
		if (!(selection instanceof IStructuredSelection) || selection.isEmpty()) {
			MessageDialog.openInformation(getShell(), "Nothing selected", "Select the cards first.");
			return;
		}
		if (kind == DeckMenuKind.SPLIT_MOVE && singleSplittablePile() == null) {
			MessageDialog.openInformation(getShell(), "Split & move", "Select a single pile of 2 or more cards.");
			return;
		}
		String what = kind == DeckMenuKind.MOVE ? "move" : kind == DeckMenuKind.COPY ? "copy" : "split and move";
		String id = pickDestination("Select the deck or collection to " + what + " the selected cards to.", kind);
		if (id == null)
			return;
		IDeckAction action = kind == DeckMenuKind.MOVE ? moveToDeck
				: kind == DeckMenuKind.COPY ? copyToDeck : splitMoveToDeck;
		try {
			action.run(id);
		} catch (Exception e) {
			MessageDialog.openError(getShell(), "Error", e.getMessage());
		}
	}

	/**
	 * @return the collection this view mutates ("moves out of" / "splits"), or
	 *         {@code null} for a view that is not a single editable collection
	 *         (the whole-library / collector views)
	 */
	protected CardCollection getSourceCollection() {
		return null;
	}

	protected boolean isSourceReadOnly() {
		CardCollection src = getSourceCollection();
		return src != null && src.isReadOnly();
	}

	/** Adds a disabled "read-only" placeholder and returns true when the current list is read-only. */
	private boolean vetoIfSourceReadOnly(IMenuManager manager) {
		if (!isSourceReadOnly())
			return false;
		Action ac = new Action("the current list is read-only") {
		};
		ac.setEnabled(false);
		manager.add(ac);
		return true;
	}

	/** Shows an information dialog and returns true when the current list is read-only. */
	private boolean warnIfSourceReadOnly() {
		if (!isSourceReadOnly())
			return false;
		CardCollection src = getSourceCollection();
		MessageDialog.openInformation(getShell(), "Read-only",
				"\"" + (src != null ? src.getName() : "This list") + "\" is read-only.");
		return true;
	}

	/** @return true when the current selection contains at least one physical card matching {@code owned} */
	private boolean selectionHasOwnership(boolean owned) {
		ISelection selection = getSelectionProvider().getSelection();
		if (!(selection instanceof IStructuredSelection))
			return false;
		for (Object o : DataManager.expandGroups(((IStructuredSelection) selection).toList())) {
			if (o instanceof MagicCardPhysical && ((MagicCardPhysical) o).isOwn() == owned)
				return true;
		}
		return false;
	}

	@Override
	protected String deckDestinationVeto(CardCollection dest, DeckMenuKind kind) {
		// see OwnershipRules: a copy takes the destination's ownership, except
		// that an owned card is never copied into a non-virtual list
		if (dest == null)
			return null;
		if (dest.isDeck() && !dest.isVirtual()) {
			// an owned deck only receives owned cards moved in (see OwnershipRules#ownedDeckVeto)
			if (kind == DeckMenuKind.COPY)
				return "owned deck: move cards in";
			return selectionHasOwnership(false) ? "owned deck: virtual cards" : null;
		}
		if (kind == DeckMenuKind.COPY)
			return !dest.isVirtual() && selectionHasOwnership(true) ? "owned" : null;
		// move / split & move: never owned -> virtual; virtual -> non-virtual is
		// allowed (the cards become Own, after a confirmation)
		return dest.isVirtual() && selectionHasOwnership(true) ? "virtual" : null;
	}

	protected void fillOwnerShipMenu(IMenuManager manager) {
		manager.add(new Action("Own", SWT.CHECK) {
			@Override
			public void run() {
				changeSelectedOwnerShip(true);
			}
		});
		manager.add(new Action("Not Own", SWT.CHECK) {
			@Override
			public void run() {
				changeSelectedOwnerShip(false);
			}
		});
	}

	/**
	 * @param b
	 */
	protected void changeSelectedOwnerShip(boolean b) {
		ISelection selection = getSelectionProvider().getSelection();
		if (selection instanceof IStructuredSelection) {
			IStructuredSelection sel = (IStructuredSelection) selection;
			if (!sel.isEmpty()) {
				Set<MagicCardField> of = Collections.singleton(MagicCardField.OWNERSHIP);
				for (Iterator<?> iterator = sel.iterator(); iterator.hasNext();) {
					Object o = iterator.next();
					if (o instanceof MagicCardPhysical && OwnershipRules.canSetOwn((MagicCardPhysical) o, b)) {
						((MagicCardPhysical) o).setOwn(b);
						DM.update((MagicCardPhysical) o, of);
					}
				}
			}
		}
	}

	protected void removeSelected() {
		// the Accessories tab lists what the deck needs, not its cards
		if (getActivePage() instanceof AccessoriesPage) {
			MessageDialog.openInformation(getShell(), "Delete", "The Accessories tab only lists what the deck needs:"
					+ " nothing can be deleted from it. Delete cards in the Cards tab, or in the deck's extra list.");
			return;
		}
		if (warnIfSourceReadOnly())
			return;
		ICardStore<?> cardStore = getFilteredStore().getCardStore();
		ISelection selection = getSelectionProvider().getSelection();
		if (!(selection instanceof IStructuredSelection))
			return;
		IStructuredSelection sel = (IStructuredSelection) selection;
		if (sel.isEmpty())
			return;
		// an owned deck: cards only leave it by being moved out
		String veto = OwnershipRules.removeVeto(cardStore);
		if (veto == null) // nor a copy a protected deck needs
			veto = ProtectedCopies.removeVeto(DataManager.expandGroups(sel.toList()));
		if (veto != null) {
			MessageDialog.openError(getShell(), "Delete", veto);
			return;
		}

		if (!delete.isShiftHeld() && !skipRemoveConfirmation && !MessageDialog.openQuestion(getShell(), "Removal Confirmation",
				"Are you sure you want to delete " + sel.size() + " card(s)?"))
			return;

		trace("removeSelected selection=" + sel.toList());

		// Select the following row once the view has reloaded.
		IViewPage page = getActivePage();
		if (page instanceof AbstractMagicCardsListControl)
			((AbstractMagicCardsListControl) page).selectNeighbourAfterRemoval(sel.toList());

		@SuppressWarnings("unchecked")
		ICardStore<IMagicCard> typedStore = (ICardStore<IMagicCard>) cardStore;
		DM.remove(DataManager.expandGroups(sel.toList()), typedStore);
	}

	/**
	 *
	 */
	protected void splitSelected() {
		if (warnIfSourceReadOnly())
			return;
		final int PICK = 0;
		final int N_TO_1 = 1;
		final int EVEN = -2;
		ISelection selection = getSelectionProvider().getSelection();
		if (selection instanceof IStructuredSelection) {
			IStructuredSelection sel = (IStructuredSelection) selection;
			if (!sel.isEmpty()) {
				int max = 0;
				for (Iterator<?> iterator = sel.iterator(); iterator.hasNext();) {
					Object o = iterator.next();
					if (o instanceof MagicCardPhysical) {
						MagicCardPhysical card = (MagicCardPhysical) o;
						int count = card.getCount();
						if (count > max)
							max = count;
					}
				}
				if (max == 1) {
					MessageDialog.openInformation(getShell(), "Split", "Minimum pile, cannot split any further");
					return;
				}
				int type = PICK;
				if (max == 2) {
					type = EVEN;
				} else if (max == 3) {
					type = N_TO_1;
				}
				if (type == PICK) {
					type = SplitDialog.askSplitType(getShell(), max);
				}
				if (type == 0)
					return;
				for (Iterator<?> iterator = sel.iterator(); iterator.hasNext();) {
					Object o = iterator.next();
					if (o instanceof MagicCardPhysical) {
						MagicCardPhysical card = (MagicCardPhysical) o;
						int count = card.getCount();
						if (count == 1)
							continue;
						int left = type;
						if (type == EVEN)
							left = count / 2;
						if (left >= count)
							continue;
						int right = count - left;
						DM.split(card, right);
					}
				}
			}
		}
	}

	/** Read-only windows over the whole database (Collector) answer no for the editing commands. */
	protected boolean isEditingSupported() {
		return true;
	}

	@Override
	protected void setGlobalHandlers(IActionBars bars) {
		super.setGlobalHandlers(bars);
		activateActionHandler(delete, delete.getActionDefinitionId());
		activateActionHandler(deleteNoConfirm, CMD_DELETE_NO_CONFIRM);
		if (isEditingSupported()) {
			// keyboard access to the context-menu entries (shown next to them in the menu)
			activateActionHandler(edit, CMD_EDIT);
			activateActionHandler(split, CMD_SPLIT);
			activateActionHandler(chooseMove, CMD_MOVE_TO);
			activateActionHandler(chooseCopy, CMD_COPY_TO);
			activateActionHandler(chooseSplitMove, CMD_SPLIT_MOVE_TO);
		} else if (isCopyOnly()) {
			activateActionHandler(chooseCopy, CMD_COPY_TO);
		}
	}

	/** A view that cannot edit its cards but can still copy them to a deck / collection (the Collector). */
	protected boolean isCopyOnly() {
		return false;
	}

	/** Label of the copy submenu. */
	protected String copyMenuLabel() {
		return "Copy to";
	}

	/** Adds the copy submenu alone, for a view that is {@link #isCopyOnly()}. */
	protected void fillCopyContextAction(IMenuManager manager) {
		manager.add(this.addToDeck);
	}

	@Override
	protected void fillLocalPullDown(IMenuManager manager) {
		super.fillLocalPullDown(manager);
		manager.add(this.export);
	}

	/*
	 * (non-Javadoc)
	 *
	 * @see com.reflexit.magiccards.ui.views.AbstractCardsView#fillContextMenu(org .eclipse.jface.action.IMenuManager)
	 */
	@Override
	protected void fillContextMenu(IMenuManager manager) {
		super.fillContextMenu(manager);
		fillEditingContextActions(manager);
	}

	/**
	 * The entries that mutate a collection (copy / move / split / edit). The
	 * Collector view overrides this to add nothing - it is a read-only view over
	 * the whole database.
	 */
	protected void fillEditingContextActions(IMenuManager manager) {
		// A read-only list cannot be mutated: the destructive / editing entries
		// (and moving OUT of it, handled in the submenu listeners) are greyed.
		boolean srcRO = isSourceReadOnly();
		this.split.setEnabled(!srcRO);
		this.edit.setEnabled(!srcRO);
		// no Copy here: the list control already adds the Copy / Paste pair
		manager.add(this.moveToDeckMenu);
		manager.add(this.splitMoveToDeckMenu);
		manager.add(this.addToDeck);
		manager.add(this.split);
		manager.add(this.edit);
	}

	@Override
	protected void fillLocalToolBar(IToolBarManager manager) {
		super.fillLocalToolBar(manager);
	}

	@Override
	protected void runDoubleClick() {
		edit.run();
	}

	@Override
	public void createPartControl(Composite parent) {
		super.createPartControl(parent);
		eventListener.init(getViewSite(), this::loadInitialInBackground);
	}

	protected void loadInitialInBackground() {
		// do nothing
	}

	@Override
	public void init(IViewSite site) throws PartInitException {
		super.init(site);
		eventListener.setEventHandler(this::handleEvent);
	}

	@Override
	public void dispose() {
		eventListener.dispose();
		delete.dispose();
		super.dispose();
	}

	protected void editSelected() {
		if (warnIfSourceReadOnly())
			return;
		final IStructuredSelection selection = (IStructuredSelection) getSelectionProvider().getSelection();
		if (selection.isEmpty())
			return;
		ArrayList<MagicCardPhysical> cards = new ArrayList<>();
		DataManager.expandGroups(cards, selection.toList(), (o) -> o instanceof MagicCardPhysical);
		if (!cards.isEmpty())
			new EditMagicCardPhysicalDialog(getViewSite().getShell(), cards).open();
	}

	@Override
	public void handleEvent(CardEvent event) {
		// The active list control refreshes itself from its own
		// mcpEventHandler / mcEventHandler; nothing to do here.
	}

	@Override
	public CardFilterDialog getCardFilterDialog() {
		MyCardsFilterDialog dialog = new MyCardsFilterDialog(getShell(), getFilterPreferenceStore());
		dialog.setAllowsMultipleFinishesPerRow(allowsMultipleFinishesPerRow());
		dialog.setAllowsCardKind(allowsCardKindFilter());
		dialog.setOnApply(getFilterApplyCallback());
		return dialog;
	}

	/** Whether the filter dialog offers the Card Kind (Paper / Digital) group: Collector, paper or digital never both, does not. */
	protected boolean allowsCardKindFilter() {
		return true;
	}

	/**
	 * Whether a single row in this view can legitimately offer several
	 * finishes at once (e.g. Collector, which browses whole printings from
	 * the Scryfall database). False here: the real My Cards / Collector
	 * distinction is that My Cards only ever shows owned copies, each with
	 * exactly one finish - {@link com.reflexit.magiccards.ui.views.collector.CollectorView}
	 * overrides this to true.
	 */
	protected boolean allowsMultipleFinishesPerRow() {
		return false;
	}

	@Override

	/**
	 * RD (from Speedprog) We need to disponse the MenuManager so they can be used in the new menu
	 */
	protected void preActivate(IViewPage activePage) {
		this.moveToDeckMenu.dispose();
		this.splitMoveToDeckMenu.dispose();
		this.addToDeck.dispose();
		super.preActivate(activePage);
	}

}
