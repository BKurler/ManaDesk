/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *     Rémi Dutil (2026) - clarified the mergeOnAdd comment
 *******************************************************************************/

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 */

package com.reflexit.magiccards.core.model.storage;

import java.util.Collection;
import java.util.List;

import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardCountable;


public class MemoryCardStore<T extends ICard> extends AbstractCardStoreWithStorage<T> implements ICardCountable {
	private boolean virtual = true;
	private boolean unsorted = false;

	/**
	 * creates empty card store
	 */
	public MemoryCardStore() {
		super(new MemoryCardStorage<>(), false);
	}

	@Override
	public T getCard(String id) {
		return null;
	}

	public T get(int index) {
		return ((MemoryCardStorage<T>) getStorage()).getList().get(index);
	}

	public List<T> getList() {
		return ((MemoryCardStorage<T>) getStorage()).getList();
	}

	@Override
	public Collection<T> getCards(String id) {
		throw new UnsupportedOperationException();
	}

	@Override
	public int getCount() {
		int count = 0;
		boolean countable = false;
		for (T card : getStorage()) {
			if (card instanceof ICardCountable) {
				count += ((ICardCountable) card).getCount();
				countable = true;
			}
		}
		if (countable)
			return count;
		return size();
	}

	public void clear() {
		getList().clear();
	}

	@Override
	public String toString() {
		return getStorage().toString();
	}

	@Override
	public boolean isVirtual() {
		return virtual;
	}

	@Override
	public void setVirtual(boolean value) {
		this.virtual = value;
	}

	@Override
	public boolean isUnsorted() {
		return unsorted;
	}

	@Override
	public void setUnsorted(boolean value) {
		this.unsorted = value;
		this.mergeOnAdd = !value; // an unsorted store does not merge on add
	}

}