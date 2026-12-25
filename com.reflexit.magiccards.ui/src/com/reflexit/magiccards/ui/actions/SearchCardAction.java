/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - removed commented-out code
 *******************************************************************************/
package com.reflexit.magiccards.ui.actions;

import com.reflexit.magiccards.ui.MagicUIActivator;

public class SearchCardAction extends ImageAction {
	public SearchCardAction(Runnable runnable) {
		super("Find...", null, runnable);
		setActionDefinitionId("org.eclipse.ui.edit.findReplace");
		setImageDescriptor(MagicUIActivator.getImageDescriptor("icons/clcl16/search.png"));
	}
}
