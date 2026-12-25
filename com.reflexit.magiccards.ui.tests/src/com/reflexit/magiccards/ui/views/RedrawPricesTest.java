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
package com.reflexit.magiccards.ui.views;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import junit.framework.TestCase;

/** After a currency change, what each kind of visible tab is asked to do. */
public class RedrawPricesTest extends TestCase {
	private final List<String> calls = new ArrayList<>();

	private IViewPage page(Class<?>... types) {
		return (IViewPage) Proxy.newProxyInstance(getClass().getClassLoader(), types, (p, method, args) -> {
			calls.add(method.getName());
			return null;
		});
	}

	public void testACardListReloads() {
		AbstractGroupPageCardsView.redrawPrices(page(IViewPage.class, IMagicCardListControl.class),
				() -> calls.add("reactivate"));
		assertEquals(Arrays.asList("refresh"), calls);
	}

	public void testAnyOtherTabIsActivatedAgain() {
		// the Info tab: its refresh() does not recompute the prices
		AbstractGroupPageCardsView.redrawPrices(page(IViewPage.class), () -> calls.add("reactivate"));
		assertEquals(Arrays.asList("reactivate"), calls);
	}
}
