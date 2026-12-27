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
package com.reflexit.magiccards.ui.views.nav;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertSame;

import java.io.File;
import java.nio.file.Files;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.reflexit.magiccards.core.FileUtils;
import com.reflexit.magiccards.core.model.nav.ModelRoot;

/** The Card Navigator shows Decks and Collections without the "My Cards" level. */
public class CardsNavigatorContentProviderTest {
	private File dir;
	private ModelRoot root;

	@Before
	public void setUp() throws Exception {
		dir = Files.createTempDirectory("navtree").toFile();
		root = ModelRoot.getInstance(dir);
	}

	@After
	public void tearDown() {
		FileUtils.deleteTree(dir);
	}

	@Test
	public void testDecksAndCollectionsAreTopLevel() {
		CardsNavigatorContentProvider flat = new CardsNavigatorContentProvider(true);
		assertArrayEquals(new Object[] { root.getCollectionsContainer(), root.getDeckContainer(),
				root.getMagicDBContainer() }, sorted(flat.getElements(root)));
		assertSame(root, flat.getParent(root.getDeckContainer()));
		assertSame(root.getDeckContainer(),
				flat.getParent(root.getDeckContainer().addDeck("navdeck", true, true)));
	}

	@Test
	public void testOtherTreesKeepMyCards() {
		CardsNavigatorContentProvider usual = new CardsNavigatorContentProvider();
		assertSame(root.getMyCardsContainer(), usual.getParent(root.getDeckContainer()));
	}

	private Object[] sorted(Object[] elements) {
		java.util.Arrays.sort(elements, (a, b) -> a.toString().compareToIgnoreCase(b.toString()));
		return elements;
	}
}
