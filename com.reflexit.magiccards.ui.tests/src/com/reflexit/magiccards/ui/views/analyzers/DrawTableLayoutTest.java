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

import org.eclipse.e4.ui.model.application.ui.basic.MBasicFactory;
import org.eclipse.e4.ui.model.application.ui.basic.MPart;
import org.eclipse.e4.ui.model.application.ui.basic.MPartSashContainer;
import org.eclipse.e4.ui.model.application.ui.basic.MPartStack;

import com.reflexit.magiccards.ui.views.analyzers.DrawTableLayout.Arrangement;
import com.reflexit.magiccards.ui.views.analyzers.DrawTableLayout.Undo;

import junit.framework.TestCase;

/**
 * The model part of the arrangement of two Draw tables: the stacks and the sash box, tested on plain model objects (no
 * window). Pure logic: runs as plain JUnit and in AllTests.
 */
public class DrawTableLayoutTest extends TestCase {
	private MPartSashContainer root;
	private MPartStack s1;
	private MPartStack s2;
	private MPart tab1;
	private MPart other;
	private MPart tab2;

	@Override
	protected void setUp() {
		// the area of the editors of the window: the stack of the first deck, and the stack with the second deck
		root = MBasicFactory.INSTANCE.createPartSashContainer();
		s1 = MBasicFactory.INSTANCE.createPartStack();
		s2 = MBasicFactory.INSTANCE.createPartStack();
		s1.setContainerData("7000");
		s2.setContainerData("3000");
		tab1 = MBasicFactory.INSTANCE.createPart();
		other = MBasicFactory.INSTANCE.createPart();
		tab2 = MBasicFactory.INSTANCE.createPart();
		s1.getChildren().add(tab1);
		s2.getChildren().add(other);
		s2.getChildren().add(tab2);
		root.getChildren().add(s1);
		root.getChildren().add(s2);
	}

	private MPartSashContainer boxOf(MPartStack stack) {
		return (MPartSashContainer) (Object) stack.getParent();
	}

	public void testArrangementIsParsedByNameAndDefaults() {
		assertSame(Arrangement.TOP_BOTTOM, Arrangement.parse("TOP_BOTTOM", Arrangement.SIDE_BY_SIDE));
		assertSame(Arrangement.SIDE_BY_SIDE, Arrangement.parse("nonsense", Arrangement.SIDE_BY_SIDE));
		assertSame(Arrangement.SIDE_BY_SIDE, Arrangement.parse(null, Arrangement.SIDE_BY_SIDE));
		assertEquals(3, Arrangement.labels().length);
	}

	public void testSecondTabGoesBesideTheFirstInANewBox() {
		Undo undo = DrawTableLayout.arrangeStacks(s1, tab2, true, null);
		assertNotNull(undo);
		MPartSashContainer box = boxOf(s1);
		assertNotSame(root, box);
		assertSame("the box is where the first stack was", root, (Object) box.getParent());
		assertEquals(0, root.getChildren().indexOf(box));
		assertTrue(box.isHorizontal());
		assertEquals("the first stack and the new one", 2, box.getChildren().size());
		assertSame(s1, box.getChildren().get(0));
		MPartStack added = (MPartStack) box.getChildren().get(1);
		assertSame("the tab is in the new stack", added, (Object) tab2.getParent());
		assertSame(tab2, added.getSelectedElement());
		assertEquals("both tables get the same share", "5000", s1.getContainerData());
		assertEquals("5000", added.getContainerData());
		assertEquals("the other tab stays where it was", 1, s2.getChildren().size());
		assertSame(other, s2.getChildren().get(0));
	}

	public void testTheBoxIsTurnedNotRecreated() {
		DrawTableLayout.arrangeStacks(s1, tab2, true, null);
		MPartSashContainer box = boxOf(s1);
		MPartStack added = (MPartStack) box.getChildren().get(1);
		assertNull("the box exists: nothing more to put back", DrawTableLayout.arrangeStacks(s1, tab2, false, null));
		assertSame(box, boxOf(s1));
		assertFalse("now one above the other", box.isHorizontal());
		assertEquals(2, box.getChildren().size());
		assertSame(added, (Object) tab2.getParent());
		// the tab was dragged back to its old stack: it is brought again to the other stack of the box
		s2.getChildren().add(tab2);
		DrawTableLayout.arrangeStacks(s1, tab2, true, null);
		assertSame(added, (Object) tab2.getParent());
		assertTrue(box.isHorizontal());
	}

	public void testFirstTableIsTheLeftOrTheTopOne() {
		DrawTableLayout.arrangeStacks(s1, tab2, true, null);
		MPartSashContainer box = boxOf(s1);
		MPartStack added = (MPartStack) box.getChildren().get(1);
		assertTrue(DrawTableLayout.isFirstOf(box, s1, true));
		assertFalse("not the top one of two side by side", DrawTableLayout.isFirstOf(box, s1, false));
		assertFalse(DrawTableLayout.isFirstOf(box, added, true));
		box.setHorizontal(false);
		assertTrue(DrawTableLayout.isFirstOf(box, s1, false));
		assertFalse(DrawTableLayout.isFirstOf(box, added, false));
		assertFalse(DrawTableLayout.isFirstOf(null, s1, true));
		assertFalse(DrawTableLayout.isFirstOf(box, null, true));
	}

	public void testPuttingBackRestoresTheViewsAsTheyWere() {
		Undo undo = DrawTableLayout.arrangeStacks(s1, tab2, true, null);
		MPartSashContainer box = boxOf(s1);
		s1.getTags().add("Maximized");
		undo.run(false);
		assertSame("the first stack is out of the box, in its place", root, (Object) s1.getParent());
		assertEquals(0, root.getChildren().indexOf(s1));
		assertEquals("7000", s1.getContainerData());
		assertNull("the box is gone", box.getParent());
		assertSame("the second tab is back in its stack, at its place", s2, (Object) tab2.getParent());
		assertEquals(1, s2.getChildren().indexOf(tab2));
		assertSame(tab2, s2.getSelectedElement());
		assertFalse("the maximize is cleared", s1.getTags().contains("Maximized"));
		assertEquals(2, root.getChildren().size());
	}

	public void testPuttingBackLeavesAClosingTabAlone() {
		Undo undo = DrawTableLayout.arrangeStacks(s1, tab2, true, null);
		MPartStack added = (MPartStack) boxOf(s1).getChildren().get(1);
		undo.run(true);
		assertSame("the stack is restored", root, (Object) s1.getParent());
		assertSame("the closing tab is not moved", added, (Object) tab2.getParent());
	}

	public void testAStackThatWentToTheTrimBarIsPutBackByTheWorkbench() {
		s2.getTags().add("Minimized");
		s2.getTags().add("MinimizedByZoom");
		s2.setVisible(false);
		DrawTableLayout.showAgain(s2);
		assertFalse(s2.getTags().contains("Minimized"));
		assertFalse(s2.getTags().contains("MinimizedByZoom"));
		assertFalse("not forced visible while in the trim", s2.isVisible());
	}

	public void testAStackThatWasJustHiddenIsShown() {
		s2.setVisible(false);
		DrawTableLayout.showAgain(s2);
		assertTrue(s2.isVisible());
	}

	public void testLabelsFollowTheOrderOfTheArrangements() {
		// the New Game dialog selects the combo by the position of the arrangement
		Arrangement[] all = Arrangement.values();
		String[] labels = Arrangement.labels();
		assertEquals(all.length, labels.length);
		for (int i = 0; i < all.length; i++)
			assertEquals(all[i].label, labels[i]);
		assertEquals("Side by Side", labels[Arrangement.SIDE_BY_SIDE.ordinal()]);
		assertEquals("Top and Bottom", labels[Arrangement.TOP_BOTTOM.ordinal()]);
	}

	public void testPuttingBackTwiceIsHarmless() {
		Undo undo = DrawTableLayout.arrangeStacks(s1, tab2, true, null);
		undo.run(false);
		undo.run(false);
		assertSame(root, (Object) s1.getParent());
		assertEquals(2, root.getChildren().size());
		assertSame(s2, (Object) tab2.getParent());
	}

	public void testPuttingBackAfterThePartnerLeftItsStack() {
		Undo undo = DrawTableLayout.arrangeStacks(s1, tab2, true, null);
		MPartStack added = (MPartStack) boxOf(s1).getChildren().get(1);
		added.getChildren().remove(tab2); // the second deck was closed in the meantime
		undo.run(false);
		assertSame(root, (Object) s1.getParent());
		assertNull("the closed tab does not come back", tab2.getParent());
	}

	public void testTheTabIsPutBackAtItsOldPlaceEvenWhenTheStackChanged() {
		MPart extra = MBasicFactory.INSTANCE.createPart();
		s2.getChildren().add(0, extra); // tab2 is now at the index 2
		Undo undo = DrawTableLayout.arrangeStacks(s1, tab2, false, null);
		s2.getChildren().remove(extra); // fewer tabs than at the start
		undo.run(false);
		assertTrue(s2.getChildren().contains(tab2));
		assertSame(root, (Object) s1.getParent());
	}

	public void testAMinimizedOnlyStackIsReleasedWithoutBeingForcedVisible() {
		s2.getTags().add("Minimized");
		s2.setVisible(false);
		DrawTableLayout.showAgain(s2);
		assertFalse(s2.getTags().contains("Minimized"));
		assertFalse(s2.isVisible());
	}

	public void testSavedLayoutRoundTrips() {
		String saved = DrawTableLayout.encodeLayout(true, "3000", "7000");
		String[] p = DrawTableLayout.decodeLayout(saved);
		assertNotNull(p);
		assertEquals("true", p[0]);
		assertEquals("3000", p[1]);
		assertEquals("7000", p[2]);
	}

	public void testInvalidSavedLayoutIsIgnored() {
		assertNull(DrawTableLayout.decodeLayout(null));
		assertNull(DrawTableLayout.decodeLayout(""));
		assertNull(DrawTableLayout.decodeLayout("maybe;1;2"));
		assertNull(DrawTableLayout.decodeLayout("false;abc;2"));
		assertNull(DrawTableLayout.decodeLayout("false;0;2"));
	}

	public void testEachOrientationHasItsOwnKey() {
		assertFalse(DrawTableLayout.layoutKey(true).equals(DrawTableLayout.layoutKey(false)));
	}

	public void testWindowBoundsRoundTrip() {
		org.eclipse.swt.graphics.Rectangle r = new org.eclipse.swt.graphics.Rectangle(-1920, 10, 5760, 1000);
		assertEquals(r, DrawTableLayout.decodeBounds(DrawTableLayout.encodeBounds(r)));
		assertNull(DrawTableLayout.decodeBounds("1,2,3"));
		assertNull(DrawTableLayout.decodeBounds("1,2,0,5"));
		assertNull(DrawTableLayout.decodeBounds("a,b,c,d"));
		assertNull(DrawTableLayout.decodeBounds(null));
	}

	public void testBoundsOffAllScreensAreRefused() {
		org.eclipse.swt.graphics.Rectangle[] screens = { new org.eclipse.swt.graphics.Rectangle(0, 0, 1920, 1080) };
		assertTrue(DrawTableLayout.isOnScreen(new org.eclipse.swt.graphics.Rectangle(-500, 0, 1000, 500), screens));
		assertFalse(DrawTableLayout.isOnScreen(new org.eclipse.swt.graphics.Rectangle(3000, 0, 1000, 500), screens));
	}

	public void testSnapshotRestoresTheWeightsOfEveryStack() {
		DrawTableLayout.arrangeStacks(s1, tab2, true, null);
		MPartSashContainer box = boxOf(s1);
		s1.setContainerData("1234");
		MPartStack added = (MPartStack) box.getChildren().get(1);
		added.setContainerData("8766");
		s2.setContainerData("2500");
		String snap = DrawTableLayout.snapshot(root);
		s1.setContainerData("5000");
		added.setContainerData("5000");
		s2.setContainerData("5000");
		assertTrue(DrawTableLayout.applySnapshot(root, snap) >= 3);
		assertEquals("1234", s1.getContainerData());
		assertEquals("8766", added.getContainerData());
		assertEquals("2500", s2.getContainerData());
	}

	public void testEmptySnapshotChangesNothing() {
		s1.setContainerData("4000");
		assertEquals(0, DrawTableLayout.applySnapshot(root, ""));
		assertEquals(0, DrawTableLayout.applySnapshot(root, null));
		assertEquals("4000", s1.getContainerData());
	}

	public void testCenterOfTheWindow() {
		org.eclipse.swt.graphics.Point c = DrawTableLayout.centerOf(new org.eclipse.swt.graphics.Rectangle(-284, 0, 2211, 1048));
		assertEquals(821, c.x);
		assertEquals(524, c.y);
	}
}
