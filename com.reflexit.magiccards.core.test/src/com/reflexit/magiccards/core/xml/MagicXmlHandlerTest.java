/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia. All rights reserved. This program and the accompanying materials are made available under the terms
 * of the Eclipse Public License v1.0 which accompanies this distribution, and is available at http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors: Alena Laskavaia - initial API and implementation
 *     Rémi Dutil (2026) - removed dead commented-out code
 *     Rémi Dutil (2026) - removed commented-out code
 *******************************************************************************/

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - proxy flag round-trip
 *     Rémi Dutil (2026) - removed the <rating> fixtures/assertion (community
 *                         rating is not a concept this app tracks anymore)
 *     Rémi Dutil (2026) - added init()/resetDb() (see its own header) so
 *                         this class's tests target a fresh, isolated
 *                         database instead of silently falling back to
 *                         whatever stale one happened to exist on disk
 *     Rémi Dutil (2026) - added the <finish>nonfoil</finish> line to the
 *                         toXML() round-trip fixture below - FINISH is a
 *                         real, non-transient MagicCardField now, so it's
 *                         always serialized (getFinish() never returns null,
 *                         even with no explicit override). NOTE: don't spell
 *                         out test method names in this header - getAboveComment()'s
 *                         line-scanner treats any "/*" comment other than
 *                         "/*-" as plain code, so a stray method name here can
 *                         false-match before the real fixture is even reached
 *     Rémi Dutil (2026) - data comments wrapped in @formatter:off/on
 *     Rémi Dutil (2026) - unused locals replaced by the same cast, kept as a check
 */

package com.reflexit.magiccards.core.xml;

import java.util.HashMap;
import java.util.Map;

import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.model.CardCondition;
import com.reflexit.magiccards.core.model.Legality;
import com.reflexit.magiccards.core.model.LegalityMap;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.unittesting.CardGenerator;
import com.reflexit.unittesting.TestFileUtils;

import junit.framework.TestCase;

/**
 * Test xml reader and writer
 */
public class MagicXmlHandlerTest extends TestCase {
	private MagicXmlStreamHandler handler;
	private static boolean reset = true;

	/** Without this, DataManager's first-touch default (FileUtils.
	 *  getWorkspace() falling back to {@code <user.home>/ManaDesk} when
	 *  {@code osgi.instance.area} isn't set - i.e. every plain "JUnit Test"
	 *  launch, not a "JUnit Plug-in Test" one) silently pointed every test
	 *  here at whatever stale database happened to already exist in that
	 *  fallback folder from some unrelated past run, never refreshed -
	 *  instead of a fresh, deterministic one. Same pattern DataManagerTest
	 *  already uses (its own init()): reset once per class load, not once
	 *  per test method (TestFileUtils.resetDb() is not cheap). */
	static void init() {
		if (reset) {
			TestFileUtils.resetDb();
			reset = false;
		}
	}

	@Override
	protected void setUp() throws Exception {
		init();
		handler = new MagicXmlStreamHandler();
	}

	public void testXStreamWriteNoDefaultFields() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		String xml = handler.toXML(phi);
		assertTrue(!xml.contains("forTrade"));
	}

	public void testXStreamWriteNoDefaultFieldsOwn() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		phi.setOwn(false);
		String xml = handler.toXML(phi);
		assertTrue(!xml.contains("ownership"));
	}

	public void testXStreamWriteField() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		String xml = handler.toXML(phi);
		assertFalse(xml.contains("<forTrade>1</forTrade>"));
	}

	protected String getAboveComment() {
		return getContents(1)[0].toString();
	}

	protected StringBuilder[] getContents(int sections) {
		try {
			return TestFileUtils.getContentsForTest("src", getClass(), getName(), sections);
		} catch (Exception e) {
			fail(e.getMessage());
			return null;
		}
	}

	// @formatter:off
	/*-
	<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
	<cards>
	<name></name>
	<key></key>
	<comment></comment>
	<type></type>
	<list>
	<mcp>
	  <card>
	    <id>-37</id>
	    <name>name 37</name>
	    <edition>set17</edition>
	  </card>
	  <count>1</count>
	  <comment>comment 38</comment>
	  <ownership>true</ownership>
	  <forTrade>1</forTrade>
	  <date>Thu Dec 04 07:39:54 EST 2014</date>
	</mcp>
	</list>
	</cards>
	 */
	// @formatter:on
	public void testXStreamForTrade() {
		String xml = getAboveComment();
		CardCollectionStoreObject object = handler.fromXML(xml);
		Object o = object.list.get(0);
		MagicCardPhysical p = (MagicCardPhysical) o;
		assertEquals(1, p.getForTrade());
	}

	// @formatter:off
	/*-
	<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
	<cards>
	<name></name>
	<key></key>
	<comment></comment>
	<type></type>
	<list>
	<mcp>
	  <card>
	    <id>-37</id>
	    <name>name 37</name>
	    <edition>set17</edition>
	  </card>
	  <count>5</count>
	  <comment>comment 38</comment>
	  <ownership>true</ownership>
	  <forTrade>1</forTrade>
	  <date>Thu Dec 04 07:39:54 EST 2014</date>
	</mcp>
	</list>
	</cards>
	 */
	// @formatter:on
	public void testXStreamForTrade2() {
		String xml = getAboveComment();
		CardCollectionStoreObject object = handler.fromXML(xml);
		MagicCardPhysical p = (MagicCardPhysical) object.list.get(0);
		assertEquals(1, p.getForTrade());
		assertEquals(5, p.getCount());
	}

	public void testXStreamAround1() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		String xml = handler.toXML(phi);
		CardCollectionStoreObject object = handler.fromXML(xml);
		Object o = object.list.get(0);
		assertEquals(phi, o);
		MagicCardPhysical.class.cast(o);
	}

	public void testXStreamAround() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		phi.setCount(5);
		phi.setSpecialTag("foil");
		String xml = handler.toXML(phi);
		CardCollectionStoreObject object = handler.fromXML(xml);
		Object o = object.list.get(0);
		assertEquals(phi, o);
		MagicCardPhysical.class.cast(o);
	}

	public void testXStreamAroundCondition() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		phi.setCondition(CardCondition.HEAVILY_PLAYED);
		String xml = handler.toXML(phi);
		assertTrue("condition is written by its abbreviation: " + xml, xml.contains("<condition>HP</condition>"));
		CardCollectionStoreObject object = handler.fromXML(xml);
		MagicCardPhysical p = (MagicCardPhysical) object.list.get(0);
		assertEquals(phi, p);
		assertEquals(CardCondition.HEAVILY_PLAYED, p.getCondition());
	}

	public void testXStreamAroundKeywords() {
		// the card's Scryfall keywords live in the property map and must survive a save / load
		MagicCard card = CardGenerator.generateCardWithValues();
		card.set(MagicCardField.KEYWORDS, "Trample|Landfall");
		String xml = handler.toXML(card);
		CardCollectionStoreObject object = handler.fromXML(xml);
		MagicCard back = (MagicCard) object.list.get(0);
		assertEquals("Trample|Landfall", back.getKeywords());
	}

	public void testXStreamAroundCardFacts() {
		// the Scryfall facts live in the property map and must survive a save / load
		MagicCard card = CardGenerator.generateCardWithValues();
		card.set(MagicCardField.RESERVED, "true");
		card.set(MagicCardField.REPRINT, "true");
		card.set(MagicCardField.GAME_CHANGER, "true");
		card.set(MagicCardField.EDHREC_RANK, 42);
		card.set(MagicCardField.PRODUCED_MANA, "{G}{C}");
		CardCollectionStoreObject object = handler.fromXML(handler.toXML(card));
		MagicCard back = (MagicCard) object.list.get(0);
		assertEquals("true", back.get(MagicCardField.RESERVED));
		assertEquals("true", back.get(MagicCardField.REPRINT));
		assertEquals("true", back.get(MagicCardField.GAME_CHANGER));
		assertEquals(Integer.valueOf(42), back.get(MagicCardField.EDHREC_RANK));
		assertEquals("{G}{C}", back.get(MagicCardField.PRODUCED_MANA));
	}

	public void testXStreamNoConditionElementWhenBlank() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		// no condition set - blank must not be persisted
		assertFalse(handler.toXML(phi).contains("<condition>"));
	}

	public void testXStreamAroundProxy() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		phi.setProxy(true);
		String xml = handler.toXML(phi);
		assertTrue("proxy flag is written: " + xml, xml.contains("<proxy>true</proxy>"));
		CardCollectionStoreObject object = handler.fromXML(xml);
		MagicCardPhysical p = (MagicCardPhysical) object.list.get(0);
		assertEquals(phi, p);
		assertTrue(p.isProxy());
	}

	public void testXStreamNoProxyElementWhenGenuine() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		// genuine copy (the default) - the flag must not be persisted
		assertFalse(handler.toXML(phi).contains("<proxy>"));
		phi.setProxy(true);
		phi.setProxy(false);
		assertFalse("setting then clearing leaves no element", handler.toXML(phi).contains("<proxy>"));
	}

	public void testProxyCopyIsNeverForTrade() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		phi.setCount(5);
		phi.set(MagicCardField.FORTRADECOUNT, 3);
		assertEquals(3, phi.getForTrade());
		phi.setProxy(true);
		assertEquals("a proxy is never offered for trade", 0, phi.getForTrade());
	}

	public void testXStreamAroundForTrade() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		phi.setCount(5);
		phi.set(MagicCardField.FORTRADECOUNT, 3);
		String xml = handler.toXML(phi);
		CardCollectionStoreObject object = handler.fromXML(xml);
		Object o = object.list.get(0);
		assertEquals(phi, o);
		MagicCardPhysical p = (MagicCardPhysical) o;
		assertEquals(3, p.getForTrade());
	}

	public void testNoMcFields() {
		MagicCardPhysical phi = CardGenerator.generatePhysicalCardWithValues();
		phi.setOwn(false);
		String xml = handler.toXML(phi);
		assertTrue("text is found in " + xml, !xml.contains("text"));
	}

	// @formatter:off
	/*-
	<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
	<cards>
	  <name></name>
	  <key></key>
	  <comment></comment>
	  <type></type>
	  <list>
	    <mcp>
	      <card>
	        <id>-39</id>
	        <name>name 39</name>
	        <edition>set39</edition>
	      </card>
	      <count>5</count>
	      <price>2.1</price>
	      <comment>comment 40</comment>
	      <custom>bla</custom>
	      <ownership>true</ownership>
	      <special>foil,c=mint</special>
	      <date>Sun Jan 11 22:37:54 EST 2015</date>
	      <finish>nonfoil</finish>
	    </mcp>
	  </list>
	</cards>
	 */
	// @formatter:on
	public void testXmlGen() {
		String xml1 = getAboveComment().trim();
		MagicCardPhysical phi = new MagicCardPhysical(new MagicCard(), null);
		phi.getBase().setCardId(-39);
		phi.getBase().setName("name 39");
		phi.getBase().setSet("set39");
		phi.setCount(5);
		phi.setSpecial("foil,c=mint");
		phi.setComment("comment 40");
		phi.setCustom("bla");
		phi.setOwn(true);
		phi.setPrice(2.1f);
		phi.setDate("Sun Jan 11 22:37:54 EST 2015");
		String xml = handler.toXML(phi);
		assertEquals(xml1, xml);
	}

	// @formatter:off
	/*-
	<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
	<cards>
	<name>a</name>
	<key>a</key>
	<comment>text</comment>
	<type>deck</type>
	<list>
	<mcp>
	  <card>
	    <id>-39</id>
	    <name>name 39</name>
	    <edition>set19</edition>
	  </card>
	  <count>5</count>
	  <price>2.1</price>
	  <comment>comment 40</comment>
	  <custom>bla</custom>
	  <ownership>true</ownership>
	  <special>foil,c=mint</special>
	  <date>Sun Jan 11 22:37:54 EST 2015</date>
	</mcp>
	</list>
	</cards>
	 */
	// @formatter:on
	public void testXmlRead() {
		String xml = getAboveComment();
		CardCollectionStoreObject object = handler.fromXML(xml);
		assertEquals("a", object.name);
		assertEquals("a", object.key);
		assertEquals("text", object.comment);
		assertEquals("deck", object.type);
		MagicCardPhysical p = (MagicCardPhysical) object.list.get(0);
		assertEquals("-39", p.getCardId());
		assertEquals("name 39", p.getName());
		assertEquals("set19", p.getSet());
		assertEquals(5, p.getCount());
		assertEquals(2.1f, p.getPrice());
		assertEquals("comment 40", p.getComment());
		assertEquals(true, p.isOwn());
		assertEquals("foil,c=mint", p.getSpecial());
		assertEquals("bla", p.getCustom());
		assertNotNull(p.getDate());
	}

	// @formatter:off
	/*-
	  <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
	<cards>
	  <name></name>
	  <key></key>
	  <comment></comment>
	  <type></type>
	  <list>
	    <mc>
	      <id>-39</id>
	      <name>name 39</name>
	      <cost>{4}</cost>
	      <type>type 39</type>
	      <power>4</power>
	      <toughness>*</toughness>
	      <oracleText>bla 39</oracleText>
	      <edition>set19</edition>
	      <rarity>Common</rarity>
	      <lang>Russian</lang>
	      <artist>Elena 39</artist>
	      <num>39b</num>
	      <text>bla &lt;br&gt; bla 39</text>
	      <properties>
	        <entry>
	          <string>SIDE</string>
	          <string>1</string>
	        </entry>
	        <entry>
	          <string>LEGALITY</string>
	          <string>Standard1;Modern</string>
	        </entry>
	      </properties>
	    </mc>
	  </list>
	</cards>
	 */
	// @formatter:on
	public void testXmlGenMC() {
		String xml1 = getAboveComment().trim();
		MagicCard card = CardGenerator.genMagicCard(39);
		card.setCollNumber("39b");
		card.set(MagicCardField.SIDE, 1);
		Map<Format, Legality> map1 = new HashMap<>();
		map1.put(Format.STANDARD, Legality.RESTRICTED);
		map1.put(Format.MODERN, Legality.LEGAL);
		LegalityMap map = LegalityMap.valueOf(map1);
		card.setLegalityMap(map);
		String xml = handler.toXML(card);
		assertEquals(xml1, xml);
	}

	// @formatter:off
	/*-
		<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
	<cards>
	<list>
	<mc>
	<id>27167</id>
	<name>Order // Chaos (Order)</name>
	<cost>{3}{W}</cost>
	<type>Instant</type>
	<oracleText>Exile target attacking creature.&lt;br&gt;</oracleText>
	<edition>Apocalypse</edition>
	<rarity>Uncommon</rarity>
	<artist>Greg &amp; Tim Hildebrandt</artist>
	<num>132</num>
	<text>Exile target attacking creature.&lt;br&gt;</text>
	<properties>
	  <entry>
	    <string>PART</string>
	    <string>Order</string>
	  </entry>
	  <entry>
	    <string>OTHER_PART</string>
	    <string>Chaos</string>
	  </entry>
	  <entry>
	    <string>FLIPID</string>
	    <string>27168</string>
	  </entry>
	  <entry>
	    <string>NOUPDATE</string>
	    <string>true</string>
	  </entry>
	</properties>
	</mc>
	</list>
	</cards>
	 */
	// @formatter:on
	public void testXmlReadParts() {
		String xml = getAboveComment();
		CardCollectionStoreObject object = handler.fromXML(xml);
		MagicCard p = (MagicCard) object.list.get(0);
		assertEquals("27167", p.getCardId());
		assertEquals("27168", p.getFlipId());
		assertEquals("Order", p.getBase().getPart());
		assertEquals("Chaos", p.getBase().getProperty(MagicCardField.OTHER_PART));
		assertEquals(132, p.getCollectorNumberId());
		assertEquals("Uncommon", p.getRarity());
		assertEquals(true, p.getProperty(MagicCardField.NOUPDATE));
	}

	// @formatter:off
	/*-
	<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
	<cards>
	  <name></name>
	  <key></key>
	  <comment></comment>
	  <type></type>
	  <list>
	    <mc>
	      <id>-39</id>
	      <name>name 39</name>
	      <cost>{4}</cost>
	      <type>type 39</type>
	      <power>4</power>
	      <toughness>*</toughness>
	      <oracleText>bla 39</oracleText>
	      <edition>set19</edition>
	      <rarity>Common</rarity>
	      <lang>Russian</lang>
	      <artist>Elena 39</artist>
	      <num>39b</num>
	      <text>bla &lt;br&gt; bla 39</text>
	      <properties>
	        <entry>
	          <string>SIDE</string>
	          <string>1</string>
	        </entry>
	        <entry>
	          <string>LEGALITY</string>
	          <string>Standard1;Modern</string>
	        </entry>
	      </properties>
	    </mc>
	  </list>
	</cards>
	 */
	// @formatter:on
	public void testXmlReadLegality() {
		String xml = getAboveComment();
		CardCollectionStoreObject object = handler.fromXML(xml);
		MagicCard p = (MagicCard) object.list.get(0);
		assertEquals(1, p.getSide());
		LegalityMap lm = p.getLegalityMap();
		assertTrue(lm.isLegal(Format.MODERN));
		assertEquals(Legality.RESTRICTED, lm.get(Format.STANDARD));
	}
}
