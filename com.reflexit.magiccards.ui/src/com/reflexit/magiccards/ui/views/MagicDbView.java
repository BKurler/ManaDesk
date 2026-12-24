/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - Ctrl+T C "Copy to..." (location picker) and its "Choose..." entry in "Add to"
 *     Rémi Dutil (2026) - empty-database hint ("run Update Card Database")
 *     Rémi Dutil (2026) - "Add to" greys an owned (non-virtual) deck
 *     Rémi Dutil (2026) - the list control names the database column set itself
 *                         (the split-tree viewer now takes its list's own columns)
 *     Rémi Dutil (2026) - no Group By Condition / Proxy / Ownership for printings (showsCopies())
 *     Rémi Dutil (2026) - getDefaultSortFields(): "Default order" (name, release date, set, number) replaces Unsort
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed generics and removed unused code to fix compilation warnings
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 */
package com.reflexit.magiccards.ui.views;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.part.ShowInContext;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.FileUtils;
import com.reflexit.magiccards.core.model.Editions;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.events.CardEvent;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.core.sync.TextPrinter;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.dialogs.EditMagicCardDialog;
import com.reflexit.magiccards.ui.preferences.MagicDbViewPreferencePage;
import com.reflexit.magiccards.ui.preferences.PreferenceInitializer;
import com.reflexit.magiccards.ui.views.card.CardDescView;
import com.reflexit.magiccards.ui.views.lib.AbstractMyCardsView;
import com.reflexit.magiccards.ui.views.columns.MagicColumnCollection;
import com.reflexit.magiccards.ui.views.columns.MagicDbColumnCollection;

public class MagicDbView extends AbstractSingleControlCardsView {
	public static final String ID = "com.reflexit.magiccards.ui.views.MagicDbView";
	protected MenuManager addToDeck;
	protected IDeckAction copyToDeck;
	protected Action exportDatabase;
	// !!! RD	protected Action edit;

	public MagicDbView() {
	}

	@Override
	public String getHelpId() {
		return MagicUIActivator.helpId("viewmagicdb");
	}

	class MagicDbListControl extends AbstractMagicCardsListControl {
		public MagicDbListControl() {
			super(Presentation.SPLITTREE);
		}

		@Override
		protected boolean showsCopies() {
			return false; // printings: no Condition, Proxy or Ownership to group by
		}

		/** The database has no entry order worth restoring: "Unsort" becomes "Default order" (name, release date, set, number). */
		@Override
		protected com.reflexit.magiccards.core.model.abs.ICardField[] getDefaultSortFields() {
			return com.reflexit.magiccards.ui.preferences.PreferenceInitializer.DB_DEFAULT_SORT;
		}

		@Override
		protected String getPreferencePageId() {
			return MagicDbView.this.getPreferencePageId();
		}

		/** The database's own columns: no per-copy ones (Count, Ownership, Condition...). */
		@Override
		protected MagicColumnCollection createColumnCollection() {
			return new MagicDbColumnCollection(getPreferencePageId());
		}

		@Override
		public void handleEvent(CardEvent event) {
			mcEventHandler(event);
		}

		@Override
		public IFilteredCardStore<?> doGetFilteredStore() {
			return DataManager.getCardHandler().getMagicDBFilteredStore();
		}

		@Override
		public String getStatusMessage() {
			if (((com.reflexit.magiccards.core.model.xml.DbMultiFileCardStore) DataManager.getCardHandler()
					.getMagicDBStore()).isEmpty())
				return "No card database yet - run File ▸ Update Card Database (needs an internet connection).";
			return super.getStatusMessage();
		}
	}

	@Override
	protected AbstractMagicCardsListControl createViewControl() {
		return new MagicDbListControl();
	}

	@Override
	public void setFocus() {
		super.setFocus();
		// the card database lives here - if it hasn't been downloaded yet, put the
		// download prompt in front of the user (deduped by a cooldown in the handler)
		com.reflexit.magiccards.ui.commands.CheckForUpdateDbHandler.promptDownloadIfEmpty();
	}

	@Override
	protected void runDoubleClick() {
		try {
			getViewSite().getWorkbenchWindow().getActivePage().showView(CardDescView.ID);
		} catch (PartInitException e) {
			MagicUIActivator.log(e);
		}
	}

	@Override
	@SuppressWarnings({ "rawtypes", "unchecked" })
	protected void makeActions() {
		super.makeActions();
		this.chooseCopy = new Action("Choose...") {
			@Override
			public void run() {
				chooseCopyDestination();
			}
		};
		this.addToDeck = new MenuManager("Add to");
		this.addToDeck.setRemoveAllWhenShown(true);
		this.addToDeck.addMenuListener(new IMenuListener() {
			@Override
			public void menuAboutToShow(IMenuManager manager) {
				fillDeckMenu(manager, copyToDeck);
				manager.add(new Separator());
				manager.add(chooseCopy);
			}
		});
		copyToDeck = new IDeckAction() {
			@Override
			public void run(String id) {
				IFilteredCardStore fstore = DataManager.getCardHandler().getCardCollectionFilteredStore(id);
				ISelection selection = getSelectionProvider().getSelection();
				if (selection instanceof IStructuredSelection) {
					IStructuredSelection iss = (IStructuredSelection) selection;
					if (!iss.isEmpty()) {
						DataManager dm = DataManager.getInstance();
						dm.copyCards(DataManager.expandGroups(iss.toList()), fstore.getCardStore());
					}
				}
			}
		};
		exportDatabase = new Action("Export Database") {
			@Override
			public void run() {
				exportDatabase();
			}
		};
		/*
		 * !!! RD edit = new Action("Edit...") {
		 * 
		 * @Override public void run() { editCard(); } };
		 */
	}

	private Action chooseCopy;

	/** Ctrl+T C: copy the selected database cards to a deck / collection picked in the location dialog. */
	void chooseCopyDestination() {
		ktrace("chooseCopyDestination called");
		try {
			chooseCopyDestination0();
		} catch (Throwable e) {
			MagicUIActivator.log(e);
			MessageDialog.openError(getShell(), "Error", String.valueOf(e));
		}
	}

	private void chooseCopyDestination0() {
		ISelection selection = getSelectionProvider().getSelection();
		ktrace("chooseCopyDestination selection=" + selection);
		if (!(selection instanceof IStructuredSelection) || selection.isEmpty()) {
			MessageDialog.openInformation(getShell(), "Nothing selected", "Select the cards first.");
			return;
		}
		String id = pickDestination("Select the deck or collection to copy the selected cards to.",
				DeckMenuKind.COPY);
		if (id == null)
			return;
		try {
			copyToDeck.run(id);
		} catch (Exception e) {
			MessageDialog.openError(getShell(), "Error", e.getMessage());
		}
	}

	@Override
	protected void setGlobalHandlers(IActionBars bars) {
		super.setGlobalHandlers(bars);
		activateActionHandler(chooseCopy, AbstractMyCardsView.CMD_COPY_TO);
	}

	/** Database cards are never owned: adding them to an owned (non-virtual) deck would create owned cards. */
	@Override
	protected String deckDestinationVeto(CardCollection dest, DeckMenuKind kind) {
		if (dest != null && dest.isDeck() && !dest.isVirtual())
			return "owned deck: move cards in";
		return super.deckDestinationVeto(dest, kind);
	}

	protected void editCard() {
		IStructuredSelection selection = (IStructuredSelection) getSelectionProvider().getSelection();
		Object el = selection.getFirstElement();
		if (el instanceof MagicCard) {
			MagicCard card = (MagicCard) el;
			new EditMagicCardDialog(getShell(), card).open();
		}
	}

	protected void exportDatabase() {
		@SuppressWarnings("unchecked")
		ICardStore<IMagicCard> store = (ICardStore<IMagicCard>) getFilteredStore().getCardStore();
		String curset = null;
		File dir = new File("/tmp/madatabase");
		FileUtils.deleteTree(dir);
		dir.mkdirs();
		Editions editions = Editions.getInstance();
		PrintStream ps = null;
		for (IMagicCard magicCard : store) {
			IMagicCard card = magicCard;
			if (card instanceof MagicCard) {
				String set = card.getSet();
				if (set != curset) {
					if (ps != null) {
						ps.close();
					}
					boolean header = false;
					try {
						String abbr = editions.getEditionByName(set).getBaseFileName();
						File file = new File(dir, abbr + ".txt");
						if (!file.exists())
							header = true;
						FileOutputStream fileOutputStream = new FileOutputStream(file, true);
						ps = new PrintStream(fileOutputStream);
					} catch (Exception e) {
						System.err.println("while exporting " + card + " " + set);
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
					if (header)
						TextPrinter.printHeader(ps);
					curset = set;
				}
				MagicCard mc = ((MagicCard) card).cloneCard();
				mc.setLegalityMap(null);
				mc.setDbPrice(0);
				TextPrinter.print(mc, ps);
			}
		}
		if (ps != null) {
			ps.close();
		}
		try {
			Editions.getInstance().save(new File(dir, "editions.txt"));
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		MessageDialog.openInformation(getShell(), "Location", "Database is stored in " + dir);
	}

	@Override
	protected void fillLocalPullDown(IMenuManager manager) {
		super.fillLocalPullDown(manager);
		if (MagicUIActivator.TRACE_EXPORT)
			manager.add(exportDatabase); // this is for internal use only
	}

	@Override
	protected void fillContextMenu(IMenuManager manager) {
		super.fillContextMenu(manager);
		manager.add(this.addToDeck);
		manager.add(this.actionCopy);
		// !!! RD		manager.add(this.edit);
	}

	@Override
	protected String getPreferencePageId() {
		return MagicDbViewPreferencePage.PPID;
	}

	@Override
	public String getId() {
		return ID;
	}

	@Override
	public boolean show(ShowInContext context) {
		ArrayList<Object> l = new ArrayList<>();
		for (Object o : ((IStructuredSelection) context.getSelection()).toList()) {
			if (o instanceof IMagicCard) {
				l.add(((IMagicCard) o).getBase());
			}
		}
		if (l.size() > 0) {
			getSelectionProvider().setSelection(new StructuredSelection(l));
			if (getSelection().isEmpty()) {
				if (MessageDialog.openQuestion(getShell(), "Error", "Cards are not visible, reset filter?")) {
					PreferenceInitializer.setToDefault(getFilterPreferenceStore());
					AbstractMagicCardsListControl lcon = (AbstractMagicCardsListControl) getMagicControl();
					lcon.syncQuickFilter();
					lcon.setNextSelection(new StructuredSelection(l));
					lcon.syncFilter();
					lcon.loadData(null);
				}
			}
		}
		return true;
	}
}