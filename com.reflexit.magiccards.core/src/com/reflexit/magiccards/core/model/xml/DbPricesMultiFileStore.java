

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - getDbPriceEtched/setDbPriceEtched (3rd price bucket,
 *                         alongside normal/foil)
 *     Rémi Dutil (2026) - only the two Scryfall-fed sources (PriceSources:
 *                         TCGplayer USD, Cardmarket EUR) are registered - the
 *                         dead web-scraping providers are gone; getSource()
 *                         reads a given source whatever is selected; an
 *                         unknown provider name falls back to TCGplayer.
 *     Rémi Dutil (2026) - commented-out debug output turned into a trace behind a flag
 */

package com.reflexit.magiccards.core.model.xml;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Set;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;
import com.reflexit.magiccards.core.model.storage.IDbPriceStore;
import com.reflexit.magiccards.core.seller.CustomPriceProvider;
import com.reflexit.magiccards.core.seller.IPriceProvider;
import com.reflexit.magiccards.core.seller.IPriceProviderStore;
import com.reflexit.magiccards.core.seller.PriceSources;
import com.reflexit.magiccards.core.sync.CurrencyConvertor;
import com.reflexit.magiccards.core.xml.PriceProviderStoreObject;

public class DbPricesMultiFileStore implements IDbPriceStore {
	/** Trace flag: the price provider being selected. */
	static boolean TRACE_PROVIDER = false;

	static private DbPricesMultiFileStore instance;
	private IPriceProvider current = null;
	private Set<IPriceProvider> providers = new LinkedHashSet<>();
	private boolean initialized;

	private void loadPrices(File pricesFile) {
		MagicLogger.traceStart("loadPrices");
		try {
			PriceProviderStoreObject store = PriceProviderStoreObject.initFromFile(pricesFile);
			String name = store.name;
			if (name == null || name.isEmpty())
				name = pricesFile.getName().replace(".xml", "");
			IPriceProvider provider = findProvider(name);
			if (provider == null) {
				provider = new CustomPriceProvider(name);
				add(provider);
			}
			if (store.properties != null)
				provider.getProperties().putAll(store.properties);
			HashMap<String, String> map = provider.getPriceMap();
			if (store.map != null) {
				map.putAll(store.map);
			}
		} catch (IOException e) {
			MagicLogger.log(e);
		} finally {
			MagicLogger.traceEnd("loadPrices");
		}
	}

	@Override
	public void reloadPrices() {
		MagicLogger.traceStart("reloadPrices");
		final IDbCardStore<IMagicCard> db = DataManager.getInstance().getMagicDBStore();
		try {
			db.updateList(null, Collections.singleton(MagicCardField.DBPRICE));
		} finally {
			MagicLogger.traceEnd("reloadPrices");
		}
	}

	public synchronized static IDbPriceStore getInstance() {
		if (instance == null) {
			instance = new DbPricesMultiFileStore();
		}
		return instance;
	}

	private DbPricesMultiFileStore() {
		// the two sources filled from the Scryfall bulk file (see PriceSources);
		// the old web-scraping providers (TCG Player Low, MOTL, MTGFanatic,
		// FindMagicCards, the old Magic Card Market parser) are long dead
		for (String name : PriceSources.names())
			add(PriceSources.create(name));
		current = getDefaultProvider();
	}

	/**
	 * The provider of price source {@code name} ({@link PriceSources}),
	 * whatever source is currently selected for display.
	 */
	public synchronized IPriceProvider getSource(String name) {
		IPriceProvider p = findProvider(name);
		if (p == null) {
			p = PriceSources.create(name);
			add(p);
		}
		return p;
	}

	private void add(IPriceProvider provider) {
		providers.add(provider);
	}

	private void loadFromXml() {
		File pricesDir = DataManager.getInstance().getPricesDir();
		File[] listFiles = pricesDir.listFiles();
		if (listFiles == null)
			return;
		int total = listFiles.length;
		int done = 0;
		for (File file : listFiles) {
			try {
				if (file.getName().endsWith(".xml"))
					loadPrices(file);
			} catch (Exception e) {
				MagicLogger.log(e);
			}
			DataManager.reportPriceLoad(++done, total);
		}
	}

	@Override
	public Collection<IPriceProvider> getProviders() {
		return providers;
	}

	public IPriceProvider getDefaultProvider() {
		return getProviders().iterator().next();
	}

	@Override
	public synchronized IPriceProviderStore setProviderByName(String name) {
		// an unknown / retired source (an old preference) falls back to TCGplayer
		IPriceProvider prov = getSource(PriceSources.isKnown(name) ? name : PriceSources.TCGPLAYER);
		if (current != prov) {
			current = prov;
			if (isInitialized())
				reloadPrices();
		}
		if (TRACE_PROVIDER)
			MagicLogger.log("Provider is set to " + name);
		return current;
	}

	@Override
	public synchronized IPriceProvider getProvider() {
		return current;
	}

	public synchronized IPriceProvider findProvider(String name) {
		if (name == null)
			return null;
		for (Object element : getProviders()) {
			IPriceProvider provider = (IPriceProvider) element;
			if (provider.getName().equals(name))
				return provider;
		}
		return null;
	}

	// Set standard, foil and etched price
	@Override
	public synchronized void setDbPrice(IMagicCard card, float price) {
		current.setDbPrice(card, price, CurrencyConvertor.getCurrency());
	}

	@Override
	public synchronized void setDbPriceFoil(IMagicCard card, float price) {
		current.setDbPriceFoil(card, price, CurrencyConvertor.getCurrency());
	}

	@Override
	public synchronized void setDbPriceEtched(IMagicCard card, float price) {
		current.setDbPriceEtched(card, price, CurrencyConvertor.getCurrency());
	}

	@Override
	public synchronized float getDbPrice(IMagicCard card) {
		return current.getDbPrice(card, CurrencyConvertor.getCurrency());
	}

	@Override
	public synchronized float getDbPriceFoil(IMagicCard card) {
		return current.getDbPriceFoil(card, CurrencyConvertor.getCurrency());
	}

	@Override
	public synchronized float getDbPriceEtched(IMagicCard card) {
		return current.getDbPriceEtched(card, CurrencyConvertor.getCurrency());
	}

	@Override
	public synchronized void initialize() {
		if (!initialized) {
			try {
				loadFromXml();
				if (current == null)
					current = getDefaultProvider();
				reloadPrices();
			} finally {
				initialized = true;
			}
		}
	}

	@Override
	public HashMap<String, String> getPriceMap(IPriceProviderStore provider) {
		initialize();
		return provider.getPriceMap();
	}

	@Override
	public boolean isInitialized() {
		return initialized;
	}
}
