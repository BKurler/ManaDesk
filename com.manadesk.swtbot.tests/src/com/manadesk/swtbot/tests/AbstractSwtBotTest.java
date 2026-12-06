/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - setWorkOffline(true) renamed
 *                         setSimulateWebDown(true).
 *     Rémi Dutil (2026) - renamed Magic Assistant references to ManaDesk
 */
package com.manadesk.swtbot.tests;

import java.util.Collection;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swtbot.eclipse.finder.waits.Conditions;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.SWTBot;
import org.eclipse.swtbot.swt.finder.exceptions.WidgetNotFoundException;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.results.Result;
import org.eclipse.swtbot.swt.finder.results.VoidResult;
import org.eclipse.swtbot.swt.finder.utils.internal.Assert;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotMenu;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTableItem;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.eclipse.swtbot.swt.finder.widgets.TimeoutException;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;

import com.manadesk.swtbot.model.SWTMABot;
import com.manadesk.swtbot.utils.SWTAutomationUtils;
import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.Editions;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.sync.WebUtils;
import com.reflexit.magiccards.ui.preferences.MagicDbViewPreferencePage;
import com.reflexit.magiccards.ui.views.MagicDbView;
import com.reflexit.magiccards.ui.views.nav.CardsNavigatorView;
import com.reflexit.magiccards.ui.preferences.PreferenceInitializer;
import com.reflexit.magiccards.ui.views.lib.DeckView;

public abstract class AbstractSwtBotTest {
	protected static SWTMABot bot;

	@BeforeClass
	public static void beforeClass() throws Exception {
		org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences.KEYBOARD_LAYOUT = "EN_US";
		bot = new SWTMABot();
		WebUtils.setSimulateWebDown(true);
		seedCards();
	}

	@Before
	public void setUp() {
		bot.resetPrefs();
		closeStrayDialogs();
		reloadDbView();
	}

	/** The cell of the given row under the column with this header (the column order is a user preference). */
	protected static String cellByHeader(final SWTBotTable table, int row, final String header) {
		// SWTBot's columns() lists the headers in display order (the user can reorder columns), but
		// cell(row, col) takes the creation index: ask the TableColumn widget for its own index.
		int col = UIThreadRunnable.syncExec(new Result<Integer>() {
			@Override
			public Integer run() {
				org.eclipse.swt.widgets.TableColumn[] cols = table.widget.getColumns();
				for (int i = 0; i < cols.length; i++)
					if (header.equals(cols[i].getText()))
						return i;
				return -1;
			}
		});
		trace("cellByHeader(" + header + "): column index = " + col + ", rows = " + table.rowCount());
		if (col < 0)
			throw new WidgetNotFoundException("No column '" + header + "' in " + table.columns());
		return table.cell(row, col);
	}

	// ---- Cards Navigator helpers (the wizards and dialogs of the new decks / collections live in its menus) ----

	/** The node My Cards > path[0] > path[1]... of the Cards Navigator, expanded. */
	protected SWTBotTreeItem navigatorNode(String... path) {
		SWTBotView navView = bot.viewById(CardsNavigatorView.ID);
		navView.setFocus();
		SWTBotTreeItem node = navView.bot().tree().getTreeItem("My Cards");
		node.expand();
		for (String name : path) {
			node = navigatorChild(node, name);
			node.expand();
		}
		return node;
	}

	/** The child of a navigator node whose label starts with prefix (a deck may be labelled " (Active)"). */
	protected static SWTBotTreeItem navigatorChild(SWTBotTreeItem parent, String prefix) {
		for (String name : parent.getNodes())
			if (name.startsWith(prefix))
				return parent.getNode(name);
		throw new WidgetNotFoundException("No node starting with '" + prefix + "' in " + parent.getNodes());
	}

	/** Selects the node, picks the entry of its context menu and returns the dialog it opens. */
	protected SWTBotShell openFromNavigatorMenu(SWTBotTreeItem node, String menuLabel, String shellTitle) {
		node.select();
		node.contextMenu(menuLabel).click();
		SWTBotShell shell = bot.shell(shellTitle);
		shell.activate();
		return shell;
	}

	/** The Text widget that follows the given control (a label, a radio) in its parent. */
	protected SWTBotText textAfter(final Control anchor) {
		Text text = UIThreadRunnable.syncExec(new Result<Text>() {
			@Override
			public Text run() {
				Control[] kids = anchor.getParent().getChildren();
				for (int i = 0; i < kids.length - 1; i++)
					if (kids[i] == anchor && kids[i + 1] instanceof Text)
						return (Text) kids[i + 1];
				return null;
			}
		});
		if (text == null)
			throw new WidgetNotFoundException("No text field after " + anchor);
		return new SWTBotText(text);
	}

	/** Command ids the tests run directly (the OS key events of a real keystroke depend on window focus). */
	protected static final String CMD_INCREASE_COUNT = "com.reflexit.magiccards.ui.commands.increaseCount";

	/**
	 * Runs a workbench command on the active part, like its keyboard shortcut would (the shortcut itself
	 * is a real OS key event: it only works while the test window is the foreground window).
	 */
	protected static void runCommand(final String commandId) {
		trace("runCommand " + commandId);
		UIThreadRunnable.syncExec(new VoidResult() {
			@Override
			public void run() {
				try {
					org.eclipse.ui.handlers.IHandlerService hs = org.eclipse.ui.PlatformUI.getWorkbench()
							.getService(org.eclipse.ui.handlers.IHandlerService.class);
					hs.executeCommand(commandId, null);
				} catch (Exception e) {
					throw new IllegalStateException("command " + commandId + " failed: " + e, e);
				}
			}
		});
	}

	/**
	 * Same as {@link #runCommand(String)} for a command that opens a modal dialog: it is started
	 * asynchronously, so the test can go on and find the dialog.
	 */
	protected static void runCommandAsync(final String commandId) {
		trace("runCommandAsync " + commandId);
		Display.getDefault().asyncExec(new Runnable() {
			@Override
			public void run() {
				try {
					org.eclipse.ui.handlers.IHandlerService hs = org.eclipse.ui.PlatformUI.getWorkbench()
							.getService(org.eclipse.ui.handlers.IHandlerService.class);
					hs.executeCommand(commandId, null);
				} catch (Exception e) {
					trace("command " + commandId + " failed: " + e);
				}
			}
		});
	}

	/** Closes any dialog left open by a previous test (for example an "Error" message), as it would block this one. */
	protected void closeStrayDialogs() {
		for (SWTBotShell sh : bot.shells()) {
			String text = sh.getText();
			if (sh.isOpen() && (text.equals("Error") || text.equals("Warning") || text.equals("Information"))) {
				trace("closing stray dialog: " + text);
				try {
					sh.bot().button("OK").click();
				} catch (RuntimeException e) {
					sh.close();
				}
			}
		}
	}

	/** The text of a table row under the column with this header (creation index, not display index). */
	protected static String itemText(final SWTBotTableItem item, final String header) {
		int col = UIThreadRunnable.syncExec(new Result<Integer>() {
			@Override
			public Integer run() {
				org.eclipse.swt.widgets.TableColumn[] cols = item.widget.getParent().getColumns();
				for (int i = 0; i < cols.length; i++)
					if (header.equals(cols[i].getText()))
						return i;
				return -1;
			}
		});
		if (col < 0)
			throw new WidgetNotFoundException("No table column '" + header + "'");
		return item.getText(col);
	}

	/** The cell of a tree row under the column with this header (creation index, not display index). */
	protected static String treeCell(final SWTBotTreeItem item, final String header) {
		int col = UIThreadRunnable.syncExec(new Result<Integer>() {
			@Override
			public Integer run() {
				org.eclipse.swt.widgets.TreeColumn[] cols = item.widget.getParent().getColumns();
				for (int i = 0; i < cols.length; i++)
					if (header.equals(cols[i].getText()))
						return i;
				return -1;
			}
		});
		if (col < 0)
			throw new WidgetNotFoundException("No tree column '" + header + "'");
		return item.cell(col);
	}

	/** Makes the Scryfall Database view show the (seeded) cards. */
	protected void reloadDbView() {
		try {
			SWTBotView dbView = bot.viewById(MagicDbView.ID);
			dbView.setFocus();
			((MagicDbView) dbView.getViewReference().getView(false)).reloadData();
			bot.sleep(500);
		} catch (RuntimeException e) {
			trace("reloadDbView failed: " + e);
		}
	}

	/** Cards added to the card database for the tests (the test workspace has no downloaded database). */
	private static final java.util.List<MagicCard> SEEDED = new java.util.ArrayList<MagicCard>();

	/** Name, type, collector number, mana cost, oracle text, keywords of the cards seeded in "Alara Reborn". */
	private static final String[][] SEED = { //
			{ "Anathemancer", "Creature \u2014 Zombie Wizard", "42", "{3}{B}", null, null }, //
			{ "Grixis Sojourners", "Creature \u2014 Zombie Ogre", "45", "{3}{B}{R}", null, null }, //
			{ "Esper Cormorants", "Artifact Creature \u2014 Bird", "10", "{3}{U}", "Flying", "Flying" }, //
			{ "Filigree Angel", "Artifact Creature \u2014 Angel", "11", "{5}{W}{W}", "Flying", "Flying" }, //
			// the cards of the decks imported by ImportDeckTest / AnalysersTest
			{ "Jund Hackblade", "Creature \u2014 Goblin Berserker", "100", "{R}{G}", "Haste", "Haste" }, //
			{ "Firewild Borderpost", "Artifact", "101", "{R}{G}", null, null }, //
			{ "Bant Sureblade", "Creature \u2014 Human Soldier", "102", "{G}{W}", null, null }, //
			{ "Swamp", "Basic Land \u2014 Swamp", "103", null, null, null }, //
			{ "Forest", "Basic Land \u2014 Forest", "104", null, null, null }, //
	};

	/** Number of cards seeded in the database. */
	protected static final int SEED_COUNT = SEED.length;

	/**
	 * Puts a few known cards in the card database, so the tests that read rows from it do not depend on a
	 * downloaded Scryfall database. They are removed again in {@link #removeSeedCards()}.
	 */
	protected static void seedCards() {
		Editions editions = Editions.getInstance();
		if (editions.getEditionByName("Alara Reborn") == null)
			editions.addEdition("Alara Reborn", "ARB");
		IDbCardStore<IMagicCard> db = DataManager.getInstance().getMagicDBStore();
		// the test workspace persists: cards left by a run that was stopped before its cleanup would
		// be there twice (same id, same name) and make every import ambiguous
		java.util.List<IMagicCard> stale = new java.util.ArrayList<IMagicCard>();
		for (IMagicCard c : db)
			if (c instanceof MagicCard && ((MagicCard) c).getCardId() != null
					&& ((MagicCard) c).getCardId().startsWith("swtbot-"))
				stale.add(c);
		if (!stale.isEmpty()) {
			trace("removing " + stale.size() + " seeded cards left by an earlier run");
			for (IMagicCard c : stale)
				db.remove(c);
		}
		for (int i = 0; i < SEED.length; i++) {
			MagicCard c = new MagicCard();
			c.setCardId("swtbot-" + i);
			c.setName(SEED[i][0]);
			c.setSet("Alara Reborn");
			c.setType(SEED[i][1]);
			c.setCollNumber(SEED[i][2]);
			if (SEED[i][3] != null)
				c.setCost(SEED[i][3]);
			if (SEED[i][4] != null)
				c.setOracleText(SEED[i][4]);
			if (SEED[i][5] != null)
				c.setProperty(MagicCardField.KEYWORDS, SEED[i][5]);
			c.setRarity("Common");
			db.add(c);
			SEEDED.add(c);
		}
		trace("seeded " + SEEDED.size() + " cards");
	}

	@AfterClass
	public static void removeSeedCards() {
		IDbCardStore<IMagicCard> db = DataManager.getInstance().getMagicDBStore();
		for (MagicCard c : SEEDED)
			db.remove(c);
		SEEDED.clear();
	}

	protected void removeAllDecks() {
		Collection<CardCollection> allDecks = DataManager.getInstance().getModelRoot().getDeckContainer()
				.getAllElements();
		for (CardCollection cardCollection : allDecks) {
			cardCollection.remove();
		}
	}

	protected void editionsFilter(String setName) {
		IPreferenceStore mdbStore = PreferenceInitializer.getFilterStore(MagicDbViewPreferencePage.PPID);
		mdbStore.setValue(Editions.getInstance().getPrefConstantByName(setName), true);
	}

	public void clickMenuItem(final SWTBotMenu menuItem) {
		menuItem.setFocus();
		menuItem.click();
		bot.sleep(100);
		syncExec(new Runnable() {
			@Override
			public void run() {
				Menu menu = menuItem.widget.getParent();
				SWTAutomationUtils.hideMenuRec(menu);
			}
		});
	}

	/** Flip to true to print what the tests are doing (and which shells are open) to the console. */
	public static boolean TRACE_SWTBOT = false;

	public static void trace(String msg) {
		if (TRACE_SWTBOT)
			System.out.println("[swtbot " + new java.text.SimpleDateFormat("HH:mm:ss.SSS").format(new java.util.Date())
					+ "] " + msg);
	}

	/** Titles of every shell currently open, to see which dialog is really in front. */
	public static String shellTitles() {
		return UIThreadRunnable.syncExec(new Result<String>() {
			@Override
			public String run() {
				StringBuilder sb = new StringBuilder();
				for (org.eclipse.swt.widgets.Shell sh : Display.getDefault().getShells())
					if (!sh.isDisposed())
						sb.append('"').append(sh.getText()).append('"').append(sh.isVisible() ? "" : "(hidden)")
								.append(sh == Display.getDefault().getActiveShell() ? "*" : "").append(' ');
				return sb.toString();
			}
		});
	}

	/** Polls (printing the open shells every half second) until a shell with this title is open. */
	public void waitForShell(String title, int timeoutMs) {
		long end = System.currentTimeMillis() + timeoutMs;
		while (System.currentTimeMillis() < end) {
			String titles = shellTitles();
			trace("waitForShell(" + title + "): " + titles);
			if (titles.contains("\"" + title + "\""))
				return;
			bot.sleep(500);
		}
		trace("waitForShell(" + title + "): TIMEOUT");
	}

	public void openFilterShell() {
		trace("openFilterShell: shells before = " + shellTitles());
		trace("openFilterShell: active view = " + bot.activeView().getTitle());
		// The Filter dialog is modal: a plain click() would wait on the UI thread until the dialog
		// closes, hanging the test. Fire the selection from an async runnable instead.
		final org.eclipse.swt.widgets.ToolItem item = bot.activeView().toolbarButton("Opens a Card Filter Dialog").widget;
		Display.getDefault().asyncExec(new Runnable() {
			@Override
			public void run() {
				if (item.isDisposed())
					return;
				org.eclipse.swt.widgets.Event e = new org.eclipse.swt.widgets.Event();
				e.widget = item;
				e.display = item.getDisplay();
				item.notifyListeners(org.eclipse.swt.SWT.Selection, e);
			}
		});
		trace("openFilterShell: button clicked, shells = " + shellTitles());
		waitForShell("Filter", 20000);
		SWTBotShell shell = bot.shell("Filter");
		trace("openFilterShell: Filter shell found");
		shell.activate();
		trace("openFilterShell: Filter shell active, shells = " + shellTitles());
	}

	public boolean ensureViewIsClosed(String id) {
		try {
			SWTBotView view = bot.viewById(id);
			if (view != null) {
				view.close();
				return true;
			}
		} catch (Exception e) {
			// oki
		}
		return false;
	}

	protected void syncExec(final Runnable runnable) {
		Display.getDefault().syncExec(new Runnable() {
			@Override
			public void run() {
				runnable.run();
			}
		});
	}

	/** Opens File > New > Other... > Magic > Deck and fills the name; the wizard stays open. */
	protected SWTBotShell openNewDeckWizard(String deckName) {
		return openNewDeckWizard(deckName, true);
	}

	/** Same, with the Virtual checkbox set as asked (an owned deck is not virtual). */
	protected SWTBotShell openNewDeckWizard(String deckName, boolean wantVirtual) {
		bot.menu("File").menu("New").menu("Other...").click();
		SWTBotShell picker = bot.shell("Select a wizard");
		picker.activate();
		// scope every lookup to the dialog: the navigator tree is behind it
		SWTBot dialog = picker.bot();
		SWTBotTreeItem magic = dialog.tree().getTreeItem("Magic");
		magic.expand();
		magic.getNode("Deck").select();
		dialog.button("Next >").click();
		SWTBotShell shell = bot.shell("New Deck");
		shell.activate();
		shell.bot().textWithLabel("Name:").setText(deckName);
		// the tests need a virtual deck (import is not offered for an owned deck); the wizard remembers
		// the last choice, so set it explicitly
		SWTBotCheckBox virtual = shell.bot().checkBox("Virtual");
		if (virtual.isChecked() != wantVirtual)
			virtual.click();
		return shell;
	}

	public SWTBotView createDeck(String deckName) {
		DataManager.getInstance().getLibraryCardStore();
		// create an empty deck
		SWTBotShell sshell = openNewDeckWizard(deckName);
		sshell.bot().button("Finish").click();
		bot.waitUntil(Conditions.shellCloses(sshell), 5000);
		SWTBotView deckView = bot.viewById(DeckView.ID);
		return deckView;
	}

	/** Picks "Freeform Text" in the wizard's Import Format combo, so auto-detection cannot choose a CSV format. */
	protected void chooseImportFormat(SWTBotShell sshell) {
		try {
			sshell.bot().comboBoxWithLabel("Import Format:").setSelection("Freeform Text");
		} catch (RuntimeException e) {
			trace("chooseImportFormat: cannot set the format: " + e);
		}
	}

	/** Creates a deck named deckName from the clipboard text (New Deck > Import from Clipboard). */
	protected void importDeckFromClipboard(String deckName) {
		SWTBotShell sshell = openNewDeckWizard(deckName);
		sshell.bot().radio("Import from Clipboard").click();
		chooseImportFormat(sshell);
		sshell.bot().button("Next >").click();
		sshell.bot().button("Finish").click();
		bot.waitUntil(Conditions.shellCloses(sshell), 10000);
	}

	/** Creates a deck named deckName from a file (New Deck > Import from File). */
	protected void importDeckFromFile(String deckName, String path) {
		SWTBotShell sshell = openNewDeckWizard(deckName);
		sshell.bot().radio("Import from File").click();
		final Button fileRadio = sshell.bot().radio("Import from File").widget;
		// the file path field is the Text that follows the radio in its parent
		Text fileText = UIThreadRunnable.syncExec(new Result<Text>() {
			@Override
			public Text run() {
				Control[] kids = fileRadio.getParent().getChildren();
				for (int i = 0; i < kids.length - 1; i++)
					if (kids[i] == fileRadio && kids[i + 1] instanceof Text)
						return (Text) kids[i + 1];
				return null;
			}
		});
		new SWTBotText(fileText).setText(path);
		bot.sleep(100);
		chooseImportFormat(sshell);
		sshell.bot().button("Next >").click();
		sshell.bot().button("Finish").click();
		bot.waitUntil(Conditions.shellCloses(sshell), 10000);
	}

	public SWTBotTreeItem getFirstRowInViewTree(SWTBotView view) {
		SWTBot dbbot = view.bot();
		SWTBotTree table = dbbot.tree();
		SWTBotTreeItem row = getTreeItem(table, 0);
		return row;
	}

	public SWTBotTreeItem getTreeItem(SWTBotTree tree, int row) {
		int rowCount = tree.rowCount();
		Assert.isLegal(row < rowCount,
				"The row number (" + row + ") is more than the number of rows(" + rowCount + ") in the tree."); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
		return UIThreadRunnable.syncExec(tree.display, new Result<SWTBotTreeItem>() {
			@Override
			public SWTBotTreeItem run() {
				TreeItem[] items = tree.widget.getItems();
				return new SWTBotTreeItem(items[row]);
			}
		});
	}

	public SWTBotTreeItem selectFirstRowInView(SWTBotView view) {
		view.setFocus();
		SWTBot dbbot = view.bot();
		SWTBotTree table = dbbot.tree();
		table.setFocus();
		SWTBotTreeItem row = getTreeItem(table, 0);
		row.select();
		row.setFocus();
		return row;
	}

	public SWTBotTableItem getFirstRowInViewT(SWTBotView view) {
		SWTBot dbbot = view.bot();
		SWTBotTable table = dbbot.table();
		SWTBotTableItem row = table.getTableItem(0);
		return row;
	}

	public SWTBotTableItem selectFirstRowInViewT(SWTBotView view) {
		view.setFocus();
		SWTBot dbbot = view.bot();
		SWTBotTable table = dbbot.table();
		table.setFocus();
		try {
			new SWTBot().waitUntil(new DefaultCondition() {
				@Override
				public String getFailureMessage() {
					return "Could not find table items";
				}

				@Override
				public boolean test() throws Exception {
					int count = table.rowCount();
					return count != 0;
				}
			});
		} catch (TimeoutException e) {
			throw new WidgetNotFoundException("Timed out waiting for table items", e);
		}
		SWTBotTableItem row = table.getTableItem(0);
		row.select();
		row.setFocus();
		return row;
	}
}
