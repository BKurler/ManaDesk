/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - isOwnedDeck(): a non-virtual deck (cards you own).
 *     Rémi Dutil (2026) - isBoxed(): "physically boxed up" marker for the
 *                         Proxier view (manual, no automatic behavior)
 *     Rémi Dutil (2026) - getDefaultFormat(): a deck's own default legality
 *                         format, used by the Legality tab - see
 *                         IStorageInfo#getDefaultFormat()
 *     Rémi Dutil (2026) - isDigital() / persistDigital(): a digital deck / collection
 *     Rémi Dutil (2026) - getCollectionType() / persistInitialSettings(type):
 *                         a collection's type (Standard / For Trade / Wishlist/To Print)
 *     Rémi Dutil (2026) - a sideboard / extra list uses the main deck's default format (effectiveDefaultFormat)
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - isOwnedDeck() comment: the Proxier and the Buyer list owned decks
 */

package com.reflexit.magiccards.core.model.nav;

import java.io.File;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicException;
import com.reflexit.magiccards.core.model.CollectionType;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.OwnershipRules;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.core.model.storage.IStorage;
import com.reflexit.magiccards.core.model.storage.IStorageContainer;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;

public class CardCollection extends CardElement {
	transient private ICardStore<IMagicCard> store;
	transient protected Boolean deck;
	transient protected Boolean virtual;
	transient protected Boolean unsorted;
	transient protected boolean opening = false;

	public CardCollection(String filename, CardOrganizer parent) {
		this(filename, parent, null, null, null);
	}

	public CardCollection(String filename, CardOrganizer parent, Boolean deck, Boolean virtual, Boolean unsorted) {
		super(filename, parent, false);
		this.deck = deck;
		this.virtual = virtual;
		this.unsorted = unsorted;
		setParentInit(parent);
		createFile();
		parent.fireCreationEvent(this);
	}

	/**
	 * Persist the type / virtual / unsorted flags chosen when a brand-new
	 * deck/collection is created (the file starts empty, and {@link #associate}
	 * only ever syncs storage -&gt; transient, so without this the settings are
	 * lost and the user has to reopen the element and set them again).
	 * Call this once, right after the constructor.
	 */
	public void persistInitialSettings(boolean deck, boolean virtual, boolean unsorted) {
		try {
			IStorageInfo info = getStorageInfo();
			if (info == null)
				return;
			// "unsorted" (a manual card order) is a collection-only notion
			boolean unsortedEff = deck ? false : unsorted;
			info.setType(deck ? IStorageInfo.DECK_TYPE : IStorageInfo.COLLECTION_TYPE);
			info.setVirtual(virtual);
			info.setUnsorted(unsortedEff);
			this.deck = deck;
			this.virtual = virtual;
			this.unsorted = unsortedEff;
		} catch (RuntimeException e) {
			// non-fatal - the user can still fix it via Edit Properties
		}
	}

	/**
	 * {@link #persistInitialSettings(boolean, boolean, boolean)} for a new
	 * collection of the given type - its virtual flag follows the type.
	 */
	public void persistInitialSettings(CollectionType type, boolean unsorted) {
		// only a Standard / For Trade collection can be unsorted
		persistInitialSettings(false, type.isVirtual(), unsorted && !type.isVirtual());
		try {
			IStorageInfo info = getStorageInfo();
			if (info != null)
				info.setCollectionType(type);
		} catch (RuntimeException e) {
			// non-fatal - the user can still fix it via Edit Properties
		}
	}

	private void createFile() {
		File file = getFile();
		try {
			if (!file.exists()) {
				file.createNewFile();
			}
		} catch (Exception e) {
			throw new MagicException("Cannot create: " + file, e);
		}
	}

	@Override
	public CardElement newElement(String name, CardOrganizer parent) {
		return new CardCollection(name + ".xml", parent, null, null, null);
	}

	public ICardStore<IMagicCard> getStore() {
		if (store == null) {
			open();
		}
		return this.store;
	}

	public IStorageInfo getStorageInfo() {
		try {
			if (getStore() == null)
				return null;
		} catch (MagicException e) {
			return null;
		}
		IStorage<?> storage = ((IStorageContainer<?>) getStore()).getStorage();
		if (storage instanceof IStorageInfo) {
			return (IStorageInfo) storage;
		}
		return null;
	}

	@Override
	public String getName() {
		return super.getName();
	}

	public synchronized void open() {
		if (opening)
			return;
		opening = true;
		try {
			IFilteredCardStore<IMagicCard> fi = DataManager.getCardHandler()
					.getCardCollectionFilteredStore(getId());
			associate(fi.getCardStore());
		} finally {
			opening = false;
		}
	}

	/**
	 * Associate this collection with a card store.
	 * IMPORTANT: This method must NOT write transient values into storage.
	 * It must only synchronize storage => transient.
	 */
	public synchronized void associate(ICardStore<IMagicCard> store) {
		if (store == null)
			return;

		this.store = store;

		IStorageInfo info = getStorageInfo();
		if (info != null) {
			// Synchronize transient fields from storage (never the opposite)
			this.deck = IStorageInfo.DECK_TYPE.equals(info.getType());
			this.virtual = info.isVirtual();
			this.unsorted = info.isUnsorted();
		}
	}

	public boolean isDeck() {
		IStorageInfo info = getStorageInfo();
		if (info != null) {
			return IStorageInfo.DECK_TYPE.equals(info.getType());
		}
		return deck != null ? deck : false;
	}

	public void close() {
		this.store = null;
	}

	public String getId() {
		return getPath().getId();
	}

	public boolean isVirtual() {
		IStorageInfo info = getStorageInfo();
		if (info != null) {
			return info.isVirtual();
		}
		return virtual != null ? virtual : true;
	}

	/** This collection's type (Standard / For Trade / Wishlist/To Print), or {@code null}
	 *  for a deck - see {@link IStorageInfo#getCollectionType()}. */
	public CollectionType getCollectionType() {
		if (isDeck())
			return null;
		IStorageInfo info = getStorageInfo();
		if (info != null)
			return info.getCollectionType();
		return CollectionType.resolve(null, isVirtual());
	}

	public boolean isUnsorted() {
		IStorageInfo info = getStorageInfo();
		if (info != null) {
			return info.isUnsorted();
		}
		return unsorted != null ? unsorted : true;
	}

	public boolean isReadOnly() {
		IStorageInfo info = getStorageInfo();
		return info != null && info.isReadOnly();
	}

	/** True for a digital deck / collection (MTGO / Arena cards only) - see
	 *  {@link com.reflexit.magiccards.core.model.DigitalRules}. */
	public boolean isDigital() {
		IStorageInfo info = getStorageInfo();
		return info != null && info.isDigital();
	}

	/** Makes this a digital (or paper) deck / collection; no check of the cards it holds. */
	public void persistDigital(boolean digital) {
		try {
			IStorageInfo info = getStorageInfo();
			if (info != null && info.isDigital() != digital)
				info.setDigital(digital);
		} catch (RuntimeException e) {
			// non-fatal - the user can still fix it via Edit Properties
		}
	}

	/**
	 * Whether the user has manually marked this deck "physically boxed up".
	 * Purely informational - setting it does not touch owned/virtual mode,
	 * materialize, or reserve/allocate anything by itself.
	 */
	public boolean isBoxed() {
		IStorageInfo info = getStorageInfo();
		return info != null && info.isBoxed();
	}

	/**
	 * True for a deck that is not virtual: it holds cards you own (moved in from
	 * a collection), so those copies are spoken for - the Proxier and the Buyer
	 * treat its cards like a boxed deck's.
	 */
	public boolean isOwnedDeck() {
		return isDeck() && !isVirtual();
	}

	/** This deck's default legality format ("Standard", "Modern", ...), or
	 *  {@code null} if never set. Not applicable to collections - always
	 *  {@code null} for one, same as an unset deck. */
	public String getDefaultFormat() {
		return effectiveDefaultFormat(getLocation(), getStorageInfo());
	}

	/**
	 * The default format of the list at {@code loc}, whose own storage info is {@code own}: a deck's sideboard and
	 * extra list have none of their own, they use the main deck's - the format is edited on the main deck only.
	 * Falls back to {@code own} when the main deck cannot be found.
	 */
	public static String effectiveDefaultFormat(Location loc, IStorageInfo own) {
		if (loc != null && (loc.isSideboard() || loc.isExtra())) {
			try {
				ICardStore<IMagicCard> main = DataManager.getInstance().getCardStore(loc.toMainDeck());
				IStorageInfo mainInfo = main == null ? null : OwnershipRules.getStorageInfo(main);
				if (mainInfo != null)
					return mainInfo.getDefaultFormat();
			} catch (RuntimeException e) {
				// no main deck to ask: use the list's own
			}
		}
		return own == null ? null : own.getDefaultFormat();
	}

}
