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
package com.reflexit.magiccards.ui.commands;

import java.util.Arrays;
import java.util.List;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;

import junit.framework.TestCase;

/** Pure logic (plain JUnit): what Insert adds when the selection holds owned copies. */
public class AddToLibraryHandlerTest extends TestCase {
	private final Location loc = Location.createLocation("test-add");

	public void testOwnedCopyBecomesOneMoreLikeIt() {
		MagicCard base = new MagicCard();
		MagicCardPhysical owned = new MagicCardPhysical(base, loc, false);
		owned.setCount(3);
		owned.setComment("signed");
		List<IMagicCard> out = AddToLibraryHandler.cardsToAdd(Arrays.<IMagicCard>asList(owned));
		assertEquals(1, out.size());
		MagicCardPhysical added = (MagicCardPhysical) out.get(0);
		assertNotSame(owned, added);
		assertSame(base, added.getCard());
		assertEquals(1, added.getCount());
		assertEquals("signed", added.getComment());
		assertFalse(added.isOwn()); // the destination decides
		assertEquals(3, owned.getCount()); // the selected card is untouched
		assertTrue(owned.isOwn());
	}

	public void testDatabaseCardAndVirtualCopyAreKept() {
		MagicCard base = new MagicCard();
		MagicCardPhysical virtual = new MagicCardPhysical(new MagicCard(), loc, true);
		List<IMagicCard> out = AddToLibraryHandler.cardsToAdd(Arrays.<IMagicCard>asList(base, virtual));
		assertSame(base, out.get(0));
		assertSame(virtual, out.get(1));
	}
}
