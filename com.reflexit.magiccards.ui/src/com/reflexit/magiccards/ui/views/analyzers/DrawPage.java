package com.reflexit.magiccards.ui.views.analyzers;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ControlContribution;
import org.eclipse.jface.action.IAction;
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
import org.eclipse.swt.widgets.Spinner;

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
import com.reflexit.magiccards.ui.views.tabletop.TableTopViewer;

public class DrawPage extends AbstractDeckListPage {
	private PlayingDeck playdeck = new PlayingDeck(new MemoryCardStore());
	private Action shuffle;
	private Action reset;
	private Action draw;
	protected ColumnCollection columns;
	private Action play;
	private Action returnh;
	private ZoneAction libtop;
	private ZoneAction exile;
	private ZoneAction kill;
	private Action scry;
	private ZoneAction libbottom;
	private ImageAction showlib;
	private ImageAction unsort;
	private ImageAction showgrave;
	private ImageAction showexile;
	private ImageAction newturn;
	private ImageAction tap;
	private SpinnerContributionItem spinner;
	private ImageAction toggleView;
	private MenuManager drawMenu;
	private static final Zone[] SHOWABLE = { Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE };
	private final List<ZoneAction> zoneActions = new java.util.ArrayList<>();
	/** true: the cards are shown as images on a table; false: as a list */
	private boolean tableTop = !MagicUIActivator.getDefault().getPreferenceStore().getBoolean(PREF_TABLE_OFF);
	/** the zones the user asked to see spread out (the toggles of the toolbar) */
	private final Set<Zone> shownZones = EnumSet.noneOf(Zone.class);
	public static final String ID = DrawPage.class.getName();
	private static final String PREF_TABLE_OFF = ID + ".tableTopOff";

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
		return playdeck.canZone(cards, Zone.BATTLEFIELD) ? play.getText() : null;
	}

	/** Double click on a card: a card of the hand is played, a card of the battlefield is tapped or untapped. */
	private void quickMove() {
		List<IMagicCard> cards = getCardSelection();
		if (cards.isEmpty() || !(cards.get(0) instanceof MagicCardGame))
			return;
		Zone zone = ((MagicCardGame) cards.get(0)).getZone();
		if (zone == Zone.BATTLEFIELD)
			playdeck.tap(cards);
		else if (playdeck.canZone(cards, Zone.BATTLEFIELD))
			playdeck.toZone(cards, Zone.BATTLEFIELD);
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
	public IFilteredCardStore doGetFilteredStore() {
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
		manager.add(toggleView);
		manager.add(new Separator());
		manager.add(this.unsort);
		manager.add(this.shuffle);
		manager.add(reset);
		manager.add(new Separator());
		manager.add(newturn);
		manager.add(draw);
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
		manager.add(toggleView);
		manager.add(new Separator());
		manager.add(showlib);
		manager.add(showgrave);
		manager.add(showexile);
		manager.add(new Separator());
		manager.add(newturn);
		manager.add(reset);
		manager.add(new Separator());
		manager.add(actionShowFind);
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
		manager.add(returnh);
		manager.add(libtop);
		manager.add(libbottom);
		manager.add(exile);
		manager.add(kill);
		manager.add(tap);
		// what concerns the zone under the mouse (library, graveyard, exile)
		Zone z = viewer instanceof TableTopViewer ? ((TableTopViewer) viewer).getCanvas().getContextZone() : null;
		if (z == Zone.LIBRARY || z == Zone.GRAVEYARD || z == Zone.EXILE) {
			manager.add(new Separator());
			manager.add(showHideAction(z));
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
		int lib = playdeck.countInZone(Zone.LIBRARY);
		if (tap != null)
			tap.setEnabled(canTap(sel));
		if (draw != null)
			draw.setEnabled(lib > 0);
		if (scry != null)
			scry.setEnabled(lib > 0);
		// the library is shuffled when it is not on the screen: no reading it just before
		if (shuffle != null)
			shuffle.setEnabled(canShuffle(lib, shownZones.contains(Zone.LIBRARY)));
	}

	@Override
	protected void makeActions() {
		super.makeActions();
		this.reset = new ImageAction("New Game", "icons/obj16/hand16.png", "New Game. Shuffle and Draw 7", () -> {
			if (!MessageDialog.openQuestion(getControl().getShell(), "New Game",
					"Start a new game? The game in progress is lost: the deck is shuffled and 7 cards are drawn."))
				return;
			playdeck.newGame();
			unsort();
			spinner.setValue(20);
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
		this.newturn = new ImageAction("New Turn", "icons/obj16/one_card16.png", "New Turn (Untap and Draw)", () -> {
			playdeck.newTurn();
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
		this.toggleView = new ImageAction("Table Top", "icons/obj16/pres_gallery16.png",
				"Show the cards as images on a table (unchecked: as a list)", IAction.AS_CHECK_BOX,
				() -> switchView(toggleView.isChecked()));
		this.toggleView.setChecked(tableTop);
		getSelectionProvider().addSelectionChangedListener(e -> syncActionStates());
		this.spinner = new SpinnerContributionItem("spinner");
	}

	private List<IMagicCard> getCardSelection() {
		ISelection selection = getSelectionProvider().getSelection();
		if (!(selection instanceof IStructuredSelection))
			return Collections.EMPTY_LIST;
		return ((IStructuredSelection) selection).toList();
	}

	@Override
	public void activate() {
		playdeck.setStore(getCardStore());
		contributeToActionBars();
		addListeners();
		syncViewActions();
		fullReload();
	}

	private void fullReload() {
		syncActionStates();
		playdeck.setRefreshRequired(true);
		refresh();
	}
}
