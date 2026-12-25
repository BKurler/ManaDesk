/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - removed commented-out code
 *******************************************************************************/


/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 */

package com.reflexit.magiccards.core.xml;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Properties;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.seller.IPriceProviderStore;

public class PricesXmlStreamWriter {
	protected MyXMLStreamWriter writer;

	public synchronized void write(IPriceProviderStore object, OutputStream st) throws IOException {
		OutputStream out = new BufferedOutputStream(st, 256 * 1024);
		try {
			writer = new MyXMLStreamWriter(st);
			try {
				writer.startEl("cards");
				writer.el("name", object.getName());
				Properties properties = object.getProperties();
				marshal(properties);
				// list
				HashMap<String, String> map = object.getPriceMap();
				if (map != null) {
					writer.startEl("list");
					map.forEach((key, value) -> {
						try {
							if (!value.isEmpty()) {
								writer.startEl("mc");
								writer.el("id", key);
								writer.el("dbprice", String.valueOf(value));
								writer.endEl();
							}
						} catch (XMLStreamException e) {
							MagicLogger.log(e);
						}
					});
					writer.endEl();
				}
				writer.endEl();
			} catch (XMLStreamException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		} finally {
			writer.close();
			out.close();
			writer = null;
		}
	}

	public void marshal(Properties properties) throws XMLStreamException {
		if (properties != null && properties.size() > 0) {
			writer.startEl("properties");
			for (Object element : properties.keySet()) {
				String key = (String) element;
				writer.lineEl("property", "name", key, "value", properties.getProperty(key));
			}
			writer.endEl();
		}
	}

	public synchronized void write(IPriceProviderStore object) throws IOException {
		write(object, new FileOutputStream(getPricesFile(object)));
	}

	public static File getPricesFile(IPriceProviderStore provider) {
		Location loc = Location.createLocationFromSet(provider.getName());
		File pricesDir = DataManager.getInstance().getPricesDir();
		File file = new File(pricesDir, loc.getBaseFileName());
		return file;
	}
}
