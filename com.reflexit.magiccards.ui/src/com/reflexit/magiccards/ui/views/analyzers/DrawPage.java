/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - End Turn also works when playing alone
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.analyzers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ControlContribution;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.dialogs.IInputValidator;
import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Spinner;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.ui.views.ViewPageGroup;
import com.reflexit.magiccards.ui.views.lib.DeckView;
import com.reflexit.magiccards.ui.views.IViewPage;
import com.reflexit.magiccards.core.model.DeckAccessories;
import com.reflexit.magiccards.core.model.GameCounters;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.PlayerMarkers;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.MagicCardGame.MagicCardGameField;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.core.model.abs.ICardCountable;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.core.model.storage.MemoryCardStore;
import com.reflexit.magiccards.core.model.storage.PlayingDeck;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.actions.ImageAction;
import com.reflexit.magiccards.ui.views.IMagicViewer;
import com.reflexit.magiccards.ui.views.LazyTableViewer;
import com.reflexit.magiccards.ui.views.columns.AbstractColumn;
import com.reflexit.magiccards.ui.views.columns.ColumnCollection;
import com.reflexit.magiccards.ui.views.columns.CostColumn;
import com.reflexit.magiccards.ui.views.columns.GenColumn;
import com.reflexit.magiccards.ui.views.columns.GroupColumn;
import com.reflexit.magiccards.ui.views.columns.PowerColumn;
import com.reflexit.magiccards.ui.views.columns.StringEditingSupport;
import com.reflexit.magiccards.ui.views.columns.TypeColumn;
import com.reflexit.magiccards.ui.views.tabletop.TableTopCanvas;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout;
import com.reflexit.magiccards.ui.views.tabletop.TableTopViewer;

public class DrawPage extends AbstractDeckListPage {
	private PlayingDeck playdeck = new PlayingDeck(new MemoryCardStore<>());
	private Action shuffle;
	private Action reset;
	private Action mulligan;
	private Action draw;
	protected ColumnCollection columns;
	private Action play;
	private Action returnh;
	private ZoneAction libtop;
	private ZoneAction exile;
	private ZoneAction stack;
	/** the deck was attached and no game started yet: the game type is asked once the tab is shown */
	private boolean promptPending;
	private ZoneAction kill;
	private Action scry;
	private ZoneAction libbottom;
	private ImageAction showlib;
	private ImageAction unsort;
	private ImageAction showgrave;
	private ImageAction showexile;
	private ImageAction newturn;
	private ImageAction endturn;
	private ImageAction tap;
	private SpinnerContributionItem spinner;
	private PilesSpacer spacer;
	private LibrarySearch librarySearch;
	private ImageAction toggleView;
	private boolean disposing;
	/** the Draw pages that have been shown (UI thread only): the ones one can play against */
	private static final List<DrawPage> LIVE = new ArrayList<>();

	/** The Draw tabs that were shown (and are not closed). */
	static List<DrawPage> livePages() {
		return new ArrayList<>(LIVE);
	}
	/** the page of the deck played against, or null */
	private DrawPage opponentPage;
	private MenuManager drawMenu;
	private static final Zone[] SHOWABLE = { Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE };
	private final List<ZoneAction> zoneActions = new java.util.ArrayList<>();
	/** true: the cards are shown as images on a table; false: as a list */
	private boolean tableTop = SHOW_LIST_VERSION
			? !MagicUIActivator.getDefault().getPreferenceStore().getBoolean(PREF_TABLE_OFF)
			: true;
	/**
	 * The list version of the Draw tab is hidden for now (its counters, markers... do not work): the table is the only
	 * view and the toggle is not offered. The code is kept; set to true to get the toggle back.
	 */
	static final boolean SHOW_LIST_VERSION = false;
	/** the zones the user asked to see spread out (the toggles of the toolbar) */
	private final Set<Zone> shownZones = EnumSet.noneOf(Zone.class);
	public static final String ID = DrawPage.class.getName();
	private static final String PREF_TABLE_OFF = ID + ".tableTopOff";
	private static final String PREF_ARRANGEMENT = ID + ".tableArrangement";

	class SpinnerContributionItem extends ControlContribution {
		private Spinner control;
		private int value = 20;

		public void setValue(int x) {
			value = x;
			if (control != null)
				control.setSelection(x);
		}

		public int getValue() {
			return value;
		}

		protected SpinnerContributionItem(String id) {
			super(id);
		}

		@Override
		protected Control createControl(Composite parent) {
			control = new Spinner(parent, SWT.BORDER);
			control.addModifyListener(new ModifyListener() {
				@Override
				public void modifyText(ModifyEvent e) {
					value = control.getSelection();
					control.setToolTipText("Life Counter " + value);
				}
			});
			control.setValues(value, 0, 99, 0, 1, 10);
			control.setToolTipText("Life Counter " + value);
			return control;
		}

		public Spinner getControl() {
			return control;
		}
	}

	/**
	 * An empty item at the end of the toolbar of the right table of two tables side by side: the toolbar of a view is
	 * at the right of its tab row, and the buttons must end at the right side of the battlefield, not above the piles.
	 */
	class PilesSpacer extends ControlContribution {
		private Composite control;
		private int width;

		protected PilesSpacer() {
			super("pilesSpacer");
		}

		@Override
		protected Control createControl(Composite parent) {
			control = new Composite(parent, SWT.NONE) {
				@Override
				public org.eclipse.swt.graphics.Point computeSize(int wHint, int hHint, boolean changed) {
					return new org.eclipse.swt.graphics.Point(width, 1);
				}
			};
			return control;
		}

		@Override
		protected int computeWidth(Control c) {
			return width;
		}

		void setWidth(int w) {
			if (width == w)
				return;
			width = w;
			if (control == null || control.isDisposed())
				return;
			org.eclipse.swt.widgets.ToolBar bar = control.getParent() instanceof org.eclipse.swt.widgets.ToolBar
					? (org.eclipse.swt.widgets.ToolBar) control.getParent()
					: null;
			if (bar == null)
				return;
			for (org.eclipse.swt.widgets.ToolItem item : bar.getItems())
				if (item.getControl() == control)
					item.setWidth(Math.max(w, 1));
			bar.requestLayout();
		}
	}

	/** The search box of the toolbar: it filters the cards of the library, graveyard or exile shown spread out (to find a land...). */
	class LibrarySearch extends ControlContribution {
		private org.eclipse.swt.widgets.Text control;
		private String text = "";

		protected LibrarySearch() {
			super("librarySearch");
		}

		@Override
		protected Control createControl(Composite parent) {
			control = new org.eclipse.swt.widgets.Text(parent, SWT.BORDER | SWT.SEARCH | SWT.ICON_CANCEL);
			control.setMessage("Search the shown zone...");
			control.setToolTipText("Show only the cards of the library, graveyard or exile that match: words of the name"
					+ " or of the type (land, forest, legendary...); o:word looks in the rules text."
					+ " Needs Show Library, Show Graveyard or Show Exile.");
			control.setText(text);
			control.setEnabled(anyStripShown());
			control.addModifyListener(e -> {
				text = control.getText();
				applyLibrarySearch();
			});
			return control;
		}

		@Override
		protected int computeWidth(Control c) {
			return 160;
		}

		String getText() {
			return text;
		}

		/** The box is usable while the library is shown; hiding the library clears the search. */
		void setActive(boolean active) {
			if (!active)
				text = "";
			if (control == null || control.isDisposed())
				return;
			control.setEnabled(active);
			if (!active)
				control.setText("");
			else
				control.setFocus();
		}
	}

	private void applyLibrarySearch() {
		if (getViewer() instanceof TableTopViewer)
			((TableTopViewer) getViewer()).getCanvas()
					.setLibraryFilter(librarySearch == null ? "" : librarySearch.getText());
	}

	public DrawPage() {
		this.columns = new ColumnCollection() {
			@Override
			protected void createColumns(List<AbstractColumn> columns) {
				columns.add(new GroupColumn(true, true, false));
				columns.add(new GenColumn(MagicCardGameField.DRAWID, "DrawId") {
					@Override
					public int getColumnWidth() {
						return 20;
					}
				});
				columns.add(new CostColumn());
				columns.add(new TypeColumn());
				columns.add(new PowerColumn(MagicCardField.POWER, "P", "Power"));
				columns.add(new PowerColumn(MagicCardField.TOUGHNESS, "T", "Toughness"));
				columns.add(new GenColumn(MagicCardGameField.ZONE, "Zone"));
				columns.add(new GenColumn(MagicCardGameField.TAPPED, "Tapped"));
				columns.add(new GenColumn(MagicCardGameField.NOTE, "Notes") {
					@Override
					public EditingSupport getEditingSupport(final ColumnViewer viewer) {
						return new StringEditingSupport(viewer, this);
					}
				});
			}
		};
	}

	@Override
	public IMagicViewer createViewer(Composite parent) {
		if (tableTop) {
			TableTopViewer v = new TableTopViewer(parent);
			v.setExpandedZones(shownZones);
			v.addDoubleClickListener(e -> quickMove());
			v.setDefaultActionText(this::defaultActionText);
			v.getCanvas().setCounterListener(this::editCounter);
			// local keys on the selected cards, only while the table has the focus (they are not workbench commands)
			v.getCanvas().setShortcut('p', () -> runShortcut(play));
			v.getCanvas().setShortcut('s', () -> runShortcut(stack));
			v.getCanvas().setShortcut('h', () -> runShortcut(returnh));
			v.getCanvas().setShortcut('g', () -> runShortcut(kill));
			v.getCanvas().setShortcut('e', () -> runShortcut(exile));
			v.getCanvas().setShortcut('t', () -> runShortcut(tap));
			v.getCanvas().setShortcut('l', () -> runShortcut(libtop));
			v.getCanvas().setShortcut('b', () -> runShortcut(libbottom));
			v.getCanvas().setShortcut('\r', this::quickMove);
			v.getCanvas().setMarkerListener(this::editMarker);
			v.getCanvas().addListener(SWT.Resize, e -> alignWithBattlefield());
			if (librarySearch != null)
				v.getCanvas().setLibraryFilter(librarySearch.getText());
			if (opponentPage != null) {
				v.getCanvas().setOpponentName(opponentPage.deckLabel());
				v.getCanvas().setPilesLeft(getDeckView() != null && DrawTableLayout.isLeft(getDeckView()));
				v.getCanvas().setHandOnTop(getDeckView() != null && DrawTableLayout.isTop(getDeckView()));
			}
			// the big button at the right of the library (the actions may not exist yet: they are looked at when used)
			v.getCanvas().setNextTurnListener(() -> {
				if (newturn != null && newturn.isEnabled())
					newturn.run();
			});
			v.getCanvas().setDrawListener(() -> {
				if (draw != null && draw.isEnabled())
					draw.run();
			});
			v.getCanvas().setEndTurnListener(() -> {
				if (endturn != null && endturn.isEnabled())
					endturn.run();
			});
			if (newturn != null)
				v.getCanvas().setNextTurnLook(newturn.getImageDescriptor(), newturn.getToolTipText());
			if (draw != null)
				v.getCanvas().setDrawLook(draw.getImageDescriptor(), draw.getToolTipText());
			if (endturn != null)
				v.getCanvas().setEndTurnLook(endturn.getImageDescriptor(), endturn.getToolTipText());
			return v;
		}
		return new LazyTableViewer(parent, columns);
	}

	/** The menu action that a double click does with the selection (shown in bold in the menu), or null. */
	private String defaultActionText() {
		List<IMagicCard> cards = getCardSelection();
		if (cards.isEmpty() || !(cards.get(0) instanceof MagicCardGame))
			return null;
		if (((MagicCardGame) cards.get(0)).getZone() == Zone.BATTLEFIELD)
			return tap.getText();
		Zone target = quickTarget((MagicCardGame) cards.get(0));
		if (!playdeck.canZone(cards, target))
			return null;
		return target == Zone.HAND ? returnh.getText()
				: target == Zone.GRAVEYARD ? kill.getText() : target == Zone.STACK ? stack.getText() : play.getText();
	}

	/**
	 * Where a double click sends a card: from the hand, a spell goes on the stack (a land is played on the battlefield);
	 * from the stack, a permanent resolves onto the battlefield and an instant or a sorcery goes to the graveyard;
	 * otherwise see {@link #quickTarget(Zone)}.
	 */
	static Zone quickTarget(MagicCardGame card) {
		if (card.getZone() == Zone.HAND)
			return card.isLand() ? Zone.BATTLEFIELD : Zone.STACK;
		if (card.getZone() == Zone.STACK)
			return card.isPermanentCard() ? Zone.BATTLEFIELD : Zone.GRAVEYARD;
		return quickTarget(card.getZone());
	}

	/**
	 * Where a double click sends a card that is not on the battlefield (there it taps): a card of the library goes
	 * to the hand (it is drawn), the others are played.
	 */
	static Zone quickTarget(Zone from) {
		return from == Zone.LIBRARY ? Zone.HAND : Zone.BATTLEFIELD;
	}

	/** A local key: does the action on the selected cards when it applies to them. */
	private void runShortcut(Action action) {
		if (action != null && action.isEnabled() && !getCardSelection().isEmpty())
			action.run();
	}

	/** The key shown at the right of an action in the menus (a hint: the key is handled by the table itself). */
	private static void hintKey(Action action, String key) {
		if (action != null)
			action.setText(action.getText() + "\t" + key);
	}

	/** Double click on a card: a card of the hand is played, a card of the battlefield is tapped or untapped. */
	private void quickMove() {
		List<IMagicCard> cards = getCardSelection();
		if (cards.isEmpty() || !(cards.get(0) instanceof MagicCardGame))
			return;
		Zone zone = ((MagicCardGame) cards.get(0)).getZone();
		if (zone == Zone.BATTLEFIELD)
			playdeck.tap(cards);
		else if (playdeck.canZone(cards, quickTarget((MagicCardGame) cards.get(0))))
			playdeck.toZone(cards, quickTarget((MagicCardGame) cards.get(0)));
		else
			return;
		fullReload();
	}

	/**
	 * Shows or hides the spread out strip of a zone. The three zones (library, graveyard, exile) use the same place
	 * of the display: showing one replaces the one shown.
	 */
	private void setShown(Zone zone, boolean show) {
		boolean libraryWasShown = shownZones.contains(Zone.LIBRARY);
		if (show) {
			for (Zone other : SHOWABLE) {
				if (other != zone) {
					playdeck.showZone(other, false);
					shownZones.remove(other);
				}
			}
		}
		playdeck.showZone(zone, show);
		if (show)
			shownZones.add(zone);
		else
			shownZones.remove(zone);
		showlib.setChecked(shownZones.contains(Zone.LIBRARY));
		if (librarySearch != null) {
			if (show)
				librarySearch.setActive(false); // another zone replaces the one shown: a new search
			librarySearch.setActive(anyStripShown());
			applyLibrarySearch();
		}
		showgrave.setChecked(shownZones.contains(Zone.GRAVEYARD));
		showexile.setChecked(shownZones.contains(Zone.EXILE));
		if (getViewer() instanceof TableTopViewer)
			((TableTopViewer) getViewer()).setExpandedZones(shownZones);
		if (shouldOfferShuffle(libraryWasShown, shownZones.contains(Zone.LIBRARY),
				playdeck.countInZone(Zone.LIBRARY))) {
			if (MessageDialog.openQuestion(getControl().getShell(), "Shuffle Library",
					"You have looked at the library. Shuffle it now?"))
				playdeck.shuffleLibrary();
		}
	}

	/** The search box is usable while the library, the graveyard or the exile is spread out. */
	private boolean anyStripShown() {
		for (Zone z : SHOWABLE)
			if (shownZones.contains(z))
				return true;
		return false;
	}

	/** Shuffling is offered when the library was on the screen and is not any more, and has cards to mix. */
	static boolean shouldOfferShuffle(boolean wasShown, boolean nowShown, int cardsInLibrary) {
		return wasShown && !nowShown && cardsInLibrary > 1;
	}

	/** Switches between the table top (images) and the list. */
	private void switchView(boolean toTableTop) {
		tableTop = toTableTop;
		MagicUIActivator.getDefault().getPreferenceStore().setValue(PREF_TABLE_OFF, !toTableTop);
		recreateViewer();
		syncViewActions();
	}

	private void syncViewActions() {
		if (unsort != null)
			unsort.setEnabled(!tableTop);
		if (actionShowFind != null)
			actionShowFind.setEnabled(!tableTop);
	}

	@Override
	protected final void updateStatus() {
		setStatus(getStatusMessage());
		setWarning(false);
	}

	@Override
	protected String getPreferencePageId() {
		return getClass().getName();
	}

	@Override
	public String getStatusMessage() {
		if (getCardStore() == null)
			return "";
		if (!playdeck.isStarted())
			return "No game started. Use New Game to start one.";
		int cards = playdeck.countDrawn();
		int total = ((ICardCountable) getCardStore()).getCount();
		String res = "Drawn " + cards + " of " + total + ". Turn " + playdeck.getTurn() + ".";
		for (Zone zone : Zone.values()) {
			res += zoneStatus(zone);
		}
		return res;
	}

	private String zoneStatus(Zone zone) {
		int g = playdeck.countInZone(zone);
		String zoneStr = "";
		if (g != 0)
			zoneStr = " " + zone.getLabel() + " " + g + ".";
		return zoneStr;
	}

	@Override
	public IFilteredCardStore<?> doGetFilteredStore() {
		return playdeck;
	}

	@Override
	public ICardStore<IMagicCard> getCardStore() {
		return super.getCardStore();
	}

	@Override
	protected void loadInitial() {
		setQuickFilterVisible(false);
	}

	public String getId() {
		return ID;
	}

	@Override
	public void fillLocalPullDown(IMenuManager manager) {
		if (SHOW_LIST_VERSION) {
			manager.add(toggleView);
			manager.add(new Separator());
		}
		manager.add(this.unsort);
		manager.add(this.shuffle);
		manager.add(reset);
		manager.add(mulligan);
		manager.add(tableMenu());
		manager.add(new Separator());
		manager.add(newturn);
		manager.add(draw);
		manager.add(endturn);
		manager.add(scry);
		manager.add(new Separator());
		manager.add(showlib);
		manager.add(showgrave);
		manager.add(showexile);
		// no Refresh here: the view has its own
	}

	@Override
	public void fillLocalToolBar(IToolBarManager manager) {
		manager.add(spinner);
		manager.add(new Separator());
		if (SHOW_LIST_VERSION) {
			manager.add(toggleView);
			manager.add(new Separator());
		}
		manager.add(showlib);
		manager.add(showgrave);
		manager.add(showexile);
		manager.add(librarySearch);
		manager.add(new Separator());
		manager.add(newturn);
		manager.add(draw);
		manager.add(endturn);
		manager.add(reset);
		manager.add(mulligan);
		manager.add(new Separator());
		manager.add(actionShowFind);
		manager.add(spacer);
		// no Refresh here: the view has its own
	}

	/**
	 * The right-click menu of the cards is the Draw actions only. The shared menu of the deck view is not used: it
	 * also gets the contributions of the whole application (copy, move, split...), which have no meaning in a game.
	 */
	@Override
	public boolean hookContextMenu(MenuManager shared) {
		IMagicViewer v = viewer;
		if (v == null)
			return false;
		if (drawMenu != null)
			drawMenu.dispose();
		drawMenu = new MenuManager("#PopupMenu-Draw");
		drawMenu.setRemoveAllWhenShown(true);
		drawMenu.addMenuListener(this::fillContextMenu);
		return v.hookContextMenu(drawMenu);
	}

	@Override
	public void fillContextMenu(IMenuManager manager) {
		syncActionStates();
		manager.add(play);
		manager.add(stack);
		manager.add(returnh);
		manager.add(libtop);
		manager.add(libbottom);
		manager.add(exile);
		manager.add(kill);
		manager.add(tap);
		MenuManager counters = countersMenu(getCardSelection());
		if (counters != null)
			manager.add(counters);
		Action remove = removeTokens(getCardSelection());
		if (remove != null)
			manager.add(remove);
		// what concerns the zone under the mouse (library, graveyard, exile)
		Zone z = viewer instanceof TableTopViewer ? ((TableTopViewer) viewer).getCanvas().getContextZone() : null;
		if (z != Zone.LIBRARY && z != Zone.GRAVEYARD && z != Zone.EXILE) // not the piles: they have their own menu
			addTableMenus(manager);
		if (z == Zone.LIBRARY || z == Zone.GRAVEYARD || z == Zone.EXILE) {
			manager.add(new Separator());
			IAction sh = showHideAction(z);
			// nothing to show in an empty zone (it can still be hidden)
			sh.setEnabled(shownZones.contains(z) || playdeck.countInZone(z) > 0);
			manager.add(sh);
		}
		if (z == Zone.LIBRARY) {
			manager.add(draw);
			manager.add(scryMenu());
			manager.add(shuffle);
		}
	}

	/** Show X, or Hide X when it is shown: it is the action of the toolbar button, said the way it applies now. */
	private IAction showHideAction(Zone zone) {
		boolean shown = shownZones.contains(zone);
		ImageAction base = zone == Zone.LIBRARY ? showlib : zone == Zone.GRAVEYARD ? showgrave : showexile;
		Action a = new Action(showHideLabel(zone, shown)) {
			@Override
			public void run() {
				setShown(zone, !shown);
				fullReload();
			}
		};
		a.setImageDescriptor(base.getImageDescriptor());
		return a;
	}

	/** Traces what the menu of the table found (tokens, emblems, markers). */
	static boolean TRACE_TABLE = false;

	/** A counter badge was clicked: asks for the number (0 removes the counters). */
	private void editCounter(MagicCardGame card, String kind, org.eclipse.swt.graphics.Point below) {
		int n = askNumber("Number of " + kind + " counters on " + card.getName() + " (0 removes them):",
				card.getCounter(kind), below);
		if (n >= 0) {
			card.setCounter(kind, n);
			fullReload();
		}
	}

	/** A marker of the player was clicked: a number to type for energy, experience and poison, else it is removed. */
	private void editMarker(String kind, org.eclipse.swt.graphics.Point below) {
		if (!PlayerMarkers.isNumeric(kind)) {
			playdeck.setMarker(kind, 0);
			fullReload();
			return;
		}
		int n = askNumber("Number of " + PlayerMarkers.label(kind).toLowerCase(java.util.Locale.ROOT)
				+ " counters (0 removes them):", playdeck.getMarker(kind), below);
		if (n >= 0) {
			playdeck.setMarker(kind, n);
			fullReload();
		}
	}

	/** Asks for a number from 0 to 99 in a dialog placed close to what was clicked; -1 when cancelled. */
	private int askNumber(String message, int initial, org.eclipse.swt.graphics.Point below) {
		InputDialog d = new InputDialog(getControl().getShell(), "Counters", message, String.valueOf(initial),
				new IInputValidator() {
					@Override
					public String isValid(String text) {
						return parseCountOrZero(text) >= 0 ? null : "Enter a number from 0 to 99";
					}
				}) {
			@Override
			protected org.eclipse.swt.graphics.Point getInitialLocation(org.eclipse.swt.graphics.Point size) {
				// close to what was clicked, inside the screen
				org.eclipse.swt.widgets.Monitor m = getShell().getDisplay().getPrimaryMonitor();
				for (org.eclipse.swt.widgets.Monitor mon : getShell().getDisplay().getMonitors())
					if (mon.getBounds().contains(below))
						m = mon;
				return dialogLocation(m.getClientArea(), below, size);
			}
		};
		return d.open() == InputDialog.OK ? parseCountOrZero(d.getValue()) : -1;
	}

	/** The cards that tell what a game can make or track: the deck and its sideboard, else the cards of the game. */
	private static List<IMagicCard> accessoryCards(PlayingDeck game) {
		List<IMagicCard> cards = new ArrayList<>();
		Location loc = game.getLocation();
		ICardStore<IMagicCard> main = loc == null ? null : DataManager.getInstance().getCardStore(loc.toMainDeck());
		if (main != null)
			cards.addAll(main.getCards());
		ICardStore<IMagicCard> side = loc == null ? null : DataManager.getInstance().getCardStore(loc.toSideboard());
		if (side != null)
			cards.addAll(side.getCards());
		if (cards.isEmpty()) {
			for (MagicCardGame g : game.getList()) {
				if (!g.isToken())
					cards.add(g.getBase());
			}
		}
		return cards;
	}

	/** What the deck can make or track: its tokens, emblems and markers (those of the opponent's too). */
	private DeckAccessories.Result accessories() {
		// the same cards as the Accessories tab: the deck and its sideboard (the tokens of the cards in play are the same)
		List<IMagicCard> cards = accessoryCards(playdeck);
		// playing against another deck: its counters, tokens and markers are available too
		if (playdeck.getOpponent() != null)
			cards.addAll(accessoryCards(playdeck.getOpponent()));
		Location loc = playdeck.getLocation();
		if (TRACE_TABLE)
			System.err.println("[Draw] accessories of " + cards.size() + " cards of " + loc);
		IDbCardStore<IMagicCard> db = DataManager.getCardHandler().getMagicDBStore();
		return DeckAccessories.compute(cards, db);
	}

	/** Tokens, emblems and markers: offered where the cards are played, the battlefield. */
	private void addTableMenus(IMenuManager manager) {
		DeckAccessories.Result acc = null;
		try {
			acc = accessories();
		} catch (RuntimeException e) {
			if (TRACE_TABLE)
				e.printStackTrace();
		}
		if (TRACE_TABLE && acc != null)
			System.err.println("[Draw] tokens " + acc.tokens.size() + ", emblems " + acc.emblems.size() + ", markers "
					+ acc.playerMarkers.size());
		manager.add(new Separator());
		manager.add(tokensMenu("Tokens", acc == null ? null : acc.tokens, false));
		manager.add(tokensMenu("Emblems", acc == null ? null : acc.emblems, true));
		manager.add(markersMenu(acc == null ? null : acc.playerMarkers));
	}

	/** "Soldier 1/1": the name of a token and, for a creature, its power and toughness. */
	static String tokenLabel(String name, String power, String toughness) {
		boolean pt = power != null && !power.isEmpty() && toughness != null && !toughness.isEmpty();
		return pt ? name + " " + power + "/" + toughness : name;
	}

	private MenuManager tokensMenu(String title, List<DeckAccessories.Need> needs, boolean emblem) {
		MenuManager menu = new MenuManager(title);
		if (needs != null) {
			for (DeckAccessories.Need n : needs) {
				if (n.card == null)
					continue; // nothing to show
				IMagicCard card = n.card;
				menu.add(new Action("Create " + tokenLabel(n.label, card.getPower(), card.getToughness())) {
					@Override
					public void run() {
						playdeck.addToken(card, emblem);
						fullReload();
					}
				});
			}
		}
		if (menu.isEmpty())
			menu.add(disabled("No " + title.toLowerCase(java.util.Locale.ROOT) + " in this deck"));
		return menu;
	}

	private MenuManager markersMenu(List<DeckAccessories.Need> needs) {
		java.util.LinkedHashSet<String> kinds = new java.util.LinkedHashSet<>();
		java.util.Map<String, IMagicCard> shown = new java.util.HashMap<>();
		if (needs != null) {
			for (DeckAccessories.Need n : needs) {
				String kind = PlayerMarkers.kindOf(n.key);
				if (kind != null) {
					kinds.add(kind);
					if (n.card != null)
						shown.put(kind, n.card);
				}
			}
		}
		MenuManager menu = new MenuManager("Markers");
		if (kinds.isEmpty())
			menu.add(disabled("No marker in this deck"));
		for (String kind : kinds) {
			String label = PlayerMarkers.label(kind);
			if (PlayerMarkers.isNumeric(kind)) {
				menu.add(new Action("Add " + label) {
					@Override
					public void run() {
						playdeck.setMarkerCard(kind, shown.get(kind));
						playdeck.addMarker(kind, 1);
						fullReload();
					}
				});
				if (playdeck.getMarker(kind) > 0)
					menu.add(new Action("Remove " + label) {
						@Override
						public void run() {
							playdeck.addMarker(kind, -1);
							fullReload();
						}
					});
			} else {
				Action a = new Action(label, IAction.AS_CHECK_BOX) {
					@Override
					public void run() {
						playdeck.setMarkerCard(kind, shown.get(kind));
						playdeck.setMarker(kind, isChecked() ? 1 : 0);
						fullReload();
					}
				};
				a.setChecked(playdeck.getMarker(kind) > 0);
				menu.add(a);
			}
		}
		return menu;
	}

	/** A token or an emblem that is selected can be removed: it is what happens when it leaves the battlefield. */
	private Action removeTokens(List<IMagicCard> selection) {
		List<IMagicCard> tokens = new ArrayList<>();
		boolean emblem = false;
		for (IMagicCard c : selection) {
			if (c instanceof MagicCardGame && ((MagicCardGame) c).isToken()) {
				tokens.add(c);
				emblem |= ((MagicCardGame) c).isEmblem();
			}
		}
		if (tokens.isEmpty())
			return null;
		return new Action(emblem ? "Remove Emblem" : "Remove Token") {
			@Override
			public void run() {
				playdeck.toZone(tokens, Zone.GRAVEYARD);
				fullReload();
			}
		};
	}

	/** Where a dialog goes: at the wanted point, moved so that it stays inside the screen. */
	static org.eclipse.swt.graphics.Point dialogLocation(org.eclipse.swt.graphics.Rectangle screen,
			org.eclipse.swt.graphics.Point wanted, org.eclipse.swt.graphics.Point size) {
		int x = Math.max(screen.x, Math.min(wanted.x, screen.x + screen.width - size.x));
		int y = Math.max(screen.y, Math.min(wanted.y, screen.y + screen.height - size.y));
		return new org.eclipse.swt.graphics.Point(x, y);
	}

	/** @return the number typed (0 to 99), or -1 when it is not one */
	static int parseCountOrZero(String text) {
		try {
			int n = Integer.parseInt(text.trim());
			return n >= 0 && n <= 99 ? n : -1;
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	/** The cards of a selection that can carry counters: on the battlefield or exiled. */
	static List<MagicCardGame> counterHolders(List<? extends IMagicCard> selection) {
		List<MagicCardGame> out = new ArrayList<>();
		for (IMagicCard c : selection) {
			if (c instanceof MagicCardGame && GameCounters.canHold(((MagicCardGame) c).getZone()))
				out.add((MagicCardGame) c);
		}
		return out;
	}

	/**
	 * The kinds of counter the menu offers: those the deck can actually use (its cards' rules text), the ones of the
	 * selected cards first, then any a selected card already carries.
	 */
	static List<String> counterKinds(List<MagicCardGame> holders, List<MagicCardGame> deck) {
		LinkedHashSet<String> kinds = new LinkedHashSet<>();
		for (MagicCardGame g : holders)
			kinds.addAll(GameCounters.suggested(g));
		for (MagicCardGame g : holders)
			kinds.addAll(g.getCounters().keySet());
		java.util.TreeSet<String> others = new java.util.TreeSet<>();
		for (MagicCardGame g : deck)
			others.addAll(GameCounters.suggested(g));
		kinds.addAll(others);
		// only the kinds that at least one of the selected cards can have where it is (the exile: time only)
		kinds.removeIf(kind -> holders.stream().noneMatch(g -> GameCounters.allows(g.getZone(), kind)));
		for (MagicCardGame g : holders)
			if (g.getZone() == Zone.EXILE)
				kinds.add(GameCounters.EXILE_COUNTER);
		return new ArrayList<>(kinds);
	}

	/** Counters: add, remove or clear on the selected cards of the battlefield and of the exile. Null when none. */
	private MenuManager countersMenu(List<IMagicCard> selection) {
		List<MagicCardGame> holders = counterHolders(selection);
		if (holders.isEmpty())
			return null;
		MenuManager menu = new MenuManager("Counters");
		List<MagicCardGame> pool = new ArrayList<>(playdeck.getList());
		if (playdeck.getOpponent() != null)
			pool.addAll(playdeck.getOpponent().getList());
		List<String> kinds = counterKinds(holders, pool);
		if (kinds.isEmpty())
			menu.add(disabled("No counter in this deck"));
		for (String kind : kinds)
			menu.add(new Action("Add " + kind) {
				@Override
				public void run() {
					addCounters(holders, kind, 1);
				}
			});
		boolean any = false;
		for (String kind : kinds) {
			if (holders.stream().anyMatch(g -> g.getCounter(kind) > 0)) {
				if (!any)
					menu.add(new Separator());
				any = true;
				menu.add(new Action("Remove " + kind) {
					@Override
					public void run() {
						addCounters(holders, kind, -1);
					}
				});
			}
		}
		menu.add(new Separator());
		if (!kinds.isEmpty()) {
			MenuManager several = new MenuManager("Add Several");
			for (String kind : kinds)
				several.add(new Action(kind + "...") {
					@Override
					public void run() {
						InputDialog dlg = new InputDialog(getControl().getShell(), "Counters",
								"How many " + kind + " counters to add?", "2", new IInputValidator() {
									@Override
									public String isValid(String text) {
										return parseCount(text) > 0 ? null : "Enter a number from 1 to 99";
									}
								});
						if (dlg.open() == InputDialog.OK)
							addCounters(holders, kind, parseCount(dlg.getValue()));
					}
				});
			menu.add(several);
		}
		Action clear = new Action("Remove All Counters") {
			@Override
			public void run() {
				for (MagicCardGame g : holders)
					g.clearCounters();
				fullReload();
			}
		};
		clear.setEnabled(holders.stream().anyMatch(MagicCardGame::hasCounters));
		menu.add(clear);
		return menu;
	}

	private static Action disabled(String text) {
		Action a = new Action(text) {
		};
		a.setEnabled(false);
		return a;
	}

	private void addCounters(List<MagicCardGame> holders, String kind, int delta) {
		for (MagicCardGame g : holders) {
			if (GameCounters.allows(g.getZone(), kind) || delta < 0)
				g.addCounter(kind, delta);
		}
		fullReload();
	}

	/** @return the number typed (1 to 99), or 0 when it is not one */
	static int parseCount(String text) {
		try {
			int n = Integer.parseInt(text.trim());
			return n >= 1 && n <= 99 ? n : 0;
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	/** Scry 1 to 5: looks at that many cards of the top of the library; they can then be put back on top or bottom. */
	private MenuManager scryMenu() {
		MenuManager menu = new MenuManager("Scry", scry.getImageDescriptor(), null);
		int inLibrary = playdeck.countInZone(Zone.LIBRARY);
		for (int n = 1; n <= 5; n++) {
			final int count = n;
			Action a = new Action(n == 1 ? "Top card" : "Top " + n + " cards") {
				@Override
				public void run() {
					playdeck.scry(count);
					fullReload();
				}
			};
			a.setEnabled(inLibrary >= n);
			menu.add(a);
		}
		return menu;
	}

	/** An action that moves the selected cards to a zone. */
	class ZoneAction extends ImageAction {
		protected Zone zone;

		public ZoneAction(Zone zone, String name, String iconPath, String tooltip) {
			super(name, iconPath, tooltip);
			this.zone = zone;
			zoneActions.add(this);
		}

		@Override
		public void run() {
			playdeck.toZone(getCardSelection(), zone);
			fullReload();
		}

		/** Whether it does something for this selection: not when the cards are already there. */
		boolean applicable(List<IMagicCard> selection) {
			return playdeck.canZone(selection, zone);
		}
	}

	/** Tap / untap works on the cards of the battlefield: it is offered when the selection has one. */
	static boolean canTap(List<? extends IMagicCard> selection) {
		for (IMagicCard c : selection) {
			if (c instanceof MagicCardGame && ((MagicCardGame) c).getZone() == Zone.BATTLEFIELD)
				return true;
		}
		return false;
	}

	/** The library is shuffled when it has cards to mix and is not on the screen (no reading it just before). */
	static boolean canShuffle(int cardsInLibrary, boolean libraryShown) {
		return cardsInLibrary > 1 && !libraryShown;
	}

	/** "Show Graveyard" or, when it is shown, "Hide Graveyard". */
	static String showHideLabel(Zone zone, boolean shown) {
		return (shown ? "Hide " : "Show ") + zone.getLabel();
	}

	/** Sets what the actions can do now: nothing is offered that has no effect on the selection or on the game. */
	private void syncActionStates() {
		List<IMagicCard> sel = getCardSelection();
		for (ZoneAction a : zoneActions)
			a.setEnabled(a.applicable(sel));
		if (getDeckView() != null) // a game is going on: the sideboard and the extra list are not needed
			getDeckView().setGameInProgress(playdeck.isStarted());
		int lib = playdeck.countInZone(Zone.LIBRARY);
		if (tap != null)
			tap.setEnabled(canTap(sel));
		if (newturn != null)
			newturn.setEnabled(playdeck.isStarted()); // both players untap
		if (endturn != null)
			endturn.setEnabled(playdeck.isStarted() && playdeck.isActive() && playdeck.isStackEmpty());
		if (draw != null)
			draw.setEnabled(lib > 0); // both players draw, also out of their turn
		if (scry != null)
			scry.setEnabled(lib > 0);
		// the library is shuffled when it is not on the screen: no reading it just before
		if (shuffle != null)
			shuffle.setEnabled(canShuffle(lib, shownZones.contains(Zone.LIBRARY)));
		// only just after the game started: nothing drawn, played or moved yet
		if (mulligan != null)
			mulligan.setEnabled(playdeck.canMulligan());
		// the big buttons of the table look disabled too
		if (viewer instanceof TableTopViewer && !((TableTopViewer) viewer).getCanvas().isDisposed() && newturn != null
				&& draw != null && endturn != null)
			((TableTopViewer) viewer).getCanvas().setButtonStates(newturn.isEnabled(), draw.isEnabled(), endturn.isEnabled());
	}

	@Override
	protected void makeActions() {
		super.makeActions();
		this.reset = new ImageAction("New Game...", "icons/obj16/hand16.png",
				"New Game: alone, or against another deck. Shuffle and Draw 7", this::startNewGame);
		this.mulligan = new ImageAction("Mulligan", "icons/clcl16/shuffle16.png",
				"Mulligan: shuffle all the cards of the deck and draw 7. The game goes on.", () -> {
					if (!playdeck.canMulligan())
						return;
					playdeck.mulligan();
					unsort();
					fullReload();
				});
		this.unsort = new ImageAction("Unsort", null, "Remove sort by column", () -> {
			unsort();
			fullReload();
		});
		this.draw = new ImageAction("Draw", "icons/obj16/one_card16.png", "Draw One", () -> {
			playdeck.draw(1);
			fullReload();
		});
		// the draw is its own button: this one is the upkeep of a new turn
		this.newturn = new ImageAction("Untap / Upkeep", "icons/tap.gif", "Untap / Upkeep: untap everything (any player)",
				() -> {
					playdeck.upkeep();
					fullReload();
				});
		this.endturn = new ImageAction("End Turn", "icons/clcl16/forward_2.png",
				"End Turn: the other player becomes the active player. Alone: next turn, untap and draw (the stack must be empty)", () -> {
					playdeck.endTurn();
					fullReload();
				});
		this.scry = new ImageAction("Scry", "icons/clcl16/eye.png", "Look at the top card of the library (Scry)",
				() -> {
					playdeck.scry(1);
					fullReload();
				});
		this.showlib = new ImageAction("Show Library", "icons/obj16/lib16.png", null, IAction.AS_CHECK_BOX, () -> {
			setShown(Zone.LIBRARY, showlib.isChecked());
			fullReload();
		});
		this.showgrave = new ImageAction("Show Graveyard", "icons/clcl16/graveyard.png", null, IAction.AS_CHECK_BOX) {
			@Override
			public void run() {
				setShown(Zone.GRAVEYARD, isChecked());
				fullReload();
			}
		};
		this.showexile = new ImageAction("Show Exile", "icons/clcl16/palm16.png", null, IAction.AS_CHECK_BOX) {
			@Override
			public void run() {
				setShown(Zone.EXILE, isChecked());
				fullReload();
			}
		};
		this.shuffle = new ImageAction("Suffle Library", "icons/clcl16/shuffle16.png", () -> {
			playdeck.shuffleLibrary();
			fullReload();
		});
		this.play = new ZoneAction(Zone.BATTLEFIELD, "Battlefield", "icons/clcl16/arrow_right.png",
				"Put in the battlefield");
		this.stack = new ZoneAction(Zone.STACK, "Stack", "icons/clcl16/table.gif",
				"Put on the stack, shared by both players (not a land)");
		this.returnh = new ZoneAction(Zone.HAND, "Hand", "icons/clcl16/arrow_left.png", "Return to hand");
		// from any zone, also from the library itself (to move a card in it) or after a scry
		this.libtop = new ZoneAction(Zone.LIBRARY, "Library Top", "icons/clcl16/arrow_up.png",
				"Put on top of the library") {
			@Override
			public void run() {
				playdeck.toLibraryTop(getCardSelection());
				fullReload();
			}

			@Override
			boolean applicable(List<IMagicCard> selection) {
				return !selection.isEmpty();
			}
		};
		this.libbottom = new ZoneAction(Zone.LIBRARY, "Library Bottom", "icons/clcl16/arrow_down.png",
				"Put at the bottom of the library") {
			@Override
			public void run() {
				playdeck.toLibraryBottom(getCardSelection());
				fullReload();
			}

			@Override
			boolean applicable(List<IMagicCard> selection) {
				return !selection.isEmpty();
			}
		};
		this.exile = new ZoneAction(Zone.EXILE, "Exile", "icons/clcl16/palm16.png", "Remove from the game (Exile)");
		this.kill = new ZoneAction(Zone.GRAVEYARD, "Graveyard", "icons/clcl16/graveyard.png", "Put to graveyard");
		this.tap = new ImageAction("Tap/Untap", "icons/tap.gif", () -> {
			playdeck.tap(getCardSelection());
			fullReload();
		});
		hintKey(play, "P");
		hintKey(stack, "S");
		hintKey(returnh, "H");
		hintKey(kill, "G");
		hintKey(exile, "E");
		hintKey(tap, "T");
		hintKey(libtop, "L");
		hintKey(libbottom, "B");
		this.toggleView = new ImageAction("Table Top", "icons/obj16/pres_gallery16.png",
				"Show the cards as images on a table (unchecked: as a list)", IAction.AS_CHECK_BOX,
				() -> switchView(toggleView.isChecked()));
		this.toggleView.setChecked(tableTop);
		getSelectionProvider().addSelectionChangedListener(e -> syncActionStates());
		this.spinner = new SpinnerContributionItem("spinner");
		this.spacer = new PilesSpacer();
		this.librarySearch = new LibrarySearch();
		if (viewer instanceof TableTopViewer && newturn != null) { // the viewer was made before the actions
			((TableTopViewer) viewer).getCanvas().setNextTurnLook(newturn.getImageDescriptor(), newturn.getToolTipText());
			((TableTopViewer) viewer).getCanvas().setDrawLook(draw.getImageDescriptor(), draw.getToolTipText());
			((TableTopViewer) viewer).getCanvas().setEndTurnLook(endturn.getImageDescriptor(), endturn.getToolTipText());
		}
	}

	private List<IMagicCard> getCardSelection() {
		if (viewer instanceof TableTopViewer) // all of it: the other views do not see a card of the library pile, the actions do
			return new ArrayList<IMagicCard>(((TableTopViewer) viewer).getCanvas().getSelectedCards());
		ISelection selection = getSelectionProvider().getSelection();
		if (!(selection instanceof IStructuredSelection))
			return Collections.emptyList();
		@SuppressWarnings("unchecked")
		List<IMagicCard> selected = ((IStructuredSelection) selection).toList();
		return selected;
	}

	/** After a new game: the sort and the life counter are the starting ones. */
	private void afterNewGame() {
		unsort();
		if (spinner != null)
			spinner.setValue(20);
		fullReload();
	}

	/** The name of the deck of this page. */
	private String deckLabel() {
		try {
			Location loc = playdeck.getLocation();
			if (loc != null)
				return loc.getName();
		} catch (RuntimeException e) {
			// no deck yet
		}
		return "the other deck";
	}

	private DrawTableLayout.Arrangement lastArrangement() {
		return DrawTableLayout.Arrangement.parse(
				MagicUIActivator.getDefault().getPreferenceStore().getString(PREF_ARRANGEMENT),
				DrawTableLayout.Arrangement.SIDE_BY_SIDE);
	}

	/** A deck that can be played against: not the sideboard or the extra list of a deck, not a collection, not this one. */
	static boolean isPlayableOpponent(Location loc, boolean isDeck, String id, String selfId) {
		if (loc == null || loc.isSideboard() || loc.isExtra() || !isDeck)
			return false;
		return selfId == null || !selfId.equals(id);
	}

	/** The decks one can play against: all of them (open or not), but this one and the sideboards and extras. */
	private List<CardCollection> otherDecks(CardCollection self) {
		List<CardCollection> res = new ArrayList<>();
		for (CardCollection c : DataManager.getInstance().getModelRoot().getDeckContainer().getAllElements()) {
			if (!isPlayableOpponent(c.getLocation(), c.isDeck(), c.getId(), self == null ? null : self.getId()))
				continue;
			res.add(c);
		}
		res.sort((x, y) -> x.getName().compareToIgnoreCase(y.getName()));
		return res;
	}

	/** The New Game button: a game alone, or against another deck (the deck is opened when it is not). */
	private void startNewGame() {
		startNewGame("Start a new game? The game in progress is lost: the deck is shuffled and 7 cards are drawn.");
	}

	/**
	 * The game type is asked when the tab is shown with a deck and no game started: nothing is dealt before the player
	 * chose (cancelling leaves the table empty, New Game starts it later).
	 */
	private void promptFirstGame() {
		promptPending = false;
		if (disposing || getControl() == null || getControl().isDisposed() || opponentPage != null || playdeck.isStarted()
				|| getCardStore() == null || getDeckView() == null)
			return;
		startNewGame("Choose how to play this deck: alone, or against another deck. The deck is shuffled and 7 cards are drawn.");
	}

	private void startNewGame(String message) {
		CardCollection self = getDeckView() == null ? null : getDeckView().getCardCollection();
		CardCollection current = opponentPage == null || opponentPage.getDeckView() == null ? null
				: opponentPage.getDeckView().getCardCollection();
		NewGameDialog d = new NewGameDialog(getControl().getShell(),
				message, otherDecks(self), current, lastArrangement());
		if (d.open() != org.eclipse.jface.window.Window.OK)
			return;
		if (d.opponent == null) { // alone: the other deck, if any, is on its own again and the tables are put back
			stopPlayingAgainst();
			playdeck.newGame();
			afterNewGame();
			return;
		}
		MagicUIActivator.getDefault().getPreferenceStore().setValue(PREF_ARRANGEMENT, d.arrangement.name());
		if (opponentPage != null && current != null && current.getId().equals(d.opponent.getId())) {
			// the same deck again: both start again
			DrawTableLayout.arrange(getDeckView(), opponentPage.getDeckView(), d.arrangement);
			DrawTableLayout.restoreWindow(getDeckView(), d.arrangement);
			updateOpponentActions();
			opponentPage.updateOpponentActions();
			PlayingDeck first = playdeck.newMatch();
			afterNewGame();
			opponentPage.afterNewGame();
			announceFirst(first);
			return;
		}
		stopPlayingAgainst();
		DrawPage other = openDrawPage(d.opponent);
		if (other == null) {
			MessageDialog.openError(getControl().getShell(), "New Game", "The deck " + d.opponent.getName()
					+ " could not be opened.");
			return;
		}
		other.stopPlayingAgainst();
		PlayingDeck.link(playdeck, other.playdeck);
		this.opponentPage = other;
		other.opponentPage = this;
		DrawTableLayout.link(getDeckView(), other.getDeckView());
		DrawTableLayout.arrange(getDeckView(), other.getDeckView(), d.arrangement);
		DrawTableLayout.restoreWindow(getDeckView(), d.arrangement);
		updateOpponentActions();
		other.updateOpponentActions();
		startWhenReady(other, 0);
	}

	/** Opens the deck (when it is not) and its Draw tab, and returns the page. */
	private static DrawPage openDrawPage(CardCollection deck) {
		DeckView view = DeckView.openCollection(deck, null);
		if (view == null)
			return null;
		ViewPageGroup group = view.getPageGroup();
		int index = group.getPageIndex("Draw");
		if (index < 0)
			return null;
		group.activate(index);
		IViewPage page = group.getPage(index);
		return page instanceof DrawPage ? (DrawPage) page : null;
	}

	/**
	 * Starts the game of both decks once both are loaded (a deck that was not open is loaded in the background).
	 */
	private void startWhenReady(DrawPage other, int tries) {
		if (disposing || getControl() == null || getControl().isDisposed() || opponentPage != other)
			return;
		boolean ready = getCardStore() != null && other.getCardStore() != null;
		if (!ready && tries < 40) {
			getControl().getDisplay().timerExec(250, () -> startWhenReady(other, tries + 1));
			return;
		}
		if (ready) {
			playdeck.setStore(getCardStore());
			other.playdeck.setStore(other.getCardStore());
		}
		PlayingDeck first = playdeck.newMatch();
		afterNewGame();
		other.afterNewGame();
		announceFirst(first);
	}

	/** Tells who plays first (chosen at random when a game is played against another deck). */
	private void announceFirst(PlayingDeck first) {
		if (opponentPage == null || getControl() == null || getControl().isDisposed())
			return;
		String name = first == playdeck ? deckLabel() : opponentPage.deckLabel();
		MessageDialog.openInformation(getControl().getShell(), "New Game", name + " plays first (chosen at random).");
	}

	/** Ends the play against the other deck (on both sides); the views are put back as they were. */
	private void stopPlayingAgainst() {
		DrawPage other = opponentPage;
		if (getDeckView() != null)
			DrawTableLayout.unlink(getDeckView(), disposing);
		playdeck.unlink();
		opponentPage = null;
		updateOpponentActions();
		updateStatusIfShown();
		if (other != null && other.opponentPage == this) {
			other.opponentPage = null;
			other.updateOpponentActions();
			other.updateStatusIfShown();
		}
	}

	/**
	 * The title of the battlefield tells who is played against, and the piles of the left one of two tables side by side
	 * are at its left.
	 */
	private void showOpponentName() {
		if (getViewer() instanceof TableTopViewer && !((TableTopViewer) getViewer()).getCanvas().isDisposed()) {
			TableTopCanvas canvas = ((TableTopViewer) getViewer()).getCanvas();
			canvas.setOpponentName(opponentPage == null ? null : opponentPage.deckLabel());
			canvas.setPilesLeft(opponentPage != null && getDeckView() != null && DrawTableLayout.isLeft(getDeckView()));
			canvas.setHandOnTop(opponentPage != null && getDeckView() != null && DrawTableLayout.isTop(getDeckView()));
			// the shared stack is at the side of the battlefield that faces the other table
			canvas.setPlayer(playdeck.getPlayerNumber(), playdeck.isActive(), stackSide());
			boolean first = playdeck.getPlayerNumber() == 1;
			String mine = deckLabel();
			String theirs = opponentPage == null ? null : opponentPage.deckLabel();
			canvas.setPlayerNames(first ? mine : theirs, first ? theirs : mine);
		}
	}

	/** The Table menu: how the two tables sit (side by side or top and bottom), and the end of the game against a deck. */
	private MenuManager tableMenu() {
		MenuManager menu = new MenuManager("Table");
		menu.setRemoveAllWhenShown(true);
		menu.addMenuListener(m -> {
			boolean against = opponentPage != null;
			DrawTableLayout.Arrangement now = against && getDeckView() != null ? DrawTableLayout.current(getDeckView())
					: null;
			m.add(arrangementAction(DrawTableLayout.Arrangement.SIDE_BY_SIDE, now, against));
			m.add(arrangementAction(DrawTableLayout.Arrangement.TOP_BOTTOM, now, against));
			m.add(new Separator());
			Action savePos = new Action("Save Table Position") {
				@Override
				public void run() {
					if (getDeckView() != null && DrawTableLayout.savePosition(getDeckView()))
						MessageDialog.openInformation(getControl().getShell(), "Table Position",
								"The position of the window and of the two tables is saved for " + now.label
										+ ". Every new game restores it.");
				}
			};
			savePos.setToolTipText("Remember where the window and the two tables are, for this arrangement");
			savePos.setEnabled(now != null);
			m.add(savePos);
			Action restorePos = new Action("Restore Table Position") {
				@Override
				public void run() {
					if (getDeckView() != null)
						DrawTableLayout.restorePosition(getDeckView());
				}
			};
			restorePos.setToolTipText("Put the window and the two tables back where they were saved");
			restorePos.setEnabled(now != null);
			m.add(restorePos);
			m.add(new Separator());
			Action end = new Action("End Game (Close the Table)") {
				@Override
				public void run() {
					stopPlayingAgainst();
				}
			};
			end.setToolTipText("End the play against the other deck and put the tabs back as they were");
			end.setEnabled(against);
			m.add(end);
		});
		return menu;
	}

	private Action arrangementAction(DrawTableLayout.Arrangement how, DrawTableLayout.Arrangement now, boolean enabled) {
		Action a = new Action(how.label, IAction.AS_RADIO_BUTTON) {
			@Override
			public void run() {
				if (isChecked())
					rearrange(how);
			}
		};
		a.setChecked(now == how);
		a.setEnabled(enabled);
		return a;
	}

	/** Puts the two tables side by side or top and bottom. */
	private void rearrange(DrawTableLayout.Arrangement how) {
		if (opponentPage == null || getDeckView() == null || opponentPage.getDeckView() == null)
			return;
		MagicUIActivator.getDefault().getPreferenceStore().setValue(PREF_ARRANGEMENT, how.name());
		DrawTableLayout.arrange(getDeckView(), opponentPage.getDeckView(), how);
		DrawTableLayout.restoreWindow(getDeckView(), how);
		updateOpponentActions();
		opponentPage.updateOpponentActions();
		// the workbench lays the tabs out a little later: both tables look again at where they are then
		DrawPage other = opponentPage;
		Display.getDefault().asyncExec(() -> {
			updateOpponentActions();
			if (other != null)
				other.updateOpponentActions();
		});
	}

	/**
	 * The edge of the battlefield where the shared stack is: the one facing the other table (side by side: the right
	 * edge of the left table, the left edge of the right one; top and bottom: the bottom edge of the top table, the top
	 * edge of the bottom one), the right edge when playing alone.
	 */
	private TableTopLayout.StackSide stackSide() {
		if (opponentPage == null || getDeckView() == null)
			return TableTopLayout.StackSide.RIGHT;
		if (DrawTableLayout.current(getDeckView()) == DrawTableLayout.Arrangement.TOP_BOTTOM)
			return DrawTableLayout.isTop(getDeckView()) ? TableTopLayout.StackSide.BOTTOM : TableTopLayout.StackSide.TOP;
		return DrawTableLayout.isLeft(getDeckView()) ? TableTopLayout.StackSide.RIGHT : TableTopLayout.StackSide.LEFT;
	}

	/**
	 * Two tables side by side: the piles are at the outer side of each, so the status text of the left one starts at its
	 * battlefield, and the toolbar of the right one ends at the right side of its battlefield (not above its piles).
	 */
	private void alignWithBattlefield() {
		if (!(getViewer() instanceof TableTopViewer) || ((TableTopViewer) getViewer()).getCanvas().isDisposed())
			return;
		org.eclipse.swt.graphics.Rectangle area = ((TableTopViewer) getViewer()).getCanvas().getClientArea();
		boolean sideBySide = opponentPage != null && getDeckView() != null
				&& DrawTableLayout.current(getDeckView()) == DrawTableLayout.Arrangement.SIDE_BY_SIDE;
		boolean left = sideBySide && DrawTableLayout.isLeft(getDeckView());
		int piles = sideBySide ? TableTopLayout.pilesWidth(area.width, area.height) : 0;
		setStatusIndent(left ? piles : 0);
		if (spacer != null)
			spacer.setWidth(sideBySide && !left ? piles : 0);
	}

	private void updateOpponentActions() {
		showOpponentName();
		alignWithBattlefield();
	}

	private void updateStatusIfShown() {
		if (getControl() != null && !getControl().isDisposed())
			updateStatus();
	}

	/** The game ends with its tab: the deck played against is on its own again. */
	@Override
	public void dispose() {
		LIVE.remove(this);
		disposing = true;
		stopPlayingAgainst();
		super.dispose();
	}

	/** The tab is left: the sideboard and the extra list can be opened again from the deck. */
	@Override
	public void deactivate() {
		if (getDeckView() != null)
			getDeckView().setGameInProgress(false);
		super.deactivate();
	}

	@Override
	public void activate() {
		if (!LIVE.contains(this))
			LIVE.add(this);
		if (getDeckView() != null)
			DrawTableLayout.watchMaximize(getDeckView());
		updateOpponentActions();
		ICardStore<IMagicCard> store = getCardStore();
		if (store != null && !playdeck.isAttached(store)) {
			playdeck.attach(store); // no game yet: the type of game is asked first
			promptPending = true;
		}
		contributeToActionBars();
		addListeners();
		syncViewActions();
		fullReload();
		if (promptPending && getControl() != null && !getControl().isDisposed())
			getControl().getDisplay().asyncExec(this::promptFirstGame);
	}

	private void fullReload() {
		syncActionStates();
		// a mulligan is possible for both decks or for none: the other table looks again
		if (opponentPage != null && opponentPage.mulligan != null)
			opponentPage.mulligan.setEnabled(opponentPage.playdeck.canMulligan());
		updateOpponentActions(); // the active player and the side of the stack
		playdeck.setRefreshRequired(true);
		refresh();
		if (opponentPage != null) { // the stack is shared, the turn too: the other table looks again
			opponentPage.syncActionStates();
			opponentPage.updateOpponentActions();
			opponentPage.playdeck.setRefreshRequired(true);
			opponentPage.refresh();
		}
	}
}
