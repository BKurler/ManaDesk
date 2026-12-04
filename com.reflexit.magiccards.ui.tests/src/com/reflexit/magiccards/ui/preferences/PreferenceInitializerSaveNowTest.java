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
package com.reflexit.magiccards.ui.preferences;

import static org.junit.Assert.assertEquals;

import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.junit.Test;

/**
 * {@link PreferenceInitializer#saveNow}: a sort or grouping change is written at once, so it survives a
 * restart even when the application is not closed normally. Needs the Eclipse runtime (preferences): run it
 * as a JUnit Plug-in Test (AllUiTests.launch), registered in AllTests.
 */
public class PreferenceInitializerSaveNowTest {
	private static final String NODE = "com.reflexit.magiccards.ui.tests.savenow." + System.nanoTime();

	@Test
	public void testNothingToSaveIsNotAnError() {
		PreferenceInitializer.saveNow(null);
		// a store that is not backed by a file is left alone (its save() would need a file name)
		PreferenceStore plain = new PreferenceStore();
		plain.setValue("k", "v");
		PreferenceInitializer.saveNow(plain);
		assertEquals("v", plain.getString("k"));
	}

	@Test
	public void testAScopedStoreIsWrittenAndKeepsItsValue() throws Exception {
		ScopedPreferenceStore store = new ScopedPreferenceStore(InstanceScope.INSTANCE, NODE);
		try {
			store.setValue("sortorder", "NAME^/SET^/");
			PreferenceInitializer.saveNow(store);
			assertEquals("NAME^/SET^/", store.getString("sortorder"));
			assertEquals("written: nothing left to save", false, store.needsSaving());
		} finally {
			InstanceScope.INSTANCE.getNode(NODE).removeNode();
		}
	}
}
