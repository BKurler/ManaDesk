/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *******************************************************************************/
package com.manadesk.mcp;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.CollectionType;
import com.reflexit.magiccards.core.model.DigitalSupport;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.LegalityMap;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.unittesting.TestFileUtils;

import junit.framework.TestCase;

/**
 * Each tool called as an AI app calls it, through the protocol, against a temporary card database with a few cards,
 * a collection, a digital collection and a virtual deck of its own. The figures are worked out by hand from them.
 * <p>
 * The cards: "E2E Bolt" (two printings), "E2E Ponder" (banned in Modern), "E2E Night // E2E Day" (two faces) and
 * "E2E Relic" (owned 0 times). The collection holds 3 Bolts and 1 foil Bolt, 2 Ponders and 5 proxy Ponders; the
 * digital collection 25 Bolts; the deck lists 4 Bolts and 1 Ponder, with 2 of the two-faced card in the sideboard.
 */
public class McpToolsEndToEndTest extends TestCase {
	private static final double CENT = 0.011;
	private static boolean built;
	private static McpProtocol protocol;
	private boolean wasEnabled;

	@Override
	protected void setUp() throws Exception {
		wasEnabled = DigitalSupport.isEnabled();
		DigitalSupport.setEnabled(true);
		if (!built) {
			build();
			built = true;
		}
	}

	@Override
	protected void tearDown() throws Exception {
		DigitalSupport.setEnabled(wasEnabled);
	}

	// ------------------------------------------------------------------ the data

	private static void build() {
		TestFileUtils.resetDb(); // a temporary folder, never the workspace
		DataManager dm = DataManager.getInstance();
		dm.waitForInit(10);
		protocol = new McpProtocol("test", "1", "", McpService.tools(task -> task.call()));

		MagicCard bolt = card("e2e-bolt", "E2E Bolt", "E2E Set", "1", "Instant", "{R}", "Modern+");
		bolt.set(MagicCardField.ONLINE, "true"); // on MTGO too, so that the digital collection can hold it
		MagicCard bolt2 = card("e2e-bolt2", "E2E Bolt", "E2E Other", "7", "Instant", "{R}", "Modern+");
		MagicCard ponder = card("e2e-ponder", "E2E Ponder", "E2E Set", "2", "Sorcery", "{U}", "Modern!");
		MagicCard night = card("e2e-night", "E2E Night // E2E Day", "E2E Set", "3", "Creature - Wolf", "{G}",
				"Modern+");
		MagicCard day = card("e2e-day", "E2E Night // E2E Day (transform)", "E2E Set", "3b", "Creature - Human", "",
				"Modern+");
		MagicCard relic = card("e2e-relic", "E2E Relic", "E2E Set", "4", "Artifact", "{2}", "Modern+");
		night.set(MagicCardField.FLIPID, day.getCardId());
		day.set(MagicCardField.FLIPID, night.getCardId());
		dm.getMagicDBStore().addAll(new ArrayList<IMagicCard>(Arrays.asList(bolt, bolt2, ponder, night, day, relic)));
		DataManager.getDBPriceStore().setDbPrice(bolt, 2f);
		DataManager.getDBPriceStore().setDbPriceFoil(bolt, 5f);
		DataManager.getDBPriceStore().setDbPrice(bolt2, 1f);
		DataManager.getDBPriceStore().setDbPrice(ponder, 4f);
		DataManager.getDBPriceStore().setDbPrice(night, 3f);
		DataManager.getDBPriceStore().setDbPrice(relic, 10f);

		CardCollection binder = collection("E2EBinder", false);
		add(binder, copy(bolt, binder, 3, true), copy(ponder, binder, 2, true), copy(relic, binder, 0, true));
		MagicCardPhysical foil = copy(bolt, binder, 1, true);
		foil.set(MagicCardField.FINISH, "foil");
		MagicCardPhysical proxy = copy(ponder, binder, 5, true);
		proxy.setProxy(true);
		add(binder, foil, proxy);

		CardCollection online = collection("E2EOnline", true);
		add(online, copy(bolt, online, 25, true));

		CardCollection deck = dm.getModelRoot().getDeckContainer().addDeck("E2EDeck.xml", true, true);
		deck.persistInitialSettings(true, true, false);
		add(deck, copy(bolt, deck, 4, false), copy(ponder, deck, 1, false));
		CardCollection side = dm.getModelRoot().getDeckContainer()
				.addDeck(deck.getLocation().toSideboard().getBaseFileName(), true, true);
		side.persistInitialSettings(true, true, false);
		add(side, copy(night, side, 2, false));
	}

	private static MagicCard card(String id, String name, String set, String number, String type, String cost,
			String legality) {
		MagicCard card = new MagicCard();
		card.setCardId(id);
		card.setName(name);
		card.set(MagicCardField.SET, set);
		card.set(MagicCardField.COLLNUM, number);
		card.set(MagicCardField.TYPE, type);
		card.set(MagicCardField.COST, cost);
		card.set(MagicCardField.RARITY, "Common");
		card.setLegalityMap(LegalityMap.valueOf(legality));
		return card;
	}

	private static CardCollection collection(String name, boolean digital) {
		CardCollection res = DataManager.getInstance().getModelRoot().getCollectionsContainer()
				.addDeck(name + ".xml", false, true);
		res.persistInitialSettings(CollectionType.STANDARD, false);
		if (digital)
			res.persistDigital(true);
		return res;
	}

	private static MagicCardPhysical copy(MagicCard card, CardCollection list, int count, boolean own) {
		MagicCardPhysical copy = new MagicCardPhysical(card, list.getLocation());
		copy.setOwn(own);
		copy.setCount(count);
		return copy;
	}

	private static void add(CardCollection list, MagicCardPhysical... copies) {
		ICardStore<IMagicCard> store = list.getStore();
		DataManager.getInstance().add(Arrays.asList(copies), store);
	}

	// ------------------------------------------------------------------ calling

	/** The tool's answer: its JSON, or the text of its refusal. */
	private static String text(String tool, String arguments, boolean refused) {
		String request = "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"tools/call\",\"params\":{\"name\":\"" + tool
				+ "\",\"arguments\":" + arguments.replace('\'', '"')
				+ ",\"_meta\":{\"io.modelcontextprotocol/protocolVersion\":\"2026-07-28\","
				+ "\"io.modelcontextprotocol/clientCapabilities\":{}}}}";
		McpProtocol.Reply reply = protocol.handle(request);
		assertEquals(reply.body, 200, reply.status);
		JSONObject result = (JSONObject) ((JSONObject) JSONValue.parse(reply.body)).get("result");
		assertNotNull(reply.body, result);
		assertEquals(reply.body, refused, Boolean.TRUE.equals(result.get("isError")));
		return (String) ((JSONObject) ((JSONArray) result.get("content")).get(0)).get("text");
	}

	private static JSONObject call(String tool, String arguments) {
		return (JSONObject) JSONValue.parse(text(tool, arguments, false));
	}

	private static int number(JSONObject json, String key) {
		assertNotNull(key + " in " + json, json.get(key));
		return ((Number) json.get(key)).intValue();
	}

	private static double amount(JSONObject json, String key) {
		assertNotNull(key + " in " + json, json.get(key));
		return ((Number) json.get(key)).doubleValue();
	}

	private static List<String> names(Object array) {
		List<String> res = new ArrayList<>();
		for (Object element : (JSONArray) array)
			res.add((String) ((JSONObject) element).get("name"));
		return res;
	}

	private static JSONObject named(Object array, String name) {
		for (Object element : (JSONArray) array) {
			if (name.equals(((JSONObject) element).get("name")))
				return (JSONObject) element;
		}
		fail(name + " is not in " + array);
		return null;
	}

	// ------------------------------------------------------------------ the tools

	public void testOwnedTotalsAndValue() {
		JSONObject result = call("search_cards", "{'name':'E2E*','scope':'owned'}");
		assertEquals("Bolt and Ponder; an entry of 0 copies is not owned", 2, number(result, "total"));
		JSONObject copies = (JSONObject) result.get("copies");
		assertEquals(6, number(copies, "genuine"));
		assertEquals(5, number(copies, "proxy"));
		assertEquals(25, number(copies, "digitalCopies"));
		assertEquals(2, number(copies, "genuinePrintings"));
		assertEquals("3 x 2, 1 foil x 5, 2 x 4", 19, amount(copies, "genuineValue"), CENT);
		assertEquals(0, number(copies, "genuineWithoutPrice"));
		assertNotNull(result.get("currency"));
	}

	public void testDatabaseCountsATwoFacedCardOnce() {
		JSONObject result = call("search_cards", "{'name':'E2E*'}");
		assertEquals(4, number(result, "total"));
		assertEquals("two Bolts, Ponder, the front face and Relic", 5, number(result, "totalPrintings"));
	}

	public void testBanList() {
		JSONObject result = call("search_cards", "{'name':'E2E*','format':'Modern','legality':'banned'}");
		assertEquals(Arrays.asList("E2E Ponder"), names(result.get("cards")));
		assertEquals(3, number(call("search_cards", "{'name':'E2E*','format':'Modern'}"), "total"));
		JSONObject card = (JSONObject) ((JSONArray) call("get_cards", "{'names':['E2E Ponder']}").get("cards")).get(0);
		assertTrue(card.toString(), String.valueOf(card.get("bannedIn")).contains("Modern"));
	}

	public void testSetCompletion() {
		JSONObject result = call("get_set_completion", "{'set':'E2E Set'}");
		assertEquals("the second face is no card to collect", 4, number(result, "total"));
		assertEquals("Relic is listed 0 times", 2, number(result, "owned"));
		assertEquals(2, number(result, "missingCount"));
		assertEquals(13, amount(result, "costOfMissing"), CENT);
	}

	public void testListsOfDecksAndCollections() {
		JSONObject deck = named(call("list_decks", "{}").get("decks"), "E2EDeck");
		assertEquals(5, number(deck, "cards"));
		assertEquals(2, number(deck, "sideboard"));
		Object collections = call("list_collections", "{}").get("collections");
		assertNull(named(collections, "E2EBinder").get("digital"));
		assertEquals(Boolean.TRUE, named(collections, "E2EOnline").get("digital"));
		JSONObject binder = call("get_collection", "{'name':'E2EBinder'}");
		assertTrue(names(binder.get("cards")).contains("E2E Ponder"));
	}

	public void testDeckAndItsNeeds() {
		JSONObject deck = call("get_deck", "{'name':'E2EDeck'}");
		assertEquals(5, number(deck, "mainDeckCount"));
		assertEquals(2, number(deck, "sideboardCount"));
		JSONObject bolt = named(deck.get("mainDeck"), "E2E Bolt");
		assertEquals("the digital copies do not count", 4, number(bolt, "genuineCopiesOwned"));
		assertEquals(5, number(named(deck.get("mainDeck"), "E2E Ponder"), "proxyCopiesOwned"));

		JSONObject needs = call("get_needs", "{'decks':['E2EDeck']}");
		assertEquals(2, number(needs, "proxiesToPrint"));
		assertEquals(2, number(needs, "genuineToBuy"));
		assertEquals(6, amount(needs, "costToBuy"), CENT);
	}

	public void testCheckingAList() {
		JSONObject result = call("check_deck", "{'cards':[{'name':'E2E Ponder','count':1}],'format':'Modern'}");
		assertEquals(Boolean.FALSE, result.get("legal"));
		assertEquals(1, number(result, "mainDeckCount"));
	}

	public void testListingSets() {
		assertNotNull(call("list_sets", "{}").get("sets"));
	}

	/** Creating adds a list; what was there stays as it was, and a used name or an unknown card creates nothing. */
	public void testCreatingNeverChangesAnExistingList() {
		String binder = call("get_collection", "{'name':'E2EBinder'}").toJSONString();
		String deck = call("get_deck", "{'name':'E2EDeck'}").get("mainDeck").toString();

		call("create_deck", "{'name':'E2ENew','cards':[{'name':'E2E Bolt','count':4}],"
				+ "'sideboard':[{'name':'E2E Relic','count':1}]}");
		JSONObject created = call("get_deck", "{'name':'E2ENew'}");
		assertEquals(Boolean.TRUE, created.get("virtual"));
		assertEquals(4, number(created, "mainDeckCount"));
		assertEquals(1, number(created, "sideboardCount"));
		call("create_collection", "{'name':'E2EWish','cards':[{'name':'E2E Relic','count':2}]}");
		assertNotNull(named(call("list_collections", "{}").get("collections"), "E2EWish"));

		text("create_deck", "{'name':'E2EDeck','cards':[{'name':'E2E Bolt','count':1}]}", true);
		text("create_collection", "{'name':'E2EBinder','cards':[{'name':'E2E Bolt','count':1}]}", true);
		text("create_deck", "{'name':'E2ENothing','cards':[{'name':'E2E No Such Card','count':1}]}", true);
		assertFalse(names(call("list_decks", "{}").get("decks")).contains("E2ENothing"));

		assertEquals(binder, call("get_collection", "{'name':'E2EBinder'}").toJSONString());
		assertEquals(deck, call("get_deck", "{'name':'E2EDeck'}").get("mainDeck").toString());
	}
}
