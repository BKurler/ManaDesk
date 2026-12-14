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

import java.util.ArrayList;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Composite;

import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.ui.views.analyzers.DrawTableLayout.Arrangement;

import junit.framework.TestCase;

/**
 * The New Game dialog of the Draw tab, driven through its widgets (no deck: a game alone is the only choice).
 * Needs a display: runs as a JUnit Plug-in Test (AllUiTests.launch) in AllTests.
 */
public class NewGameDialogTest extends TestCase {
	private Shell parent;
	private NewGameDialog dialog;

	@Override
	protected void setUp() {
		parent = new Shell(Display.getDefault());
	}

	@Override
	protected void tearDown() {
		if (dialog != null && dialog.getShell() != null && !dialog.getShell().isDisposed())
			dialog.close();
		parent.dispose();
	}

	private NewGameDialog open(Arrangement arrangement) {
		dialog = new NewGameDialog(parent, "Start?", new ArrayList<CardCollection>(), null, arrangement);
		dialog.setBlockOnOpen(false);
		dialog.open();
		return dialog;
	}

	private static void collect(Control c, Class<? extends Control> type, java.util.List<Control> out) {
		if (type.isInstance(c))
			out.add(c);
		if (c instanceof Composite)
			for (Control child : ((Composite) c).getChildren())
				collect(child, type, out);
	}

	private Button button(String text, int style) {
		java.util.List<Control> found = new ArrayList<>();
		collect(dialog.getShell(), Button.class, found);
		for (Control c : found) {
			Button b = (Button) c;
			if (text.equals(b.getText()) && (b.getStyle() & style) != 0)
				return b;
		}
		fail("no button " + text);
		return null;
	}

	private static void click(Button b) {
		b.notifyListeners(SWT.Selection, new Event());
	}

	public void testWithoutOtherDecksOnlyAGameAloneIsOffered() {
		open(Arrangement.SIDE_BY_SIDE);
		assertEquals("New Game", dialog.getShell().getText());
		assertTrue(button("Play alone", SWT.RADIO).getSelection());
		Button against = button("Play against another deck (its counters, tokens and markers are shared)", SWT.RADIO);
		assertFalse("nobody to play against", against.getEnabled());
		click(button("Start", SWT.PUSH));
		assertNull("a game alone", dialog.opponent);
		assertSame(Arrangement.SIDE_BY_SIDE, dialog.arrangement);
	}

	public void testTheKeptArrangementIsProposedAndCanBeChanged() {
		open(Arrangement.TOP_BOTTOM);
		java.util.List<Control> combos = new ArrayList<>();
		collect(dialog.getShell(), Combo.class, combos);
		assertEquals(1, combos.size());
		Combo combo = (Combo) combos.get(0);
		assertEquals(Arrangement.TOP_BOTTOM.ordinal(), combo.getSelectionIndex());
		assertEquals(Arrangement.labels().length, combo.getItemCount());
		combo.select(Arrangement.SIDE_BY_SIDE.ordinal());
		click(button("Start", SWT.PUSH));
		assertSame(Arrangement.SIDE_BY_SIDE, dialog.arrangement);
	}

	public void testCancelKeepsNoOpponent() {
		open(Arrangement.LEAVE);
		click(button("Cancel", SWT.PUSH));
		assertNull(dialog.opponent);
		assertTrue(dialog.getShell() == null || dialog.getShell().isDisposed());
	}
}
