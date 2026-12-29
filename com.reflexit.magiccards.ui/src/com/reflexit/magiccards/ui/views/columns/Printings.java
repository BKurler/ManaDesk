/*
 * Contributors:
 *     Rémi Dutil (2026) - shared helper for the Set / Num column editors
 *     Rémi Dutil (2026) - a copy in a digital / paper list only offers the printings fit for it
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - the printings of a card leave out the tokens of its name
 */
package com.reflexit.magiccards.ui.views.columns;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.CollectorNumber;
import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator;
import com.reflexit.magiccards.core.model.IMagicCard;

/** Every database printing of a card name that lives in a given set, ordered by collector number. */
final class Printings {

	static final Comparator<IMagicCard> BY_NUMBER = (a, b) -> CollectorNumber.compare(a.getCollectorId(),
			b.getCollectorId());

	private Printings() {
	}

	/** The printings of {@code card} in {@code set}: a token's for a token, never for a card. */
	static List<IMagicCard> inSet(IMagicCard card, String set, com.reflexit.magiccards.core.model.Location list) {
		String name = card.getName();
		List<IMagicCard> out = new ArrayList<>();
		if (name == null || set == null || set.isEmpty())
			return out;
		for (IMagicCard base : DataManager.getInstance().getMagicDBStore().getCandidates(name)) {
			if (set.equals(base.getSet()) && DeckAccessoriesPopulator.isSameCard(card, base))
				out.add(base);
		}
		out.sort(BY_NUMBER);
		return out;
	}
}
