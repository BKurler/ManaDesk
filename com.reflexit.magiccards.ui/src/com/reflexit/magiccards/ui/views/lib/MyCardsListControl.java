/*
 * Contributors:
 *     Rémi Dutil (2026) - groupsByLocation(): Group By Location only where the list spans several (My Cards)
 *     Rémi Dutil (2026) - Sort By offers this view's own columns only (getSortColumnCollection() override removed, see the base class)
 *     Rémi Dutil (2026) - typed generics and removed unused code to fix compilation warnings
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - removed commented-out code
 */
package com.reflexit.magiccards.ui.views.lib;

import java.util.Collection;

import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.ui.IActionBars;

import com.reflexit.magiccards.core.model.GroupOrder;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.events.CardEvent;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.ui.actions.CopyPasteActionGroup;
import com.reflexit.magiccards.ui.actions.RefreshAction;
import com.reflexit.magiccards.ui.views.AbstractMagicCardsListControl;
import com.reflexit.magiccards.ui.views.Presentation;

public abstract class MyCardsListControl extends AbstractMagicCardsListControl {
	protected IAction actionRefresh;
	private CopyPasteActionGroup actionGroupCopyPaste;

	public MyCardsListControl(Presentation pres) {
		super(pres);
	}

	public MyCardsListControl() {
		super(false);
	}

	@Override
	public void handleEvent(CardEvent event) {
		mcpEventHandler(event);
	}

	@Override
	protected void makeActions() {
		super.makeActions();
		actionGroupCopyPaste = new CopyPasteActionGroup(getSelectionProvider());
		actionRefresh = new RefreshAction(this::refresh);
	}

	@Override
	public void setGlobalHandlers(IActionBars bars) {
		super.setGlobalHandlers(bars);
		actionGroupCopyPaste.setGlobalControlHandlers(bars);
	}

	@Override
	public void fillLocalPullDown(IMenuManager mm) {
		super.fillLocalPullDown(mm);
	}

	@Override
	public void fillContextMenu(IMenuManager manager) {
		actionGroupCopyPaste.fillContextMenu(manager);
		super.fillContextMenu(manager);
	}

	@Override
	public void fillLocalToolBar(IToolBarManager manager) {
		super.fillLocalToolBar(manager);
		manager.add(actionRefresh);
	}

	protected String getPresentationPreferenceId() {
		String id = getPreferencePageId();
		if (id != null && getPresentation() != null) {
			return id + "." + getPresentation().name();
		}
		return id;
	}

	@Override
	protected String getPreferencePageId() {
		return getViewPreferencePageId();
	}

	/** Whether Group By offers Location: My Cards spans every list; a deck or a collection is one list. */
	protected boolean groupsByLocation() {
		return true;
	}

	@Override
	public Collection<GroupOrder> getGroups() {
		Collection<GroupOrder> res = super.getGroups();
		if (groupsByLocation())
			res.add(new GroupOrder(MagicCardField.LOCATION));
		return res;
	}

	@Override
	protected abstract IFilteredCardStore<?> doGetFilteredStore();
}
