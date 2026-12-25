

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - removed an unused local variable, keeping the call as a statement
 *     Rémi Dutil (2026) - removed commented-out code
 */

package com.reflexit.magiccards.core.model;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;

import junit.framework.TestCase;

public class GrouppingPerformanceTest extends TestCase {
	@Override
	protected void setUp() throws Exception {
		DataManager.getInstance().getMagicDBStore().initialize();
	}

	public void testGroupDb() {
		long start = System.currentTimeMillis();
		for (int i = 0; i < 10; i++) {
			IFilteredCardStore<?> store = DataManager.getCardHandler().getMagicDBFilteredStore();
			store.getFilter().setGroupFields((com.reflexit.magiccards.core.model.abs.ICardField[]) null);
			store.update();
			store.getFilter().setGroupFields(MagicCardField.SET_CORE, MagicCardField.SET_BLOCK, MagicCardField.SET,
					MagicCardField.RARITY);
			store.update();
			ICard[] children = store.getCardGroupRoot().getChildren();
			children[0].getInt(MagicCardField.COUNT);
		}
		long end = System.currentTimeMillis();
		long millis = end - start;
		System.err.println("Time " + millis);
		assertTrue("Time was " + millis, millis < 2000);
	}
}
