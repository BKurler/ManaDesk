/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - the Table menu saves and restores the window bounds and the size and order of the two tables, per arrangement
 *     Rémi Dutil (2026) - the Rulings view is shown under the Card Info while a table is maximized, the right trim bar is hidden
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - removed the write-only RulingsMove.maximized field
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.analyzers;

import org.eclipse.e4.core.services.events.IEventBroker;
import org.eclipse.e4.ui.model.application.ui.MElementContainer;
import org.eclipse.e4.ui.model.application.ui.MUIElement;
import org.eclipse.e4.ui.model.application.ui.SideValue;
import org.eclipse.e4.ui.model.application.ui.basic.MTrimBar;
import org.eclipse.e4.ui.model.application.ui.basic.MTrimmedWindow;
import org.eclipse.e4.ui.model.application.ui.basic.MWindow;
import org.eclipse.e4.ui.model.application.ui.menu.MToolControl;
import org.eclipse.e4.ui.model.application.ui.advanced.MPlaceholder;
import org.eclipse.e4.ui.model.application.ui.basic.MBasicFactory;
import org.eclipse.e4.ui.model.application.ui.basic.MPart;
import org.eclipse.e4.ui.model.application.ui.basic.MPartSashContainer;
import org.eclipse.e4.ui.model.application.ui.basic.MPartSashContainerElement;
import org.eclipse.e4.ui.model.application.ui.basic.MPartStack;
import org.eclipse.e4.ui.model.application.ui.basic.MStackElement;
import org.eclipse.e4.ui.workbench.UIEvents;
import org.eclipse.e4.ui.workbench.modeling.EModelService;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchListener;
import org.eclipse.ui.PlatformUI;
import org.osgi.service.event.Event;

import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.views.card.CardDescView;
import com.reflexit.magiccards.ui.views.card.RulingsView;

/**
 * How the two Draw tabs of a game played against another deck sit on the screen: side by side or one above the
 * other. The view of the second deck is moved into a new area next to the one of the first, and the two areas are
 * wrapped in a box of their own. Maximizing one of the two tabs keeps the other one shown.
 */
final class DrawTableLayout {
	enum Arrangement {
		SIDE_BY_SIDE("Side by Side"),
		TOP_BOTTOM("Top and Bottom"),
		LEAVE("Leave As Is");

		final String label;

		Arrangement(String label) {
			this.label = label;
		}

		/** The arrangement saved under this name, or the default when unknown. */
		static Arrangement parse(String name, Arrangement byDefault) {
			if (name != null) {
				for (Arrangement a : values())
					if (a.name().equals(name))
						return a;
			}
			return byDefault;
		}

		static String[] labels() {
			Arrangement[] all = values();
			String[] res = new String[all.length];
			for (int i = 0; i < all.length; i++)
				res[i] = all[i].label;
			return res;
		}
	}

	/** Debug traces of the layout (the move of the tabs, the maximize of the box). */
	static boolean TRACE_LAYOUT = false;
	private static final String TAG_BOX = "ManaDeskDrawTable";
	private static final String TAG_MAXIMIZED = "Maximized";
	private static final String TAG_MINIMIZED = "Minimized";
	private static final String TAG_MINIMIZED_BY_ZOOM = "MinimizedByZoom";
	private static boolean redirectInstalled;

	private DrawTableLayout() {
	}

	private static void trace(String msg) {
		if (TRACE_LAYOUT)
			System.err.println("[DrawLayout] " + msg);
	}

	/**
	 * Puts the view {@code second} next to (or below) the view {@code first}.
	 *
	 * @return true when the views were moved
	 */
	static boolean arrange(IViewPart first, IViewPart second, Arrangement how) {
		if (how == Arrangement.LEAVE || first == null || second == null || first == second)
			return false;
		try {
			MPart p1 = first.getSite().getService(MPart.class);
			MPart p2 = second.getSite().getService(MPart.class);
			EModelService ms = first.getSite().getService(EModelService.class);
			if (p1 == null || p2 == null || ms == null)
				return false;
			// a view shown in a stack is a place holder of its part
			MUIElement e1 = p1.getCurSharedRef() != null ? p1.getCurSharedRef() : p1;
			MUIElement e2 = p2.getCurSharedRef() != null ? p2.getCurSharedRef() : p2;
			Object stack1 = e1.getParent(); // typed loosely: its generic type is not MPartStack's
			if (!(stack1 instanceof MPartStack) || !((Object) e2.getParent() instanceof MPartStack)
					|| !(e2 instanceof MStackElement))
				return false; // minimized or detached: leave it
			boolean horizontal = how == Arrangement.SIDE_BY_SIDE;
			Undo undo = arrangeStacks((MPartStack) stack1, (MStackElement) e2, horizontal, ms);
			if (undo == null) {
				hideOtherTabs(pairOf(first, second), first, second);
				trace("box turned, horizontal=" + horizontal);
				return true;
			}
			Pair pair = pairOf(first, second);
			if (pair != null && pair.undo == null)
				pair.undo = undo;
			hideOtherTabs(pair, first, second);
			trace("tables arranged, horizontal=" + horizontal);
			return true;
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
			return false;
		}
	}

	/**
	 * The model part of {@link #arrange}: the stack {@code s1} goes into a box, with a new stack beside it where the tab
	 * {@code e2} is moved to. When the stack is already in its box, the box is turned and the tab is brought to the other
	 * stack.
	 *
	 * @param ms
	 *            moves the tab; null: it is added to the new stack directly
	 * @return what to put back, or null when the box already existed
	 */
	static Undo arrangeStacks(MPartStack s1, MStackElement e2, boolean horizontal, EModelService ms) {
		Object parent = s1.getParent();
		if (parent instanceof MPartSashContainer && ((MUIElement) parent).getTags().contains(TAG_BOX)) {
			MPartSashContainer box = (MPartSashContainer) parent;
			box.setHorizontal(horizontal);
			MPartStack other = null;
			for (MPartSashContainerElement c : box.getChildren())
				if (c != s1 && c instanceof MPartStack)
					other = (MPartStack) c;
			if (other != null && (Object) e2.getParent() != other) {
				moveTab(ms, e2, other);
				other.setSelectedElement(e2);
			}
			if (other != null)
				restoreLayout(box, s1, other);
			return null;
		}
		Undo undo = new Undo();
		undo.stack1 = s1;
		undo.stack1Data = s1.getContainerData();
		undo.e2 = e2;
		undo.e2Stack = (MPartStack) (Object) e2.getParent();
		undo.e2Index = undo.e2Stack.getChildren().indexOf(e2);
		MPartStack stack = MBasicFactory.INSTANCE.createPartStack();
		MPartSashContainer box = MBasicFactory.INSTANCE.createPartSashContainer();
		undo.box = box;
		box.getTags().add(TAG_BOX);
		box.setHorizontal(horizontal);
		wrap(s1, box);
		s1.setContainerData("5000");
		stack.setContainerData("5000");
		box.getChildren().add(stack);
		moveTab(ms, e2, stack);
		stack.setSelectedElement(e2);
		restoreLayout(box, s1, stack);
		return undo;
	}

	private static final String PREF_LAYOUT = "com.reflexit.magiccards.ui.drawTableLayout.";

	/** The key under which the layout of this orientation is saved. */
	static String layoutKey(boolean horizontal) {
		return PREF_LAYOUT + (horizontal ? "SIDE_BY_SIDE" : "TOP_BOTTOM");
	}

	/** "swap;weight of the first table's stack;weight of the other one" (swap: the first table's stack is second). */
	static String encodeLayout(boolean swap, String w1, String w2) {
		return swap + ";" + w1 + ";" + w2;
	}

	/** The saved layout split in its three parts, or null when it is not valid. */
	static String[] decodeLayout(String saved) {
		if (saved == null)
			return null;
		String[] p = saved.split(";");
		if (p.length != 3 || !("true".equals(p[0]) || "false".equals(p[0])))
			return null;
		try {
			if (Integer.parseInt(p[1]) <= 0 || Integer.parseInt(p[2]) <= 0)
				return null;
		} catch (NumberFormatException e) {
			return null;
		}
		return p;
	}

	/** Saves the size and the order of the two stacks of the box, for its current orientation. */
	private static void saveLayout(MPartSashContainer box, MPartStack s1) {
		try {
			MPartStack other = null;
			for (MPartSashContainerElement c : box.getChildren())
				if (c != s1 && c instanceof MPartStack)
					other = (MPartStack) c;
			if (other == null || (Object) s1.getParent() != box)
				return;
			String w1 = s1.getContainerData();
			String w2 = other.getContainerData();
			if (decodeLayout(encodeLayout(false, w1, w2)) == null)
				return;
			boolean swap = box.getChildren().indexOf(s1) > 0;
			org.eclipse.jface.preference.IPreferenceStore store = MagicUIActivator.getDefault().getPreferenceStore();
			store.setValue(layoutKey(box.isHorizontal()), encodeLayout(swap, w1, w2));
			trace("layout saved " + layoutKey(box.isHorizontal()) + " swap=" + swap + " " + w1 + "/" + w2);
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	private static String boundsKey(boolean horizontal) {
		return layoutKey(horizontal) + ".bounds";
	}

	/** "x,y,width,height" of the window. */
	static String encodeBounds(Rectangle r) {
		return r.x + "," + r.y + "," + r.width + "," + r.height;
	}

	/** The saved window bounds, or null when they are not valid. */
	static Rectangle decodeBounds(String saved) {
		if (saved == null)
			return null;
		String[] p = saved.split(",");
		if (p.length != 4)
			return null;
		try {
			Rectangle r = new Rectangle(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()),
					Integer.parseInt(p[2].trim()), Integer.parseInt(p[3].trim()));
			return r.width > 0 && r.height > 0 ? r : null;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** The middle of the window: the point that tells on which screen it is, whatever the scale of the others. */
	static Point centerOf(Rectangle r) {
		return new Point(r.x + r.width / 2, r.y + r.height / 2);
	}

	/**
	 * Puts the window at these bounds. The window is first moved with its center on the saved one (so it lands on the
	 * screen where most of it was, and takes that screen's scale), then its size and place are set.
	 */
	static void applyBounds(Shell shell, Rectangle r) {
		if (shell == null || shell.isDisposed())
			return;
		Point c = centerOf(r);
		shell.setLocation(c.x - 100, c.y - 100);
		shell.setBounds(r);
		Rectangle now = shell.getBounds();
		if (now.width != r.width || now.height != r.height) // the scale of the screen changed the size
			shell.setBounds(r);
	}

	/** True when the bounds touch at least one of the screens (a screen may have been unplugged since). */
	static boolean isOnScreen(Rectangle r, Rectangle[] screens) {
		for (Rectangle m : screens)
			if (m.intersects(r))
				return true;
		return false;
	}

	/**
	 * The Save Position menu item: remembers the bounds of the main window and the size and order of the two tables, for
	 * the arrangement they are in now. Restored by every new game of this arrangement (and by Restore Position).
	 *
	 * @return false when the tables are not arranged (nothing to save)
	 */
	static boolean savePosition(IViewPart view) {
		MPartSashContainer box = boxOf(view);
		MPartStack s1 = stackOf(view);
		if (box == null || s1 == null)
			return false;
		saveLayout(box, s1);
		saveWindow(view);
		saveWorkbenchLayout(view, box);
		flushPreferences();
		return true;
	}

	/** The saved positions go to the file now, not only when the application exits. */
	private static void flushPreferences() {
		try {
			org.eclipse.jface.preference.IPreferenceStore store = MagicUIActivator.getDefault().getPreferenceStore();
			if (store instanceof org.eclipse.jface.preference.IPersistentPreferenceStore
					&& ((org.eclipse.jface.preference.IPersistentPreferenceStore) store).needsSaving())
				((org.eclipse.jface.preference.IPersistentPreferenceStore) store).save();
			trace("positions written to the preference file");
		} catch (java.io.IOException | RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	private static String snapshotKey(boolean horizontal) {
		return layoutKey(horizontal) + ".all";
	}

	/** The id of a stack or box as a key of the snapshot (the new ones have no id: their place tells). */
	private static String keyOf(MUIElement e, int index) {
		if (e.getTags().contains(TAG_BOX))
			return "box";
		String id = e.getElementId();
		if (id != null && id.matches(".*@[0-9a-f]+")) // a default name (PartStack@7d1cb59f) changes at each start
			id = null;
		String k = id == null || id.isEmpty() ? (e instanceof MPartStack ? "stack#" : "sash#") + index : id;
		return k.replaceAll("[=,~>]", "_");
	}

	/**
	 * The weights of every stack and box of the perspective, as "path>key=weight,key=weight~...": the path is made of the
	 * indexes of the containers from the perspective. Not only the two tables are in it: the other views (Card Info, the
	 * navigator...) get their size back too, as they were when the window was spread.
	 */
	@SuppressWarnings({ "rawtypes" })
	static String snapshot(MElementContainer root) {
		StringBuilder out = new StringBuilder();
		collect(root, "p", out);
		return out.toString();
	}

	@SuppressWarnings({ "rawtypes" })
	private static void collect(MElementContainer c, String path, StringBuilder out) {
		StringBuilder parts = new StringBuilder();
		java.util.List children = c.getChildren();
		for (int i = 0; i < children.size(); i++) {
			Object o = children.get(i);
			if (o instanceof MPartStack || o instanceof MPartSashContainer) {
				String data = ((MUIElement) o).getContainerData();
				if (data == null)
					continue;
				if (parts.length() > 0)
					parts.append(',');
				parts.append(keyOf((MUIElement) o, i)).append('=').append(data.replaceAll("[=,~>]", "_"));
			}
		}
		if (parts.length() > 0) {
			if (out.length() > 0)
				out.append('~');
			out.append(path).append('>').append(parts);
		}
		for (int i = 0; i < children.size(); i++)
			if (children.get(i) instanceof MPartSashContainer)
				collect((MElementContainer) children.get(i), path + "." + i, out);
	}

	/** Puts the weights of a snapshot back wherever the same stacks and boxes are found; returns how many were set. */
	@SuppressWarnings({ "rawtypes" })
	static int applySnapshot(MElementContainer root, String saved) {
		if (saved == null || saved.isEmpty())
			return 0;
		int done = 0;
		for (String line : saved.split("~")) {
			int gt = line.indexOf('>');
			if (gt < 0)
				continue;
			MElementContainer c = root;
			String[] path = line.substring(0, gt).split("\\.");
			for (int i = 1; i < path.length && c != null; i++) {
				try {
					Object next = c.getChildren().get(Integer.parseInt(path[i]));
					c = next instanceof MPartSashContainer ? (MElementContainer) next : null;
				} catch (RuntimeException e) {
					c = null;
				}
			}
			if (c == null)
				continue;
			java.util.List children = c.getChildren();
			for (String kv : line.substring(gt + 1).split(",")) {
				int eq = kv.indexOf('=');
				if (eq < 0)
					continue;
				for (int i = 0; i < children.size(); i++) {
					Object o = children.get(i);
					if ((o instanceof MPartStack || o instanceof MPartSashContainer)
							&& keyOf((MUIElement) o, i).equals(kv.substring(0, eq))) {
						((MUIElement) o).setContainerData(kv.substring(eq + 1));
						done++;
					}
				}
			}
		}
		return done;
	}

	@SuppressWarnings({ "rawtypes" })
	private static MElementContainer perspectiveOf(MPartSashContainer box) {
		EModelService ms = PlatformUI.getWorkbench().getService(EModelService.class);
		MUIElement top = ms == null ? null : ms.getTopLevelWindowFor(box);
		if (!(top instanceof org.eclipse.e4.ui.model.application.ui.basic.MWindow))
			return null;
		return ms.getActivePerspective((org.eclipse.e4.ui.model.application.ui.basic.MWindow) top);
	}

	private static void saveWorkbenchLayout(IViewPart view, MPartSashContainer box) {
		try {
			MElementContainer<?> persp = perspectiveOf(box);
			if (persp == null) {
				trace("workbench layout: no perspective");
				return;
			}
			String snap = snapshot(persp);
			MagicUIActivator.getDefault().getPreferenceStore().setValue(snapshotKey(box.isHorizontal()), snap);
			trace("workbench layout saved " + snap);
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	/** The Restore Position menu item: puts the window and the tables as saved for the arrangement they are in now. */
	static void restorePosition(IViewPart view) {
		Arrangement now = current(view);
		if (now != null)
			restoreWindow(view, now);
	}

	/**
	 * Saves the bounds of the main window (the tables may be spread over several screens) for the arrangement the two
	 * tables of this view are in now. Not done while the window is maximized or minimized: those are not the spread.
	 */
	static void saveWindow(IViewPart view) {
		try {
			MPartSashContainer box = boxOf(view);
			if (box == null || view.getSite().getWorkbenchWindow() == null) {
				trace("window not saved: no box or no window");
				return;
			}
			Shell shell = view.getSite().getWorkbenchWindow().getShell();
			if (shell == null || shell.isDisposed()) {
				trace("window not saved: no shell");
				return;
			}
			if (shell.getMinimized()) {
				trace("window not saved: minimized");
				return;
			}
			if (shell.getMaximized())
				trace("window is maximized: its bounds are saved as they are");
			MagicUIActivator.getDefault().getPreferenceStore().setValue(boundsKey(box.isHorizontal()),
					encodeBounds(shell.getBounds()));
			trace("window saved " + boundsKey(box.isHorizontal()) + " " + encodeBounds(shell.getBounds()));
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	/**
	 * Puts the main window where it was saved for this arrangement (spread over the screens), then, once the workbench
	 * has laid it out, the saved size and order of the two tables.
	 */
	static void restoreWindow(IViewPart first, Arrangement how) {
		if (first == null || how == Arrangement.LEAVE)
			return;
		Display.getDefault().asyncExec(() -> {
			try {
				Shell shell = first.getSite().getWorkbenchWindow().getShell();
				Rectangle r = decodeBounds(MagicUIActivator.getDefault().getPreferenceStore()
						.getString(boundsKey(how == Arrangement.SIDE_BY_SIDE)));
				if (shell == null || shell.isDisposed() || r == null) {
					trace("window: nothing saved");
				} else {
					Rectangle[] screens = new Rectangle[Display.getDefault().getMonitors().length];
					for (int i = 0; i < screens.length; i++)
						screens[i] = Display.getDefault().getMonitors()[i].getBounds();
					if (!isOnScreen(r, screens)) {
						trace("window: saved bounds are off the screens " + encodeBounds(r));
					} else {
						shell.setMaximized(false);
						applyBounds(shell, r);
						trace("window restored " + encodeBounds(r) + ", now " + encodeBounds(shell.getBounds()));
						// the screens have not all the same scale: the window is placed again once it is on its screen
						Display.getDefault().timerExec(150, () -> applyBounds(shell, r));
						Display.getDefault().timerExec(700, () -> {
							applyBounds(shell, r);
							trace("window placed, now " + encodeBounds(shell.getBounds()));
						});
					}
				}
				maximizeTables(first);
				Display.getDefault().timerExec(300, () -> restoreAgain(first));
				Display.getDefault().timerExec(1200, () -> restoreAgain(first));
			} catch (RuntimeException e) {
				MagicUIActivator.log(e);
			}
		});
	}

	/**
	 * Maximizes the stack of the view, as a double-click on its tab does: only the two tables and the Card Info stay
	 * shown (see {@link #onTagsChanged}). Put back by {@link #unzoom} when the game ends.
	 */
	private static void maximizeTables(IViewPart view) {
		try {
			IViewSite site = view.getViewSite();
			IWorkbenchPage page = site.getPage();
			IViewReference ref = page.findViewReference(site.getId(), site.getSecondaryId());
			if (ref == null) {
				trace("maximize: no reference for the view");
				return;
			}
			if (page.getPartState(ref) != IWorkbenchPage.STATE_MAXIMIZED) {
				page.toggleZoom(ref);
				trace("tables maximized");
				for (Pair p : PAIRS)
					if (p.a == view || p.b == view)
						p.zoomed = view;
			}
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	/**
	 * Both tables stay shown while one of them is maximized. That is normally done when the maximize tag is added to the
	 * stack (see {@link #onTagsChanged}); when the tag was already there (a second game after the first one ended) no
	 * event comes, so this looks again, a little after the maximize.
	 */
	private static void ensureTablesShown(IViewPart view) {
		try {
			for (Pair p : new java.util.ArrayList<>(PAIRS)) {
				if (p.a != view && p.b != view)
					continue;
				MPartStack s0 = stackOf(p.a);
				MPartStack s1 = stackOf(p.b);
				if (s0 == null || s1 == null || s0 == s1)
					continue;
				trace("tables look: " + s0.getTags() + " visible=" + s0.isVisible() + " / " + s1.getTags() + " visible="
						+ s1.isVisible());
				MPartStack maximized = s0.getTags().contains(TAG_MAXIMIZED) ? s0
						: s1.getTags().contains(TAG_MAXIMIZED) ? s1 : null;
				if (maximized == null)
					continue;
				MPartStack other = maximized == s0 ? s1 : s0;
				showAgain(other);
				keepCardInfo(maximized); // idempotent: the Rulings move and the trim bar are done once
			}
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	/** The views that the game maximized are shown again. */
	private static void unzoom(Pair pair) {
		IViewPart view = pair.zoomed;
		pair.zoomed = null;
		if (view == null)
			return;
		try {
			IViewSite site = view.getViewSite();
			IWorkbenchPage page = site.getPage();
			IViewReference ref = page.findViewReference(site.getId(), site.getSecondaryId());
			if (ref != null && page.getPartState(ref) == IWorkbenchPage.STATE_MAXIMIZED) {
				page.toggleZoom(ref);
				trace("tables shown with the other views again");
			}
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	@SuppressWarnings({ "rawtypes" })
	private static void restoreAgain(IViewPart first) {
		ensureTablesShown(first);
		MPartSashContainer box = boxOf(first);
		MPartStack s1 = stackOf(first);
		if (box == null || s1 == null)
			return;
		for (MPartSashContainerElement c : box.getChildren())
			if (c != s1 && c instanceof MPartStack) {
				restoreLayout(box, s1, (MPartStack) c);
				break;
			}
		try {
			MElementContainer persp = perspectiveOf(box);
			if (persp != null) {
				int n = applySnapshot(persp,
						MagicUIActivator.getDefault().getPreferenceStore().getString(snapshotKey(box.isHorizontal())));
				trace("workbench layout restored: " + n + " weights");
			}
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	/** Puts the stacks of the box as they were saved for its orientation (nothing saved: as they are). */
	private static void restoreLayout(MPartSashContainer box, MPartStack s1, MPartStack other) {
		try {
			if (MagicUIActivator.getDefault() == null)
				return;
			String[] p = decodeLayout(
					MagicUIActivator.getDefault().getPreferenceStore().getString(layoutKey(box.isHorizontal())));
			if (p == null)
				return;
			s1.setContainerData(p[1]);
			other.setContainerData(p[2]);
			boolean swap = Boolean.parseBoolean(p[0]);
			int at = box.getChildren().indexOf(s1);
			int want = swap ? 1 : 0;
			if (at != want && box.getChildren().size() == 2) {
				box.getChildren().remove(s1);
				box.getChildren().add(want, s1);
			}
			trace("layout restored " + layoutKey(box.isHorizontal()) + " swap=" + swap);
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static void moveTab(EModelService ms, MStackElement tab, MPartStack to) {
		if (ms != null)
			ms.move(tab, to);
		else
			((MElementContainer) to).getChildren().add(tab);
	}

	/** Puts {@code box} where {@code stack} is, and the stack inside it. */
	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static void wrap(MPartStack stack, MPartSashContainer box) {
		MElementContainer parent = stack.getParent();
		int index = parent.getChildren().indexOf(stack);
		boolean selected = parent.getSelectedElement() == stack;
		box.setContainerData(stack.getContainerData());
		parent.getChildren().add(index, box);
		box.getChildren().add(stack); // leaves its former parent
		if (selected)
			parent.setSelectedElement(box);
	}

	/**
	 * While two decks are played against each other, the tabs of the other decks are hidden in the two stacks: only the
	 * two tables are shown. They are shown again when the game ends.
	 */
	private static void hideOtherTabs(Pair pair, IViewPart first, IViewPart second) {
		if (pair == null)
			return;
		try {
			for (IViewPart view : new IViewPart[] { first, second }) {
				MPartStack stack = stackOf(view);
				MPart part = view.getSite().getService(MPart.class);
				if (stack == null || part == null)
					continue;
				MUIElement own = part.getCurSharedRef() != null ? part.getCurSharedRef() : part;
				for (MStackElement e : new java.util.ArrayList<>(stack.getChildren())) {
					if (e == own || !e.isVisible() || isOneOfTheTables(pair, e))
						continue;
					e.setVisible(false);
					pair.hiddenTabs.add(e);
				}
				stack.setSelectedElement((MStackElement) own);
			}
			if (!pair.hiddenTabs.isEmpty())
				trace("tabs of other decks hidden: " + pair.hiddenTabs.size());
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	private static boolean isOneOfTheTables(Pair pair, MStackElement e) {
		for (IViewPart v : new IViewPart[] { pair.a, pair.b }) {
			MPart part = v.getSite().getService(MPart.class);
			if (part != null && (e == part || e == part.getCurSharedRef()))
				return true;
		}
		return false;
	}

	private static void showHiddenTabs(Pair pair) {
		for (MStackElement e : pair.hiddenTabs)
			e.setVisible(true);
		if (!pair.hiddenTabs.isEmpty())
			trace("tabs of other decks shown again");
		pair.hiddenTabs.clear();
	}

	/** The pairs of views played against each other. */
	private static final java.util.List<Pair> PAIRS = new java.util.ArrayList<>();

	private static final class Pair {
		final IViewPart a;
		final IViewPart b;
		Undo undo;
		/** The main window as it was before the game: put back when the game ends (the table position is another thing). */
		Shell window;
		Rectangle normalBounds;
		boolean normalMaximized;
		/** The view whose stack this class maximized for the game (the other views are hidden): shown again at the end. */
		IViewPart zoomed;
		/** The tabs of the other decks, hidden while the two decks play: shown again at the end. */
		final java.util.List<MStackElement> hiddenTabs = new java.util.ArrayList<>();

		Pair(IViewPart a, IViewPart b) {
			this.a = a;
			this.b = b;
		}
	}

	private static Pair pairOf(IViewPart a, IViewPart b) {
		for (Pair p : PAIRS)
			if (p.a == a && p.b == b || p.a == b && p.b == a)
				return p;
		return null;
	}

	/** How the views were before the tables were arranged: the second tab back in its stack, the first stack out of the box. */
	static final class Undo {
		MPartStack stack1;
		String stack1Data;
		MStackElement e2;
		MPartStack e2Stack;
		int e2Index;
		MPartSashContainer box;

		/** @param keepSecond true when the second view is closing: it is not moved */
		@SuppressWarnings({ "unchecked", "rawtypes" })
		void run(boolean keepSecond) {
			stack1.getTags().remove(TAG_MAXIMIZED);
			e2Stack.getTags().remove(TAG_MAXIMIZED);
			if (!keepSecond && (Object) e2Stack.getParent() != null && e2.getParent() != null
					&& (Object) e2.getParent() != e2Stack) {
				MElementContainer back = e2Stack;
				back.getChildren().add(Math.min(e2Index, back.getChildren().size()), e2);
				e2Stack.setSelectedElement(e2);
			}
			MElementContainer parent = box.getParent();
			if (parent == null)
				return;
			if ((Object) stack1.getParent() != null) {
				int index = parent.getChildren().indexOf(box);
				boolean selected = parent.getSelectedElement() == box;
				stack1.setContainerData(stack1Data);
				parent.getChildren().add(index, stack1);
				if (selected)
					parent.setSelectedElement(stack1);
			}
			box.setToBeRendered(false);
			parent.getChildren().remove(box);
			trace("tables put back");
		}
	}

	/** Two views are played against each other: maximizing one of them keeps the other one shown too. */
	static void link(IViewPart a, IViewPart b) {
		if (a == null || b == null)
			return;
		unlink(a, false);
		unlink(b, false);
		Pair pair = new Pair(a, b);
		rememberWindow(pair, a);
		PAIRS.add(pair);
		installMaximizeKeeper(a);
		trace("linked " + a.getTitle() + " / " + b.getTitle());
	}

	private static void rememberWindow(Pair pair, IViewPart view) {
		try {
			Shell shell = view.getSite().getWorkbenchWindow().getShell();
			if (shell == null || shell.isDisposed())
				return;
			pair.window = shell;
			pair.normalMaximized = shell.getMaximized();
			pair.normalBounds = shell.getBounds();
			trace("normal window remembered " + encodeBounds(pair.normalBounds) + " maximized=" + pair.normalMaximized);
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	/** The window is put back as it was before the game (size, place, maximized or not). */
	private static void restoreNormalWindow(Pair pair) {
		Shell shell = pair.window;
		if (shell == null || shell.isDisposed() || pair.normalBounds == null)
			return;
		try {
			shell.setMaximized(false);
			shell.setBounds(pair.normalBounds);
			if (pair.normalMaximized)
				shell.setMaximized(true);
			trace("normal window restored " + encodeBounds(pair.normalBounds) + " maximized=" + pair.normalMaximized);
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	/**
	 * The two views are not played against each other any more: the views are put back as they were before the game,
	 * when they were arranged.
	 *
	 * @param closing true when {@code view} is being closed
	 */
	static void unlink(IViewPart view, boolean closing) {
		for (Pair p : new java.util.ArrayList<>(PAIRS)) {
			if (p.a != view && p.b != view)
				continue;
			PAIRS.remove(p);
			showHiddenTabs(p);
			unzoom(p);
			// the "maximize ended" event is not always sent: the Rulings and the trim bar are put back here too, and the
			// next game starts clean
			maximizedTables = null;
			restoreRulings();
			restoreRightTrim();
			restoreNormalWindow(p);
			if (p.undo != null) {
				try {
					p.undo.run(closing && p.b == view);
				} catch (RuntimeException e) {
					MagicUIActivator.log(e);
				}
			}
		}
	}

	/**
	 * Maximizing a tab hides the other stacks: when it is one of two tables, the stack of the other one is shown again
	 * (beside it, they are in the same area of the window or at least share the maximized one's sash). Installed once.
	 */
	private static void installMaximizeKeeper(IViewPart view) {
		if (redirectInstalled)
			return;
		// the tabs are put back before the window closes: the extra boxes would be saved in the layout of the window, and
		// unrendering them while the window closes fails
		PlatformUI.getWorkbench().addWorkbenchListener(new IWorkbenchListener() {
			@Override
			public boolean preShutdown(IWorkbench workbench, boolean forced) {
				for (Pair p : new java.util.ArrayList<>(PAIRS))
					unlink(p.a, false);
				return true;
			}

			@Override
			public void postShutdown(IWorkbench workbench) {
				// nothing
			}
		});
		IEventBroker broker = view.getSite().getService(IEventBroker.class);
		if (broker == null) {
			trace("no event broker: the maximize is not followed");
			return;
		}
		broker.subscribe(UIEvents.ApplicationElement.TOPIC_TAGS, DrawTableLayout::onTagsChanged);
		redirectInstalled = true;
	}

	/** Follows the maximize of the stack of a Draw table, to keep the Card Info shown at its left. */
	static void watchMaximize(IViewPart view) {
		installMaximizeKeeper(view);
	}

	/** True when a Draw tab that is on the screen is in this stack. */
	private static boolean showsTable(MPartStack stack) {
		for (DrawPage page : DrawPage.livePages()) {
			IViewPart v = page.getDeckView();
			if (v != null && stackOf(v) == stack && page.getControl() != null && !page.getControl().isDisposed()
					&& page.getControl().isVisible())
				return true;
		}
		return false;
	}

	/**
	 * The Card Info stays shown (smaller, at the left) while a table is maximized: the details of the selected card are
	 * always there.
	 */
	private static void keepCardInfo(MPartStack maximized) {
		try {
			EModelService ms = PlatformUI.getWorkbench().getService(EModelService.class);
			if (ms == null || ms.getTopLevelWindowFor(maximized) == null)
				return;
			for (MPlaceholder ph : ms.findElements(ms.getTopLevelWindowFor(maximized), MPlaceholder.class,
					EModelService.IN_ACTIVE_PERSPECTIVE, e -> CardDescView.ID.equals(e.getElementId()))) {
				Object parent = ph.getParent();
				if (!(parent instanceof MPartStack) || parent == maximized)
					continue;
				MPartStack stack = (MPartStack) parent;
				showAgain(stack);
				trace("maximize of a table: the Card Info stays shown");
				maximizedTables = maximized;
				putRulingsUnderCardInfo(ms, maximized, stack);
				hideRightTrim(ms, maximized);
				// the minimized stacks reach the trim bar a little after the maximize: look again
				Display.getDefault().timerExec(400, () -> hideRightTrim(ms, maximized));
			}
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	/** What was moved to show the Rulings under the Card Info, to put it back (null: nothing moved). */
	private static final class RulingsMove {
		MStackElement placeholder;
		MElementContainer<?> oldParent;
		int oldIndex;
		MPartStack newStack;
		/** the container that replaced the Card Info stack when it was not in a vertical one, or null */
		MPartSashContainer wrapper;
		MPartStack cardInfoStack;
		MElementContainer<?> cardInfoParent;
		int cardInfoIndex;
		String cardInfoData;
	}

	private static RulingsMove rulingsMove;
	/** The table stack whose maximize moved the Rulings and hid the right trim bar (null: none). */
	private static MPartStack maximizedTables;
	/** The trim bars hidden while the tables are maximized: the other views are not useful there. */
	private static final java.util.List<MTrimBar> hiddenTrim = new java.util.ArrayList<>();

	/**
	 * While a table is maximized the other views are minimized (and the useful ones, Card Info and Rulings, are shown
	 * again): the bar at the right of the window that only holds those minimized views is hidden.
	 */
	private static void hideRightTrim(EModelService ms, MPartStack maximized) {
		try {
			if (maximizedTables != maximized || !maximized.getTags().contains(TAG_MAXIMIZED))
				return;
			MWindow window = ms.getTopLevelWindowFor(maximized);
			if (!(window instanceof MTrimmedWindow))
				return;
			for (MTrimBar bar : ((MTrimmedWindow) window).getTrimBars()) {
				if (bar.getSide() == SideValue.RIGHT && bar.isVisible() && onlyMinimizedViews(bar)) {
					bar.setVisible(false);
					hiddenTrim.add(bar);
					trace("right trim bar hidden");
				}
			}
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	/** Whether the bar holds nothing but minimized views (and holds at least one). */
	private static boolean onlyMinimizedViews(MTrimBar bar) {
		if (bar.getChildren().isEmpty())
			return false;
		for (MUIElement e : bar.getChildren()) {
			String uri = e instanceof MToolControl ? ((MToolControl) e).getContributionURI() : null;
			if (uri == null || !uri.contains("TrimStack"))
				return false;
		}
		return true;
	}

	private static void restoreRightTrim() {
		for (MTrimBar bar : hiddenTrim)
			bar.setVisible(true);
		if (!hiddenTrim.isEmpty())
			trace("right trim bar shown again");
		hiddenTrim.clear();
	}

	/**
	 * While a table is maximized, the Rulings view is shown in a stack right below the Card Info (it is back in its
	 * place when the maximize ends, see {@link #restoreRulings}).
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	private static void putRulingsUnderCardInfo(EModelService ms, MPartStack maximized, MPartStack cardInfoStack) {
		if (rulingsMove != null)
			return;
		try {
			MPlaceholder rulings = null;
			for (MPlaceholder ph : ms.findElements(ms.getTopLevelWindowFor(maximized), MPlaceholder.class,
					EModelService.IN_ACTIVE_PERSPECTIVE, e -> RulingsView.ID.equals(e.getElementId())))
				rulings = ph;
			if (rulings == null || (Object) rulings.getParent() == cardInfoStack || cardInfoStack.getParent() == null) {
				trace("rulings: not moved (no view, or already with the Card Info)");
				return;
			}
			RulingsMove m = new RulingsMove();
			m.placeholder = rulings;
			m.oldParent = rulings.getParent();
			m.oldIndex = m.oldParent.getChildren().indexOf(rulings);
			m.cardInfoStack = cardInfoStack;
			m.cardInfoParent = cardInfoStack.getParent();
			m.cardInfoIndex = m.cardInfoParent.getChildren().indexOf(cardInfoStack);
			m.cardInfoData = cardInfoStack.getContainerData();
			MPartStack below = MBasicFactory.INSTANCE.createPartStack();
			below.setElementId("com.reflexit.magiccards.ui.rulingsBelowCardInfo");
			MElementContainer parent = m.cardInfoParent;
			if (parent instanceof MPartSashContainer && !((MPartSashContainer) parent).isHorizontal()) {
				cardInfoStack.setContainerData("6000");
				below.setContainerData("4000");
				parent.getChildren().add(m.cardInfoIndex + 1, below);
			} else { // the Card Info is in a column of its own: a vertical box takes its place, with the two stacks in it
				MPartSashContainer wrapper = MBasicFactory.INSTANCE.createPartSashContainer();
				wrapper.setHorizontal(false);
				wrapper.setContainerData(m.cardInfoData);
				parent.getChildren().remove(cardInfoStack);
				cardInfoStack.setContainerData("6000");
				below.setContainerData("4000");
				wrapper.getChildren().add(cardInfoStack);
				wrapper.getChildren().add(below);
				parent.getChildren().add(m.cardInfoIndex, wrapper);
				m.wrapper = wrapper;
			}
			m.newStack = below;
			below.getChildren().add(rulings); // moves it out of its stack
			rulingsMove = m; // from here on, restoreRulings can undo it (also when what follows fails)
			// it can only be selected once it is to be rendered and visible
			below.setToBeRendered(true);
			below.setVisible(true);
			rulings.setToBeRendered(true);
			rulings.setVisible(true);
			below.setSelectedElement(rulings);
			// the view may not have been created (it was in a minimized stack): make it visible, without activating it
			try {
				IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
				if (page != null)
					page.showView(RulingsView.ID, null, IWorkbenchPage.VIEW_VISIBLE);
			} catch (org.eclipse.ui.PartInitException | RuntimeException e) {
				MagicUIActivator.log(e);
			}
			trace("rulings put under the Card Info");
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
			restoreRulings(); // nothing is left half moved
		}
	}

	/** Puts the Rulings view back where it was (the maximize of the table is over). */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	private static void restoreRulings() {
		RulingsMove m = rulingsMove;
		rulingsMove = null;
		if (m == null)
			return;
		try {
			java.util.List kids = m.oldParent.getChildren();
			kids.add(Math.min(Math.max(m.oldIndex, 0), kids.size()), m.placeholder);
			MElementContainer holder = m.newStack.getParent();
			if (m.wrapper != null && m.wrapper.getParent() != null) {
				MElementContainer parent = m.wrapper.getParent();
				int index = parent.getChildren().indexOf(m.wrapper);
				m.wrapper.getChildren().remove(m.cardInfoStack);
				parent.getChildren().remove(m.wrapper);
				parent.getChildren().add(Math.max(index, 0), m.cardInfoStack);
			} else if (holder != null) {
				holder.getChildren().remove(m.newStack);
			}
			m.cardInfoStack.setContainerData(m.cardInfoData);
			trace("rulings back in its place");
		} catch (RuntimeException e) {
			MagicUIActivator.log(e);
		}
	}

	/** The box of the two tables the view is in, or null (not played against, or not arranged). */
	private static MPartSashContainer boxOf(IViewPart view) {
		for (Pair p : PAIRS) {
			if ((p.a == view || p.b == view) && p.undo != null && p.undo.box.getParent() != null)
				return p.undo.box;
		}
		return null;
	}

	/** How the two tables of this view are arranged now, or null when they are not (nothing was moved). */
	static Arrangement current(IViewPart view) {
		MPartSashContainer box = boxOf(view);
		if (box == null)
			return null;
		return box.isHorizontal() ? Arrangement.SIDE_BY_SIDE : Arrangement.TOP_BOTTOM;
	}

	/** True for the left one of two tables side by side: its piles are at its left, the outer side. */
	static boolean isLeft(IViewPart view) {
		MPartSashContainer box = boxOf(view);
		if (box == null || !box.isHorizontal())
			return false;
		MPartStack stack = stackOf(view);
		return isFirstOf(box, stack, true);
	}

	/** The stack is the first of the box, which has this orientation (left of two side by side, top of two stacked). */
	static boolean isFirstOf(MPartSashContainer box, MPartStack stack, boolean horizontal) {
		return box != null && stack != null && box.isHorizontal() == horizontal && box.getChildren().indexOf(stack) == 0;
	}

	/** True for the top one of two tables, top and bottom: its hand is at the top, its battlefield below it. */
	static boolean isTop(IViewPart view) {
		MPartSashContainer box = boxOf(view);
		if (box == null)
			return false;
		return isFirstOf(box, stackOf(view), false);
	}

	/** The stack where the view is shown, or null. */
	private static MPartStack stackOf(IViewPart view) {
		try {
			MPart part = view.getSite().getService(MPart.class);
			if (part == null)
				return null;
			MUIElement e = part.getCurSharedRef() != null ? part.getCurSharedRef() : part;
			Object parent = e.getParent();
			return parent instanceof MPartStack ? (MPartStack) parent : null;
		} catch (RuntimeException e) {
			return null;
		}
	}

	/**
	 * Shows a stack that a maximize hid. When it went to the trim bar, the workbench puts it back itself (forcing it
	 * visible while its control is in the trim breaks the layout and fails when the window closes).
	 */
	static void showAgain(MPartStack stack) {
		if (stack.getTags().contains(TAG_MINIMIZED) || stack.getTags().contains(TAG_MINIMIZED_BY_ZOOM)) {
			stack.getTags().remove(TAG_MINIMIZED_BY_ZOOM);
			stack.getTags().remove(TAG_MINIMIZED);
		} else {
			stack.setVisible(true);
		}
	}

	private static void onTagsChanged(Event event) {
		if (UIEvents.isREMOVE(event) && UIEvents.contains(event, UIEvents.EventTags.OLD_VALUE, TAG_MAXIMIZED)
				&& maximizedTables != null && event.getProperty(UIEvents.EventTags.ELEMENT) == maximizedTables) {
			maximizedTables = null;
			Display.getDefault().asyncExec(() -> {
				restoreRulings();
				restoreRightTrim();
			});
			return;
		}
		if (!UIEvents.isADD(event) || !UIEvents.contains(event, UIEvents.EventTags.NEW_VALUE, TAG_MAXIMIZED))
			return;
		Object changed = event.getProperty(UIEvents.EventTags.ELEMENT);
		if (!(changed instanceof MPartStack))
			return;
		MPartStack maximized = (MPartStack) changed;
		// after the maximize is done (it minimizes the other stacks): the Card Info is put back
		Display.getDefault().asyncExec(() -> {
			if (showsTable(maximized))
				keepCardInfo(maximized);
		});
		for (Pair pair : new java.util.ArrayList<>(PAIRS)) {
			MPartStack s0 = stackOf(pair.a);
			MPartStack s1 = stackOf(pair.b);
			MPartStack other = s0 == maximized ? s1 : s1 == maximized ? s0 : null;
			if (other == null || other == maximized)
				continue; // not one of the two tables, or both are in the same stack (both are shown)
			trace("maximize of a table: the other one stays shown");
			// after the maximize of the stack is done: it has hidden the other stacks
			Display.getDefault().asyncExec(() -> showAgain(other));
		}
	}
}
