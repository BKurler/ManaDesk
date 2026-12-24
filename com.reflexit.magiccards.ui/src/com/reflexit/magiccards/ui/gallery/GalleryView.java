/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - removed the disabled double-click action (and the empty runDoubleClick override)
 *******************************************************************************/
package com.reflexit.magiccards.ui.gallery;

import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.contexts.IContextActivation;
import org.eclipse.ui.contexts.IContextService;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.ui.PerspectiveFactoryMagic;
import com.reflexit.magiccards.core.model.events.CardEvent;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.actions.SimpleAction;
import com.reflexit.magiccards.ui.views.AbstractMagicCardsListControl;
import com.reflexit.magiccards.ui.views.MagicDbView;

public class GalleryView extends MagicDbView {
	public static final String ID = "com.reflexit.magiccards.ui.gallery.GalleryView";

	@Override
	public String getId() {
		return ID;
	}

	private IContextActivation tablesContext;
	private IPartListener2 partListener;

	/**
	 * The keys of the card menus (Insert, =, -...) belong to the tables' key binding context, which a table
	 * turns on with its keyboard focus. The cards of the Gallery are a browser, whose focus is not
	 * reported (and is lost while its context menu is open): the context is on as long as this view is the
	 * active part.
	 */
	@Override
	public void createPartControl(Composite parent) {
		super.createPartControl(parent);
		partListener = new IPartListener2() {
			@Override
			public void partActivated(IWorkbenchPartReference ref) {
				if (ref.getPart(false) == GalleryView.this)
					setTablesContext(true);
			}

			@Override
			public void partDeactivated(IWorkbenchPartReference ref) {
				if (ref.getPart(false) == GalleryView.this)
					setTablesContext(false);
			}
		};
		getSite().getPage().addPartListener(partListener);
		if (getSite().getPage().getActivePart() == this)
			setTablesContext(true);
	}

	private void setTablesContext(boolean on) {
		IContextService service = getSite().getService(IContextService.class);
		if (service == null)
			return;
		if (on && tablesContext == null) {
			tablesContext = service.activateContext(PerspectiveFactoryMagic.TABLES_CONTEXT);
		} else if (!on && tablesContext != null) {
			service.deactivateContext(tablesContext);
			tablesContext = null;
		}
	}

	@Override
	public void dispose() {
		if (partListener != null && getSite() != null && getSite().getPage() != null)
			getSite().getPage().removePartListener(partListener);
		setTablesContext(false);
		super.dispose();
	}

	@Override
	public String getHelpId() {
		return MagicUIActivator.helpId("viewgallery");
	}

	@Override
	protected String getPreferencePageId() {
		return GalleryPreferencePage.getId();
	}

	@Override
	protected AbstractMagicCardsListControl createViewControl() {
		return new GalleryListControl() {
			private IFilteredCardStore<?> galleryStore;

			@Override
			protected String getPreferencePageId() {
				return getViewPreferencePageId();
			}

			@Override
			public IFilteredCardStore<?> doGetFilteredStore() {
				// its own store (like the Collector): the Scryfall Database's one carries that view's
				// filter and sort, so the two views overwrote each other's at every reload
				if (galleryStore == null)
					galleryStore = DataManager.getCardHandler().getMagicDBFilteredStoreWorkingCopy();
				return galleryStore;
			}

			@Override
			protected void makeActions() {
				actionDoubleClick = new SimpleAction(() -> runDoubleClick());
				super.makeActions();
			}

			/** Like the Scryfall Database, not like a deck / collection gallery: no "newest first"... */
			@Override
			protected boolean isNewestFirstSupported() {
				return false;
			}

			/** ... and "Unsort" is "Default order" (name, release date, set, number). */
			@Override
			protected com.reflexit.magiccards.core.model.abs.ICardField[] getDefaultSortFields() {
				return com.reflexit.magiccards.ui.preferences.PreferenceInitializer.DB_DEFAULT_SORT;
			}

			/**
			 * Same entries as the Scryfall Database (its view adds Add to and Copy): no Copy / Paste of a
			 * deck's list, which would show Copy twice and offer a Paste into the card database.
			 */
			@Override
			public void fillContextMenu(org.eclipse.jface.action.IMenuManager manager) {
				manager.add(this.actionShowPrefs);
			}

			@Override
			public void handleEvent(CardEvent event) {
				// A database card is shown by its image only: an update of it (owned count after adding
				// it to a deck, price...) changes nothing in the gallery, and the refresh rebuilt the
				// whole page, which flashed the top of the list.
				if (event.getType() == CardEvent.UPDATE)
					return;
				mcEventHandler(event);
			}
		};
	}
}
