/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - legality and sanctioned play readiness after a deck's name (Card Navigator only)
 *     Rémi Dutil (2026) - room for the deck's color symbols after its name (painted by the manager)
 *     Rémi Dutil (2026) - a P mark for parts ready with proxies; tooltip with the readiness details
 *     Rémi Dutil (2026) - the Proxier and Buyer trees show the readiness too
 *     Rémi Dutil (2026) - forPlanning(): the Proxier and Buyer show the marks only, without the legality
 *******************************************************************************/
/*
 * Contributors:
 *     Rémi Dutil (2026) - status dots on the deck / collection tree icons
 *     Rémi Dutil (2026) - boxed indicator (top-left corner)
 *     Rémi Dutil (2026) - a sideboard / extra list starts with # / ~ like its tab; digital indicator
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 */
package com.reflexit.magiccards.ui.views.nav;

import java.util.function.IntUnaryOperator;

import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.legality.DeckReadiness;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.nav.CardOrganizer;
import com.reflexit.magiccards.core.model.nav.CollectionsContainer;
import com.reflexit.magiccards.core.model.nav.MagicDbContainter;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.utils.CardStoreUtils;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.preferences.PreferenceConstants;
import com.reflexit.magiccards.ui.utils.StatusDots;
import com.reflexit.magiccards.ui.utils.SymbolRenderer;

public class CardsNavigatorLabelProvider extends ColumnLabelProvider {
	/** True in the Card Navigator, Proxier and Buyer: the other trees (filters) show plain names. */
	private final boolean showReadiness;
	/** True in the Proxier and Buyer: the readiness marks alone after a name, no format and legality. */
	private boolean marksOnly;

	public CardsNavigatorLabelProvider() {
		this(false);
	}

	/**
	 * The Proxier and Buyer trees: the readiness marks after a deck's name, nothing for a deck that has
	 * none; the tooltip still gives all the details.
	 */
	public static CardsNavigatorLabelProvider forPlanning() {
		CardsNavigatorLabelProvider res = new CardsNavigatorLabelProvider(true);
		res.marksOnly = true;
		return res;
	}

	/** Card Navigator only: how many spaces make room for an image of this width. */
	private IntUnaryOperator spacesFor;

	void setSymbolSpacing(IntUnaryOperator spacesFor) {
		this.spacesFor = spacesFor;
	}

	public CardsNavigatorLabelProvider(boolean showReadiness) {
		this.showReadiness = showReadiness;
	}

	/**
	 * The name as the deck tab shows it: a deck's sideboard starts with "#" and its extra list with "~".
	 * Display only: the trees sort by location (see {@link DeckFamilyViewerComparator}), never by this text.
	 */
	static String prefixed(String name, com.reflexit.magiccards.core.model.Location loc) {
		if (name == null || loc == null)
			return name;
		if (loc.isSideboard())
			return "#" + name;
		if (loc.isExtra())
			return "~" + name;
		return name;
	}

	@Override
	public String getText(Object element) {
		if (element instanceof CardElement) {
			String name = prefixed(((CardElement) element).getLabel(), ((CardElement) element).getLocation());
			String activeDeckId = DataManager.getCardHandler().getActiveDeckId();
			boolean active = activeDeckId != null && element instanceof CardCollection
					&& activeDeckId.equals(((CardCollection) element).getId());
			String readiness = showReadiness && element instanceof CardCollection
					? readiness((CardCollection) element)
					: null;
			Image colors = colorsImage(element);
			if (colors != null)
				name += " ".repeat(spacesFor.applyAsInt(colors.getBounds().width));
			return label(name, readiness, active);
		}
		return super.getText(element);
	}

	/** The text before a deck's color symbols: its name as shown. */
	String nameOf(CardElement element) {
		return prefixed(element.getLabel(), element.getLocation());
	}

	/** The mana symbols of a main deck's colors (sideboard included), or {@code null}: nothing to paint. */
	Image colorsImage(Object element) {
		if (spacesFor == null || !(element instanceof CardCollection)
				|| !MagicUIActivator.getDefault().getPreferenceStore().getBoolean(PreferenceConstants.SHOW_DECK_COLORS))
			return null;
		CardCollection deck = (CardCollection) element;
		try {
			com.reflexit.magiccards.core.model.Location loc = deck.getLocation();
			if (loc.isSideboard() || loc.isExtra() || !deck.isDeck())
				return null;
			ICardStore<?> main = DataManager.getInstance().getCardStore(loc);
			ICardStore<?> side = DataManager.getInstance().getCardStore(loc.toSideboard());
			return SymbolRenderer.buildCostImage(CardStoreUtils.buildDeckColors(main, side));
		} catch (RuntimeException e) {
			MagicLogger.log(e); // a label must never break the tree
			return null;
		}
	}

	/** "Name [Modern (check) (star)] (Active)". */
	static String label(String name, String readiness, boolean active) {
		String res = name;
		if (readiness != null)
			res += " [" + readiness + "]";
		if (active)
			res += " (Active)";
		return res;
	}

	/** The readiness details of a main deck, shown over its name. */
	@Override
	public String getToolTipText(Object element) {
		if (!showReadiness || !(element instanceof CardCollection))
			return null;
		DeckReadiness readiness = readinessOf((CardCollection) element);
		return readiness == null ? null : readiness.tooltip();
	}

	private String readiness(CardCollection deck) {
		DeckReadiness readiness = readinessOf(deck);
		return readiness == null ? null : tag(readiness.symbol(), readiness.marks(), marksOnly);
	}

	/** What goes between the brackets: the whole symbol, or the marks alone - {@code null} when there are none. */
	static String tag(String symbol, String marks, boolean marksOnly) {
		if (!marksOnly)
			return symbol;
		return marks.isEmpty() ? null : marks;
	}

	/** The legality and readiness of a main deck in its Default Format, or {@code null}: nothing to show. */
	private static DeckReadiness readinessOf(CardCollection deck) {
		if (!MagicUIActivator.getDefault().getPreferenceStore().getBoolean(PreferenceConstants.SHOW_DECK_READINESS))
			return null;
		try {
			com.reflexit.magiccards.core.model.Location loc = deck.getLocation();
			if (loc.isSideboard() || loc.isExtra() || !deck.isDeck())
				return null;
			String name = deck.getDefaultFormat();
			if (name == null || name.trim().isEmpty())
				return null;
			return DeckReadiness.of(loc, Format.valueOf(name));
		} catch (RuntimeException e) {
			MagicLogger.log(e); // a label must never break the tree
			return null;
		}
	}

	@Override
	public Image getImage(Object element) {
		if (element instanceof CardCollection) {
			CardCollection cc = (CardCollection) element;
			String base = cc.isDeck() ? "icons/obj16/ideck16.png" : "icons/obj16/lib16.png";
			return StatusDots.decorate(base, cc.isVirtual(), cc.isReadOnly(), cc.isUnsorted(), cc.isBoxed(),
					cc.isDigital());
		}
		if (element instanceof CollectionsContainer) {
			return MagicUIActivator.getImage("icons/obj16/folder-lib.png");
		}
		if (element instanceof MagicDbContainter) {
			return MagicUIActivator.getImage("icons/obj16/m16.png");
		}
		if (element instanceof CardOrganizer) {
			return MagicUIActivator.getImage("icons/obj16/folder-lib.png");
		}
		return null;
	}

	@Override
	public Color getForeground(Object element) {
		return null;
	}

	@Override
	public Color getBackground(Object element) {
		boolean own = true;
		if (element instanceof CardCollection) {
			CardCollection cardCollection = (CardCollection) element;
			own = !cardCollection.isVirtual();
		}
		return MagicUIActivator.getDefault().getBgColor(own);
	}
}
