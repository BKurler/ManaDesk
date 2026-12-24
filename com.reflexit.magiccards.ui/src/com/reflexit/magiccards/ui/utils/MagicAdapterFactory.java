/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *******************************************************************************/
package com.reflexit.magiccards.ui.utils;

import org.eclipse.core.runtime.IAdapterFactory;
import org.eclipse.jface.viewers.StructuredSelection;
import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.ILocatable;
import com.reflexit.magiccards.ui.views.AbstractCardsView;

public class MagicAdapterFactory implements IAdapterFactory {
	@Override
	@SuppressWarnings("unchecked")
	public <T> T getAdapter(Object adaptableObject, Class<T> adapterType) {
		if (adapterType == ICardStore.class) {
			return (T) adaptToICardStore(adaptableObject);
		}
		return null;
	}

	@SuppressWarnings("rawtypes")
	public static ICardStore<?> adaptToICardStore(Object adaptableObject) {
		if (adaptableObject instanceof ICardStore)
			return (ICardStore) adaptableObject;
		if (adaptableObject instanceof StructuredSelection) {
			StructuredSelection sel = (StructuredSelection) adaptableObject;
			return adaptToICardStore(sel.getFirstElement());
		}
		if (adaptableObject instanceof ILocatable) {
			Location location = ((ILocatable) adaptableObject).getLocation();
			return adaptToICardStore(location);
		}
		if (adaptableObject instanceof Location) {
			return DataManager.getInstance().getCardStore((Location) adaptableObject);
		}
		if (adaptableObject instanceof AbstractCardsView) {
			return ((AbstractCardsView) adaptableObject).getFilteredStore().getCardStore();
		}
		return null;
	}

	@Override
	public Class<?>[] getAdapterList() {
		return new Class<?>[] { ICardStore.class };
	}
}
