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
package com.reflexit.magiccards.core.model.storage;

import java.io.File;
import java.io.IOException;
import java.util.Collection;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.xml.DbFileCardStore;
import com.reflexit.magiccards.core.model.xml.DbMultiFileCardStore;
import com.reflexit.magiccards.core.model.xml.XmlCardHolder;
import com.reflexit.unittesting.CardGenerator;

import junit.framework.TestCase;

/**
 * DbFileCardStore.getCards(id): the card with that id as a one-element list, an empty list for an unknown
 * id. Temp set file only, deleted in tearDown (never the real database folder). Plain JUnit.
 */
public class DbFileCardStoreGetCardsTest extends TestCase {
	private static final String SET = "File Store GetCards Set";
	private File file;
	private DbMultiFileCardStore multi;
	private DbFileCardStore store;

	@Override
	protected void setUp() throws Exception {
		multi = new DbMultiFileCardStore(false) {
		};
		file = File.createTempFile("filestore-getcards", ".xml");
		store = multi.addFile(file, Location.createLocationFromSet(SET), false);
	}

	@Override
	protected void tearDown() throws Exception {
		file.delete();
		File real = new File(XmlCardHolder.getDbFolder(), Location.createLocationFromSet(SET).getBaseFileName());
		boolean leaked = real.exists();
		real.delete();
		assertFalse("the test wrote to the real database folder", leaked);
	}

	public void testKnownIdGivesThatCard() throws IOException {
		MagicCard c = CardGenerator.generateRandomCard();
		c.setSet(SET);
		multi.add(c);
		Collection<IMagicCard> found = store.getCards(c.getCardId());
		assertEquals(1, found.size());
		assertSame(c, found.iterator().next());
	}

	public void testUnknownIdGivesEmptyList() {
		assertTrue(store.getCards("no-such-id").isEmpty());
	}
}
