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
package com.reflexit.magiccards.ui.views.analyzers;

import org.eclipse.e4.core.services.events.IEventBroker;
import org.eclipse.e4.ui.model.application.ui.MElementContainer;
import org.eclipse.e4.ui.model.application.ui.MUIElement;
import org.eclipse.e4.ui.model.application.ui.advanced.MPlaceholder;
import org.eclipse.e4.ui.model.application.ui.basic.MBasicFactory;
import org.eclipse.e4.ui.model.application.ui.basic.MPart;
import org.eclipse.e4.ui.model.application.ui.basic.MPartSashContainer;
import org.eclipse.e4.ui.model.application.ui.basic.MPartSashContainerElement;
import org.eclipse.e4.ui.model.application.ui.basic.MPartStack;
import org.eclipse.e4.ui.model.application.ui.basic.MStackElement;
import org.eclipse.e4.ui.workbench.UIEvents;
import org.eclipse.e4.ui.workbench.modeling.EModelService;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchListener;
import org.eclipse.ui.PlatformUI;
import org.osgi.service.event.Event;

import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.views.card.CardDescView;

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
				trace("box turned, horizontal=" + horizontal);
				return true;
			}
			Pair pair = pairOf(first, second);
			if (pair != null && pair.undo == null)
				pair.undo = undo;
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
		return undo;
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

	/** The pairs of views played against each other. */
	private static final java.util.List<Pair> PAIRS = new java.util.ArrayList<>();

	private static final class Pair {
		final IViewPart a;
		final IViewPart b;
		Undo undo;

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
		PAIRS.add(new Pair(a, b));
		installMaximizeKeeper(a);
		trace("linked " + a.getTitle() + " / " + b.getTitle());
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
			}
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
