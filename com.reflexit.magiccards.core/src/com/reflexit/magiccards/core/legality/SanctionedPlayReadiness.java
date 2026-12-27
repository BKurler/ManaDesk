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
package com.reflexit.magiccards.core.legality;

import java.util.function.BooleanSupplier;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.OwnershipRules;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.magiccards.core.model.storage.MemoryCardStore;
import com.reflexit.magiccards.core.model.utils.CardStoreUtils;

/**
 * How ready a deck is for sanctioned play in a format. Legality comes first: a
 * deck that is not legal gets no further. A legal deck can then
 * climb, if you have it physically (an owned deck, or a boxed virtual deck):
 * no proxy in the main deck, then none in the sideboard either, then the extra
 * list holds everything the deck needs (proxies allowed there).
 */
public final class SanctionedPlayReadiness {
	public enum Level {
		NOT_LEGAL, LEGAL, MAIN_READY, MAIN_SIDE_READY, ALL_READY;

		/** The short form for the Card Navigator: a check or cross for legality, a star per step reached. */
		public String symbol(Format format) {
			if (this == NOT_LEGAL)
				return format.name() + " \u2717";
			String tag = format.name() + " \u2713";
			for (int i = LEGAL.ordinal(); i < ordinal(); i++)
				tag += i == LEGAL.ordinal() ? " \u2605" : "\u2605";
			return tag;
		}

		/** "Main Ready", ..., or {@code null} below the first readiness step. */
		public String readinessText() {
			switch (this) {
			case MAIN_READY:
				return "Main Ready";
			case MAIN_SIDE_READY:
				return "Main and Side Ready";
			case ALL_READY:
				return "Main, Side and Extra Ready";
			default:
				return null;
			}
		}
	}

	private SanctionedPlayReadiness() {
	}

	/**
	 * @param deckLoc any list of the deck (main, sideboard or extra)
	 * @param format  the format to check against
	 * @return the level reached, or {@code null} when there is no format or the list
	 *         is not a deck
	 */
	public static Level of(Location deckLoc, Format format) {
		if (deckLoc == null || format == null)
			return null;
		DataManager dm = DataManager.getInstance();
		Location mainLoc = deckLoc.toMainDeck();
		ICardStore<IMagicCard> main = dm.getCardStore(mainLoc);
		IStorageInfo info = main == null ? null : OwnershipRules.getStorageInfo(main);
		if (info == null || !IStorageInfo.DECK_TYPE.equals(info.getType()))
			return null;
		ICardStore<IMagicCard> side = dm.getCardStore(mainLoc.toSideboard());

		// the same check as the Legality tab: main deck and sideboard together
		MemoryCardStore<IMagicCard> all = new MemoryCardStore<>();
		all.addAll(main.getCards());
		if (side != null)
			all.addAll(side.getCards());
		all.setLocation(mainLoc);
		boolean legal = format.validateLegality(all, new CardStoreUtils.CardStats(main)) == null;

		boolean physical = !info.isVirtual() || info.isBoxed();
		return level(legal, physical, main, side, () -> DeckAccessoriesPopulator.isComplete(mainLoc));
	}

	/**
	 * The rule itself, without the stores.
	 *
	 * @param legal         the whole deck is legal in the format
	 * @param physical      the deck is owned, or virtual and boxed
	 * @param side          the sideboard, or {@code null}
	 * @param extraComplete asked only when main deck and sideboard are ready
	 */
	static Level level(boolean legal, boolean physical, Iterable<? extends IMagicCard> main,
			Iterable<? extends IMagicCard> side, BooleanSupplier extraComplete) {
		if (!legal)
			return Level.NOT_LEGAL;
		if (!physical || hasProxy(main))
			return Level.LEGAL;
		if (hasProxy(side))
			return Level.MAIN_READY;
		return extraComplete.getAsBoolean() ? Level.ALL_READY : Level.MAIN_SIDE_READY;
	}

	private static boolean hasProxy(Iterable<? extends IMagicCard> cards) {
		if (cards == null)
			return false;
		for (IMagicCard c : cards) {
			if (c instanceof MagicCardPhysical && ((MagicCardPhysical) c).isProxy()
					&& ((MagicCardPhysical) c).getCount() > 0)
				return true;
		}
		return false;
	}
}
