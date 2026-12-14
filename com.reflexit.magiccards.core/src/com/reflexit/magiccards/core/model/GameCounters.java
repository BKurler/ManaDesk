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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.reflexit.magiccards.core.sync.AccessoryExtractor;

/**
 * The counters a card's own rules text talks about (time for a suspend card, loyalty for a planeswalker...): what the
 * Draw tab offers to put on a card in play.
 */
public final class GameCounters {
	private GameCounters() {
	}

	/** @return the counter names the rules text and type line of the card call for (lower case, in text order) */
	public static List<String> fromText(String oracleText, String typeLine) {
		Set<String> codes = new LinkedHashSet<>();
		AccessoryExtractor.fromText(codes, oracleText == null ? "" : oracleText.toLowerCase(Locale.ROOT),
				typeLine == null ? "" : typeLine.toLowerCase(Locale.ROOT));
		List<String> out = new ArrayList<>();
		for (String code : codes)
			if (code.startsWith("c") && code.length() > 1 && !PlayerMarkers.isNumeric(code.substring(1)))
				out.add(code.substring(1)); // (energy, experience and poison are the player's)
		return out;
	}

	/** @return the counters of the card itself, which the menu lists first */
	public static List<String> suggested(IMagicCard card) {
		if (card == null)
			return Collections.emptyList();
		return fromText(card.getOracleText(), card.getType());
	}

	/** The one counter an exiled card can have: time, for suspend. */
	public static final String EXILE_COUNTER = "time";

	/** Whether this kind of counter can be put on a card of this zone: any on the battlefield, only time in the exile. */
	public static boolean allows(MagicCardGame.Zone zone, String kind) {
		if (zone == MagicCardGame.Zone.BATTLEFIELD)
			return true;
		return zone == MagicCardGame.Zone.EXILE && EXILE_COUNTER.equals(kind);
	}

	/** Counters can sit on a card that is in play, or exiled (suspend). */
	public static boolean canHold(MagicCardGame.Zone zone) {
		return zone == MagicCardGame.Zone.BATTLEFIELD || zone == MagicCardGame.Zone.EXILE;
	}
}
