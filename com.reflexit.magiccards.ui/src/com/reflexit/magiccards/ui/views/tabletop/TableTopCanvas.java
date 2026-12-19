/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the shared stack panel, the active player, Draw and End Turn buttons
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.tabletop;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.KeyAdapter;
import org.eclipse.swt.events.KeyEvent;
import org.eclipse.swt.events.MouseAdapter;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.graphics.Transform;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.PlayerMarkers;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;
import com.reflexit.magiccards.core.sync.CardCache;
import com.reflexit.magiccards.core.sync.WebUtils;
import com.reflexit.magiccards.ui.utils.ImageCreator;
import com.reflexit.magiccards.ui.utils.WaitUtils;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Box;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Region;
import com.reflexit.magiccards.ui.views.tabletop.TableTopLayout.Slot;

/**
 * The table of the Draw tab, drawn with the card images: the battlefield, the hand, and the piles of the library,
 * graveyard and exile. It only shows and selects cards; what is done with the selection (move to a zone, tap...) is
 * done by the actions of the page, from its right-click menu.
 */
public class TableTopCanvas extends Canvas {
	/** Set to true to see the lifecycle of the card images in the console. */
	static boolean TRACE_IMAGES = false;

	/** A card on the screen. */
	static final class Placed {
		final Region region;
		final MagicCardGame card;
		final Slot slot;
		final boolean faceDown;
		/** drawn (and clicked) only inside its zone: the cards of a pile run under the zone below */
		final boolean clip;

		Placed(Region region, MagicCardGame card, Slot slot, boolean faceDown) {
			this(region, card, slot, faceDown, false);
		}

		Placed(Region region, MagicCardGame card, Slot slot, boolean faceDown, boolean clip) {
			this.region = region;
			this.card = card;
			this.slot = slot;
			this.faceDown = faceDown;
			this.clip = clip;
		}
	}

	/** The cards of a zone in order; the tokens come after the cards (the battlefield shows them last). */
	private static final Comparator<MagicCardGame> BY_DRAW_ID = Comparator
			.comparing((MagicCardGame c) -> c.isToken()).thenComparingInt(MagicCardGame::getDrawId);
	/** The graveyard and the exile: the last card to arrive is the last, on top of the pile. */
	private static final Comparator<MagicCardGame> BY_ARRIVAL = Comparator.comparingInt(MagicCardGame::getArrival)
			.thenComparingInt(MagicCardGame::getDrawId);
	/**
	 * Whether the scry zone is shown: from two cards looked at, and until the last one is moved (a single card that
	 * is left of a scry of two stays in the zone, it does not jump to the library).
	 */
	private boolean scryZone;

	/** @return whether the scry zone is shown, given whether it was and how many cards are being looked at */
	static boolean scryZoneAfter(boolean was, int looked) {
		if (looked >= 2)
			return true;
		return looked == 1 && was;
	}

	/** The emblems: not cards of a zone, they sit at the bottom right of the battlefield. */
	private List<MagicCardGame> emblems = new ArrayList<>();
	/** What the player has (monarch, energy...), shown at the bottom right of the battlefield. */
	private final Map<String, MagicCardGame> markerCards = new java.util.LinkedHashMap<>();
	private MarkerListener markerListener;
	/** The button at the right of the library that untaps (Untap/Upkeep): it was the Next Turn one. */
	private Runnable nextTurnListener;
	private Image nextTurnImage;
	private String nextTurnTip;
	/** The button under it that draws a card. */
	private Runnable drawListener;
	private Image drawImage;
	private String drawTip;
	/** The button under it that ends the turn (the other player becomes the active one). */
	private boolean untapEnabled = true;
	private boolean drawEnabled = true;
	private boolean endTurnEnabled = true;
	private Runnable endTurnListener;
	private Image endTurnImage;
	private String endTurnTip;

	/** Wants to edit a marker of the player: its kind and where its badge is on the screen. */
	public interface MarkerListener {
		void edit(String kind, org.eclipse.swt.graphics.Point screenBelowBadge);
	}

	private Map<Zone, List<MagicCardGame>> byZone = new EnumMap<>(Zone.class);
	private final Set<Zone> expanded = EnumSet.noneOf(Zone.class);
	private final List<MagicCardGame> selection = new ArrayList<>();
	/** A counter badge as it was last painted: a click on it edits the number. */
	private static final class Badge {
		final Rectangle area;
		final MagicCardGame card;
		final String kind;

		Badge(Rectangle area, MagicCardGame card, String kind) {
			this.area = area;
			this.card = card;
			this.kind = kind;
		}
	}

	private final List<Badge> badges = new ArrayList<>();
	private CounterListener counterListener;

	/** Wants to edit a counter: its card, its kind and where its badge is on the screen. */
	public interface CounterListener {
		void edit(MagicCardGame card, String kind, org.eclipse.swt.graphics.Point screenBelowBadge);
	}
	private final Map<String, Image> images = new HashMap<>();
	private final Set<String> pending = new HashSet<>();
	private final Set<String> failed = new HashSet<>();
	private static final String BACK_URL = "https://backs.scryfall.io/normal/0/a/0aeebaf5-8c7d-4636-9e82-8c27447861f7.jpg";
	private static final String BACK_FILE = "card_back.jpg";
	private Image backImage;
	private boolean backRequested;
	private Zone contextZone;
	private Runnable selectionListener;
	private Runnable doubleClickListener;
	private final Color battlefieldColor;
	private final Color zoneColor;
	private final Color headerColor;
	private final Color counterColor;
	private final Color counterTextColor;
	private final Color textColor;
	private final Color backBorderColor;
	private final Color backFieldColor;
	private final Color backRingColor;
	private final Color backDarkColor;
	private final Color backLightColor;
	private final Color selectColor;

	public TableTopCanvas(Composite parent) {
		super(parent, SWT.DOUBLE_BUFFERED | SWT.BORDER);
		Display d = getDisplay();
		battlefieldColor = new Color(d, 28, 74, 48);
		zoneColor = new Color(d, 40, 44, 56);
		headerColor = new Color(d, 20, 22, 30);
		counterColor = new Color(d, 25, 60, 120);
		counterTextColor = new Color(d, 255, 255, 255);
		textColor = new Color(d, 235, 235, 235);
		backBorderColor = new Color(d, 12, 10, 10);
		backFieldColor = new Color(d, 128, 76, 36);
		backRingColor = new Color(d, 214, 160, 90);
		backDarkColor = new Color(d, 74, 38, 22);
		backLightColor = new Color(d, 186, 112, 52);
		selectColor = new Color(d, 255, 210, 0);
		addPaintListener(e -> paint(e.gc));
		addMouseListener(new MouseAdapter() {
			@Override
			public void mouseDown(MouseEvent e) {
				onMouseDown(e);
			}

			@Override
			public void mouseDoubleClick(MouseEvent e) {
				if (e.button == 1 && cardAt(e.x, e.y) != null && doubleClickListener != null)
					doubleClickListener.run();
			}
		});
		// the arrows move the selection: they must not move the focus to another control
		addTraverseListener(e -> {
			if (e.detail == SWT.TRAVERSE_ARROW_NEXT || e.detail == SWT.TRAVERSE_ARROW_PREVIOUS)
				e.doit = false;
		});
		addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if (e.keyCode == SWT.ARROW_RIGHT)
					moveSelection(1);
				else if (e.keyCode == SWT.ARROW_LEFT)
					moveSelection(-1);
				else {
					Character key = shortcutKey(e.character, e.stateMask);
					Runnable r = key == null ? null : shortcuts.get(key);
					if (r != null) {
						e.doit = false;
						r.run();
					}
				}
			}
		});
		addMouseMoveListener(e -> { // the tip of the Untap/Upkeep and Draw buttons
			Box b = nextTurnButtonBox();
			Box db = drawButtonBox();
			Box eb = endTurnButtonBox();
			String tip = b != null && b.contains(e.x, e.y) ? nextTurnTip
					: db != null && db.contains(e.x, e.y) ? drawTip : eb != null && eb.contains(e.x, e.y) ? endTurnTip : null;
			if (tip == null)
				tip = stackOwnerTip(cardAt(e.x, e.y));
			if (tip == null ? getToolTipText() != null : !tip.equals(getToolTipText()))
				setToolTipText(tip);
		});
		playerColors = new org.eclipse.swt.graphics.Color[] { new Color(getDisplay(), PLAYER_RGB[0]),
				new Color(getDisplay(), PLAYER_RGB[1]) };
		addDisposeListener(e -> {
			for (Color pc : playerColors)
				pc.dispose();
			for (Image im : images.values())
				im.dispose();
			images.clear();
			if (backImage != null)
				backImage.dispose();
			battlefieldColor.dispose();
			zoneColor.dispose();
			headerColor.dispose();
			counterColor.dispose();
			counterTextColor.dispose();
			if (nextTurnImage != null)
				nextTurnImage.dispose();
			if (drawImage != null)
				drawImage.dispose();
			if (endTurnImage != null)
				endTurnImage.dispose();
			textColor.dispose();
			backBorderColor.dispose();
			backFieldColor.dispose();
			backRingColor.dispose();
			backDarkColor.dispose();
			backLightColor.dispose();
			selectColor.dispose();
		});
		addListener(SWT.Resize, e -> redraw());
	}

	// ---------------------------------------------------------------- model

	/** Shows these cards (all the zones). The selected cards that are not in the list any more are unselected. */
	public void setCards(List<MagicCardGame> cards) {
		Map<Zone, List<MagicCardGame>> map = new EnumMap<>(Zone.class);
		List<MagicCardGame> emb = new ArrayList<>();
		for (MagicCardGame c : cards) {
			if (c.isEmblem()) {
				emb.add(c);
				continue;
			}
			Zone z = c.getZone() == null ? Zone.LIBRARY : c.getZone();
			map.computeIfAbsent(z, k -> new ArrayList<>()).add(c);
		}
		for (Map.Entry<Zone, List<MagicCardGame>> e : map.entrySet())
			Collections.sort(e.getValue(), e.getKey() == Zone.GRAVEYARD || e.getKey() == Zone.EXILE || e.getKey() == Zone.STACK ? BY_ARRIVAL : BY_DRAW_ID);
		byZone = map;
		scryZone = scryZoneAfter(scryZone, cardsOf(Zone.SCRY).size());
		Collections.sort(emb, BY_DRAW_ID);
		emblems = emb;
		boolean changed = selection.retainAll(cards);
		redraw();
		if (changed || !getRevealedSelection().equals(lastRevealed)) // a card looked at (scry, draw) is not hidden any more
			fireSelection();
	}

	/** The zones shown spread out (besides their pile). */
	public void setExpandedZones(Set<Zone> zones) {
		expanded.clear();
		expanded.addAll(zones);
		redraw();
		if (!getRevealedSelection().equals(lastRevealed))
			fireSelection();
	}

	public List<MagicCardGame> getSelectedCards() {
		return new ArrayList<>(selection);
	}

	/**
	 * What the other views see of the selection (Card Info, Rulings...): a card of the library is face down, it is not
	 * revealed by selecting it (before a draw or a scry). It is when the library is spread out on the screen to be read.
	 */
	public List<MagicCardGame> getRevealedSelection() {
		List<MagicCardGame> res = new ArrayList<>();
		boolean libraryShown = expanded.contains(Zone.LIBRARY);
		for (MagicCardGame c : selection)
			if (!isHidden(c, libraryShown))
				res.add(c);
		return res;
	}

	/** True for a card that nobody may look at: in the library, which is not spread out. */
	static boolean isHidden(MagicCardGame card, boolean libraryShown) {
		return card.getZone() == Zone.LIBRARY && !libraryShown;
	}

	public void setSelectedCards(List<?> cards) {
		selection.clear();
		for (Object o : cards) {
			if (o instanceof MagicCardGame && !selection.contains(o))
				selection.add((MagicCardGame) o);
		}
		redraw();
	}

	public void setSelectionListener(Runnable r) {
		this.selectionListener = r;
	}

	private String opponentName;

	/** The name of the deck played against (shown in the title of the battlefield), or null. */
	public void setOpponentName(String name) {
		if (name == null ? opponentName == null : name.equals(opponentName))
			return;
		opponentName = name;
		if (!isDisposed())
			redraw();
	}

	/** Called with the card and the kind of counter when its badge is clicked. */
	public void setCounterListener(CounterListener l) {
		this.counterListener = l;
	}

	/**
	 * Shows what the player has, as cards (with the number on them for energy, experience and poison).
	 *
	 * @param m
	 *            kind of marker -> number (1 for the ones that are had or not)
	 * @param cards
	 *            kind of marker -> the card that shows it (a plain card with its name when there is none)
	 */
	public void setMarkers(Map<String, Integer> m, Map<String, ? extends IMagicCard> cards) {
		markerCards.keySet().retainAll(m.keySet());
		for (Map.Entry<String, Integer> e : m.entrySet()) {
			String kind = e.getKey();
			IMagicCard shown = cards == null ? null : cards.get(kind);
			MagicCardGame g = markerCards.get(kind);
			if (g == null || (shown != null && g.getBase() != shown.getBase())) {
				if (shown == null) {
					MagicCard stub = new MagicCard();
					stub.setName(PlayerMarkers.label(kind));
					shown = stub;
				}
				g = new MagicCardGame(shown);
				g.setZone(Zone.BATTLEFIELD);
				markerCards.put(kind, g);
			}
			g.clearCounters();
			if (PlayerMarkers.isNumeric(kind))
				g.setCounter(kind, e.getValue());
		}
		redraw();
	}

	/** The kind of marker that this card shows, or null when it is a card of the game. */
	private String markerKindOf(MagicCardGame card) {
		for (Map.Entry<String, MagicCardGame> e : markerCards.entrySet()) {
			if (e.getValue() == card)
				return e.getKey();
		}
		return null;
	}

	/** The look of the big Draw button: the picture and the tip of the button of the toolbar. */
	public void setDrawLook(org.eclipse.jface.resource.ImageDescriptor picture, String tip) {
		if (drawImage != null)
			drawImage.dispose();
		drawImage = picture == null ? null : picture.createImage(false, getDisplay());
		drawTip = tip;
		redraw();
	}

	/** Called when the big Draw button, under the Untap/Upkeep one, is clicked. */
	public void setDrawListener(Runnable r) {
		this.drawListener = r;
	}

	/** Which of the big buttons can be used now: the others are drawn grey and do nothing. */
	public void setButtonStates(boolean untap, boolean draw, boolean endTurn) {
		if (untapEnabled == untap && drawEnabled == draw && endTurnEnabled == endTurn)
			return;
		untapEnabled = untap;
		drawEnabled = draw;
		endTurnEnabled = endTurn;
		if (!isDisposed())
			redraw();
	}

	/** The look of the big End Turn button: the picture and the tip of the button of the toolbar. */
	public void setEndTurnLook(org.eclipse.jface.resource.ImageDescriptor picture, String tip) {
		if (endTurnImage != null)
			endTurnImage.dispose();
		endTurnImage = picture == null ? null : picture.createImage(false, getDisplay());
		endTurnTip = tip;
		redraw();
	}

	/** Called when the big End Turn button, under the Draw one, is clicked. */
	public void setEndTurnListener(Runnable r) {
		this.endTurnListener = r;
	}

	/** Where the End Turn button is now, or null. */
	Box endTurnButtonBox() {
		Region lib = TableTopLayout.find(regions(), Zone.LIBRARY, true);
		return lib == null ? null : TableTopLayout.endTurnButton(lib);
	}

	/** Where the Draw button is now, or null. */
	Box drawButtonBox() {
		Region lib = TableTopLayout.find(regions(), Zone.LIBRARY, true);
		return lib == null ? null : TableTopLayout.drawButton(lib);
	}

	/** The look of the big Untap/Upkeep button: the picture and the tip of the button of the toolbar. */
	public void setNextTurnLook(org.eclipse.jface.resource.ImageDescriptor picture, String tip) {
		if (nextTurnImage != null)
			nextTurnImage.dispose();
		nextTurnImage = picture == null ? null : picture.createImage(false, getDisplay());
		nextTurnTip = tip;
		redraw();
	}

	/** Called when the big Untap/Upkeep button, at the right of the library, is clicked. */
	public void setNextTurnListener(Runnable r) {
		this.nextTurnListener = r;
	}

	/** Where the Next Turn button is now, or null. */
	Box nextTurnButtonBox() {
		Region lib = TableTopLayout.find(regions(), Zone.LIBRARY, true);
		return lib == null ? null : TableTopLayout.nextTurnButton(lib);
	}

	public void setMarkerListener(MarkerListener l) {
		this.markerListener = l;
	}

	public void setDoubleClickListener(Runnable r) {
		this.doubleClickListener = r;
	}

	/** What the other views saw of the selection the last time, to tell them when it changes without a new selection. */
	private List<MagicCardGame> lastRevealed = new ArrayList<>();

	private void fireSelection() {
		lastRevealed = getRevealedSelection();
		if (selectionListener != null)
			selectionListener.run();
	}

	private String libraryFilter = "";

	/** Shows only the cards of the library strip that match this search (see {@link #matchesFilter}); empty: all. */
	public void setLibraryFilter(String text) {
		String t = text == null ? "" : text.trim();
		if (t.equals(libraryFilter))
			return;
		libraryFilter = t;
		if (!isDisposed())
			redraw();
	}

	/**
	 * Whether a card matches a search: every word must be in the name or in the type line ("land", "forest",
	 * "legendary creature"); a word starting with "o:" is looked for in the rules text instead. An empty search
	 * matches everything.
	 */
	static boolean matchesFilter(String filter, String name, String type, String oracle) {
		if (filter == null || filter.trim().isEmpty())
			return true;
		String n = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
		String t = type == null ? "" : type.toLowerCase(java.util.Locale.ROOT);
		String o = oracle == null ? "" : oracle.toLowerCase(java.util.Locale.ROOT);
		for (String word : filter.trim().toLowerCase(java.util.Locale.ROOT).split("\\s+")) {
			if (word.startsWith("o:")) {
				if (word.length() > 2 && !o.contains(word.substring(2)))
					return false;
			} else if (!n.contains(word) && !t.contains(word)) {
				return false;
			}
		}
		return true;
	}

	/** The cards of a zone as shown: the strip of the library, graveyard or exile only shows the ones that match the search. */
	List<MagicCardGame> shownCardsOf(Zone z, boolean strip) {
		List<MagicCardGame> all = cardsOf(z);
		if (!strip || (z != Zone.LIBRARY && z != Zone.GRAVEYARD && z != Zone.EXILE) || libraryFilter.isEmpty())
			return all;
		List<MagicCardGame> res = new ArrayList<>();
		for (MagicCardGame c : all)
			if (matchesFilter(libraryFilter, c.getName(), c.getType(), c.getOracleText()))
				res.add(c);
		return res;
	}

	private List<MagicCardGame> cardsOf(Zone z) {
		List<MagicCardGame> l = byZone.get(z);
		return l == null ? Collections.<MagicCardGame>emptyList() : l;
	}

	// ---------------------------------------------------------------- scene

	/** The regions as laid out now (with the stack panel when there is a stack), for the tests. */
	List<Region> regionsForTest() {
		return regions();
	}

	/** The zones shown spread out, for the tests. */
	Set<Zone> shownZonesForTest() {
		return shownZones();
	}

	private Set<Zone> shownZones() {
		Set<Zone> s = EnumSet.noneOf(Zone.class);
		s.addAll(expanded);
		if (scryZone && !cardsOf(Zone.SCRY).isEmpty()) // (a single card looked at is on top of the library, see scene())
			s.add(Zone.SCRY);
		return s;
	}

	/** The top card of a pile: the first of the library, the last put in the graveyard or the exile. */
	static MagicCardGame topOf(Zone zone, List<MagicCardGame> cards) {
		if (cards.isEmpty())
			return null;
		return zone == Zone.LIBRARY ? cards.get(0) : cards.get(cards.size() - 1);
	}

	private List<Region> regions() {
		Rectangle r = getClientArea();
		r = new Rectangle(r.x, r.y, r.width, r.height - pillStrip()); // the strip of the active player mark stays free
		boolean single = singleRowBattlefield();
		boolean stack = !cardsOf(Zone.STACK).isEmpty();
		if (single) { // two tables top and bottom: the stack is a column at the right of the battlefield and the hand
			List<Region> bare = TableTopLayout.regions(r.width, r.height, shownZones(), pilesLeft, handOnTop, true, 0);
			if (!stack)
				return bare;
			Region battle0 = TableTopLayout.find(bare, Zone.BATTLEFIELD, false);
			int fit = battle0 == null ? 0 : TableTopLayout.battlefieldCardHeight(battle0, null, true);
			int stackCardH = Math.max(TableTopLayout.MIN_CARD_HEIGHT / 2, Math.min(MAX_STACK_CARD_HEIGHT, fit));
			int columnW = (int) (stackCardH * TableTopLayout.ASPECT) + 4 * TableTopLayout.GAP;
			return TableTopLayout.regions(r.width, r.height, shownZones(), pilesLeft, handOnTop, true, 0, columnW);
		}
		List<Region> res = TableTopLayout.regions(r.width, r.height, shownZones(), pilesLeft, handOnTop);
		if (stack) { // the shared stack: a panel at the side of the battlefield of the active player
			Region battle = TableTopLayout.find(res, Zone.BATTLEFIELD, false);
			Region hand = TableTopLayout.find(res, Zone.HAND, false);
			if (battle != null)
				res = TableTopLayout.withStack(res, stackSide, Math.min(
						stackSide.isHorizontal() ? MAX_STACK_ROW_CARD_HEIGHT : MAX_STACK_CARD_HEIGHT,
						TableTopLayout.battlefieldCardHeight(battle, hand, singleRowBattlefield())));
		}
		return res;
	}

	/**
	 * Two tables top and bottom are low: the battlefield is one row of cards, lands included, so that the cards are big,
	 * and the stack is a column at the right (the stack side TOP or BOTTOM only tells that the tables are top and bottom).
	 * Alone, or side by side, the lands have their own row.
	 */
	boolean singleRowBattlefield() {
		return opponentName != null && stackSide.isHorizontal();
	}

	private static final int MAX_STACK_CARD_HEIGHT = 190;
	/** In a horizontal panel (two tables top and bottom) the cards are lower: the battlefield keeps its room. */
	private static final int MAX_STACK_ROW_CARD_HEIGHT = 150;
	/** The colours of the two players: their table, and the cards they put on the shared stack. */
	private static final org.eclipse.swt.graphics.RGB[] PLAYER_RGB = { new org.eclipse.swt.graphics.RGB(60, 130, 220),
			new org.eclipse.swt.graphics.RGB(230, 140, 40) };
	private TableTopLayout.StackSide stackSide = TableTopLayout.StackSide.RIGHT;
	private int playerNumber = 1;
	private boolean activePlayer = true;
	private java.util.function.ToIntFunction<MagicCardGame> ownerOf;
	/** the names of the decks of player 1 and 2, for the tip of a card of the stack */
	private final String[] playerNames = new String[2];

	/** The deck names of the two players (index 0: player 1), shown as "Cast by..." on a card of the shared stack. */
	public void setPlayerNames(String first, String second) {
		playerNames[0] = first;
		playerNames[1] = second;
	}

	/** Who cast the card when it is on the shared stack of a game against another deck, else null. */
	String stackOwnerTip(MagicCardGame card) {
		if (card == null || card.getZone() != Zone.STACK || ownerOf == null || opponentName == null)
			return null;
		int n = ownerOf.applyAsInt(card);
		String name = playerNames[Math.max(0, Math.min(1, n - 1))];
		return name == null ? "Player " + n : "Cast by " + name;
	}

	/**
	 * Who plays on this table, for the colour band of the table and the active player mark.
	 *
	 * @param number
	 *            1 or 2 (the colour of the player)
	 * @param active
	 *            it is the turn of this player
	 * @param side
	 *            the edge of the battlefield where the shared stack panel is: the one facing the other table
	 */
	public void setPlayer(int number, boolean active, TableTopLayout.StackSide side) {
		playerNumber = number;
		activePlayer = active;
		stackSide = side;
		if (!isDisposed())
			redraw();
	}

	/** Tells which player (1 or 2) owns a card of the shared stack, for its colour. */
	public void setOwnerFunction(java.util.function.ToIntFunction<MagicCardGame> f) {
		ownerOf = f;
	}

	private org.eclipse.swt.graphics.Color playerColor(int number) {
		return playerColors[Math.max(0, Math.min(1, number - 1))];
	}
	private org.eclipse.swt.graphics.Color[] playerColors;

	private boolean pilesLeft;
	private final Map<Character, Runnable> shortcuts = new HashMap<>();

	/**
	 * A key of the table, pressed alone (no Ctrl, Alt or Command), that does something to the selected cards. It works
	 * only while the table has the focus: it is local, it is not a command of the workbench.
	 *
	 * @param key
	 *            the letter, or '\r' for Enter
	 */
	public void setShortcut(char key, Runnable action) {
		shortcuts.put(Character.toLowerCase(key), action);
	}

	/** The key (lower case) when it was pressed alone, a character that is not a control one, else null. */
	static Character shortcutKey(char character, int stateMask) {
		if ((stateMask & (SWT.CTRL | SWT.ALT | SWT.COMMAND)) != 0)
			return null;
		if (character == 0 || (character < ' ' && character != '\r'))
			return null;
		return Character.toLowerCase(character);
	}
	private boolean handOnTop;

	/** The hand at the top and the battlefield below it: the top one of two tables, top and bottom. */
	public void setHandOnTop(boolean top) {
		if (handOnTop == top)
			return;
		handOnTop = top;
		if (!isDisposed())
			redraw();
	}

	/** The piles (library, graveyard, exile) at the left of the table: the left one of two tables side by side. */
	public void setPilesLeft(boolean left) {
		if (pilesLeft == left)
			return;
		pilesLeft = left;
		if (!isDisposed())
			redraw();
	}

	/** The cards on the screen, in drawing order (a later one is over an earlier one). */
	private List<Placed> scene(List<Region> regions) {
		List<Placed> res = new ArrayList<>();
		// the cards of the other zones are never bigger than those of the hand
		Region hand = TableTopLayout.find(regions, Zone.HAND, false);
		int maxCardH = hand == null ? Integer.MAX_VALUE : TableTopLayout.singleRowCardHeight(hand);
		Region battle = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		// the emblems and the markers are cards as big as the biggest of the battlefield, in a row at its bottom right
		int tableCardH = battle == null ? maxCardH
				: TableTopLayout.battlefieldCardHeight(battle, hand, singleRowBattlefield());
		boolean extras = !emblems.isEmpty() || !markerCards.isEmpty();
		Box battleArea = battle == null ? null : battlefieldArea(battle, tableCardH);
		int battleCardH = battle == null || !extras ? tableCardH
				: Math.min(tableCardH, Math.max(TableTopLayout.MIN_CARD_HEIGHT, battleArea.height - 2 * TableTopLayout.GAP));
		for (Region region : regions) {
			List<MagicCardGame> cards = shownCardsOf(region.zone, !region.pile);
			if (region.pile) {
				// one card looked at (scry 1): it is shown face up on top of the library, no zone for it
				List<MagicCardGame> looked = cardsOf(Zone.SCRY);
				if (region.zone == Zone.LIBRARY && looked.size() == 1 && !scryZone) {
					res.add(new Placed(region, looked.get(0), new Slot(0, TableTopLayout.pileCard(region), false), false,
							true));
					continue;
				}
				if (cards.isEmpty())
					continue;
				// a card selected in the spread out zone is shown in full on top of the pile, to be read
				MagicCardGame featured = expanded.contains(region.zone) ? firstSelectedIn(region.zone) : null;
				if (region.zone == Zone.LIBRARY) {
					MagicCardGame top = featured != null ? featured : topOf(region.zone, cards);
					Slot slot = new Slot(0, TableTopLayout.pileCard(region), false);
					res.add(new Placed(region, top, slot, featured == null, true));
				} else {
					for (Slot s : TableTopLayout.pileSlots(region, cards.size()))
						res.add(new Placed(region, cards.get(s.index), s, false, true));
					if (featured != null)
						res.add(new Placed(region, featured, new Slot(0, TableTopLayout.featuredCard(region), false),
								false, false));
				}
				continue;
			}
			if (region.zone == Zone.STACK) { // cascaded: the name of every card shows, the top one is last (drawn over the others)
				for (Slot s : TableTopLayout.stackSlots(region, cards.size()))
					res.add(new Placed(region, cards.get(s.index), s, false, true));
				continue;
			}
			boolean[] tapped = new boolean[cards.size()];
			for (int i = 0; i < tapped.length; i++)
				tapped[i] = cards.get(i).isTapped();
			List<Slot> slots;
			if (region.zone == Zone.BATTLEFIELD) {
				boolean[] land = new boolean[cards.size()];
				for (int i = 0; i < land.length; i++)
					land[i] = isLand(cards.get(i));
				slots = TableTopLayout.battlefieldSlots(battleArea, tapped, land, battleCardH, handOnTop,
							singleRowBattlefield());
			} else if (region.zone == Zone.HAND) {
				slots = TableTopLayout.handSlots(region.content(), tapped, maxCardH);
			} else {
				slots = TableTopLayout.slots(region.content(), tapped, region.maxRows(), maxCardH);
			}
			if (region.zone == Zone.HAND) {
				// the cards of the hand overlap by their left part, not their right one: the cost, at the top right of a
				// card, stays readable (so an earlier card is drawn over the next one)
				slots = new ArrayList<>(slots);
				java.util.Collections.reverse(slots);
			}
			for (Slot s : slots)
				res.add(new Placed(region, cards.get(s.index), s, false));
			if (region.zone == Zone.BATTLEFIELD) {
				List<MagicCardGame> row = new ArrayList<>(emblems);
				row.addAll(markerCards.values());
				List<Box> boxes = extraBoxes(region, row.size(), tableCardH);
				for (int i = 0; i < row.size(); i++)
					res.add(new Placed(region, row.get(i), new Slot(i, boxes.get(i), false), false));
			}
		}
		return res;
	}

	/** A land (a token is not): the lands have their own row on the battlefield. */
	static boolean isLand(MagicCardGame card) {
		String type = card.getType();
		return !card.isToken() && type != null && type.contains("Land");
	}

	/** The height taken at the bottom of the battlefield by the row of the emblems and the markers (none: nothing). */
	static int reservedHeight(boolean any, int cardHeight) {
		return any ? cardHeight + TableTopLayout.GAP : 0;
	}

	/** Where the cards of the battlefield go: all of it, but the bottom row kept for the emblems and the markers. */
	private Box battlefieldArea(Region battle, int cardHeight) {
		Box c = battle.content();
		int reserved = reservedHeight(!emblems.isEmpty() || !markerCards.isEmpty(), cardHeight);
		return new Box(c.x, c.y, c.width, c.height - reserved);
	}

	/** Where the emblems and the markers go: cards, from the right, at the bottom of the battlefield. */
	private List<Box> extraBoxes(Region battle, int count, int cardHeight) {
		List<Box> res = new ArrayList<>();
		Box c = battle.content();
		int w = (int) (cardHeight * TableTopLayout.ASPECT);
		int x = c.x + c.width - w;
		int y = c.y + c.height - cardHeight - 1;
		for (int i = 0; i < count; i++)
			res.add(null);
		for (int i = count - 1; i >= 0; i--) {
			res.set(i, new Box(x, y, w, cardHeight));
			x -= w + TableTopLayout.GAP;
		}
		return res;
	}

	private MagicCardGame firstSelectedIn(Zone zone) {
		for (MagicCardGame c : selection) {
			if (c.getZone() == zone)
				return c;
		}
		return null;
	}

	MagicCardGame cardAt(int x, int y) {
		List<Placed> scene = scene(regions());
		for (int i = scene.size() - 1; i >= 0; i--) {
			Placed p = scene.get(i);
			if (p.clip && !p.region.box.contains(x, y))
				continue;
			if (p.slot.box.contains(x, y))
				return p.card;
		}
		return null;
	}

	/** The zone of the card or of the part of the table that the mouse was last pressed on, or null. */
	public Zone getContextZone() {
		return contextZone;
	}

	// ---------------------------------------------------------------- mouse

	private static final boolean MAC = "cocoa".equals(SWT.getPlatform());

	/** Extends the selection: Ctrl, or Cmd on a Mac (where Ctrl+click is the right click). */
	static boolean isMultiSelect(int stateMask) {
		return (stateMask & (MAC ? SWT.COMMAND : SWT.CTRL)) != 0;
	}

	/** The right button, or Ctrl+click on a Mac. */
	static boolean isContextClick(int button, int stateMask) {
		return button == 3 || (MAC && button == 1 && (stateMask & SWT.CTRL) != 0);
	}

	/**
	 * Left / right: selects the previous / next card of the list in which the selection is (the hand, the battlefield,
	 * a zone shown spread out); with no selection, of the zone shown spread out.
	 */
	void moveSelection(int dir) {
		Zone zone = selection.isEmpty() ? null : selection.get(0).getZone();
		if (zone == null || !isListed(zone)) {
			zone = null;
			for (Zone z : new Zone[] { Zone.SCRY, Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE }) {
				if (shownZones().contains(z) && !cardsOf(z).isEmpty()) {
					zone = z;
					break;
				}
			}
		}
		if (zone == null)
			return;
		List<MagicCardGame> list = shownCardsOf(zone, true);
		int next = nextIndex(selection.isEmpty() ? -1 : list.indexOf(selection.get(0)), list.size(), dir);
		if (next < 0)
			return;
		MagicCardGame card = list.get(next);
		if (selection.size() == 1 && selection.get(0) == card)
			return;
		selection.clear();
		selection.add(card);
		fireSelection();
		redraw();
	}

	/** Whether the cards of the zone are all shown, in a row: the hand, the battlefield and the zones spread out. */
	private boolean isListed(Zone zone) {
		return zone == Zone.HAND || zone == Zone.BATTLEFIELD || zone == Zone.STACK || shownZones().contains(zone);
	}

	/** The index after a key press: the first (or last) card with no current one, else one step, never off the list. */
	static int nextIndex(int current, int size, int dir) {
		if (size <= 0)
			return -1;
		if (current < 0)
			return dir > 0 ? 0 : size - 1;
		return Math.max(0, Math.min(size - 1, current + dir));
	}

	private void onMouseDown(MouseEvent e) {
		forceFocus();
		boolean context = isContextClick(e.button, e.stateMask);
		if (e.button != 1 && !context)
			return;
		Badge badge = e.button == 1 && !context ? badgeAt(e.x, e.y) : null;
		Box next = e.button == 1 && !context ? nextTurnButtonBox() : null;
		if (next != null && next.contains(e.x, e.y)) { // the big Next Turn button
			if (nextTurnListener != null && untapEnabled)
				getDisplay().asyncExec(() -> {
					if (!isDisposed())
						nextTurnListener.run();
				});
			return;
		}
		Box draw = e.button == 1 && !context ? drawButtonBox() : null;
		if (draw != null && draw.contains(e.x, e.y)) { // the big Draw button
			if (drawListener != null && drawEnabled)
				getDisplay().asyncExec(() -> {
					if (!isDisposed())
						drawListener.run();
				});
			return;
		}
		Box end = e.button == 1 && !context ? endTurnButtonBox() : null;
		if (end != null && end.contains(e.x, e.y)) { // the big End Turn button
			if (endTurnListener != null && endTurnEnabled)
				getDisplay().asyncExec(() -> {
					if (!isDisposed())
						endTurnListener.run();
				});
			return;
		}
		MagicCardGame hit = badge != null ? badge.card : cardAt(e.x, e.y);
		String markerKind = hit == null ? null : markerKindOf(hit);
		if (markerKind != null) { // a marker of the player: it is not a card of the game
			if (!context && markerListener != null) {
				org.eclipse.swt.graphics.Point below = toDisplay(e.x, e.y + 8);
				getDisplay().asyncExec(() -> {
					if (!isDisposed())
						markerListener.edit(markerKind, below);
				});
			}
			if (context)
				contextZone = Zone.BATTLEFIELD;
			return;
		}
		Region under = TableTopLayout.regionAt(regions(), e.x, e.y);
		contextZone = hit != null ? hit.getZone() : under == null ? null : under.zone;
		boolean multi = !context && isMultiSelect(e.stateMask);
		List<MagicCardGame> before = new ArrayList<>(selection);
		if (hit == null) {
			if (!context && !multi)
				selection.clear();
		} else if (multi) {
			if (!selection.remove(hit))
				selection.add(hit);
		} else if (!selection.contains(hit)) {
			selection.clear();
			selection.add(hit);
		}
		if (!before.equals(selection))
			fireSelection();
		redraw();
		if (badge != null && counterListener != null) // after this click is handled: it opens a dialog
			getDisplay().asyncExec(() -> {
				if (!isDisposed())
					counterListener.edit(badge.card, badge.kind,
							toDisplay(badge.area.x, badge.area.y + badge.area.height));
			});
	}

	/** The kind of marker of the player shown at this point, or null. */
	String markerAt(int x, int y) {
		MagicCardGame g = cardAt(x, y);
		return g == null ? null : markerKindOf(g);
	}

	private Badge badgeAt(int x, int y) {
		for (int i = badges.size() - 1; i >= 0; i--) {
			if (badges.get(i).area.contains(x, y))
				return badges.get(i);
		}
		return null;
	}

	/** Whether a counter badge is under the point (as last painted). */
	boolean isBadgeAt(int x, int y) {
		return badgeAt(x, y) != null;
	}

	// ---------------------------------------------------------------- paint

	private void paint(GC gc) {
		Rectangle client = getClientArea();
		gc.setBackground(headerColor);
		gc.fillRectangle(client);
		gc.setAntialias(SWT.ON);
		gc.setInterpolation(SWT.HIGH);
		badges.clear();
		List<Region> regions = regions();
		for (Region region : regions)
			paintRegion(gc, region);
		for (Placed p : scene(regions)) {
			if (p.clip) {
				Box rb = p.region.box;
				gc.setClipping(rb.x, rb.y, rb.width, rb.height);
			}
			paintCard(gc, p);
			if (p.clip)
				gc.setClipping((Rectangle) null);
		}
		// the counters over all the cards, so that the next card of a stack does not hide them
		for (Placed p : scene(regions)) {
			if (p.clip) {
				Box rb = p.region.box;
				gc.setClipping(rb.x, rb.y, rb.width, rb.height);
			}
			paintCounters(gc, p);
			if (p.clip)
				gc.setClipping((Rectangle) null);
		}
		Region library = TableTopLayout.find(regions, Zone.LIBRARY, true);
		Box button = library == null ? null : TableTopLayout.nextTurnButton(library);
		if (button != null)
			paintButton(gc, button, nextTurnImage, false, SMALL_ICON, untapEnabled);
		Box drawBox = library == null ? null : TableTopLayout.drawButton(library);
		if (drawBox != null)
			paintButton(gc, drawBox, drawImage, true, 1.0, drawEnabled);
		Box endBox = library == null ? null : TableTopLayout.endTurnButton(library);
		if (endBox != null)
			paintButton(gc, endBox, endTurnImage, false, SMALL_ICON, endTurnEnabled);
		paintActivePlayer(gc, regions);
		for (Region region : regions) {
			if (region.pile)
				paintPileTitle(gc, region);
		}
		paintTurnFrame(gc, client);
	}

	/** The width of the frame that tells the active table, and how dark the table that waits is. */
	static final int TURN_FRAME = 5;
	static final int WAITING_ALPHA = 70;

	/**
	 * Against another deck, who plays is clear at a glance: the table of the active player has a frame (not on top, where the title is) in the colour of
	 * the player, the other one is darkened.
	 */
	private void paintTurnFrame(GC gc, Rectangle client) {
		if (opponentName == null)
			return;
		if (activePlayer) {
			gc.setBackground(playerColor(playerNumber));
			gc.fillRectangle(client.x, client.y + client.height - TURN_FRAME, client.width, TURN_FRAME);
			gc.fillRectangle(client.x, client.y, TURN_FRAME, client.height);
			gc.fillRectangle(client.x + client.width - TURN_FRAME, client.y, TURN_FRAME, client.height);
		} else {
			gc.setAlpha(WAITING_ALPHA);
			gc.setBackground(getDisplay().getSystemColor(SWT.COLOR_BLACK));
			gc.fillRectangle(client);
			gc.setAlpha(255);
		}
	}

	/** Paints the table on this GC (for the tests, which read the pixels). */
	void paintForTest(GC gc) {
		paint(gc);
	}

	/** A big button at the right of the library: the picture of the button of the toolbar, bigger, with no background. */
	/** The Untap/Upkeep and End Turn pictures fill their whole square, the Draw one does not: they are drawn smaller. */
	private static final double SMALL_ICON = 0.7;

	private void paintButton(GC gc, Box b, Image image, boolean isDraw, double scale, boolean enabled) {
		gc.setAlpha(enabled ? 255 : 70); // a button that cannot be used now is faded
		if (image != null) {
			Rectangle ib = image.getBounds();
			int side = (int) (Math.min(b.width, b.height) * scale);
			gc.drawImage(image, 0, 0, ib.width, ib.height, b.x + (b.width - side) / 2,
					b.y + (b.height - side) / 2, side, side);
			gc.setAlpha(255);
			return;
		}
		gc.setForeground(textColor); // no picture (not in the application): a plain arrow, a card for the draw one
		int cx = b.x + b.width / 2;
		int cy = b.y + b.height / 2;
		gc.setLineWidth(3);
		if (isDraw) {
			gc.drawRoundRectangle(cx - 6, cy - 8, 12, 16, 3, 3);
		} else {
			gc.drawLine(cx - 8, cy, cx + 8, cy);
			gc.drawLine(cx + 2, cy - 7, cx + 8, cy);
			gc.drawLine(cx + 2, cy + 7, cx + 8, cy);
		}
		gc.setLineWidth(1);
		gc.setAlpha(255);
	}

	/**
	 * "Active player", in the colour of the player: on the title line of the zone at the top of the table (the battlefield,
	 * or the hand of the deck on top) - between the two rows of cards of the battlefield when the tables are side by side -
	 * and again in the strip under the last zone (see {@link #pillStrip()}).
	 */
	private void paintActivePlayer(GC gc, List<Region> regions) {
		Region battle = TableTopLayout.find(regions, Zone.BATTLEFIELD, false);
		if (battle == null || !activePlayer || opponentName == null)
			return;
		String text = "Active player";
		org.eclipse.swt.graphics.Point ext = gc.textExtent(text);
		int w = ext.x + 16;
		int h = TableTopLayout.HEADER - 2;
		Box c = battle.content();
		if (singleRowBattlefield()) { // the cards are in one row: the mark is on the title line of the top zone
			Region top = handOnTop ? TableTopLayout.find(regions, Zone.HAND, false) : battle;
			if (top == null)
				top = battle;
			Box tc = top.content();
			paintPill(gc, text, ext, tc.x + (tc.width - w) / 2, top.box.y + 1, w, h);
		} else {
			int mh = ext.y + 4;
			paintPill(gc, text, ext, c.x + (c.width - w) / 2, c.y + (c.height - mh) / 2, w, mh);
		}
		int strip = pillStrip();
		if (strip > 0)
			paintPill(gc, text, ext, c.x + (c.width - w) / 2, getClientArea().height - TURN_FRAME - h - 1, w, h);
	}

	/** The room kept under the zones, against another deck, for the mark of the active player (and the frame). */
	int pillStrip() {
		if (opponentName == null)
			return 0;
		return Math.min(TableTopLayout.HEADER + TURN_FRAME, getClientArea().height / 4);
	}

	private void paintPill(GC gc, String text, org.eclipse.swt.graphics.Point ext, int x, int y, int w, int h) {
		gc.setAlpha(210);
		gc.setBackground(playerColor(playerNumber));
		gc.fillRoundRectangle(x, y, w, h, 10, 10);
		gc.setAlpha(255);
		gc.setForeground(counterTextColor);
		gc.drawText(text, x + 8, y + (h - ext.y) / 2, true);
	}

	private void paintRegion(GC gc, Region region) {
		Box b = region.box;
		gc.setBackground(region.zone == Zone.BATTLEFIELD ? battlefieldColor : zoneColor);
		gc.fillRectangle(b.x + 1, b.y + 1, b.width - 2, b.height - 2);
		if (region.pile) {
			if (cardsOf(region.zone).isEmpty()
					&& !(region.zone == Zone.LIBRARY && cardsOf(Zone.SCRY).size() == 1 && !scryZone)) { // an empty frame where the cards will be
				Box c = TableTopLayout.pileCard(region);
				gc.setForeground(textColor);
				gc.setLineStyle(SWT.LINE_DASH);
				gc.setClipping(b.x, b.y, b.width, b.height);
				gc.drawRoundRectangle(c.x, c.y, c.width, c.height, 8, 8);
				gc.setClipping((Rectangle) null);
				gc.setLineStyle(SWT.LINE_SOLID);
			}
			return; // the title is drawn over the cards, see paintPileTitle
		}
		gc.setForeground(textColor);
		int count = cardsOf(region.zone).size();
		int shown = shownCardsOf(region.zone, true).size();
		String title = region.zone.getLabel() + " (" + (shown == count ? count + "" : shown + " of " + count) + ")";
		if (region.zone == Zone.BATTLEFIELD && opponentName != null)
			title += "   -   Playing against " + opponentName;
		if (region.zone == Zone.BATTLEFIELD && opponentName != null) {
			// the colour of the player, the same as on the cards he put on the stack
			gc.setBackground(playerColor(playerNumber));
			gc.fillRectangle(b.x + 1, b.y + 1, b.width - 2, TableTopLayout.HEADER - 2);
			gc.setForeground(counterTextColor);
		}
		gc.drawText(title, b.x + TableTopLayout.GAP, b.y + 1, true);
	}

	/** The name and the count of a pile, over its cards (a card shown in full can cover the title place of its zone). */
	private void paintPileTitle(GC gc, Region region) {
		Box b = region.box;
		int count = cardsOf(region.zone).size();
		String title = region.zone.getLabel() + " (" + count + ")";
		int th = gc.textExtent(title).y + 2;
		int tw = gc.textExtent(title).x + 8;
		gc.setAlpha(200);
		gc.setBackground(headerColor);
		gc.fillRoundRectangle(b.x + 2, b.y + 1, Math.min(tw, b.width - 4), th, 6, 6);
		gc.setAlpha(255);
		gc.setForeground(textColor);
		gc.drawText(title, b.x + 6, b.y + 2, true);
	}

	private void paintCard(GC gc, Placed p) {
		Box b = p.slot.box;
		boolean tapped = p.slot.tapped;
		int fw = tapped ? b.height : b.width; // card size before it is turned
		int fh = tapped ? b.width : b.height;
		Transform t = new Transform(getDisplay());
		try {
			t.translate(b.x + b.width / 2f, b.y + b.height / 2f);
			if (tapped) // the exile lies the other way: the top of its cards to the left
				t.rotate(p.region.pile && p.region.zone == Zone.EXILE ? -90 : 90);
			gc.setTransform(t);
			paintFace(gc, p, fw, fh);
			if (p.region.zone == Zone.STACK && ownerOf != null && opponentName != null) { // who cast it
				gc.setForeground(playerColor(ownerOf.applyAsInt(p.card)));
				gc.setLineWidth(3);
				gc.drawRoundRectangle(-fw / 2, -fh / 2, fw, fh, 8, 8);
				gc.setLineWidth(1);
			}
			if (selection.contains(p.card)) {
				gc.setForeground(selectColor);
				gc.setLineWidth(3);
				// on the stack the owner's colour stays visible: the selection is drawn around it
				int out = p.region.zone == Zone.STACK && ownerOf != null && opponentName != null ? 3 : 0;
				gc.drawRoundRectangle(-fw / 2 - out, -fh / 2 - out, fw + 2 * out, fh + 2 * out, 8, 8);
				gc.setLineWidth(1);
			}
		} finally {
			gc.setTransform(null);
			t.dispose();
		}
	}

	/**
	 * One badge per kind of counter on the card, at its top (the cards of the graveyard and exile stacks only show
	 * their top): side by side on a stacked card, one under the other on the others. Always upright.
	 */
	private void paintCounters(GC gc, Placed p) {
		if (p.faceDown || !p.card.hasCounters())
			return;
		Box b = p.slot.box;
		boolean stacked = p.region.pile && p.region.zone != Zone.LIBRARY;
		// a badge may be wider than a narrow card: on a stacked card it has the width of the zone
		int left = stacked ? p.region.box.x + 2 : b.x + 2;
		int right = stacked ? p.region.box.x + p.region.box.width - 2 : Integer.MAX_VALUE;
		int x = left;
		int y = b.y + 2;
		for (Map.Entry<String, Integer> e : p.card.getCounters().entrySet()) {
			String text = counterText(e.getKey(), e.getValue());
			org.eclipse.swt.graphics.Point ext = gc.textExtent(text);
			int w = Math.min(ext.x + 8, Math.max(20, right - x));
			int h = ext.y + 2;
			if (stacked ? x >= right - 8 : y + h > b.y + b.height)
				break;
			gc.setAlpha(225);
			gc.setBackground(counterColor);
			gc.fillRoundRectangle(x, y, w, h, 8, 8);
			badges.add(new Badge(new Rectangle(x, y, w, h), p.card, e.getKey()));
			gc.setAlpha(255);
			gc.setForeground(counterTextColor);
			Rectangle outer = gc.getClipping();
			gc.setClipping(outer.intersection(new Rectangle(x, y, w, h)));
			gc.drawText(text, x + 4, y + 1, true);
			gc.setClipping(outer);
			if (stacked)
				x += w + 2;
			else
				y += h + 2;
		}
	}

	/** "time x3" - the label of a counter badge. */
	static String counterText(String name, int count) {
		return name + " \u00d7" + count;
	}

	private void paintFace(GC gc, Placed p, int w, int h) {
		int x = -w / 2;
		int y = -h / 2;
		if (p.faceDown) {
			Image back = backImage();
			if (back != null) {
				Rectangle ib = back.getBounds();
				gc.drawImage(back, 0, 0, ib.width, ib.height, x, y, w, h);
			} else {
				paintBack(gc, x, y, w, h);
			}
			return;
		}
		Image im = imageOf(p.card);
		if (im != null) {
			Rectangle ib = im.getBounds();
			gc.drawImage(im, 0, 0, ib.width, ib.height, x, y, w, h);
			return;
		}
		// no picture (yet): a plain card with its name
		gc.setBackground(textColor);
		gc.fillRoundRectangle(x, y, w, h, 8, 8);
		gc.setForeground(headerColor);
		gc.setClipping(x + 3, y + 3, w - 6, h - 6);
		gc.drawText(String.valueOf(p.card.getName()), x + 4, y + 4, true);
		gc.setClipping((Rectangle) null);
	}

	/** The back of a card: black border, brown field, and a few rings and a diamond in the middle. */
	private void paintBack(GC gc, int x, int y, int w, int h) {
		int arc = Math.max(6, w / 12);
		gc.setBackground(backBorderColor);
		gc.fillRoundRectangle(x, y, w, h, arc, arc);
		int b = Math.max(3, w / 14); // the black border
		int ix = x + b;
		int iy = y + b;
		int iw = w - 2 * b;
		int ih = h - 2 * b;
		gc.setBackground(backFieldColor);
		gc.fillRoundRectangle(ix, iy, iw, ih, arc / 2, arc / 2);
		gc.setForeground(backRingColor);
		gc.setLineWidth(Math.max(1, w / 60));
		gc.drawRoundRectangle(ix + b / 2, iy + b / 2, iw - b, ih - b, arc / 2, arc / 2);
		int cx = x + w / 2;
		int cy = y + h / 2;
		int rw = iw * 2 / 5;
		int rh = ih / 4;
		for (int i = 0; i < 3; i++) {
			int dw = rw - i * rw / 4;
			int dh = rh - i * rh / 4;
			gc.setBackground(i % 2 == 0 ? backDarkColor : backLightColor);
			gc.fillOval(cx - dw, cy - dh, 2 * dw, 2 * dh);
			gc.drawOval(cx - dw, cy - dh, 2 * dw, 2 * dh);
		}
		int dx = rw / 4;
		int dy = rh / 3;
		gc.setBackground(backBorderColor);
		gc.fillPolygon(new int[] { cx, cy - dy, cx + dx, cy, cx, cy + dy, cx - dx, cy });
		gc.setLineWidth(1);
	}

	// ---------------------------------------------------------------- images

	/** The standard card back (from Scryfall, like the card images): kept in the image folder, got once in the background. */
	private Image backImage() {
		if (backImage != null)
			return backImage;
		File file;
		try {
			file = new File(ImageCreator.getInstance().getBaseImageDirectory(), BACK_FILE);
		} catch (RuntimeException e) {
			backRequested = true; // no image folder (not running in the application): the drawn back is used
			return null;
		}
		if (file.exists()) {
			try {
				backImage = new Image(getDisplay(), file.getAbsolutePath());
				return backImage;
			} catch (RuntimeException e) {
				trace("cannot read the card back " + file + ": " + e);
				file.delete(); // a broken download: get it again next time
			}
		} else if (!backRequested) {
			backRequested = true;
			downloadBack(file);
		}
		return null;
	}

	private void downloadBack(File file) {
		Display display = getDisplay();
		trace("download the card back " + BACK_URL);
		WaitUtils.scheduleJob("Card back", () -> {
			java.nio.file.Path target = file.toPath();
			java.nio.file.Path part = new File(file.getPath() + ".part").toPath();
			try {
				file.getParentFile().mkdirs();
				try (java.io.InputStream in = WebUtils.openUrl(new java.net.URL(BACK_URL), 1)) {
					java.nio.file.Files.copy(in, part, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				}
				java.nio.file.Files.move(part, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			} catch (Exception e) {
				trace("no card back: " + e);
			} finally {
				try {
					java.nio.file.Files.deleteIfExists(part);
				} catch (java.io.IOException e) {
					// ignore
				}
				display.asyncExec(() -> {
					if (!isDisposed())
						redraw();
				});
			}
		});
	}

	private Image imageOf(MagicCardGame card) {
		String path;
		try {
			path = ImageCreator.getInstance().createCardPath(card.getBase(), false, false);
		} catch (RuntimeException e) {
			return null;
		}
		if (path == null)
			return null;
		Image im = images.get(path);
		if (im != null)
			return im;
		if (new File(path).exists()) {
			try {
				im = new Image(getDisplay(), path);
				images.put(path, im);
				return im;
			} catch (RuntimeException e) {
				trace("cannot read " + path + ": " + e);
				failed.add(path); // not an image; do not try again at each paint
				return null;
			}
		}
		if (!failed.contains(path) && pending.add(path))
			download(card, path);
		return null;
	}

	/** Gets the image in the background (the web, when it is available), then repaints. */
	private void download(MagicCardGame card, String path) {
		Display display = getDisplay();
		trace("download " + path);
		WaitUtils.scheduleJob("Card image", () -> {
			try {
				CardCache.downloadAndSaveImage(card.getBase(), true, false);
			} catch (Exception e) {
				trace("no image for " + card.getName() + ": " + e);
			} finally {
				display.asyncExec(() -> {
					pending.remove(path);
					if (!new File(path).exists())
						failed.add(path);
					if (!isDisposed())
						redraw();
				});
			}
		});
	}

	private static void trace(String msg) {
		if (TRACE_IMAGES)
			System.out.println("[TableTop] " + msg);
	}
}
