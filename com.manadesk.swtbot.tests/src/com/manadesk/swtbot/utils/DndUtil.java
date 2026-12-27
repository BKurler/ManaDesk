/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - BUTTON1_DOWN_MASK instead of the deprecated BUTTON1_MASK
 *     Rémi Dutil (2026) - removed an unused local variable (pure computation)
 *     Rémi Dutil (2026) - a dragged table row no longer counts the header height twice
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - Linux: the mouse is moved step by step, without blocking the UI thread
 *******************************************************************************/
package com.manadesk.swtbot.utils;

import java.awt.AWTException;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.lang.reflect.Method;

import org.eclipse.jface.util.Geometry;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swt.widgets.Widget;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotWorkbenchPart;
import org.eclipse.swtbot.swt.finder.exceptions.WidgetNotFoundException;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.results.Result;
import org.eclipse.swtbot.swt.finder.results.VoidResult;
import org.eclipse.swtbot.swt.finder.utils.SWTUtils;
import org.eclipse.swtbot.swt.finder.widgets.AbstractSWTBot;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTableItem;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;

/**
 * A dnd utility class to help performing drag and drop. This code will be in SWTbot in future but
 * need to be polished before.
 * 
 * @author mchauvin
 */
public class DndUtil {
	/**
	 * Number of pixels traversed before a drag starts. Ms : 10 OSX : 10(1.3.1), 5(1.4.1) Linux/X11:
	 * delay+16
	 */
	private static final int DRAG_THRESHOLD = "gtk".equals(SWT.getPlatform()) ? 16 : 10;
	/**
	 * delay before moving after mouse is pressed. could be used for delay after moving before mouse
	 * is released
	 */
	private static final int DRAG_DELAY = 400;
	private Display display;

	/**
	 * Construct a new instance.
	 * 
	 * @param display
	 *            the display to use
	 */
	public DndUtil(Display display) {
		this.display = display;
	}

	/**
	 * Performs a drag and drop operation from this widget to the given target. The drag start
	 * location will be chosen depending on this widget's default implementation.
	 * 
	 * @param source
	 *            the source widget to drag
	 * @param target
	 *            To perform the drop on
	 * @see #dragAndDrop(Point)
	 */
	// TODO add modifier key mask
	public void dragAndDrop(final AbstractSWTBot<? extends Widget> source, final AbstractSWTBot<? extends Widget> target) {
		dragAndDrop(source, on(target));
	}

	public void dragAndDrop(final AbstractSWTBot<? extends Widget> source, final SWTBotView target) {
		Control con = (Control) callPrivateMethod(SWTBotWorkbenchPart.class, "getControl", target);
		Rectangle abs = absoluteLocation(con);
		dragAndDrop(source, Geometry.centerPoint(abs));
	}

	protected Rectangle absoluteLocation(final Control control) {
		final Rectangle result[] = new Rectangle[] { null };
		display.syncExec(new Runnable() {
			@Override
			public void run() {
				result[0] = display.map(control.getParent(), null, control.getBounds());
			}
		});
		return result[0];
	}

	/**
	 * Performs a drag and drop operation from this widget to the given target at the given location
	 * from target origin. The drag start location will be chosen depending on this widget's default
	 * implementation.
	 * 
	 * @param source
	 *            the source widget to drag
	 * @param target
	 *            To perform the drop on
	 * @param locationOnTarget
	 *            The target locations, from target origin, where the DND shall finish.
	 * @see #dragAndDrop(Point)
	 */
	public void dragAndDrop(final AbstractSWTBot<? extends Widget> source, final AbstractSWTBot<? extends Widget> target,
			final Point locationOnTarget) {
		Rectangle targetRectangle = absoluteLocation(target);
		Point dropTarget = new Point(targetRectangle.x + locationOnTarget.x, targetRectangle.y + locationOnTarget.y);
		dragAndDrop(source, dropTarget);
	}

	/**
	 * Performs a DND operation to an arbitrary location. The drag start location will be chosen
	 * depending on this widget's default implementation.
	 * 
	 * @param source
	 *            the source widget to drag
	 * @param target
	 *            The target locations where the DND shall finish.
	 * @see #before(AbstractSWTBot)
	 * @see #on(AbstractSWTBot)
	 * @see #after(AbstractSWTBot)
	 */
	public void dragAndDrop(final AbstractSWTBot<? extends Widget> source, final Point target) {
		final Rectangle sourceLocation = absoluteLocation(source);
		System.err.println(sourceLocation);
		Point sourceCenter = Geometry.centerPoint(sourceLocation);
		System.err.println(sourceCenter);
		System.err.println(target);
		doDragAndDrop(sourceCenter, target);
	}

	/**
	 * Performs a DND operation starting at an arbitrary location, targeting the given widget.
	 * 
	 * @param source
	 *            From where to start dragging
	 * @param target
	 *            Where to drop onto
	 * @see #dragAndDrop(AbstractSWTBot)
	 * @see #dragAndDrop(Point)
	 */
	protected void dragAndDrop(final Point source, final AbstractSWTBot<? extends Widget> target) {
		doDragAndDrop(source, on(target));
	}

	/**
        *
        */
	private void doDragAndDrop(final Point source, final Point dest) {
		try {
			final Robot awtRobot = new Robot();
			if ("gtk".equals(SWT.getPlatform())) {
				doDragAndDropGtk(awtRobot, source, dest);
				return;
			}
			awtRobot.setAutoDelay(DRAG_DELAY);
			// the x+10 motion is needed to let native functions register a drag
			// detect. It did not work under Windows
			// otherwise and has been reported to be required for linux, too.
			// But I could not test that.
			syncExec(new VoidResult() {
				@Override
				public void run() {
					awtRobot.mouseMove(source.x, source.y);
					awtRobot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
					awtRobot.mouseMove(source.x + DRAG_THRESHOLD, source.y);
				}
			});
			/* drag delay */
			SWTUtils.sleep(DRAG_DELAY);
			syncExec(new VoidResult() {
				@Override
				public void run() {
					awtRobot.mouseMove(dest.x + DRAG_THRESHOLD, dest.y);
					awtRobot.mouseMove(dest.x, dest.y);
				}
			});
			/* drop delay */
			SWTUtils.sleep(DRAG_DELAY);
			syncExec(new VoidResult() {
				@Override
				public void run() {
					awtRobot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
				}
			});
		} catch (final AWTException e) {
			throw new RuntimeException(e);
		}
	}

	/**
	 * The drag on Linux: GTK starts it only when the UI thread handles the mouse moves as they come, so the
	 * events are sent from the test thread, in small steps like a real mouse.
	 */
	private static void doDragAndDropGtk(Robot robot, Point source, Point dest) {
		robot.setAutoDelay(40);
		robot.mouseMove(source.x, source.y);
		SWTUtils.sleep(DRAG_DELAY);
		robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
		try {
			SWTUtils.sleep(DRAG_DELAY);
			// past the drag threshold, slowly
			int startX = source.x + 2 * DRAG_THRESHOLD;
			moveInSteps(robot, source, new Point(startX, source.y), 6);
			SWTUtils.sleep(DRAG_DELAY);
			moveInSteps(robot, new Point(startX, source.y), dest, 15);
			SWTUtils.sleep(DRAG_DELAY);
		} finally {
			// never leave the button pressed: it is the real mouse of the user
			robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
		}
		SWTUtils.sleep(DRAG_DELAY);
	}

	private static void moveInSteps(Robot robot, Point from, Point to, int steps) {
		for (int i = 1; i <= steps; i++)
			robot.mouseMove(from.x + (to.x - from.x) * i / steps, from.y + (to.y - from.y) * i / steps);
	}

	/**
	 * Invokes {@link VoidResult#run()} on the UI thread.
	 * 
	 * @param toExecute
	 *            the object to be invoked in the UI thread.
	 */
	private void syncExec(VoidResult toExecute) {
		UIThreadRunnable.syncExec(display, toExecute);
	}

	/**
	 * Calculates a position which can be used to insert an item <em>before</em> the given one by a
	 * DND operation.
	 * 
	 * @param targetItem
	 *            Before which the new item shall appear
	 * @param <T>
	 *            .
	 * @return A point suitable to drop an item before {@code targetItem}
	 * @see #dragAndDrop(Point)
	 * @see DND#FEEDBACK_INSERT_BEFORE
	 */
	public static <T extends Widget> Point before(final AbstractSWTBot<T> targetItem) {
		return pointOnUpperBorder(absoluteLocation(targetItem));
	}

	/**
	 * Calculates a position which can be used to drop something <em>onto</em> the given widget by a
	 * DND operation. For tree structures, this will most likely result in another child node being
	 * added. But how this is handled in detail ultimately depends on the "drop action"'s
	 * implementation.
	 * 
	 * @param targetItem
	 *            On which to drop
	 * @param <T>
	 *            .
	 * @return The {@code targetItem}'s center
	 * @see #dragAndDrop(Point)
	 * @see DND#FEEDBACK_SELECT
	 */
	public static <T extends Widget> Point on(final AbstractSWTBot<T> targetItem) {
		return Geometry.centerPoint(absoluteLocation(targetItem));
	}

	/**
	 * Calculates a position which can be used to insert an item after the given one by a DND
	 * operation.
	 * 
	 * @param targetItem
	 *            After which the new item shall appear
	 * @param <T>
	 *            .
	 * @return A point suitable to drop an item after {@code targetItem}
	 * @see #dragAndDrop(Point)
	 * @see DND#FEEDBACK_INSERT_AFTER
	 */
	public static <T extends Widget> Point after(final AbstractSWTBot<T> targetItem) {
		return pointOnLowerBorder(absoluteLocation(targetItem));
	}

	private static Point pointOnLowerBorder(Rectangle rect) {
		return new Point(Geometry.centerPoint(rect).x, rect.y + rect.height - 1);
	}

	private static Point pointOnUpperBorder(Rectangle rect) {
		return new Point(Geometry.centerPoint(rect).x, rect.y + 1);
	}

	private static <T extends Widget> Rectangle absoluteLocation(final AbstractSWTBot<T> item) {
		AbstractSWTBot<?> bot = null;
		if (item instanceof SWTBotTreeItem) {
			bot = new SWTBotTreeItemForDnd(((SWTBotTreeItem) item).widget);
		} else if (item instanceof SWTBotTableItem) {
			bot = new SWTBotTableItemForDnd(((SWTBotTableItem) item).widget);
		} else {
			bot = item;
		}
		Object result = callPrivateMethod(AbstractSWTBot.class, "absoluteLocation", bot);
		return (Rectangle) result;
	}

	public static Object callPrivateMethod(Class<?> cl, String method, Object o, Object... args) {
		Object result = null;
		try {
			Method m = cl.getDeclaredMethod(method);
			m.setAccessible(true);
			result = m.invoke(o, args);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return result;
	}

	/**
	 * Subclass to return the correct absolute location.
	 * 
	 * @author mchauvin
	 */
	private static class SWTBotTreeItemForDnd extends SWTBotTreeItem {
		public SWTBotTreeItemForDnd(TreeItem treeItem) throws WidgetNotFoundException {
			super(treeItem);
		}

		@Override
		protected Rectangle absoluteLocation() {
			return UIThreadRunnable.syncExec(new Result<Rectangle>() {
				@Override
				public Rectangle run() {
					return display.map(widget.getParent(), null, widget.getBounds());
				}
			});

		}
	}

	private static class SWTBotTableItemForDnd extends SWTBotTableItem {
		public SWTBotTableItemForDnd(TableItem treeItem) throws WidgetNotFoundException {
			super(treeItem);
		}

		@Override
		protected Rectangle absoluteLocation() {
			return UIThreadRunnable.syncExec(new Result<Rectangle>() {
				@Override
				public Rectangle run() {
					// the item bounds are relative to the table and already lie below its header
					return display.map(widget.getParent(), null, widget.getBounds());
				}
			});
		}
	}
}