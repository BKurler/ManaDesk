/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *******************************************************************************/

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - commented-out debug output turned into a trace behind a flag
 */

package com.reflexit.magiccards.core.xml;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Properties;

import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.seller.IPriceProviderStore;

/**
 * Object that holds xml for prices.
 *
 */
public class PriceProviderStoreObject implements IPriceProviderStore {
	/** Trace flag: time taken to load and save the file. */
	static boolean TRACE_IO = false;

	public String name; // provider name
	public Properties properties = new Properties();
	public HashMap<String, String> map;
	public transient File file;
	public String comment;
	public static transient PricesXmlStreamWriter writer = new PricesXmlStreamWriter();
	public static transient PricesXmlStreamReader reader = new PricesXmlStreamReader();

	public PriceProviderStoreObject() {
		// empty
	}

	public PriceProviderStoreObject(IPriceProviderStore provider) {
		this.name = provider.getName();
		this.map = provider.getPriceMap();
		this.properties = provider.getProperties();
	}

	public static PriceProviderStoreObject initFromFile(File file) throws IOException {
		long time = System.currentTimeMillis();
		try {
			if (file.exists() && file.length() > 0) {
				return reader.load(file);
			} else {
				// create empty file
				PriceProviderStoreObject store = new PriceProviderStoreObject();
				store.file = file;
				store.save();
				return store;
			}
		} finally {
			if (TRACE_IO)
				MagicLogger.log("load " + file.getName() + " took " + (System.currentTimeMillis() - time) + " ms");
		}
	}

	public void save() throws IOException {
		writer.write(this);
	}

	@Override
	public String getName() {
		return name;
	}

	@Override
	public HashMap<String, String> getPriceMap() {
		return map;
	}

	@Override
	public Properties getProperties() {
		return properties;
	}
}
