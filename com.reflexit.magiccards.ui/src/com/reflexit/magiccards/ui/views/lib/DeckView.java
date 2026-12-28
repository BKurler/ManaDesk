/*
 * Contributors:
 *     Rémi Dutil (2026) - status dots on the tab icon; refresh on properties change; disposed-widget guards
 *     Rémi Dutil (2026) - boxed indicator (top-left corner) on the tab icon
 *     Rémi Dutil (2026) - getPreferencePageId() now returns a different page
 *                         (and store) for a Collection than for a Deck, so
 *                         their column visibility/width/order are no longer
 *                         shared
 *     Rémi Dutil (2026) - getPreferencePageId(): decided from the id's root folder
 *                         first, so a collection restored at startup (library
 *                         not loaded yet) no longer gets the Deck page's columns
 *                         and settings
 *     Rémi Dutil (2026) - getCardFilterDialog(): wires setOnApply() so the
 *                         filter dialog's OK/Apply actually refresh this
 *                         view - see CardFilterDialog#performApply()'s own
 *                         comment
 *     Rémi Dutil (2026) - removed the old "Materialize..." action (now a button in
 *                         Edit Deck Properties)
 *     Rémi Dutil (2026) - in an extra list's tab, Refresh (button / F5) also brings
 *                         the list up to date with the deck; replaces the
 *                         menu-only "Fill from Deck", which never showed
 *     Rémi Dutil (2026) - Open Sideboard / Open Extra are greyed while a game is played (setGameInProgress)
 *     Rémi Dutil (2026) - removed unused private code and added serialVersionUID (warnings)
 *     Rémi Dutil (2026) - typed generics and removed unused code to fix compilation warnings
 *     Rémi Dutil (2026) - setStore(): the call is kept as a statement (its result was an unused local)
 *     Rémi Dutil (2026) - commented-out code removed; debug output behind a trace flag
 *     Rémi Dutil (2026) - an extra list is brought up to date with the deck when it opens, as Refresh does
 */
package com.reflexit.magiccards.ui.views.lib;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;

import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.events.CardEvent;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.storage.IStorage;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.magiccards.core.model.xml.DeckFilteredCardFileStore;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.actions.OpenExtraAction;
import com.reflexit.magiccards.ui.actions.OpenSideboardAction;
import com.reflexit.magiccards.ui.actions.RefreshAction;
import com.reflexit.magiccards.ui.dialogs.CardFilterDialog;
import com.reflexit.magiccards.ui.dialogs.DeckFilterDialog;
import com.reflexit.magiccards.ui.preferences.CollectionViewPreferencePage;
import com.reflexit.magiccards.ui.preferences.DeckViewPreferencePage;
import com.reflexit.magiccards.ui.utils.StatusDots;
import com.reflexit.magiccards.ui.utils.WaitUtils;
import com.reflexit.magiccards.ui.views.FolderPageGroup;
import com.reflexit.magiccards.ui.views.ViewPageGroup;
import com.reflexit.magiccards.ui.views.nav.CardsNavigatorView;

public class DeckView extends AbstractMyCardsView {
	/** Trace flag: card events received by the deck view. */
	static boolean TRACE_EVENTS = false;
	/** Trace flag: a deck view closing itself. */
	static boolean TRACE_DECK_CLOSE = false;

	public static final String ID = "com.reflexit.magiccards.ui.views.lib.DeckView";
	/** Root folders of the two sides (ModelRoot): a list's id starts with one. */
	private static final String COLLECTIONS_ROOT = "Collections";
	private static final String DECKS_ROOT = "Decks";
	private CardCollection deck;
	private OpenSideboardAction sideboard;
	private OpenExtraAction extra;

	/**
	 * The constructor.
	 */
	public DeckView() {
	}

	@Override
	protected ViewPageGroup createPageGroup() {
		return new FolderPageGroup(this::preActivate, this::postActivate);
	}

	@Override
	protected void createPages() {
		getPageGroup().loadExtensions(null);
	}

	@Override
	public String getHelpId() {
		return MagicUIActivator.helpId("viewdeck");
	}

	@Override
	protected void loadInitialInBackground() {
		String secondaryId = getDeckId();
		this.deck = DataManager.getInstance().getModelRoot().findCardCollectionById(secondaryId);
		if (deck != null) {
			sideboard.setDeck(getCardCollection());
			extra.setDeck(getCardCollection());
		}
		refreshView();
		if (deck != null && isExtraTab())
			syncExtraOnOpen(Location.createLocation(secondaryId));
	}

	/** Longest wait for the card database before an opening extra list is left as it is. */
	private static final long DB_LOAD_TIMEOUT_MS = 120_000;

	/** Brings an extra list that opens up to date with its deck, as Refresh does. Called off the UI thread. */
	private void syncExtraOnOpen(Location loc) {
		WaitUtils.waitForCondition(DataManager::isDbFullyLoaded, DB_LOAD_TIMEOUT_MS, 200);
		if (!canSyncExtra(DataManager.isDbFullyLoaded(), DataManager.getInstance().getMagicDBStore().size()))
			return;
		WaitUtils.asyncExec(() -> {
			try {
				DeckAccessoriesPopulator.refresh(loc);
			} catch (RuntimeException e) {
				MagicLogger.log(e); // the list opens as it was
			}
		});
	}

	/**
	 * Without the whole card database the deck seems to need nothing, and the sync would remove the count-0
	 * entries: it waits for a loaded, non-empty one.
	 */
	static boolean canSyncExtra(boolean dbLoaded, int dbSize) {
		return dbLoaded && dbSize > 0;
	}

	@Override
	public void init(IViewSite site) throws PartInitException {
		super.init(site);
		site.getPage().addPartListener(PartListener.getInstance());
	}

	@Override
	public void createPartControl(org.eclipse.swt.widgets.Composite parent) {
		super.createPartControl(parent);
		// set the tab's icon/name-prefix synchronously, right away, instead of
		// waiting on the async deck-load job that only runs promptly for the
		// focused tab - see updatePartName()'s own comment for why
		updatePartName();
	}

	@Override
	public void dispose() {
		if (deck != null)
			this.deck.close();
		super.dispose();
	}

	@Override
	protected void makeActions() {
		super.makeActions();
		this.sideboard = new OpenSideboardAction(deck);
		this.extra = new OpenExtraAction(deck);
		if (isExtraTab()) {
			// Refresh in an extra list also syncs it with the deck: adds what the
			// deck now needs (count 0), drops the count-0 entries it no longer
			// needs, never touches a count above 0 (DeckAccessoriesPopulator)
			final Action plainRefresh = this.actionRefresh;
			final Location loc = Location.createLocation(getDeckId());
			this.actionRefresh = new RefreshAction(() -> {
				int[] res = DeckAccessoriesPopulator.refresh(loc);
				getViewSite().getActionBars().getStatusLineManager()
						.setMessage(res[0] == 0 && res[1] == 0 ? "Extra list up to date with the deck"
								: "Extra list updated from the deck: " + res[0] + " added, " + res[1] + " removed");
				plainRefresh.run();
			});
			this.actionRefresh.setToolTipText("Refresh - also updates this extra list from the deck: adds what"
					+ " the deck now needs (count 0), removes the count-0 entries it no longer needs;"
					+ " counts above 0 are not changed");
		}
	}

	protected IStorageInfo getStorageInfo() {
		@SuppressWarnings("unchecked")
		IStorage<IMagicCard> storage = (IStorage<IMagicCard>) getFilteredStore().getCardStore().getStorage();
		if (storage instanceof IStorageInfo) {
			IStorageInfo si = ((IStorageInfo) storage);
			return si;
		}
		return null;
	}

	public static DeckView openCollection(final CardCollection col, IStructuredSelection sel) {
		if (col == null)
			return null;
		DeckView deckViewRes[] = new DeckView[1];
		Display.getDefault().syncExec(new Runnable() {
			@Override
			public void run() {
				IWorkbenchWindow win = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
				if (win == null)
					return;
				IWorkbenchPage page = win.getActivePage();
				if (page == null)
					return;
				try {
					IViewPart navView = page.showView(CardsNavigatorView.ID, null, IWorkbenchPage.VIEW_CREATE);
					navView.getViewSite().getSelectionProvider().setSelection(new StructuredSelection(col));
					DeckView deckView = (DeckView) page.showView(DeckView.ID, col.getId(),
							IWorkbenchPage.VIEW_ACTIVATE);
					if (sel != null && !sel.isEmpty())
						deckView.setSelection(sel);
					deckViewRes[0] = deckView;
				} catch (PartInitException e) {
					MessageDialog.openError(MagicUIActivator.getShell(), "Error", e.getMessage());
				}
			}
		});
		return deckViewRes[0];
	}

	/**
	 * The tab icon for {@code location}: a deck looks like a deck tab, a
	 * collection like a collection tab; {@code big} picks the 32px icon (main
	 * deck / collection, which carries the status dots) vs the 16px one
	 * (sideboard / extra, told apart by the # / ~ name prefix).
	 *
	 * <p>
	 * Reads the type straight off the file for {@code location} instead of going
	 * through {@code deck.isDeck()} (or needing {@code deck} at all): on a
	 * restart with several deck tabs restored at once, only the focused tab's
	 * {@code activate()} runs promptly - a background tab's `deck` model object
	 * may still be mid-load, or may never resolve until the tab is clicked. A
	 * location string + direct file read has no such dependency.
	 */
	private static String familyIcon(Location location, boolean big) {
		boolean deckFile = isDeckFile(location.getFile());
		if (big)
			return deckFile ? "icons/hand32.png" : "icons/lib32.png";
		return deckFile ? "icons/obj16/ideck16.png" : "icons/obj16/lib16.png";
	}

	/** Whether {@code location}'s file already exists on disk - used to gate the
	 * Open Sideboard/Open Extra buttons so they only ever open, never create. */
	private static boolean familyMemberExists(Location location) {
		File file = location.getFile();
		return file != null && file.exists();
	}

	/** Whether {@code location} is this tab's own deck's sideboard or extra
	 * sibling (not the deck itself, which is handled separately). Used to
	 * decide whether an ADD_CONTAINER/REMOVE_CONTAINER event elsewhere should
	 * refresh this tab's Open Sideboard/Open Extra button enablement. */
	private boolean isFamilySibling(Location dataLocation) {
		if (dataLocation == null || deck == null)
			return false;
		Location main = deck.getLocation().toMainDeck();
		return dataLocation.equals(main.toSideboard()) || dataLocation.equals(main.toExtra());
	}

	private static boolean isDeckFile(File file) {
		if (file == null || !file.exists())
			return true; // matches CardCollection.isDeck()'s own default
		try (InputStream in = new FileInputStream(file)) {
			byte[] header = new byte[1000];
			int k = in.read(header);
			if (k == -1)
				return true;
			return new String(header, 0, k).contains("<type>deck</type");
		} catch (Exception e) {
			return true;
		}
	}

	private void setPartNameIfChanged(String newName) {
		if (!newName.equals(getPartName())) {
			setPartName(newName);
		}
	}

	/**
	 * Sets the tab icon for {@code iconPath}, decorated with the status markers
	 * (bottom-left blue = virtual, centre red = read-only, top-left
	 * green = unsorted or black = boxed, centre letter D = digital, bottom-right red = read-only). The disk icon is never touched; the
	 * composed image is cached and the call is a no-op when the tab already
	 * shows it.
	 */
	private void setTitleImageIfChanged(String iconPath, boolean virtual, boolean readOnly, boolean unsorted,
			boolean boxed, boolean digital) {
		Image img = StatusDots.decorate(iconPath, virtual, readOnly, unsorted, boxed, digital);
		if (img != null && getTitleImage() != img)
			setTitleImage(img);
	}

	protected void updatePartName() {
		// this runs from asyncExec / event callbacks - the tab may have been
		// closed since it was scheduled
		if (getPartControl() == null || getPartControl().isDisposed())
			return;
		String deckId = getDeckId();
		Location location = Location.createLocation(deckId);
		String name = location.getName();
		setPartNameIfChanged(name);
		setTitleToolTip(deckId);

		// name prefix + icon only need the location string + the file on disk - set
		// them immediately, without waiting for `deck` (the CardCollection model
		// object) to finish its async load. On a restart, several deck/sideboard/
		// extra tabs restore at once and only the FOCUSED one's activate() runs
		// promptly; a background tab only gets here later via the async
		// loadInitialInBackground() job, so relying on `deck` left its icon wrong
		// until it was actually clicked. This part never needs `deck` at all.
		//
		// setPartNameIfChanged()/setTitleImageIfChanged() skip the call entirely
		// when the value is already right - updatePartName() runs more than once
		// per tab now (at creation, then again once the deck loads, then again on
		// activate()), and redundant tab-bar geometry changes right around a
		// selection click are a plausible contributor to the tab-strip redraw
		// glitch reported separately.
		// Sideboard / extra get the small 16px icon (told apart by the # / ~
		// prefix), the main deck / collection the big 32px one - but all of them
		// carry the virtual / read-only / unsorted status dots. The flags need
		// the resolved model - harmless (no dots) until it loads, updatePartName()
		// runs again once `deck` is ready.
		boolean member = location.isSideboard() || location.isExtra();
		if (location.isSideboard())
			setPartNameIfChanged("#" + name);
		else if (location.isExtra())
			setPartNameIfChanged("~" + name);
		setTitleImageIfChanged(familyIcon(location, !member), deck != null && deck.isVirtual(),
				deck != null && deck.isReadOnly(), deck != null && deck.isUnsorted(),
				deck != null && deck.isBoxed(), deck != null && deck.isDigital());

		if (deck == null) {
			return;
		}
		updateFamilyActions();
		// used in drop adapter
		getPartControl().setData("deck", deck);
	}

	/** True while the Draw tab of this deck has a game going on: opening the sideboard or the extra list is not offered. */
	private boolean gameInProgress;

	/**
	 * Tells that a game is being played with this deck (or not any more): the Open Sideboard and Open Extra buttons are
	 * greyed while it is, they are not needed to play.
	 */
	public void setGameInProgress(boolean playing) {
		if (gameInProgress == playing)
			return;
		gameInProgress = playing;
		updateFamilyActions();
	}

	/** Whether an Open Sideboard / Open Extra button is enabled: the list exists on disk and no game is being played. */
	static boolean familyActionEnabled(boolean exists, boolean gameInProgress) {
		return exists && !gameInProgress;
	}

	/**
	 * The buttons only ever open an existing sideboard/extra list, they never create one, so each is enabled only when
	 * that sibling already exists on disk (and when no game is being played with this deck).
	 */
	private void updateFamilyActions() {
		if (deck == null)
			return;
		Location main = deck.getLocation().toMainDeck();
		if (deck.getLocation().isSideboard()) {
			// can't open "the sideboard of a sideboard", but jumping straight to
			// this same deck's extra list from here makes sense - if it exists
			if (sideboard != null)
				sideboard.setEnabled(false);
			if (extra != null)
				extra.setEnabled(familyActionEnabled(familyMemberExists(main.toExtra()), gameInProgress));
		} else if (deck.getLocation().isExtra()) {
			if (sideboard != null)
				sideboard.setEnabled(familyActionEnabled(familyMemberExists(main.toSideboard()), gameInProgress));
			if (extra != null)
				extra.setEnabled(false);
		} else {
			if (sideboard != null)
				sideboard.setEnabled(familyActionEnabled(familyMemberExists(main.toSideboard()), gameInProgress));
			if (extra != null)
				extra.setEnabled(familyActionEnabled(familyMemberExists(main.toExtra()), gameInProgress));
		}
	}

	@Override
	public void activate() {
		super.activate();
		updatePartName();
	}

	/** From the tab id, not {@code deck}: the deck model loads in the background, after the actions are built. */
	private boolean isExtraTab() {
		String id = getDeckId();
		return id != null && Location.createLocation(id).isExtra();
	}

	@Override
	protected void fillLocalToolBar(IToolBarManager manager) {
		// both stay in the toolbar everywhere - updatePartName() enables/disables
		// them so you can cross-navigate (sideboard -> extra and back) but never
		// "open the sideboard of a sideboard"
		manager.add(this.sideboard);
		manager.add(this.extra);
		manager.add(new Separator());
		super.fillLocalToolBar(manager);
	}

	@Override
	protected void fillLocalPullDown(IMenuManager manager) {
		super.fillLocalPullDown(manager);
		manager.add(this.sideboard);
		manager.add(this.extra);
	}

	@Override
	public void handleEvent(final CardEvent event) {
		if (getControl() == null || getControl().isDisposed())
			return;
		getControl().getDisplay().asyncExec(new Runnable() {
			@Override
			public void run() {
				if (deck == null || getControl() == null || getControl().isDisposed())
					return;
				Location dataLocation = null;
				if (event.getData() instanceof CardElement) {
					dataLocation = ((CardElement) event.getData()).getLocation();
				}
				if (TRACE_EVENTS)
					MagicLogger.log("DeckView " + getPartName() + " got " + event);
				if (event.getType() == CardEvent.REMOVE_CONTAINER) {
					if (deck.getLocation().equals(dataLocation)) {
						close();
						deck.close();
						deck = null;
						if (TRACE_DECK_CLOSE)
							MagicLogger.log("deck view removing itself");
						return;
					}
					// not this tab's own deck - if it's this deck's sideboard or extra
					// sibling being deleted from elsewhere, the Open Sideboard/Open Extra
					// buttons are only enabled while that file exists, so re-check now
					// instead of leaving them stale until the tab is reactivated
					if (isFamilySibling(dataLocation))
						updatePartName();
				} else if (event.getType() == CardEvent.ADD_CONTAINER) {
					// a sideboard/extra sibling appearing (e.g. re-created) should
					// re-enable its button the same way removal disables it
					if (isFamilySibling(dataLocation))
						updatePartName();
				} else if (event.getType() == CardEvent.UPDATE_CONTAINER) {
					// deck / collection properties changed (virtual, read-only,
					// type, comment) - repaint the tab icon / name and reload so
					// the ownership columns reflect the new virtual flag
					if (deck.getLocation().equals(dataLocation) || deck == event.getSource()) {
						updatePartName();
						reloadData();
					}
				} else if (event.getType() == CardEvent.RENAME_CONTAINER) {
					String secondaryId = getViewSite().getSecondaryId();
					Location srcLocation = (Location) event.getData();
					if (deck.getLocation().equals(srcLocation) || deck == event.getSource()) {
						updatePartName();
						if (!secondaryId.equals(deck.getLocation().getBaseFileName())) {
							// reopen newly named deck, to change secondary id
							openCollection(deck, getSelection());
							close();
							return;
						}
						reloadData();
					}
				} else {
					if (TRACE_EVENTS)
						MagicLogger.log("DeckView leaves the refresh to the list control: " + event);
					// list control will do refresh
				}
			}
		});
	}

	@Override
	protected String getPreferencePageId() {
		// The id is the list's path, under the "Decks" or "Collections" root:
		// that answers right away, even for a tab restored at startup before the
		// library is loaded (the lookup below then found nothing and returned the
		// Deck page - a restored collection got the deck columns and settings)
		String id = getDeckId();
		String byPath = preferencePageIdForPath(id);
		if (byPath != null)
			return byPath;
		if (com.reflexit.magiccards.ui.views.AbstractMagicCardsListControl.TRACE_VIEW_RESTORE)
			com.reflexit.magiccards.core.MagicLogger.info("[view DeckView " + id
					+ "] getPreferencePageId: id under neither root, model lookup (deck loaded=" + (deck != null) + ")");
		// this.deck is only populated once loadInitialInBackground() runs - fall
		// back to a direct (cheap, in-memory) lookup by id for any earlier caller
		CardCollection cc = this.deck;
		if (cc == null)
			cc = DataManager.getInstance().getModelRoot().findCardCollectionById(getDeckId());
		if (cc != null && !cc.isDeck())
			return CollectionViewPreferencePage.class.getName();
		return DeckViewPreferencePage.class.getName();
	}

	/**
	 * The view preference page (and store) of the list with this id, from its
	 * root folder: Collection or Deck page, or null for an id under neither.
	 */
	static String preferencePageIdForPath(String id) {
		if (id == null)
			return null;
		if (id.startsWith(COLLECTIONS_ROOT + "/"))
			return CollectionViewPreferencePage.class.getName();
		if (id.startsWith(DECKS_ROOT + "/"))
			return DeckViewPreferencePage.class.getName();
		return null;
	}

	public CardCollection getCardCollection() {
		return deck;
	}

	@Override
	protected CardCollection getSourceCollection() {
		return deck;
	}

	@Override
	public void refreshView() {
		setStore();
		WaitUtils.asyncExec(() -> updatePartName());
		reloadData();
	}

	protected void setStore() {
		WaitUtils.waitForCondition(() -> (DeckFilteredCardFileStore.getStoreForKey(getDeckId()) != null), 5000, 300);
		getFilteredStore(); // creates the filtered store when it does not exist yet
	}

	public String getDeckId() {
		return getViewSite().getSecondaryId();
	}

	protected void updateViewer() {
		if (getControl().isDisposed())
			return;
		updatePartName();
	}

	@Override
	public String getId() {
		return ID;
	}

	@Override
	public CardFilterDialog getCardFilterDialog() {
		DeckFilterDialog dialog = new DeckFilterDialog(getShell(), getFilterPreferenceStore());
		dialog.setOnApply(getFilterApplyCallback());
		return dialog;
	}
}