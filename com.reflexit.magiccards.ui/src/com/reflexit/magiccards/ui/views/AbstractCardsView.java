/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - TRACE_KEYS: [keys] lines for the handler activations and the keyboard commands
 *     Rémi Dutil (2026) - pickDestination(): keyboard "choose the destination" for Move / Copy / Split && move,
 *                         listing the same open tabs as the submenus (openDestinations())
 *     Rémi Dutil (2026) - removed the dead "Load Extra Fields…" web action
 *     Rémi Dutil (2026) - Move / Copy / Split && move list the last used destination first
 *     Rémi Dutil (2026) - getCardFilterDialog()/getFilterApplyCallback():
 *                         wires the filter dialog's OK/Apply to actually
 *                         refresh this view - see CardFilterDialog#
 *                         performApply()'s own comment for why that wasn't
 *                         happening on its own
 *     Rémi Dutil (2026) - setFocus(): the view coming back to the focus
 *                         brings its current selection (if any) back into
 *                         view (revealSelectionLater(), deferred one event),
 *                         and the keyboard focus goes to the card list itself
 *                         with its cursor on the selected row - the keyboard
 *                         works right away, no extra click needed.
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 */
package com.reflexit.magiccards.ui.views;

import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.commands.ActionHandler;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchActionConstants;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ContributionItemFactory;
import org.eclipse.ui.handlers.IHandlerActivation;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.part.IShowInSource;
import org.eclipse.ui.part.IShowInTarget;
import org.eclipse.ui.part.ShowInContext;
import org.eclipse.ui.part.ViewPart;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.model.MagicCardFilter;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.core.seller.IPriceProvider;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.actions.MagicCopyAction;
import com.reflexit.magiccards.ui.actions.RefreshAction;
import com.reflexit.magiccards.ui.dialogs.BrowserOpenAcknoledgementDialog;
import com.reflexit.magiccards.ui.dialogs.BuyCardsConfirmationDialog;
import com.reflexit.magiccards.ui.dialogs.CardFilterDialog;
import com.reflexit.magiccards.ui.dialogs.DestinationPickerDialog;
import com.reflexit.magiccards.ui.dnd.CopySupport;
import com.reflexit.magiccards.ui.views.lib.DeckView;

public abstract class AbstractCardsView extends ViewPart implements IShowInTarget, IShowInSource {
	private Composite partControl;
	protected Action actionRefresh;
	protected Action actionCopy;
// !!! RD	protected Action buyCards;
	private HashMap<String, IHandlerActivation> activations = new HashMap<>();

	/**
	 * This is a callback that will allow us to create the viewer and initialize it.
	 */
	@Override
	public void createPartControl(Composite parent) {
		partControl = new Composite(parent, SWT.NONE);
		partControl.setLayout(GridLayoutFactory.fillDefaults().create());
		createMainControl(partControl);
		makeActions();
		PlatformUI.getWorkbench().getHelpSystem().setHelp(parent, getHelpId());
		activate();
	}

	protected Composite getPartControl() {
		return partControl;
	}

	protected void activate() {
		clearActionBars();
		contributeToActionBars();
		registerSelectionProvider();
	}

	protected void registerSelectionProvider() {
		getSite().setSelectionProvider(getSelectionProvider());
	}

	public abstract String getHelpId();

	protected abstract void createMainControl(Composite parent);

	protected void hookContextMenu() {
		// registerContextMenu(hookContextMenu(createContextMenuManager()));
	}

	protected void close() {
		try {
			getViewSite().getPage().hideView(this);
		} catch (Exception e) {
			// ignore
		}
	}

	protected MenuManager createContextMenuManager() {
		MenuManager menuMgr = new MenuManager("#PopupMenu-View");
		menuMgr.setRemoveAllWhenShown(true);
		menuMgr.addMenuListener(new IMenuListener() {
			@Override
			public void menuAboutToShow(IMenuManager manager) {
				AbstractCardsView.this.fillContextMenu(manager);
			}
		});
		return menuMgr;
	}

	protected void registerContextMenu(MenuManager menuMgr) {
		if (menuMgr != null)
			getSite().registerContextMenu(menuMgr, getSelectionProvider());
	}

	protected abstract ISelectionProvider getSelectionProvider();

	protected void clearActionBars() {
		IActionBars bars = getViewSite().getActionBars();
		IMenuManager viewMenuManager = bars.getMenuManager();
		viewMenuManager.removeAll();
		viewMenuManager.updateAll(true);
		IToolBarManager toolBarManager = bars.getToolBarManager();
		toolBarManager.removeAll();
		toolBarManager.update(true);
		// bars.updateActionBars();
	}

	protected void contributeToActionBars() {
		IActionBars bars = getViewSite().getActionBars();
		fillLocalPullDown(bars.getMenuManager());
		bars.getMenuManager().updateAll(true);
		fillLocalToolBar(bars.getToolBarManager());
		bars.getToolBarManager().update(true);
		setGlobalHandlers(bars);
		bars.updateActionBars();
		hookContextMenu();
	}

	protected void setGlobalHandlers(IActionBars bars) {
		bars.setGlobalActionHandler(actionCopy.getId(), actionCopy);
		bars.setGlobalActionHandler(actionRefresh.getId(), actionRefresh);
	}

	/**
	 * Debug: logs ({@code [keys]} INFO lines) which command handlers each view activates and what the
	 * the Ctrl+Shift+M/C/S/P keys / Alt+Enter do when they run. Set to {@code false} before committing - never delete.
	 */
	public static boolean TRACE_KEYS = false;

	/** A {@link #TRACE_KEYS} line, tagged with this view. */
	protected void ktrace(String msg) {
		if (TRACE_KEYS)
			MagicLogger.info("[keys " + getClass().getSimpleName() + "] " + msg);
	}

	public IHandlerActivation activateActionHandler(Action action, String actionId) {
		IHandlerActivation activation = activations.get(actionId);
		if (activation != null) {
			deactivateActionHandler(actionId, activation);
		}
		action.setActionDefinitionId(actionId);
		ActionHandler handler = new ActionHandler(action);
		IHandlerService service = (getSite()).getService(IHandlerService.class);
		activation = service.activateHandler(actionId, handler);
		ktrace("activated handler for " + actionId + " (" + action.getText() + ", enabled=" + action.isEnabled() + ")");
		// System.err.println("activating " + activation.getCommandId());
		activations.put(actionId, activation);
		return activation;
	}

	public void deactivateActionHandler(String actionId, IHandlerActivation activation) {
		// stem.err.println("deactivating " + activation.getCommandId());
		IHandlerService service = (getSite()).getService(IHandlerService.class);
		if (service != null)
			service.deactivateHandler(activation);
		activations.remove(actionId);
	}

	protected void fillLocalPullDown(IMenuManager manager) {
		manager.add(this.actionRefresh);
		// Other plug-ins can contribute there actions here
		manager.add(new Separator(IWorkbenchActionConstants.MB_ADDITIONS));
	}

	protected void fillContextMenu(IMenuManager manager) {
		fillShowInMenu(manager);
		// Other plug-ins can contribute there actions here
		manager.add(new Separator(IWorkbenchActionConstants.MB_ADDITIONS));
	}

	protected void fillShowInMenu(IMenuManager manager) {
		IWorkbench workbench = PlatformUI.getWorkbench();
		IWorkbenchWindow window = workbench.getActiveWorkbenchWindow();
		IContributionItem showViewItem = ContributionItemFactory.VIEWS_SHOW_IN.create(window);
		ImageDescriptor eyeImage = MagicUIActivator.getImageDescriptor("icons/clcl16/eye.png");
		IMenuManager showInMenu = new MenuManager("Show In", eyeImage, null);
		showInMenu.add(showViewItem);
		manager.add(showInMenu);
	}

	protected void fillLocalToolBar(IToolBarManager manager) {
		manager.remove(actionRefresh.getId());
		manager.add(this.actionRefresh);
		// Other plug-ins can contribute there actions here
		manager.add(new Separator(IWorkbenchActionConstants.MB_ADDITIONS));
	}

	protected void makeActions() {
		// this.groupMenu.setImageDescriptor(MagicUIActivator.getImageDescriptor("icons/clcl16/group_by.png"));
		this.actionCopy = new MagicCopyAction(getSelectionProvider());
		/*
		 * !!! RD this.buyCards = new Action("Buy cards...") {
		 * 
		 * @Override public void run() { runBuyCards(); } };
		 */
		this.actionRefresh = new RefreshAction(() -> {
			// this should force refresh update
			getFilteredStore().getCardStore().updateList(null, null);
			reloadData();
		});
	}

	protected void runBuyCards() {
		final IStructuredSelection selection = getSelection();
		final BuyCardsConfirmationDialog dialog = new BuyCardsConfirmationDialog(getShell(), selection,
				getFilteredStore());
		if (dialog.open() == Window.OK) {
			try {
				IPriceProvider provider = DataManager.getDBPriceStore().getProvider();
				System.setProperty("clipboard", "");
				URL url = provider.buy(dialog.getListAsIterable());
				if (url != null) {
					String text = System.getProperty("clipboard");
					if (text != null && !text.isEmpty()) {
						CopySupport.runCopy(text);
						boolean ok = MessageDialog.openConfirm(getShell(), "Note",
								"Cards are copied to clipboard, use Paste command to add cards into mass entry input form when Browser comes up.\nPress OK to open a Browser.");
						if (!ok)
							return;
					}
					MagicLogger.log("Redirecting to " + url);
					new BrowserOpenAcknoledgementDialog(getShell(),
							"Browser is being open, continue with the browser to complete your order", url).open();
				} else {
					if (!MessageDialog.openConfirm(getShell(), "Error",
							"This provider does not support direct cart population.\nPress OK to open a Browser on the main page and enter cards manually"))
						return;
					new BrowserOpenAcknoledgementDialog(getShell(),
							"Browser is being open, continue with the browser to complete your order",
							provider.getURL()).open();
				}
			} catch (Exception e) {
				MessageDialog.openError(getShell(), "Error", e.getLocalizedMessage());
			}
		}
	}

	public void refreshView() {
		// override if needed
	}

	public IStructuredSelection getSelection() {
		return (IStructuredSelection) getSelectionProvider().getSelection();
	}

	protected abstract String getPreferencePageId();

	/**
	 * Passing the focus request to the viewer's control.
	 */
	@Override
	public void setFocus() {
		Object list = getFocusListControl();
		// the card list itself, so the keyboard works right away (the part's
		// composite would give the focus to its first child, e.g. the filter box)
		if (!(list instanceof AbstractMagicCardsListControl)
				|| !((AbstractMagicCardsListControl) list).setFocusOnList())
			getControl().setFocus();
		revealSelectionLater(list);
	}

	/** The list whose selection is brought back into view when this view gets
	 *  the focus (see {@link #revealSelectionLater}); {@code null} = none. */
	protected Object getFocusListControl() {
		return null;
	}

	/**
	 * The view came back to the focus: make its current selection (if any)
	 * visible again. Deferred one event so that when the focus comes from a
	 * click on a row, that click's own selection is in place first - otherwise
	 * the list would scroll to the OLD selection right under the mouse.
	 */
	protected void revealSelectionLater(Object listControl) {
		if (!(listControl instanceof AbstractMagicCardsListControl))
			return;
		Control c = getControl();
		if (c == null || c.isDisposed())
			return;
		c.getDisplay().asyncExec(() -> {
			if (!c.isDisposed())
				((AbstractMagicCardsListControl) listControl).revealSelection();
		});
	}

	protected Control getControl() {
		return partControl;
	}

	protected void runDoubleClick() {
	}

	public Shell getShell() {
		return getViewSite().getShell();
	}

	public static interface IDeckAction {
		public void run(String id);
	}

	/** What a {@link #fillDeckMenu} submenu does, so invalid destinations can be greyed. */
	public enum DeckMenuKind {
		MOVE, SPLIT_MOVE, COPY
	}

	/**
	 * @return {@code null} if {@code dest} is a valid destination for the current
	 *         selection under {@code kind}, otherwise a short reason - the entry is
	 *         then shown greyed with that reason appended.
	 */
	protected String deckDestinationVeto(CardCollection dest, DeckMenuKind kind) {
		return null;
	}

	protected void fillDeckMenu(IMenuManager manager, final IDeckAction deckAction) {
		fillDeckMenu(manager, deckAction, DeckMenuKind.COPY);
	}

	/** An open deck / collection tab as a destination of Move / Copy / Split && move. */
	protected static final class Destination {
		final String id;
		final String label;
		/** {@code null} when valid, otherwise why the cards cannot go there */
		final String veto;

		Destination(String id, String label, String veto) {
			this.id = id;
			this.label = label;
			this.veto = veto;
		}
	}

	/**
	 * The open deck / collection tabs, each flagged valid or not for the current selection under
	 * {@code kind}. Shared by the context submenus and the keyboard picker, so both list the same.
	 */
	protected List<Destination> openDestinations(DeckMenuKind kind) {
		List<Destination> res = new ArrayList<>();
		IViewReference[] views = getViewSite().getWorkbenchWindow().getActivePage().getViewReferences();
		for (final IViewReference viewReference : views) {
			if (viewReference.getId().equals(DeckView.ID)) {
				final String deckId = viewReference.getSecondaryId();
				// getPart(true): a tab that is in the list but was not activated
				// yet still counts as "open" - restore it so it appears here and
				// its store is live to refresh the Instances zone after the move.
				DeckView deckView = (DeckView) viewReference.getPart(true);
				if (deckView == null)
					continue;
				CardCollection cardCollection = deckView.getCardCollection();
				if (cardCollection == null)
					continue;
				String active = "";
				ICardStore<?> activeHandler = DataManager.getCardHandler().getActiveStore();
				if (activeHandler != null && activeHandler == cardCollection.getStore()) {
					active = " (Active)";
				}
				String tags = "";
				if (cardCollection.isVirtual())
					tags = "virtual";
				if (cardCollection.isReadOnly())
					tags = tags.isEmpty() ? "read-only" : tags + ", read-only";
				String name = (cardCollection.isDeck() ? "Deck - " : "Collection - ") + cardCollection.getName()
						+ active + (tags.isEmpty() ? "" : " (" + tags + ")");
				// A destination is greyed when it is the current list, is
				// read-only, or the subclass vetoes it for this kind. The "(...)"
				// tag already says why - no extra sentence on the label.
				String veto = (deckView == this) ? "this is the current list"
						: cardCollection.isReadOnly() ? "read-only" : deckDestinationVeto(cardCollection, kind);
				res.add(new Destination(deckId, name, veto));
			}
		}
		return lastUsedFirst(res, lastDestinationId(kind));
	}

	/** Id of the deck / collection last chosen with Move or Split && move (this session; shared by the two). */
	private static String lastMoveDestinationId;
	/** Id of the deck / collection last chosen with Copy (this session; independent of the moves). */
	private static String lastCopyDestinationId;

	static String lastDestinationId(DeckMenuKind kind) {
		return kind == DeckMenuKind.COPY ? lastCopyDestinationId : lastMoveDestinationId;
	}

	/** Remembers the destination just used, so it is listed first the next time. */
	static void rememberDestination(String id, DeckMenuKind kind) {
		if (kind == DeckMenuKind.COPY)
			lastCopyDestinationId = id;
		else
			lastMoveDestinationId = id;
	}

	static final String LAST_USED_TAG = " (last used)";

	/** @return {@code dests} with the destination whose id is {@code lastId} (if any) moved to the top and tagged "(last used)" */
	static List<Destination> lastUsedFirst(List<Destination> dests, String lastId) {
		if (lastId == null)
			return dests;
		List<Destination> res = new ArrayList<>(dests.size());
		for (Destination d : dests) {
			if (lastId.equals(d.id))
				res.add(new Destination(d.id, d.label + LAST_USED_TAG, d.veto));
		}
		for (Destination d : dests) {
			if (!lastId.equals(d.id))
				res.add(d);
		}
		return res;
	}

	/**
	 * @param manager
	 */
	protected void fillDeckMenu(IMenuManager manager, final IDeckAction deckAction, DeckMenuKind kind) {
		List<Destination> dests = openDestinations(kind);
		for (final Destination d : dests) {
			Action ac = new Action(d.label) {
				@Override
				public void run() {
					try {
						rememberDestination(d.id, kind);
						deckAction.run(d.id);
					} catch (Exception e) {
						MessageDialog.openError(getShell(), "Error", e.getMessage());
					}
				}
			};
			if (d.veto != null) {
				ac.setEnabled(false);
				ac.setToolTipText(d.veto);
			}
			manager.add(ac);
		}
		if (dests.isEmpty()) {
			Action ac = new Action("No Open Decks") {
			};
			manager.add(ac);
			ac.setEnabled(false);
		}
	}

	/**
	 * Keyboard route to the "Move to / Copy to / Split && move to" submenus: a list of the same
	 * open decks / collections as the submenu, the invalid ones greyed and not selectable.
	 *
	 * @return the destination id (what {@link IDeckAction#run} expects), or {@code null} when
	 *         the user cancelled
	 */
	protected String pickDestination(String message, DeckMenuKind kind) {
		ktrace("pickDestination " + kind);
		List<Destination> dests = openDestinations(kind);
		List<String> labels = new ArrayList<>();
		List<String> vetoes = new ArrayList<>();
		for (Destination d : dests) {
			labels.add(d.label);
			vetoes.add(d.veto);
		}
		DestinationPickerDialog dialog = new DestinationPickerDialog(getShell(), "Choose the destination", message,
				labels, vetoes);
		if (dialog.open() != Window.OK || dialog.getSelectedIndex() < 0)
			return null;
		String id = dests.get(dialog.getSelectedIndex()).id;
		rememberDestination(id, kind);
		return id;
	}

	public abstract void reloadData();

	public abstract String getId();

	public abstract IFilteredCardStore<?> getFilteredStore();

	public MagicCardFilter getFilter() {
		return getFilteredStore().getFilter();
	}

	@Override
	public boolean show(ShowInContext context) {
		getSelectionProvider().setSelection(context.getSelection());
		return true;
	}

	@Override
	public ShowInContext getShowInContext() {
		return new ShowInContext(null, getSelection());
	}

	public abstract IPreferenceStore getFilterPreferenceStore();

	public CardFilterDialog getCardFilterDialog() {
		CardFilterDialog dialog = new CardFilterDialog(getShell(), getFilterPreferenceStore());
		dialog.setOnApply(getFilterApplyCallback());
		return dialog;
	}

	/** What "OK"/"Apply" on the filter dialog should do to actually show the
	 *  new filter's results - same as the toolbar "Refresh" action's own
	 *  callback, since writing the new values to the preference store alone
	 *  (what performOk() does) isn't observed by anything on its own. */
	protected Runnable getFilterApplyCallback() {
		return () -> {
			getFilteredStore().getCardStore().updateList(null, null);
			reloadData();
		};
	}
}