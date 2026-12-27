/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - setWorkOffline(true) renamed
 *                         setSimulateWebDown(true).
 *     Rémi Dutil (2026) - renamed Magic Assistant references to ManaDesk
 *     Rémi Dutil (2026) - clickAsync / openPreferencePage helpers
 *     Rémi Dutil (2026) - selectFirstRowInView waits for a row; bringToFront for tests using real input
 *     Rémi Dutil (2026) - the Card Navigator has no "My Cards" level
 *     Rémi Dutil (2026) - pressRealKeys: on Linux the shortcuts are real key presses
 *     Rémi Dutil (2026) - activateOnLinux: the tests run while another window has the focus
 */
package com.manadesk.swtbot.tests;

import java.awt.AWTException;
import java.awt.Robot;
import java.awt.event.KeyEvent;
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
import org.eclipse.swtbot.swt.finder.widgets.SWTBotButton;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotMenu;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTableItem;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.eclipse.swtbot.swt.finder.widgets.TimeoutException;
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
		activateOnLinux();
		closeStrayDialogs(); // a dialog left by the previous test would block even the workbench reset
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

	/** The node path[0] > path[1]... of the Cards Navigator ("Decks" or "Collections" first), expanded. */
	protected SWTBotTreeItem navigatorNode(String... path) {
		SWTBotView navView = bot.viewById(CardsNavigatorView.ID);
		navView.setFocus();
		SWTBotTreeItem node = navView.bot().tree().getTreeItem(path[0]);
		node.expand();
		for (int i = 1; i < path.length; i++) {
			node = navigatorChild(node, path[i]);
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

	/** The set of every seeded card. */
	protected static final String SEED_SET = "Alara Reborn";

	/**
	 * A deck list with the set on each line: "2 Forest" becomes "2 Forest (Alara Reborn)". With the set, the
	 * importer finds the card by name and set; a bare name has to be matched by name alone, which the import's
	 * last step cannot do for a card with no set (it asks "cannot resolve N cards"). Most real deck lists name
	 * the set anyway, and these tests are about the wizards, not about that fallback.
	 */
	protected static String withSet(String deckText) {
		StringBuilder sb = new StringBuilder();
		for (String line : deckText.split("\r?\n")) {
			if (line.trim().isEmpty())
				continue;
			sb.append(line.trim()).append(" (").append(SEED_SET).append(")").append("\n");
		}
		return sb.toString();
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

	/** The title of an "Error" / "Problem Occurred" dialog that is open, or null when there is none. */
	protected String errorDialogOpen() {
		for (SWTBotShell shell : bot.shells()) {
			String text = shell.getText();
			if (shell.isOpen() && ("Error".equals(text) || text.startsWith("Problem Occurred")))
				return text;
		}
		return null;
	}

	/**
	 * Presses Finish and waits for the wizard to close. A click on Finish is now and then lost (the page was
	 * still being laid out): when the wizard is still open after 3 s, nothing is running (Finish is enabled) and
	 * no dialog has opened, Finish is pressed again. A "Question" dialog (the import could not resolve cards,
	 * ...) fails the test at once with its text.
	 */
	protected void finishWizard(SWTBotShell wizard, int timeoutMs) {
		long end = System.currentTimeMillis() + timeoutMs;
		long lastClick = 0;
		while (wizard.isOpen() && System.currentTimeMillis() < end) {
			for (final SWTBotShell sh : bot.shells()) {
				if (sh.isOpen() && "Question".equals(sh.getText())) {
					String text = UIThreadRunnable.syncExec(new Result<String>() {
						@Override
						public String run() {
							StringBuilder sb = new StringBuilder();
							collectLabels(sh.widget, sb);
							return sb.toString();
						}
					});
					throw new AssertionError("the wizard asked a question instead of finishing: " + text);
				}
			}
			if (System.currentTimeMillis() - lastClick > 3000) {
				SWTBotButton finish = wizard.bot().button("Finish");
				if (finish.isEnabled()) {
					if (lastClick != 0)
						System.err.println("[swtbot] Finish pressed again: the wizard '" + wizard.getText()
								+ "' did not close after the first click");
					finish.click();
					lastClick = System.currentTimeMillis();
				}
			}
			bot.sleep(200);
		}
		if (wizard.isOpen())
			throw new AssertionError("the shell '" + wizard.getText() + "' did not close in " + timeoutMs + " ms");
	}

	/**
	 * Waits for a wizard to close after Finish. If a "Question" dialog (the import could not resolve some
	 * cards, ...) opens first, the test fails with its text: the wizard would otherwise just never close.
	 */
	protected void waitWizardClosed(SWTBotShell wizard, int timeoutMs) {
		long end = System.currentTimeMillis() + timeoutMs;
		while (wizard.isOpen() && System.currentTimeMillis() < end) {
			for (final SWTBotShell sh : bot.shells()) {
				if (sh.isOpen() && "Question".equals(sh.getText())) {
					String text = UIThreadRunnable.syncExec(new Result<String>() {
						@Override
						public String run() {
							StringBuilder sb = new StringBuilder();
							collectLabels(sh.widget, sb);
							return sb.toString();
						}
					});
					throw new AssertionError("the wizard asked a question instead of finishing: " + text);
				}
			}
			bot.sleep(200);
		}
		if (wizard.isOpen())
			throw new AssertionError("the shell '" + wizard.getText() + "' did not close in " + timeoutMs + " ms");
	}

	private static void collectLabels(org.eclipse.swt.widgets.Control control, StringBuilder sb) {
		if (control instanceof org.eclipse.swt.widgets.Label)
			sb.append(((org.eclipse.swt.widgets.Label) control).getText()).append(" | ");
		if (control instanceof org.eclipse.swt.widgets.Composite)
			for (org.eclipse.swt.widgets.Control child : ((org.eclipse.swt.widgets.Composite) control).getChildren())
				collectLabels(child, sb);
	}

	/**
	 * Closes every dialog or wizard left open by a previous test (an error message, a question, a wizard stuck in
	 * its import), starting with the one in front: it would block this test, and every one after it.
	 */
	protected void closeStrayDialogs() {
		for (int pass = 0; pass < 8; pass++) {
			org.eclipse.swt.widgets.Shell open = UIThreadRunnable.syncExec(new Result<org.eclipse.swt.widgets.Shell>() {
				@Override
				public org.eclipse.swt.widgets.Shell run() {
					Display display = Display.getDefault();
					org.eclipse.swt.widgets.Shell active = display.getActiveShell();
					if (active != null && !active.isDisposed() && active.isVisible() && active.getParent() != null)
						return active;
					// a dialog has a parent shell, the workbench window does not
					for (org.eclipse.swt.widgets.Shell s : display.getShells())
						if (!s.isDisposed() && s.isVisible() && s.getParent() != null)
							return s;
					return null;
				}
			});
			if (open == null)
				return;
			SWTBotShell stray = new SWTBotShell(open);
			trace("closing stray dialog: " + stray.getText());
			System.err.println("[swtbot] closing a dialog left open by the previous test: '" + stray.getText() + "'");
			stray.close();
			bot.sleep(300);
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
	 * downloaded Scryfall database.
	 * <p>
	 * They are seeded once and kept for the whole run: a card the test workspace already holds (the same id)
	 * is reused, not added again. They are never removed in between and added back: the store's
	 * {@code remove(card)} takes a card out of its id index only, so its name index (what an import resolves
	 * "Forest" with) would keep the removed card and ignore the next one with the same id.
	 */
	protected static void seedCards() {
		Editions editions = Editions.getInstance();
		if (editions.getEditionByName("Alara Reborn") == null)
			editions.addEdition("Alara Reborn", "ARB");
		IDbCardStore<IMagicCard> db = DataManager.getInstance().getMagicDBStore();
		java.util.Map<String, MagicCard> existing = new java.util.HashMap<String, MagicCard>();
		int renamed = 0;
		for (IMagicCard c : db) {
			String id = c instanceof MagicCard ? ((MagicCard) c).getCardId() : null;
			if (id == null)
				continue;
			if (id.startsWith("swtbot-"))
				existing.put(id, (MagicCard) c);
			else if (id.contains("swtbot-"))
				renamed++; // "-swtbot-1": the store renamed a duplicate when it loaded the database
		}
		if (renamed > 0)
			throw new IllegalStateException("The test workspace holds " + renamed + " duplicated seeded card(s) from"
					+ " earlier runs. Delete the 'magiccards' folder of the test workspace (for example"
					+ " C:/Dev/junit-workspace/magiccards), or run SwtBotTests.launch, which starts from an empty"
					+ " workspace.");
		int added = 0;
		for (int i = 0; i < SEED.length; i++) {
			MagicCard c = existing.get("swtbot-" + i);
			boolean isNew = c == null;
			if (isNew) {
				c = new MagicCard();
				c.setCardId("swtbot-" + i);
			}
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
			if (isNew) {
				db.add(c);
				added++;
			}
		}
		trace("seeded " + added + " new card(s), " + (SEED.length - added) + " already there");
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

	/** The exception that stopped the last parameterized runCommandAsync, or null. */
	protected static volatile String lastCommandFailure;

	/** {@link #runCommandAsync(String)} for a command with one parameter (e.g. the count of "Move to Active"). */
	protected static void runCommandAsync(final String commandId, final String parameterId, final String value) {
		lastCommandFailure = null;
		trace("runCommandAsync " + commandId + " " + parameterId + "=" + value);
		Display.getDefault().asyncExec(new Runnable() {
			@Override
			public void run() {
				try {
					org.eclipse.core.commands.Command command = org.eclipse.ui.PlatformUI.getWorkbench()
							.getService(org.eclipse.ui.commands.ICommandService.class).getCommand(commandId);
					// not generateCommand: it returns null for a value the command does not list (the count "0")
					org.eclipse.core.commands.ParameterizedCommand pc = new org.eclipse.core.commands.ParameterizedCommand(
							command, new org.eclipse.core.commands.Parameterization[] {
									new org.eclipse.core.commands.Parameterization(command.getParameter(parameterId),
											value) });
					org.eclipse.ui.PlatformUI.getWorkbench().getService(org.eclipse.ui.handlers.IHandlerService.class)
							.executeCommand(pc, null);
				} catch (Exception e) {
					trace("command " + commandId + " failed: " + e);
					lastCommandFailure = String.valueOf(e);
				}
			}
		});
	}

	/**
	 * Presses a push button that opens a modal dialog without blocking the test thread (the dialog's event loop
	 * runs inside the button's own selection event).
	 */
	protected void clickAsync(final SWTBotButton button) {
		final Button widget = button.widget;
		Display.getDefault().asyncExec(new Runnable() {
			@Override
			public void run() {
				if (widget.isDisposed() || !widget.isEnabled())
					return;
				org.eclipse.swt.widgets.Event event = new org.eclipse.swt.widgets.Event();
				event.widget = widget;
				widget.notifyListeners(org.eclipse.swt.SWT.Selection, event);
			}
		});
	}

	/** Window > Preferences, with the ManaDesk page of that name selected; the dialog stays open. */
	protected SWTBotShell openPreferencePage(String pageName) {
		activateOnLinux();
		bot.menu("Window").menu("Preferences").click();
		SWTBotShell dialog = bot.shell("Preferences");
		dialog.activate();
		SWTBotTreeItem root = dialog.bot().tree().getTreeItem("ManaDesk Preferences");
		root.expand();
		root.getNode(pageName).select();
		bot.sleep(300);
		return dialog;
	}

	/**
	 * Opens the New Deck wizard the way a ManaDesk user does - right-click "Decks" in the Cards Navigator,
	 * "New Deck..." (the generic File > New > Other... picker of the Eclipse IDE is not part of ManaDesk) - and
	 * fills the name; the wizard stays open.
	 */
	protected SWTBotShell openNewDeckWizard(String deckName) {
		return openNewDeckWizard(deckName, true);
	}

	/** Same, with the Virtual checkbox set as asked (an owned deck is not virtual). */
	protected SWTBotShell openNewDeckWizard(String deckName, boolean wantVirtual) {
		SWTBotShell shell = openFromNavigatorMenu(navigatorNode("Decks"), "New Deck\u2026", "New Deck");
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
		finishWizard(sshell, 10000);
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
		finishWizard(sshell, 10000);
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
		// the view may still be filling in: wait for the first row
		for (int i = 0; i < 20 && table.rowCount() == 0; i++)
			bot.sleep(250);
		if (table.rowCount() == 0)
			throw new WidgetNotFoundException("No row in the view '" + view.getTitle() + "' after 5 s");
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

	/**
	 * The open dialog (a shell with a parent) that holds a button with this label, waiting up to timeoutMs for it.
	 * Used when the title of the dialog is not known by the test, or can change (the Support dialog title comes
	 * from the hosted configuration).
	 */
	protected SWTBotShell waitForDialogWithButton(String buttonLabel, int timeoutMs) {
		long end = System.currentTimeMillis() + timeoutMs;
		while (System.currentTimeMillis() < end) {
			for (SWTBotShell shell : bot.shells()) {
				boolean dialog = UIThreadRunnable.syncExec(new Result<Boolean>() {
					@Override
					public Boolean run() {
						return !shell.widget.isDisposed() && shell.widget.getParent() != null;
					}
				});
				if (!dialog || !shell.isOpen())
					continue;
				try {
					shell.bot().button(buttonLabel);
					return shell;
				} catch (WidgetNotFoundException e) {
					// not this one
				}
			}
			bot.sleep(200);
		}
		throw new AssertionError("no dialog with a '" + buttonLabel + "' button opened within " + timeoutMs + " ms");
	}

	/** A menu text without mnemonic, accelerator and the trailing ellipsis (three dots or the ellipsis character). */
	private static String plainMenuText(String text) {
		String t = text.replace("&", "");
		int tab = t.indexOf('\t');
		if (tab >= 0)
			t = t.substring(0, tab);
		t = t.replace("\u2026", "...").trim();
		if (t.endsWith("..."))
			t = t.substring(0, t.length() - 3).trim();
		return t.replace('\u2019', '\'').toLowerCase();
	}

	/**
	 * The item at the end of a menu path (Help &gt; What's New..., Window &gt; Show View &gt; Buyer), each label
	 * matched whatever its mnemonic and ellipsis (the platform adds "..." to some labels). Walks the menu bar of
	 * every open window and opens each menu on the way (many are filled when they open). A failure
	 * ({@link WidgetNotFoundException}) lists the items of the menu where the path stopped.
	 */
	protected SWTBotMenu menuItem(final String top, final String... path) {
		activateOnLinux();
		final StringBuilder dump = new StringBuilder();
		final org.eclipse.swt.widgets.MenuItem[] found = new org.eclipse.swt.widgets.MenuItem[1];
		UIThreadRunnable.syncExec(new VoidResult() {
			@Override
			public void run() {
				for (org.eclipse.swt.widgets.Shell shell : Display.getDefault().getShells()) {
					Menu bar = shell.isDisposed() || !shell.isVisible() ? null : shell.getMenuBar();
					if (bar == null)
						continue;
					dump.append("\n  [").append(shell.getText()).append("] ");
					Menu menu = bar;
					String[] labels = new String[path.length + 1];
					labels[0] = top;
					System.arraycopy(path, 0, labels, 1, path.length);
					org.eclipse.swt.widgets.MenuItem item = null;
					for (int level = 0; level < labels.length; level++) {
						item = null;
						dump.append("[");
						for (org.eclipse.swt.widgets.MenuItem candidate : menu.getItems()) {
							dump.append(candidate.getText()).append(" | ");
							if (item == null && plainMenuText(labels[level]).equals(plainMenuText(candidate.getText())))
								item = candidate;
						}
						dump.append("] ");
						if (item == null || level == labels.length - 1)
							break;
						menu = item.getMenu();
						if (menu == null) {
							item = null;
							break;
						}
						menu.notifyListeners(org.eclipse.swt.SWT.Show, new org.eclipse.swt.widgets.Event());
					}
					if (item != null) {
						found[0] = item;
						return;
					}
				}
			}
		});
		if (found[0] == null)
			throw new WidgetNotFoundException("no menu item " + top + " > " + java.util.Arrays.toString(path)
					+ ". The menus (by level): " + dump);
		return new SWTBotMenu(found[0]);
	}

	/**
	 * Asks the system to put the application window in front, for the tests that use the real mouse or keyboard.
	 * The system can refuse while the user works in another application.
	 *
	 * @return true when a window of this application is the active one
	 */
	protected boolean bringToFront() {
		UIThreadRunnable.syncExec(new VoidResult() {
			@Override
			public void run() {
				org.eclipse.swt.widgets.Shell shell = org.eclipse.ui.PlatformUI.getWorkbench()
						.getWorkbenchWindows()[0].getShell();
				shell.setMinimized(false);
				shell.forceActive();
			}
		});
		bot.sleep(500);
		return UIThreadRunnable.syncExec(new Result<Boolean>() {
			@Override
			public Boolean run() {
				return Display.getDefault().getActiveShell() != null;
			}
		});
	}

	/** {@link #activateOnLinux(org.eclipse.swt.widgets.Shell)} for the application window. */
	protected static void activateOnLinux() {
		activateOnLinux(null);
	}

	/**
	 * Linux only: when no window of the application is active (another application took the focus), makes this one
	 * active again. SWT then counts it as active even when the system keeps the focus elsewhere. SWTBot's menus
	 * and the commands that need the active window fail without it.
	 *
	 * @param shell the window to activate, null for the application window
	 */
	protected static void activateOnLinux(final org.eclipse.swt.widgets.Shell shell) {
		if (!"gtk".equals(org.eclipse.swt.SWT.getPlatform()))
			return;
		UIThreadRunnable.syncExec(new VoidResult() {
			@Override
			public void run() {
				if (Display.getDefault().getActiveShell() != null)
					return;
				trace("no active window: activating it again");
				org.eclipse.swt.widgets.Shell target = shell != null ? shell
						: org.eclipse.ui.PlatformUI.getWorkbench().getWorkbenchWindows()[0].getShell();
				if (!target.isDisposed())
					target.forceActive();
			}
		});
	}

	/**
	 * Presses modifier + key like a user. First as a real operating system key event (SWTBot's keyboard); when the
	 * system refuses it ("Could not post keyevent": locked screen, remote session, another window holding the
	 * foreground), the same key events are sent inside the application to the focused control, which the
	 * workbench key bindings handle exactly as they handle a real key press. On Linux the keys are pressed with
	 * {@link #pressRealKeys(int...)}.
	 */
	protected void pressShortcut(int modifier, char key) {
		if (modifier == org.eclipse.swt.SWT.CTRL && Character.isLetter(key)
				&& pressRealKeys(KeyEvent.VK_CONTROL, KeyEvent.getExtendedKeyCodeForChar(key)))
			return;
		try {
			org.eclipse.swtbot.swt.finder.keyboard.KeyboardFactory.getSWTKeyboard()
					.pressShortcut(org.eclipse.swtbot.swt.finder.keyboard.Keystrokes.toKeys(modifier, key));
			return;
		} catch (RuntimeException e) {
			trace("the system refused the key event (" + e.getMessage() + "): sending it inside the application");
		}
		UIThreadRunnable.syncExec(new VoidResult() {
			@Override
			public void run() {
				Control focus = Display.getDefault().getFocusControl();
				if (focus == null || focus.isDisposed())
					return;
				boolean control = (modifier & org.eclipse.swt.SWT.CTRL) != 0;
				int modifierKey = control ? org.eclipse.swt.SWT.CTRL : org.eclipse.swt.SWT.COMMAND;
				// a control key press has a control character on Windows and Linux (Ctrl+C = 0x03)
				char character = control && Character.isLetter(key) ? (char) (Character.toLowerCase(key) - 'a' + 1) : key;
				send(focus, org.eclipse.swt.SWT.KeyDown, modifierKey, (char) 0, 0);
				send(focus, org.eclipse.swt.SWT.KeyDown, Character.toLowerCase(key), character, modifier);
				send(focus, org.eclipse.swt.SWT.KeyUp, Character.toLowerCase(key), character, modifier);
				send(focus, org.eclipse.swt.SWT.KeyUp, modifierKey, (char) 0, modifier);
			}
		});
	}

	/**
	 * Linux only: presses these keys (java.awt.event.KeyEvent codes) together, through the window system like a
	 * keyboard. SWTBot's own key events are lost there after a drag and drop. The application window must be in
	 * front. Needs -Djava.awt.headless=false (see SwtBotTests.launch).
	 *
	 * @return false when nothing was pressed (not Linux, or no access to the keyboard): use SWTBot's keyboard
	 */
	protected static boolean pressRealKeys(int... keyCodes) {
		if (!"gtk".equals(org.eclipse.swt.SWT.getPlatform()))
			return false;
		Robot robot;
		try {
			robot = new Robot();
		} catch (AWTException e) {
			trace("no real key press (" + e.getMessage() + "): using SWTBot's keyboard");
			return false;
		}
		robot.setAutoDelay(60);
		int pressed = 0;
		try {
			for (; pressed < keyCodes.length; pressed++)
				robot.keyPress(keyCodes[pressed]);
		} finally {
			// never leave a key pressed: it is the real keyboard of the user
			while (--pressed >= 0)
				robot.keyRelease(keyCodes[pressed]);
		}
		return true;
	}

	private static void send(Control control, int type, int keyCode, char character, int stateMask) {
		org.eclipse.swt.widgets.Event event = new org.eclipse.swt.widgets.Event();
		event.keyCode = keyCode;
		event.character = character;
		event.stateMask = stateMask;
		control.notifyListeners(type, event);
	}
}
