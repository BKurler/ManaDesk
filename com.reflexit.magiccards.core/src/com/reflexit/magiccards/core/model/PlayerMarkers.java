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
package com.reflexit.magiccards.core.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * What the player has in front of them in a game (Draw tab), as opposed to what a card has: the monarch, the initiative,
 * the ring, day / night, the city's blessing (they are had or not) and energy, experience and poison (a number).
 */
public final class PlayerMarkers {
	/** The markers that are a number; the others are had or not. */
	public static final List<String> NUMERIC = Collections.unmodifiableList(Arrays.asList("energy", "experience",
			"poison"));

	private PlayerMarkers() {
	}

	public static boolean isNumeric(String kind) {
		return NUMERIC.contains(kind);
	}

	/** @return the readable name of a marker: "Monarch", "City's Blessing", "Day/Night"... */
	public static String label(String kind) {
		if (kind == null || kind.isEmpty())
			return "";
		switch (kind) {
		case "daynight":
			return "Day/Night";
		case "citysblessing":
			return "City's Blessing";
		default:
			return Character.toUpperCase(kind.charAt(0)) + kind.substring(1).toLowerCase(Locale.ROOT);
		}
	}

	/** @return the text of the badge of a marker: its name, and its number when it is one ("Energy \u00d73") */
	public static String badgeText(String kind, int count) {
		return isNumeric(kind) ? label(kind) + " \u00d7" + count : label(kind);
	}

	/**
	 * @param needKey
	 *            the key of a player marker of {@link DeckAccessories} ("mmonarch", "cenergy")
	 * @return the kind of marker ("monarch", "energy"), or null
	 */
	public static String kindOf(String needKey) {
		if (needKey == null || needKey.length() < 2 || (needKey.charAt(0) != 'm' && needKey.charAt(0) != 'c'))
			return null;
		return needKey.substring(1);
	}
}
