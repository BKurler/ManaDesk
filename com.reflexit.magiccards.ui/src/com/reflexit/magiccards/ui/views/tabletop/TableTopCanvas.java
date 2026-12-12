/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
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

import com.reflexit.magiccards.core.model.MagicCardGame;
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
	static boolean TRACE_IMAGES = true;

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

	private static final Comparator<MagicCardGame> BY_DRAW_ID = Comparator.comparingInt(MagicCardGame::getDrawId);
	private Map<Zone, List<MagicCardGame>> byZone = new EnumMap<>(Zone.class);
	private final Set<Zone> expanded = EnumSet.noneOf(Zone.class);
	private final List<MagicCardGame> selection = new ArrayList<>();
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
		addDisposeListener(e -> {
			for (Image im : images.values())
				im.dispose();
			images.clear();
			if (backImage != null)
				backImage.dispose();
			battlefieldColor.dispose();
			zoneColor.dispose();
			headerColor.dispose();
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
		for (MagicCardGame c : cards) {
			Zone z = c.getZone() == null ? Zone.LIBRARY : c.getZone();
			map.computeIfAbsent(z, k -> new ArrayList<>()).add(c);
		}
		for (List<MagicCardGame> l : map.values())
			Collections.sort(l, BY_DRAW_ID);
		byZone = map;
		boolean changed = selection.retainAll(cards);
		redraw();
		if (changed)
			fireSelection();
	}

	/** The zones shown spread out (besides their pile). */
	public void setExpandedZones(Set<Zone> zones) {
		expanded.clear();
		expanded.addAll(zones);
		redraw();
	}

	public List<MagicCardGame> getSelectedCards() {
		return new ArrayList<>(selection);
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

	public void setDoubleClickListener(Runnable r) {
		this.doubleClickListener = r;
	}

	private void fireSelection() {
		if (selectionListener != null)
			selectionListener.run();
	}

	private List<MagicCardGame> cardsOf(Zone z) {
		List<MagicCardGame> l = byZone.get(z);
		return l == null ? Collections.<MagicCardGame>emptyList() : l;
	}

	// ---------------------------------------------------------------- scene

	private Set<Zone> shownZones() {
		Set<Zone> s = EnumSet.noneOf(Zone.class);
		s.addAll(expanded);
		if (!cardsOf(Zone.SCRY).isEmpty())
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
		return TableTopLayout.regions(r.width, r.height, shownZones());
	}

	/** The cards on the screen, in drawing order (a later one is over an earlier one). */
	private List<Placed> scene(List<Region> regions) {
		List<Placed> res = new ArrayList<>();
		// the cards of the other zones are never bigger than those of the hand
		Region hand = TableTopLayout.find(regions, Zone.HAND, false);
		int maxCardH = hand == null ? Integer.MAX_VALUE : TableTopLayout.singleRowCardHeight(hand);
		for (Region region : regions) {
			List<MagicCardGame> cards = cardsOf(region.zone);
			if (region.pile) {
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
			boolean[] tapped = new boolean[cards.size()];
			for (int i = 0; i < tapped.length; i++)
				tapped[i] = cards.get(i).isTapped();
			for (Slot s : TableTopLayout.slots(region.content(), tapped, region.maxRows(), maxCardH))
				res.add(new Placed(region, cards.get(s.index), s, false));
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

	private void onMouseDown(MouseEvent e) {
		forceFocus();
		boolean context = isContextClick(e.button, e.stateMask);
		if (e.button != 1 && !context)
			return;
		MagicCardGame hit = cardAt(e.x, e.y);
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
	}

	// ---------------------------------------------------------------- paint

	private void paint(GC gc) {
		Rectangle client = getClientArea();
		gc.setBackground(headerColor);
		gc.fillRectangle(client);
		gc.setAntialias(SWT.ON);
		gc.setInterpolation(SWT.HIGH);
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
		for (Region region : regions) {
			if (region.pile)
				paintPileTitle(gc, region);
		}
	}

	private void paintRegion(GC gc, Region region) {
		Box b = region.box;
		gc.setBackground(region.zone == Zone.BATTLEFIELD ? battlefieldColor : zoneColor);
		gc.fillRectangle(b.x + 1, b.y + 1, b.width - 2, b.height - 2);
		if (region.pile) {
			if (cardsOf(region.zone).isEmpty()) { // an empty frame where the cards will be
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
		String title = region.zone.getLabel() + " (" + count + ")";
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
			if (tapped)
				t.rotate(90);
			gc.setTransform(t);
			paintFace(gc, p, fw, fh);
			if (selection.contains(p.card)) {
				gc.setForeground(selectColor);
				gc.setLineWidth(3);
				gc.drawRoundRectangle(-fw / 2, -fh / 2, fw, fh, 8, 8);
				gc.setLineWidth(1);
			}
		} finally {
			gc.setTransform(null);
			t.dispose();
		}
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
