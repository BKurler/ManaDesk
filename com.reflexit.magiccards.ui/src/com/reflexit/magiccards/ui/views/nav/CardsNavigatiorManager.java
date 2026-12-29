/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - the Card Navigator shows sanctioned play readiness
 *     Rémi Dutil (2026) - paints each deck's color symbols after its name
 *     Rémi Dutil (2026) - narrower tree levels on Windows
 *     Rémi Dutil (2026) - tags, colors, indent and no "My Cards" level in the Navigator view only,
 *                         not in the selection dialog that shares this tree
 *     Rémi Dutil (2026) - tooltips on the Navigator's rows (deck readiness)
 *     Rémi Dutil (2026) - narrowIndent() is shared with the Proxier and Buyer trees
 *******************************************************************************/
package com.reflexit.magiccards.ui.views.nav;

import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.window.ToolTip;
import java.lang.reflect.Method;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.services.IDisposable;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.utils.SymbolRenderer;

public class CardsNavigatiorManager implements IDisposable {
	/** The color symbols in the tree, a little smaller than in the tables. */
	private static final int TREE_SYMBOL_SIZE = SymbolRenderer.SYMBOL_SIZE - 2;
	private TreeViewer viewer;
	/** True for the Card Navigator view; false for the dialog that picks a deck or collection. */
	private final boolean navigatorView;

	public CardsNavigatiorManager() {
		this(false);
	}

	public CardsNavigatiorManager(boolean navigatorView) {
		this.navigatorView = navigatorView;
	}

	public Control createContents(Composite parent, int flags) {
		this.viewer = new TreeViewer(parent, flags | SWT.FULL_SELECTION | SWT.VIRTUAL);
		this.viewer.setContentProvider(new CardsNavigatorContentProvider(navigatorView));
		CardsNavigatorLabelProvider labels = new CardsNavigatorLabelProvider(navigatorView);
		if (navigatorView) {
			showColorSymbols(this.viewer.getTree(), labels);
			narrowIndent(this.viewer.getTree());
			ColumnViewerToolTipSupport.enableFor(this.viewer, ToolTip.NO_RECREATE);
		}
		this.viewer.setLabelProvider(labels);
		this.viewer.setUseHashlookup(true);
		this.viewer.setComparator(new DeckFamilyViewerComparator());
		// Decks and Collections open: one level less without "My Cards" above them
		this.viewer.setAutoExpandLevel(navigatorView ? 2 : 3);
		this.viewer.setInput(DataManager.getInstance().getModelRoot());
		this.refresh();
		return this.viewer.getControl();
	}

	/**
	 * Narrows each level of the tree, to leave more room for the names and their tags. Windows only: SWT has
	 * no API for it, so this sends the tree control's own messages through SWT's internal class. Linux and
	 * macOS keep their usual indent, as does Windows if this ever stops working.
	 */
	public static void narrowIndent(Tree tree) {
		if (!"win32".equals(SWT.getPlatform()))
			return;
		final int tvmGetIndent = 0x1106;
		final int tvmSetIndent = 0x1107;
		try {
			Class<?> os = Class.forName("org.eclipse.swt.internal.win32.OS", true, Tree.class.getClassLoader());
			Method send = os.getMethod("SendMessage", long.class, int.class, long.class, long.class);
			long handle = Control.class.getField("handle").getLong(tree);
			long usual = ((Number) send.invoke(null, handle, tvmGetIndent, 0L, 0L)).longValue();
			// 16 pixels becomes 10 at 100% scaling
			send.invoke(null, handle, tvmSetIndent, usual * 5 / 8, 0L);
		} catch (ReflectiveOperationException | RuntimeException e) {
			MagicLogger.log(e);
		}
	}

	/**
	 * A tree item cannot hold a picture inside its text: the label leaves a gap after the deck's name and the
	 * symbols are painted over it, the tree still drawing the text and the selection itself.
	 */
	private void showColorSymbols(Tree tree, CardsNavigatorLabelProvider labels) {
		labels.setSymbolSpacing(width -> {
			GC gc = new GC(tree);
			gc.setFont(tree.getFont());
			int space = Math.max(1, gc.textExtent(" ").x);
			gc.dispose();
			return (toTreeSize(width) + space - 1) / space + 2; // a space on each side
		});
		tree.addListener(SWT.PaintItem, (Event event) -> {
			Object element = event.item.getData();
			Image colors = labels.colorsImage(element);
			if (colors == null)
				return;
			Rectangle text = ((TreeItem) event.item).getTextBounds(event.index);
			int x = text.x + event.gc.textExtent(labels.nameOf((CardElement) element) + " ").x;
			Rectangle image = colors.getBounds();
			int y = text.y + (text.height - toTreeSize(image.height)) / 2;
			event.gc.setInterpolation(SWT.HIGH);
			event.gc.drawImage(colors, 0, 0, image.width, image.height, x, y, toTreeSize(image.width),
					toTreeSize(image.height));
		});
	}

	/** A length of the symbols image, scaled to the size used in the tree. */
	private static int toTreeSize(int length) {
		return length * TREE_SYMBOL_SIZE / SymbolRenderer.SYMBOL_SIZE;
	}

	public ColumnViewer getViewer() {
		return this.viewer;
	}

	@Override
	public void dispose() {
		this.viewer = null;
	}

	public void refresh() {
		getViewer().getControl().setFont(MagicUIActivator.getDefault().getFont());
		getViewer().getControl().setForeground(MagicUIActivator.getDefault().getTextColor());
		this.viewer.refresh(true);
	}
}
