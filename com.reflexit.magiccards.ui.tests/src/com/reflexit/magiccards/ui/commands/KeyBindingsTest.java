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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExtensionRegistry;
import org.eclipse.core.runtime.Platform;
import org.junit.Test;

/**
 * The key bindings ManaDesk's own plug-in.xml declares: the Ctrl+Shift "transfer" keys (M move, C copy,
 * S split and move, P split pile), the reset-filter key, and that the removed "Move to Active Collection"
 * chords (Ctrl+T 1-4, A, /) are really gone. Reads the extension registry, so it needs the OSGi runtime
 * (JUnit Plug-in Test, AllUiTests.launch) but not a running workbench.
 */
public class KeyBindingsTest {
	private static final String UI = "com.reflexit.magiccards.ui";
	private static final String P = UI + ".commands.";
	private static final String CTX = UI + ".context";

	private static IConfigurationElement[] elements(String point) {
		IExtensionRegistry reg = Platform.getExtensionRegistry();
		assertNotNull("extension registry", reg);
		return reg.getConfigurationElementsFor(point);
	}

	/** sequence -> command id, for the bindings this plug-in contributes in the given context. */
	private static Map<String, String> ownBindings(String contextId) {
		Map<String, String> res = new HashMap<String, String>();
		for (IConfigurationElement e : elements("org.eclipse.ui.bindings")) {
			if (!"key".equals(e.getName()) || !UI.equals(e.getContributor().getName()))
				continue;
			if (contextId.equals(e.getAttribute("contextId")))
				res.put(e.getAttribute("sequence"), e.getAttribute("commandId"));
		}
		return res;
	}

	private static Set<String> commandIds() {
		Set<String> ids = new HashSet<String>();
		for (IConfigurationElement e : elements("org.eclipse.ui.commands")) {
			if ("command".equals(e.getName()))
				ids.add(e.getAttribute("id"));
		}
		return ids;
	}

	@Test
	public void testTransferKeys() {
		Map<String, String> b = ownBindings(CTX);
		assertEquals(P + "moveTo", b.get("CTRL+SHIFT+M"));
		assertEquals(P + "copyTo", b.get("CTRL+SHIFT+C"));
		assertEquals(P + "splitMoveTo", b.get("CTRL+SHIFT+S"));
		assertEquals(P + "split", b.get("CTRL+SHIFT+P"));
	}

	@Test
	public void testResetFilterKey() {
		assertEquals(P + "resetFilter", ownBindings("org.eclipse.ui.contexts.window").get("CTRL+SHIFT+6"));
	}

	/** Shift+Delete is its own command (Delete Without Confirmation), not a second binding of Delete. */
	@Test
	public void testShiftDeleteIsItsOwnCommand() {
		assertEquals(P + "deleteNoConfirm", ownBindings("org.eclipse.ui.contexts.window").get("SHIFT+DEL"));
	}

	/** Show Filter has no parameter: the Keys page would list one "Show Filter (view)" entry per view. */
	@Test
	public void testShowFilterHasNoParameter() {
		for (IConfigurationElement e : elements("org.eclipse.ui.commands")) {
			if ("command".equals(e.getName()) && (P + "filterCommand").equals(e.getAttribute("id")))
				assertEquals(0, e.getChildren("commandParameter").length);
		}
	}

	@Test
	public void testOldMoveToActiveCollectionChordsAreGone() {
		Map<String, String> b = ownBindings(CTX);
		for (String seq : new String[] { "CTRL+T M", "CTRL+T C", "CTRL+T S", "CTRL+T P", "CTRL+T 1", "CTRL+T 2", "CTRL+T 3", "CTRL+T 4", "CTRL+T A", "CTRL+T /" })
			assertFalse(seq + " must be gone", b.containsKey(seq));
		assertFalse("command removed", commandIds().contains(P + "moveToDeck"));
	}

	@Test
	public void testTransferCommandsAreDefined() {
		Set<String> ids = commandIds();
		for (String c : new String[] { "moveTo", "copyTo", "splitMoveTo", "split", "resetFilter", "deleteNoConfirm" })
			assertTrue(c + " defined", ids.contains(P + c));
	}

	/** Every binding of this plug-in points at a defined command and no key is declared twice in a context. */
	@Test
	public void testBindingsAreConsistent() {
		Set<String> ids = commandIds();
		// stock commands the plug-in binds additionally (declared by org.eclipse.ui)
		ids.add("org.eclipse.ui.edit.delete");
		Set<String> seen = new HashSet<String>();
		for (IConfigurationElement e : elements("org.eclipse.ui.bindings")) {
			if (!"key".equals(e.getName()) || !UI.equals(e.getContributor().getName()))
				continue;
			String cmd = e.getAttribute("commandId");
			assertTrue("undefined command " + cmd, ids.contains(cmd));
			String key = e.getAttribute("contextId") + "|" + e.getAttribute("sequence");
			assertTrue("duplicate binding " + key, seen.add(key));
		}
	}
}
