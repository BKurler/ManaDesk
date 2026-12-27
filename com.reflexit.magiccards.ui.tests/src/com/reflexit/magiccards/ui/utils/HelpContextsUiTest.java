/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - every preference page keeps its help context
 *******************************************************************************/
package com.reflexit.magiccards.ui.utils;

import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.preference.IPreferencePage;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchPreferencePage;
import org.eclipse.ui.PlatformUI;

import com.reflexit.magiccards.ui.dialogs.EditCardsPropertiesDialog;
import com.reflexit.magiccards.ui.dialogs.EditMagicCardPhysicalDialog;
import com.reflexit.magiccards.ui.dialogs.MagicGroupsSelectoryDialog;
import com.reflexit.magiccards.ui.dialogs.MaterializeDeckDialog;
import com.reflexit.magiccards.ui.gallery.GalleryPreferencePage;
import com.reflexit.magiccards.ui.preferences.CardNavigatorViewPreferencePage;
import com.reflexit.magiccards.ui.preferences.CollectorViewPreferencePage;
import com.reflexit.magiccards.ui.preferences.DeckViewPreferencePage;
import com.reflexit.magiccards.ui.preferences.InstancesViewPreferencePage;
import com.reflexit.magiccards.ui.preferences.MagicPreferencePage;
import com.reflexit.magiccards.ui.preferences.PrintingsViewPreferencePage;

import junit.framework.TestCase;

/** Which help context a window gets: its own, else its superclass's. */
public class HelpContextsUiTest extends TestCase {
	private static final String HELP = "com.reflexit.magiccards.help.";
	/** Where the workbench help system keeps a control's context. */
	private static final String HELP_KEY = "org.eclipse.ui.help";

	public void testAWindowWithItsOwnLine() {
		assertEquals(HELP + "dlgmaterialize", HelpContexts.contextFor(MaterializeDeckDialog.class));
		assertEquals(HELP + "dlgeditcards", HelpContexts.contextFor(EditCardsPropertiesDialog.class));
	}

	public void testASubclassUsesItsSuperclass() {
		assertEquals(HELP + "dlgeditcards", HelpContexts.contextFor(EditMagicCardPhysicalDialog.class));
		assertEquals(HELP + "dlgfields", HelpContexts.contextFor(MagicGroupsSelectoryDialog.class));
		assertEquals(HELP + "prefs", HelpContexts.contextFor(DeckViewPreferencePage.class));
	}

	/** Every ManaDesk preference page keeps its help context on its controls, where the help panel looks for it. */
	public void testEveryPreferencePageHasItsHelpWhenShown() throws Exception {
		int pages = 0;
		for (IConfigurationElement element : Platform.getExtensionRegistry()
				.getConfigurationElementsFor("org.eclipse.ui.preferencePages")) {
			String className = element.getAttribute("class");
			if (className == null || !className.startsWith("com.reflexit."))
				continue;
			IPreferencePage page = (IPreferencePage) element.createExecutableExtension("class");
			((IWorkbenchPreferencePage) page).init(PlatformUI.getWorkbench());
			Shell shell = new Shell();
			try {
				page.createControl(shell);
				page.setVisible(true);
				String context = HelpContexts.contextFor(page.getClass());
				assertNotNull(className, context);
				assertEquals(className, context, page.getControl().getData(HELP_KEY));
				assertEquals(className, context, shell.getData(HELP_KEY));
			} finally {
				page.dispose();
				shell.dispose();
			}
			pages++;
		}
		assertTrue("pages found: " + pages, pages > 10);
	}

	public void testPreferencePagesExplainTheirOwnSettings() {
		assertEquals(HELP + "prefsmain", HelpContexts.contextFor(MagicPreferencePage.class));
		assertEquals(HELP + "prefscollector", HelpContexts.contextFor(CollectorViewPreferencePage.class));
		assertEquals(HELP + "prefscolumns", HelpContexts.contextFor(PrintingsViewPreferencePage.class));
		assertEquals(HELP + "prefscolumns", HelpContexts.contextFor(InstancesViewPreferencePage.class));
		assertEquals(HELP + "prefsgallery", HelpContexts.contextFor(GalleryPreferencePage.class));
		assertEquals(HELP + "prefsnavigator", HelpContexts.contextFor(CardNavigatorViewPreferencePage.class));
	}

	public void testAnUnknownWindowHasNone() {
		assertNull(HelpContexts.contextFor(Object.class));
	}
}
