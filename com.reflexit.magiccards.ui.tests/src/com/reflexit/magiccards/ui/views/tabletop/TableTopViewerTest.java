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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardGame;
import com.reflexit.magiccards.core.model.MagicCardGame.Zone;

import junit.framework.TestCase;

/**
 * The table-top viewer on a real shell: the input, the selection that the page's actions work on, and a
 * paint of every zone. Needs a display: runs as a JUnit Plug-in Test (AllUiTests.launch) in AllTests.
 */
public class TableTopViewerTest extends TestCase {
	private Shell shell;
	private TableTopViewer viewer;

	@Override
	protected void setUp() {
		shell = new Shell(Display.getDefault());
		shell.setSize(900, 600);
		viewer = new TableTopViewer(shell);
		viewer.getControl().setBounds(0, 0, 880, 560);
	}

	@Override
	protected void tearDown() {
		shell.dispose();
	}

	private static MagicCardGame card(int id, Zone zone) {
		MagicCardGame g = new MagicCardGame(new MagicCard());
		g.setDrawId(id);
		g.setZone(zone);
		return g;
	}

	private void flush() {
		viewer.getControl().update();
		while (Display.getDefault().readAndDispatch()) {
			// let the paint happen
		}
	}

	public void testSelectionIsTheSelectedCards() {
		MagicCardGame a = card(1, Zone.HAND);
		MagicCardGame b = card(2, Zone.BATTLEFIELD);
		viewer.setInput(new ArrayList<>(Arrays.asList(a, b)));
		assertTrue(viewer.getSelection().isEmpty());
		viewer.setSelection(new StructuredSelection(b));
		IStructuredSelection sel = (IStructuredSelection) viewer.getSelection();
		assertEquals(1, sel.size());
		assertSame(b, sel.getFirstElement());
		assertSame("the page reads the selection through the viewer", b,
				((IStructuredSelection) viewer.getSelectionProvider().getSelection()).getFirstElement());
	}

	public void testSelectionListenerIsToldWhenTheSelectionChanges() {
		MagicCardGame a = card(1, Zone.HAND);
		viewer.setInput(new ArrayList<>(Arrays.asList(a)));
		final int[] count = { 0 };
		ISelectionChangedListener l = e -> count[0]++;
		viewer.addSelectionChangedListener(l);
		viewer.setSelection(new StructuredSelection(a));
		assertTrue(count[0] > 0);
	}

	public void testCardsThatLeaveAreUnselected() {
		MagicCardGame a = card(1, Zone.HAND);
		MagicCardGame b = card(2, Zone.HAND);
		viewer.setInput(new ArrayList<>(Arrays.asList(a, b)));
		viewer.setSelection(new StructuredSelection(Arrays.asList(a, b)));
		assertEquals(2, ((IStructuredSelection) viewer.getSelection()).size());
		viewer.setInput(new ArrayList<>(Arrays.asList(b)));
		IStructuredSelection sel = (IStructuredSelection) viewer.getSelection();
		assertEquals(1, sel.size());
		assertSame(b, sel.getFirstElement());
	}

	public void testPaintsEveryZoneWithoutError() {
		List<MagicCardGame> cards = new ArrayList<>();
		int id = 0;
		for (Zone z : Zone.values()) {
			for (int i = 0; i < 12; i++) {
				MagicCardGame g = card(id++, z);
				if (z == Zone.BATTLEFIELD && i % 3 == 0)
					g.setTapped(true);
				cards.add(g);
			}
		}
		viewer.setInput(cards);
		viewer.setExpandedZones(EnumSet.of(Zone.LIBRARY, Zone.GRAVEYARD, Zone.EXILE));
		flush();
		viewer.setExpandedZones(EnumSet.noneOf(Zone.class));
		viewer.setInput(new ArrayList<MagicCardGame>());
		flush();
		assertFalse(viewer.getControl().isDisposed());
	}

	private void click(int button, int x, int y) {
		org.eclipse.swt.widgets.Event e = new org.eclipse.swt.widgets.Event();
		e.button = button;
		e.x = x;
		e.y = y;
		viewer.getControl().notifyListeners(org.eclipse.swt.SWT.MouseDown, e);
	}

	private org.eclipse.swt.graphics.Point middleOf(Zone zone) {
		org.eclipse.swt.graphics.Rectangle r = viewer.getCanvas().getClientArea();
		TableTopLayout.Region region = TableTopLayout.find(TableTopLayout.regions(r.width, r.height,
				EnumSet.noneOf(Zone.class)), zone, zone == Zone.LIBRARY || zone == Zone.GRAVEYARD || zone == Zone.EXILE);
		return new org.eclipse.swt.graphics.Point(region.box.x + region.box.width / 2,
				region.box.y + region.box.height / 2);
	}

	public void testRightClickOnAnEmptyPileTellsTheZone() {
		viewer.setInput(new ArrayList<>(Arrays.asList(card(1, Zone.HAND))));
		org.eclipse.swt.graphics.Point p = middleOf(Zone.EXILE);
		click(3, p.x, p.y);
		assertEquals(Zone.EXILE, viewer.getCanvas().getContextZone());
		assertTrue("nothing selected", viewer.getSelection().isEmpty());
	}

	public void testClickOnAGraveyardCardSelectsIt() {
		MagicCardGame a = card(1, Zone.GRAVEYARD);
		MagicCardGame b = card(2, Zone.GRAVEYARD);
		viewer.setInput(new ArrayList<>(Arrays.asList(a, b)));
		org.eclipse.swt.graphics.Point p = middleOf(Zone.GRAVEYARD);
		click(3, p.x, p.y - 20);
		assertEquals(Zone.GRAVEYARD, viewer.getCanvas().getContextZone());
		assertEquals("a card of the pile is selected", 1, ((IStructuredSelection) viewer.getSelection()).size());
	}

	public void testDefaultActionIsBoldInTheMenu() {
		org.eclipse.jface.action.MenuManager mm = new org.eclipse.jface.action.MenuManager();
		mm.add(new org.eclipse.jface.action.Action("Hand") {
		});
		mm.add(new org.eclipse.jface.action.Action("Battlefield") {
		});
		assertTrue(viewer.hookContextMenu(mm));
		viewer.setDefaultActionText(() -> "Battlefield");
		org.eclipse.swt.widgets.Menu menu = viewer.getControl().getMenu();
		menu.notifyListeners(org.eclipse.swt.SWT.Show, new org.eclipse.swt.widgets.Event());
		assertNotNull(menu.getDefaultItem());
		assertEquals("Battlefield", menu.getDefaultItem().getText());
		viewer.setDefaultActionText(() -> null);
		menu.notifyListeners(org.eclipse.swt.SWT.Show, new org.eclipse.swt.widgets.Event());
		assertNull(menu.getDefaultItem());
		mm.dispose();
	}

	public void testDisposeDisposesTheControl() {
		viewer.dispose();
		assertTrue(viewer.getControl().isDisposed());
	}
}
