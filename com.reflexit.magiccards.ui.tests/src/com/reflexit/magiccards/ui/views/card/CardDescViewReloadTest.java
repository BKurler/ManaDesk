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
package com.reflexit.magiccards.ui.views.card;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

import org.junit.Test;

import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.abs.ICardField;

/**
 * Card Info reloads its picture and text when the shown copy is updated, but not for a change of a field it does
 * not display (a count, a comment...): the "=" key used to re-fetch the card image. Pure logic.
 */
public class CardDescViewReloadTest {
	@Test
	public void testCountChangeDoesNotReload() {
		assertFalse(CardDescView.needsReload(Collections.singleton(MagicCardField.COUNT)));
		assertFalse(CardDescView.needsReload(new HashSet<ICardField>(Arrays.asList(MagicCardField.COUNT,
				MagicCardField.OWN_COUNT, MagicCardField.COMMENT))));
	}

	@Test
	public void testDisplayedFieldReloads() {
		assertTrue(CardDescView.needsReload(Collections.singleton(MagicCardField.SET)));
		assertTrue(CardDescView.needsReload(Collections.singleton(MagicCardField.COLLNUM)));
		assertTrue(CardDescView.needsReload(Collections.singleton(MagicCardField.PROXY)));
		// one displayed field among not displayed ones is enough
		assertTrue(CardDescView.needsReload(new HashSet<ICardField>(Arrays.asList(MagicCardField.COUNT,
				MagicCardField.SET))));
	}

	@Test
	public void testUnknownMaskReloads() {
		assertTrue(CardDescView.needsReload(null));
		assertTrue(CardDescView.needsReload(Collections.<ICardField> emptySet()));
	}
}
