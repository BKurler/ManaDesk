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
package com.reflexit.magiccards.ui.tests;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.runtime.Platform;
import org.osgi.framework.Bundle;

import junit.framework.TestCase;

/**
 * The "Select a workspace" dialog opens before the workspace is set. Any use of
 * a UI or core class there loads that plug-in, which fixes the workspace to its
 * default: choosing one then fails with "Workspace Cannot Be Created". Starting
 * from Eclipse or from a test passes a workspace, so the dialog never opens and
 * nothing else notices. This reads the compiled classes of the dialog, without
 * loading them, and follows every class of the rcp plug-in they refer to.
 */
public class WorkspaceChooserDependenciesTest extends TestCase {
	private static final String RCP_BUNDLE = "com.reflexit.magiccards_rcp";
	private static final String RCP = "com/reflexit/magiccards_rcp/";
	private static final Pattern RCP_CLASS = Pattern.compile(RCP + "[\\w$/]+");
	/** ManaDesk's other plug-ins (core, UI...): the rcp one is magiccards_rcp. */
	private static final Pattern OTHER_PLUGIN_CLASS = Pattern.compile("com/reflexit/magiccards/[\\w$/]+");

	public void testTheDialogUsesNoOtherManaDeskPlugin() throws IOException {
		Set<String> visited = new HashSet<>();
		Set<String> found = otherPluginReferences(RCP + "ChooseWorkspaceDialog", visited);
		assertTrue("the classes of the dialog were not followed: " + visited,
				visited.contains(RCP + "ChooseWorkspaceData"));
		assertEquals("loaded before the workspace is set", "[]", found.toString());
	}

	/** The check above must be able to fail: the application does use the UI plug-in. */
	public void testReferencesToOtherPluginsAreSeen() throws IOException {
		Set<String> found = otherPluginReferences(RCP + "MAApplication", new HashSet<>());
		assertTrue(found.toString(), found.toString().contains("com/reflexit/magiccards/ui/"));
	}

	/**
	 * The classes of other ManaDesk plug-ins referred to by {@code start} or by an
	 * rcp class it refers to, each as "referring class -&gt; referred class".
	 */
	private static Set<String> otherPluginReferences(String start, Set<String> visited) throws IOException {
		Bundle bundle = Platform.getBundle(RCP_BUNDLE);
		assertNotNull(RCP_BUNDLE + " is not part of the test run", bundle);
		Set<String> found = new TreeSet<>();
		Deque<String> todo = new ArrayDeque<>();
		todo.add(start);
		while (!todo.isEmpty()) {
			String name = todo.remove();
			if (!visited.add(name))
				continue;
			String code = read(bundle, name);
			if (code == null)
				continue; // a package or resource name, not a class
			for (Matcher m = OTHER_PLUGIN_CLASS.matcher(code); m.find();)
				found.add(name.substring(RCP.length()) + " -> " + m.group());
			for (Matcher m = RCP_CLASS.matcher(code); m.find();)
				todo.add(m.group());
		}
		assertTrue(start + " was not found", visited.contains(start) && read(bundle, start) != null);
		return found;
	}

	/** The class file as one byte per character: class names are plain ASCII in it. */
	private static String read(Bundle bundle, String className) throws IOException {
		// getResource() does not activate the plug-in, unlike loadClass()
		URL url = bundle.getResource(className + ".class");
		if (url == null)
			return null;
		try (InputStream in = url.openStream()) {
			return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
		}
	}
}
