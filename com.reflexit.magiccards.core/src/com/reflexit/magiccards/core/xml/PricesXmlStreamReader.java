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
 *     Rémi Dutil (2026) - commented-out debug output turned into a trace behind a flag
 */

package com.reflexit.magiccards.core.xml;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Stack;

import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.Attributes;
import org.xml.sax.Locator;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.DefaultHandler;

import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.FileUtils;

public class PricesXmlStreamReader {
	/** Trace flag: the line of a price file that cannot be read. */
	static boolean TRACE_PARSE = false;

	private static SAXParserFactory factory = SAXParserFactory.newInstance();

	static enum Tag {
		cards, list, properties, property, mc, name, comment, dbprice, id, fake,
	}

	static class PricesXmlHandler extends DefaultHandler {
		PriceProviderStoreObject store;
		Stack<Tag> states = new Stack<>();
		Tag state = Tag.cards;
		private String id;
		private String price;
		String last = null;
		StringBuffer text = new StringBuffer();
		String key;
		String value;
		private Locator locator;

		public PricesXmlHandler(PriceProviderStoreObject object) {
			store = object;
		}

		@Override
		public void setDocumentLocator(Locator locator) {
			this.locator = locator;
		}

		@Override
		public void startElement(String uri, String localName, String qName, Attributes attributes) {
			last = qName;
			Tag current = Tag.fake;
			text.delete(0, text.length());
			try {
				current = Tag.valueOf(qName);
			} catch (IllegalArgumentException e) {
				current = Tag.fake;
			}
			switch (current) {
			case list:
				store.map = new HashMap<>();
				break;
			case mc:
				id = "0";
				price = "";
				break;
			case property:
				String name = attributes.getValue("name");
				String value = attributes.getValue("value");
				store.properties.setProperty(name, value);
				break;
			default:
				break;
			}
			states.push(state);
			state = current;
		}

		@Override
		public void endElement(String uri, String localName, String qName) throws SAXException {
			try {
				String ttStr = text.toString().trim();
				switch (state) {
				case mc:
					store.map.put(id, price);
					break;
				case name:
					store.name = ttStr;
					break;
				case comment:
					store.comment = ttStr;
					break;
				case property:
					break;
				case properties:
					break;
				case id:
					if (states.peek() == Tag.mc) {
						if (ttStr != null && !ttStr.isEmpty()) {
							id = ttStr;
						}
					}
					break;
				case dbprice:
					if (states.peek() == Tag.mc) {
						if (ttStr != null && !ttStr.isEmpty()) {
							price = ttStr;
						}
					}
					break;
				case fake: {
					switch (states.peek()) {
					case mc: {
						if (ttStr != null && !ttStr.isEmpty()) {
							if (last.equals("id"))
								id = ttStr;
							else if (last.equals("dbprice"))
								price = ttStr;
						}
						break;
					}
					default:
						break;
					}
					break;
				}
				case cards:
					break;
				case list:
					break;
				}
			} catch (Exception e) {
				if (TRACE_PARSE)
					MagicLogger.log("error at " + locator.getLineNumber());
				throw new SAXParseException(e.getMessage(), locator);
			}
			text.delete(0, text.length());
			state = states.pop();
		}

		@Override
		public void characters(char[] ch, int start, int length) {
			switch (state) {
			case name:
			case comment:
			case fake:
			case id:
			case dbprice:
				text.append(ch, start, length);
				break;
			default:
				break;
			}
		}
	}

	public PriceProviderStoreObject load(File file) throws IOException {
		try {
			BufferedInputStream st = new BufferedInputStream(new FileInputStream(file), FileUtils.DEFAULT_BUFFER_SIZE);
			PriceProviderStoreObject object = load(st);
			object.file = file;
			st.close();
			return object;
		} catch (IOException e) {
			throw e;
		} catch (Exception e) {
			throw new RuntimeException("Cannot read " + file, e);
		}
	}

	public PriceProviderStoreObject load(InputStream st) throws IOException {
		try {
			PriceProviderStoreObject object = new PriceProviderStoreObject();
			SAXParser parser = factory.newSAXParser();
			PricesXmlHandler handler = new PricesXmlHandler(object);
			parser.parse(st, handler);
			return object;
		} catch (IOException e) {
			throw e;
		} catch (Exception e) {
			throw new RuntimeException("Cannot read stream", e);
		}
	}

	public static void main(String[] args) throws IOException {
		String set = "C:\\Develop\\magic\\runtime-magic.product-init1\\magiccards\\MagicDB\\prices\\TCG_Player__Medium_.xml";
		PriceProviderStoreObject o = new PricesXmlStreamReader().load(new File(set));
		o.file = new File("c:/tmp/test1.xml");
		new PricesXmlStreamWriter().write(o);
		String x = FileUtils.readFileAsString(o.file);
		System.out.println(x);
	}
}
