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
package com.manadesk.mcp;

import java.util.ArrayList;
import java.util.List;

import org.json.simple.JSONArray;

import com.reflexit.magiccards.core.model.nav.CardElement;
import com.reflexit.magiccards.core.model.nav.CardOrganizer;
import com.reflexit.magiccards.core.model.nav.CollectionsContainer;

/** The folders of the Card Navigator, written as ManaDesk's tools write them: {@code Modern\\Budget}. */
final class Folders {
	static final char SEPARATOR = '\\';

	private Folders() {
	}

	/** The names along a folder path, written with {@code \\} or {@code /}; none for the top. */
	static List<String> split(Object path) {
		List<String> res = new ArrayList<>();
		if (path == null)
			return res;
		for (String part : path.toString().split("[\\\\/]")) {
			String name = part.trim();
			if (!name.isEmpty())
				res.add(name);
		}
		return res;
	}

	/** Why a folder of that path cannot be made, or {@code null}. */
	static String problem(List<String> names) {
		for (String name : names) {
			String problem = CreateListTool.nameProblem(name);
			if (problem != null)
				return "folder " + name + ": " + problem;
		}
		return null;
	}

	/** Whether a list in {@code folder} is in {@code wanted} or below it; every list is when none is wanted. */
	static boolean isIn(String folder, Object wanted) {
		List<String> asked = split(wanted);
		List<String> has = split(folder);
		if (asked.size() > has.size())
			return false;
		for (int i = 0; i < asked.size(); i++) {
			if (!asked.get(i).equalsIgnoreCase(has.get(i)))
				return false;
		}
		return true;
	}

	/** Every folder below {@code root}, empty ones too. */
	@SuppressWarnings("unchecked")
	static JSONArray all(CardOrganizer root, Object wanted) {
		JSONArray res = new JSONArray();
		List<String> paths = new ArrayList<>();
		collect(root, "", paths);
		for (String path : paths) {
			if (isIn(path, wanted))
				res.add(path);
		}
		return res;
	}

	private static void collect(CardOrganizer folder, String path, List<String> res) {
		for (CardElement child : new ArrayList<>(folder.getChildren())) {
			if (child instanceof CardOrganizer) {
				String below = path.isEmpty() ? child.getName() : path + SEPARATOR + child.getName();
				res.add(below);
				collect((CardOrganizer) child, below, res);
			}
		}
	}

	/** The folder of that name directly inside {@code parent}, in any case, or {@code null}. */
	static CollectionsContainer child(CollectionsContainer parent, String name) {
		for (CardElement child : parent.getChildren()) {
			if (child instanceof CollectionsContainer && child.getName().equalsIgnoreCase(name))
				return (CollectionsContainer) child;
		}
		return null;
	}
}
