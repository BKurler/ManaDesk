/*
 * Contributors:
 *     Rémi Dutil (2026) - status dots on the deck / collection tree icons
 *     Rémi Dutil (2026) - boxed indicator (top-left corner)
 *     Rémi Dutil (2026) - a sideboard / extra list starts with # / ~ like its tab; digital indicator
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 */
package com.reflexit.magiccards.ui.views.nav;

import org.eclipse.jface.viewers.IColorProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.nav.CardOrganizer;
import com.reflexit.magiccards.core.model.nav.CollectionsContainer;
import com.reflexit.magiccards.core.model.nav.MagicDbContainter;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.utils.StatusDots;

public class CardsNavigatorLabelProvider extends LabelProvider implements IColorProvider {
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
			if (activeDeckId != null && element instanceof CardCollection) {
				String collId = ((CardCollection) element).getId();
				if (activeDeckId.equals(collId)) {
					return name + " (Active)";
				}
			}
			return name;
		}
		return super.getText(element);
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
