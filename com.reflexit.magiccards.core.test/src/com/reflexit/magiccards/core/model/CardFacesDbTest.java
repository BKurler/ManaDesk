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
package com.reflexit.magiccards.core.model;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import junit.framework.TestCase;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.exports.ImportUtils;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;
import com.reflexit.magiccards.core.model.xml.XmlCardHolder;
import com.reflexit.unittesting.TestFileUtils;

/**
 * A card of three faces in the card database: only the first face is listed, the filters look at every face, and a
 * copy recorded on another face moves to the first one. Uses the temporary test database.
 */
public class CardFacesDbTest extends TestCase {
	private static final String CARD = "0a1b2c3d-1111-2222-3333-444455556666";
	private IDbCardStore<IMagicCard> db;
	private MagicCard[] faces;

	@Override
	protected void setUp() throws Exception {
		TestFileUtils.resetDb();
		db = DataManager.getInstance().getMagicDBStore();
		faces = new MagicCard[] { face(0, "Smelter", "Creature - Ogre", "Bash it.", "1", "Ann Painter"),
				face(1, "Smelter (split)", "Instant", "Herd the goats.", "", "Bob Brush"),
				face(2, "Smelter (split)", "Land - Cave", "Saw the plank.", "7", "Cy Chalk") };
		for (int i = 0; i < faces.length; i++)
			faces[i].set(MagicCardField.FLIPID, faces[(i + 1) % faces.length].getCardId());
		db.addAll(new ArrayList<IMagicCard>(Arrays.asList(faces)));
	}

	private static MagicCard face(int index, String name, String type, String text, String power, String artist) {
		MagicCard card = new MagicCard();
		card.setCardId(CardFaces.faceId(CARD, index));
		card.setName(name);
		card.setSet("Alpha");
		card.setType(type);
		card.setOracleText(text);
		card.setPower(power);
		card.setArtist(artist);
		card.set(MagicCardField.COLLNUM, index == 0 ? "900" : "900" + (char) ('a' + index));
		if (index > 0)
			card.set(MagicCardField.SIDE, index);
		return card;
	}

	public void testOnlyTheFirstFaceIsListed() {
		List<String> listed = new ArrayList<>();
		for (IMagicCard card : db) {
			if (card.getName().startsWith("Smelter"))
				listed.add(card.getCardId());
		}
		assertEquals(Arrays.asList(CARD), listed);
		assertEquals(1, db.getCandidates("Smelter").size());
		assertTrue(db.getCandidates("Smelter (split)").isEmpty());
		assertSame("still reached by its id", faces[2], db.getCard(faces[2].getCardId()));
	}

	public void testTheSizeLeavesTheOtherFacesOut() {
		int listed = 0;
		for (Object card : db) {
			if (card != null)
				listed++;
		}
		assertEquals(listed, db.size());
	}

	public void testTheSetFileKeepsEveryFace() throws Exception {
		File file = new File(XmlCardHolder.getDbFolder(), Location.createLocationFromSet("Alpha").getBaseFileName());
		String xml = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
		assertTrue(xml.contains(faces[1].getCardId()));
		assertTrue(xml.contains(faces[2].getCardId()));
	}

	public void testTheFacesFlipInTurn() {
		assertEquals(Arrays.asList(faces[1], faces[2]), CardFaces.otherFaces(faces[0]));
		assertEquals(Arrays.asList(faces[2], faces[0]), CardFaces.otherFaces(faces[1]));
	}

	private boolean found(FilterField field, String value) {
		HashMap<String, String> map = new HashMap<>();
		map.put(field.getPrefConstant(), value);
		MagicCardFilter filter = new MagicCardFilter();
		filter.update(map);
		return !filter.isFiltered(faces[0]);
	}

	public void testTheFiltersLookAtEveryFace() {
		assertTrue("third face rules text", found(FilterField.TEXT_LINE, "plank"));
		assertTrue("third face type", found(FilterField.TYPE_LINE, "Cave"));
		assertTrue("third face power", found(FilterField.POWER, "7:7"));
		assertTrue("third face artist", found(FilterField.ARTIST, "Chalk"));
		assertFalse(found(FilterField.POWER, "3:4"));
		assertFalse(found(FilterField.ARTIST, "Nobody"));
	}

	public void testAnExcludedWordMustBeOnNoFace() {
		assertFalse("the second face has it", found(FilterField.TEXT_NOT_1, "goats"));
		assertFalse("the second face has it", found(FilterField.ARTIST, "-Brush"));
		assertTrue(found(FilterField.ARTIST, "-Nobody"));
	}

	public void testAFileNamingAFaceWithItsLayoutImportsTheCard() {
		MagicCard row = new MagicCard();
		row.setName("Smelt // Herd (split)");
		row.setSet("Alpha");
		MagicCard first = new MagicCard();
		first.setCardId("1a2b3c4d-1111-2222-3333-444455556666");
		first.setName("Smelt // Herd");
		first.setSet("Alpha");
		first.set(MagicCardField.COLLNUM, "901");
		db.add(first);
		MagicCard found = ImportUtils.findRef(row, db);
		assertNotNull(found);
		assertEquals(first.getCardId(), found.getCardId());
	}

	public void testACopyOfAnotherFaceMovesToTheFirstOne() {
		MagicCardPhysical copy = new MagicCardPhysical(faces[2], Location.NO_WHERE);
		DataManager.getInstance().reconcile(Arrays.asList(copy));
		assertEquals(CARD, copy.getCardId());

		MagicCardPhysical other = new MagicCardPhysical(faces[1], Location.NO_WHERE);
		assertEquals(CARD, DataManager.getInstance().resolve(other, db).getCardId());
		assertEquals(CARD, DataManager.getInstance().resolve(faces[1], db).getCardId());
	}
}
