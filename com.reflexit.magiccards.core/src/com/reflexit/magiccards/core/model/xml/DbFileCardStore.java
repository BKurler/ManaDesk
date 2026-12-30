/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *    Rémi Dutil (2026) - digital-only cards kept out of the list (but in the file) while the digital support is off
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed generics and removed unused code to fix compilation warnings
 *     Rémi Dutil (2026) - commented-out debug output turned into a trace behind a flag
 *     Rémi Dutil (2026) - iterator() / size() leave the other faces of a card out
 *******************************************************************************/
package com.reflexit.magiccards.core.model.xml;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.NoSuchElementException;

import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.MagicException;
import com.reflexit.magiccards.core.model.CardFaces;
import com.reflexit.magiccards.core.model.DigitalSupport;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.abs.ICardModifiable;
import com.reflexit.magiccards.core.model.storage.AbstractCardStoreWithStorage;
import com.reflexit.magiccards.core.model.xml.DbMultiFileCardStore.GlobalDbHandler;

/**
 * Single File store with card count and caching
 *
 * @author Alena
 *
 */
public class DbFileCardStore extends AbstractCardStoreWithStorage<IMagicCard> {
	/** Trace flag: look-ups by card id. */
	static boolean TRACE_GET_CARDS = false;

	private GlobalDbHandler handler;

	/**
	 * @param file
	 */
	public DbFileCardStore(File file, Location location, GlobalDbHandler handler) {
		this(file, location, handler, false);
	}

	public DbFileCardStore(File file, Location location, GlobalDbHandler handler, boolean initialize) {
		super(new SingleFileCardStorage(file, location, initialize), false);
		this.handler = handler;
		if (initialize) {
			initialize();
		}
	}

	@Override
	public IMagicCard doAddCard(IMagicCard card) {
		// this would be called when new cards are added or loading from resources
		return storeCard(card);
	}

	@Override
	protected void doInitialize() throws MagicException {
		super.doInitialize();
		setAutoCommit(false);
		try {
			for (Iterator<?> iterator = ((SingleFileCardStorage) storage).getList().iterator(); iterator
					.hasNext();) {
				IMagicCard card = (IMagicCard) iterator.next();
				if (DigitalSupport.isHidden(card)) {
					// digital-only while the digital support is off: out of the list, still in the file
					((SingleFileCardStorage) storage).stashHidden(card);
					iterator.remove();
				} else if (handler.hashAndResolve(card)) {
					iterator.remove();
				}
			}
		} finally {
			setAutoCommit(true);
		}
	}

	@Override
	public boolean doRemoveCard(IMagicCard card) {
		handler.remove(card);
		return getStorage().remove(card);
	}

	/** The cards of the set: the other faces of a card are only reached by their id ({@link #getCard}). */
	@Override
	public Iterator<IMagicCard> iterator() {
		Iterator<IMagicCard> all = super.iterator();
		return new Iterator<IMagicCard>() {
			private IMagicCard next;

			@Override
			public boolean hasNext() {
				while (next == null && all.hasNext()) {
					IMagicCard card = all.next();
					if (!CardFaces.isBackFace(card))
						next = card;
				}
				return next != null;
			}

			@Override
			public IMagicCard next() {
				if (!hasNext())
					throw new NoSuchElementException();
				IMagicCard res = next;
				next = null;
				return res;
			}
		};
	}

	@Override
	public int size() {
		int count = 0;
		for (Iterator<IMagicCard> it = iterator(); it.hasNext(); it.next())
			count++;
		return count;
	}

	@Override
	public IMagicCard getCard(String id) {
		return handler.get(id);
	}

	@Override
	public Collection<IMagicCard> getCards(String id) {
		if (TRACE_GET_CARDS)
			MagicLogger.log("getCards " + id);
		IMagicCard card = getCard(id);
		if (card == null)
			return Collections.emptyList();
		ArrayList<IMagicCard> arr = new ArrayList<>(1);
		arr.add(card);
		return arr;
	}

	/**
	 * @param card
	 * @param toAdd
	 * @param toRemove
	 * @param b
	 */
	private IMagicCard storeCard(IMagicCard card) {
		String id = card.getCardId();
		if (id == null) {
			// create syntetic id
			// Local db bitset
			// [t2][s15][l4][v1][i10]
			String nid = ((MagicCard) card).syntesizeId();
			((ICardModifiable) card).set(MagicCardField.ID, nid);
		}
		if (DigitalSupport.isHidden(card)) {
			// an updated digital-only card while the digital support is off: only kept in the file
			((SingleFileCardStorage) storage).stashHidden(card);
			storage.autoSave();
			return card;
		}
		if (handler.hashAndResolve(card) == false) {
			storage.add(card);
		} else {
			storage.autoSave();
		}
		return card;
	}
}
