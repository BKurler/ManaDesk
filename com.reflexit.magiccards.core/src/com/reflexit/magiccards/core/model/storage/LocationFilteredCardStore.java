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
package com.reflexit.magiccards.core.model.storage;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicException;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;

public class LocationFilteredCardStore extends AbstractFilteredCardStore<IMagicCard> {
	@Override
	protected void doInitialize() throws MagicException {
		super.doInitialize();
		this.store.initialize();
	}

	public LocationFilteredCardStore() {
		super(null);
	}

	public LocationFilteredCardStore(Location location) {
		super(null);
		setLocation(location);
	}

	@Override
	public Location getLocation() {
		if (store == null) {
			return Location.NO_WHERE;
		}
		return store.getLocation();
	}

	@Override
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public void setLocation(Location location) {
		IFilteredCardStore<?> lib = DataManager.getCardHandler().getLibraryFilteredStore();
		if (lib.getCardStore() instanceof AbstractMultiStore) {
			this.store = ((AbstractMultiStore) lib.getCardStore()).getStore(location);
		}
		if (store == null) {
			throw new NullPointerException();
		}
		initialize();
	}
}
