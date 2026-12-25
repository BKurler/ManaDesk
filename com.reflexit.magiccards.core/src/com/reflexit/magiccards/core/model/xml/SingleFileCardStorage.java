/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - isBoxed()/setBoxed() for the Proxier view (same
 *                         property-bag pattern as virtual/unsorted/readonly)
 *     Rémi Dutil (2026) - convertLegacyFoilTagsToFinish(): one-shot, run once
 *                         when a deck/collection's cards are loaded, not on
 *                         every MagicCardPhysical#getFinish() call
 *     Rémi Dutil (2026) - getDefaultFormat()/setDefaultFormat() - reuses the
 *                         "format" key DeckLegalityPage2 already wrote
 *                         directly via getProperty/setProperty, so existing
 *                         decks' remembered format survives unchanged
 *     Rémi Dutil (2026) - a For Trade collection tags its untagged cards when loaded (ForTradeRules)
 *     Rémi Dutil (2026) - getCollectionType()/setCollectionType() under the
 *                         "collectionType" key; the type also sets the
 *                         virtual flag, and an unset/inconsistent key falls
 *                         back to the type implied by that flag
 *     Rémi Dutil (2026) - stashHidden(): database cards kept out of the list but in the file
 *     Rémi Dutil (2026) - getName() is always the file name when the location
 *                         is known (the <name> saved in the file was often
 *                         empty)
 *     Rémi Dutil (2026) - removed commented-out code; debug output behind a trace flag
 *     Rémi Dutil (2026) - a setting changed before the list is loaded is no longer lost
 */

package com.reflexit.magiccards.core.model.xml;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Properties;

import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.MagicException;
import com.reflexit.magiccards.core.model.CollectionType;
import com.reflexit.magiccards.core.model.ForTradeRules;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.magiccards.core.model.storage.MemoryCardStorage;
import com.reflexit.magiccards.core.xml.CardCollectionStoreObject;
import com.reflexit.magiccards.core.xml.StringCache;

public class SingleFileCardStorage extends MemoryCardStorage<IMagicCard> implements IStorageInfo {
	/** Trace flag: saving and loading of a deck or collection file. */
	static boolean TRACE_STORAGE = false;

	private static final transient String VIRTUAL = "virtual";
	private static final transient String UNSORTED = "unsorted";
	private static final transient String READ_ONLY = "readonly";
	private static final transient String BOXED = "boxed";
	private static final transient String DIGITAL = "digital";
	private static final transient String FORMAT = "format";
	private static final transient String COLLECTION_TYPE_KEY = "collectionType";
	protected transient File file;
	protected Location location;
	protected String name;
	protected String comment;
	protected String type;
	protected Properties properties = new Properties();

	// Database cards kept out of the list (digital-only ones while the digital support is
	// off): never shown, but written back with the file. Keyed by card id so an update
	// replaces the old record instead of piling up.
	private transient java.util.Map<String, IMagicCard> hiddenCards;

	/** Keep {@code card} out of the list, but in the file. */
	public synchronized void stashHidden(IMagicCard card) {
		if (hiddenCards == null)
			hiddenCards = new java.util.LinkedHashMap<String, IMagicCard>();
		hiddenCards.put(String.valueOf(card.getCardId()), card);
	}

	/** How many cards are kept out of the list (see {@link #stashHidden}). */
	public synchronized int getHiddenCount() {
		return hiddenCards == null ? 0 : hiddenCards.size();
	}

	// --- Save suppression mechanism ---
	private int suppressCount = 0;

	public void beginSuppressSave() {

		suppressCount++;

		if (TRACE_STORAGE)
			MagicLogger.log("begin suppress save: " + suppressCount + " " + file);
	}

	public void endSuppressSave() {
		if (suppressCount > 0)
			suppressCount--;
		if (TRACE_STORAGE)
			MagicLogger.log("end suppress save: " + suppressCount + " " + file);
	}

	public boolean isSuppressSave() {
		return suppressCount > 0;
	}

	@Override
	public void autoSave() {
		if (TRACE_STORAGE)
			MagicLogger.log("auto save, suppressed=" + isSuppressSave() + " " + file);
		if (isSuppressSave())
			return;

		super.autoSave();
	}

	public SingleFileCardStorage() {
		super();
	}

	public SingleFileCardStorage(File file, Location location) {
		this(file, location, false);
	}

	public SingleFileCardStorage(File file, Location location, boolean initialize) {
		this.file = file;
		this.location = location;
		if (location != null) {
			this.name = location.getName();
		}
		if (TRACE_STORAGE)
			MagicLogger.log("Create sin store " + location + " 0x" + Integer.toHexString(System.identityHashCode(this)));
		if (initialize) {
			load();
		}
	}

	public File getFile() {
		return file;
	}

	@Override
	public String toString() {
		return location + " 0x" + Integer.toHexString(System.identityHashCode(this));
	}

	protected void updateLocations() {
		if (getLocation() == null)
			return;
		for (Object object : this) {
			if (object instanceof MagicCardPhysical) {
				MagicCardPhysical mp = (MagicCardPhysical) object;
				mp.setLocation(getLocation());
			}
		}
	}

	@Override
	public Location getLocation() {
		return location;
	}

	@Override
	public void setLocation(Location location) {
		if (this.location != null && !this.location.equals(location)) {
			doSetLocation(location);
			updateLocations();
			this.file = LocationResolver.getInstance().getFile(location);
			this.name = location.getName();
			autoSave();
		}
	}

	protected final void doSetLocation(Location location) {
		this.location = location;
	}

	@Override
	public boolean removeAll() {
		accessCheck();
		if (size() == 0)
			return false;
		clearCache();
		autoSave();
		return true;
	}

	@Override
	public boolean add(IMagicCard card) {
		accessCheck();
		return super.add(card);
	}

	@Override
	public boolean remove(IMagicCard card) {
		accessCheck();
		return super.remove(card);
	}

	protected void accessCheck() {
		if (isReadOnly())
			throw new MagicException("Read Only");
	}

	@Override
	public String getName() {
		return name;
	}

	@Override
	public boolean isVirtual() {
		return Boolean.valueOf(getProperty(VIRTUAL));
	}

	@Override
	public boolean isUnsorted() {
		return Boolean.valueOf(getProperty(UNSORTED));
	}

	@Override
	public boolean isBoxed() {
		return Boolean.valueOf(getProperty(BOXED));
	}

	@Override
	public boolean isDigital() {
		return Boolean.valueOf(getProperty(DIGITAL));
	}

	@Override
	public void setDigital(boolean value) {
		setProperty(DIGITAL, String.valueOf(value));
	}

	@Override
	public String getDefaultFormat() {
		return getProperty(FORMAT);
	}

	@Override
	public CollectionType getCollectionType() {
		if (DECK_TYPE.equals(getType()))
			return null;
		return CollectionType.resolve(getProperty(COLLECTION_TYPE_KEY), isVirtual());
	}

	@Override
	public void setCollectionType(CollectionType type) {
		if (type == null)
			throw new NullPointerException();
		accessCheck();
		setProperty(COLLECTION_TYPE_KEY, type.name());
		setVirtual(type.isVirtual());
	}

	public void setName(String name) {
		throw new UnsupportedOperationException();
	}

	protected final void doSetName(String name) {
		this.name = name;
	}

	@Override
	public String getComment() {
		return comment;
	}

	@Override
	public void setComment(String comment) {
		loadBeforeChange();
		accessCheck();
		doSetComment(comment);
		autoSave();
	}

	protected final void doSetComment(String comment) {
		this.comment = comment;
	}

	@Override
	public String getType() {
		return type;
	}

	@Override
	public void setType(String type) {
		loadBeforeChange();
		accessCheck();
		if (doSetType(type))
			autoSave();
	}

	protected final boolean doSetType(String type) {
		String x = StringCache.intern(type);
		if (this.type == x)
			return false;
		this.type = x;
		return true;
	}

	/**
	 * A change made to a list that is not loaded yet was neither saved nor kept: loading it afterwards replaced it
	 * with what the file holds. So load first, as adding a card does. No file yet: nothing to load.
	 */
	private void loadBeforeChange() {
		if (file != null && file.exists())
			load();
	}

	@Override
	public String getProperty(String key) {
		return properties.getProperty(key);
	}

	@Override
	public void setProperty(String key, String value) {
		loadBeforeChange();
		if (isReadOnly() && !key.equals(READ_ONLY))
			throw new MagicException("Read Only");

		Object old = properties.setProperty(key, value);
		if (old != null && old.equals(value))
			return;
		autoSave();
	}

	@Override
	public void setVirtual(boolean value) {
		accessCheck();
		setProperty(VIRTUAL, String.valueOf(value));
	}

	@Override
	public void setUnsorted(boolean value) {
		accessCheck();
		setProperty(UNSORTED, String.valueOf(value));
	}

	@Override
	public void setReadOnly(boolean value) {
		setProperty(READ_ONLY, String.valueOf(value));
	}

	@Override
	public void setBoxed(boolean value) {
		setProperty(BOXED, String.valueOf(value));
	}

	@Override
	public void setDefaultFormat(String format) {
		// setProperty() is backed by java.util.Properties, which throws on a
		// null value - route "clear it" through a removal instead, same
		// accessCheck()/autoSave() contract as setProperty() itself.
		if (format == null) {
			loadBeforeChange();
			accessCheck();
			if (properties.remove(FORMAT) != null)
				autoSave();
			return;
		}
		setProperty(FORMAT, format);
	}

	@Override
	protected synchronized void doSave() throws IOException {
		if (file == null || !file.exists()) {
			if (TRACE_STORAGE)
				MagicLogger.log("skip save, file does not exist: " + file);
			return;
		}

		if (TRACE_STORAGE)
			MagicLogger.log("saving to " + file);
		CardCollectionStoreObject obj = new CardCollectionStoreObject();
		obj.file = this.file;
		storeFields(obj);
		obj.save();
	}

	@Override
	protected synchronized void doLoad() {
		CardCollectionStoreObject obj = null;
		try {
			if (TRACE_STORAGE)
				MagicLogger.log("loading " + file);
			obj = CardCollectionStoreObject.initFromFile(this.file);
			loadFields(obj);
			updateLocations();
		} catch (MagicException e) {
			throw e;
		} catch (Exception e) {
			throw new MagicException(e);
		}
	}

	/**
	 * @param obj
	 */
	protected void loadFields(CardCollectionStoreObject obj) {
		if (obj.list != null)
			this.doSetList(obj.list);
		else
			this.doSetList(new ArrayList<IMagicCard>());
		if (getLocation() == null)
			this.location = Location.valueOf(obj.key);
		// the name is the file name (what the navigator shows); the copy saved
		// inside the file is only used when the location is unknown - it is
		// often empty, and stale after a rename outside the app
		if (getLocation() != null)
			this.name = getLocation().getName();
		else if (obj.name != null)
			this.name = obj.name;
		this.comment = obj.comment;
		this.properties = obj.properties;
		this.type = obj.type;
		convertLegacyFoilTagsToFinish();
		tagForTradeCollection();
	}

	/**
	 * Every card of a For Trade collection is for trade (see {@link ForTradeRules}): a collection of that type
	 * opened with an untagged card - created before the rule existed, or edited outside the application - gets the
	 * "fortrade" tag on it, in memory, each time it is loaded (saved with the next change).
	 */
	private void tagForTradeCollection() {
		if (ForTradeRules.isForTradeList(this))
			ForTradeRules.tagAll(getList());
	}

	/**
	 * One-shot Finish conversion, run once when this deck/collection's cards are
	 * loaded - never on every read (that's what {@link MagicCardPhysical#getFinish()}
	 * used to do, and reading the legacy free-text tag on every access was
	 * explicitly ruled out). A copy that doesn't have an explicit
	 * {@link MagicCardField#FINISH} yet, but does carry the legacy "foil"
	 * special tag, gets it set once, here; from then on it's a real, explicit
	 * value like any other, and this loop has nothing left to do for it. The
	 * special tag itself is left untouched either way.
	 */
	private void convertLegacyFoilTagsToFinish() {
		for (IMagicCard c : getList()) {
			if (!(c instanceof MagicCardPhysical))
				continue;
			MagicCardPhysical mcp = (MagicCardPhysical) c;
			if (mcp.getRawFinish() != null)
				continue;
			String special = mcp.getSpecial();
			if (special != null && special.toLowerCase(java.util.Locale.ENGLISH).contains("foil"))
				mcp.setFinish(com.reflexit.magiccards.core.model.CardFinish.FOIL);
		}
	}

	/**
	 * @param obj
	 */
	protected void storeFields(CardCollectionStoreObject obj) {
		obj.list = new ArrayList<IMagicCard>(this.getList());
		// hidden (digital-only) database cards are not in the list but must stay in the file
		if (hiddenCards != null)
			obj.list.addAll(hiddenCards.values());
		obj.key = getLocation().toString();
		obj.name = getName();
		obj.comment = getComment();
		obj.type = getType();
		obj.properties = properties;
	}

	@Override
	public boolean isReadOnly() {
		return Boolean.valueOf(getProperty(READ_ONLY));
	}
}