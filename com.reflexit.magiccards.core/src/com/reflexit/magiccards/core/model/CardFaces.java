/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - any number of faces chained in a ring; second faces are hidden everywhere
 *******************************************************************************/
package com.reflexit.magiccards.core.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.storage.ICardStore;

/**
 * Cards with several faces (transform, adventure, split...): the database holds one entry for each face, but only the
 * first one is a card that can be listed and collected. Each entry's flip id is the next face's id, the last one
 * pointing back to the first.
 */
public final class CardFaces {
	private static final Pattern SCRYFALL_ID = Pattern
			.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

	private CardFaces() {
	}

	/**
	 * The id of a face of a card: the card's own for the first one, {@code -id} for the second (as it always was),
	 * {@code -3-id}, {@code -4-id}... for the next ones.
	 *
	 * @param index 0 for the first face
	 */
	public static String faceId(String cardId, int index) {
		if (index == 0)
			return cardId;
		if (index == 1)
			return "-" + cardId;
		return "-" + (index + 1) + "-" + cardId;
	}

	/**
	 * Whether this entry is another face than the first one of a card. It is linked to the other faces; a letter in
	 * the collector number alone is not enough (old sets number their art variants 1a, 1b).
	 */
	public static boolean isBackFace(IMagicCard card) {
		if (card.getFlipId() == null)
			return false;
		String id = card.getCardId();
		if (id != null) {
			if (id.startsWith("-"))
				return true;
			// a first face from Scryfall, even when its own collector number ends in "b"
			if (SCRYFALL_ID.matcher(id).matches())
				return false;
		}
		return card.getSide() > 0;
	}

	/** The other faces of a card, in flip order from this one; empty for a card of one face. */
	public static List<IMagicCard> otherFaces(IMagicCard card, Function<String, ? extends IMagicCard> lookup) {
		List<IMagicCard> res = new ArrayList<>(1);
		Set<String> seen = new HashSet<>();
		seen.add(card.getCardId());
		String next = card.getFlipId();
		while (next != null && !next.isEmpty() && seen.add(next)) {
			IMagicCard face = lookup.apply(next);
			if (face == null)
				break;
			res.add(face);
			next = face.getFlipId();
		}
		return res;
	}

	/** {@link #otherFaces(IMagicCard, Function)} in the card database. */
	public static List<IMagicCard> otherFaces(IMagicCard card) {
		if (card.getFlipId() == null)
			return new ArrayList<>(0);
		ICardStore<IMagicCard> db = DataManager.getInstance().getMagicDBStore();
		if (db == null)
			return new ArrayList<>(0);
		return otherFaces(card, db::getCard);
	}

	/** The layout that another face's name used to end with: "A // B (transform)". */
	private static final Pattern LAYOUT_NOTE = Pattern.compile(" \\([a-z_]+\\)$");

	/** The name without the layout note of older card databases and the files exported from them. */
	public static String withoutLayoutNote(String name) {
		return name == null ? null : LAYOUT_NOTE.matcher(name).replaceFirst("");
	}

	/**
	 * Where the shown face is in the card's name: its part of "Who // What // When". A face can have more than one
	 * part: each face of an art series card is "A // B" in "A // B // A // B", and the first side of a reversible
	 * card is "A // B" in "A // B // A" (the parts left over go to the first face). The whole name when it has
	 * fewer parts than the card has faces.
	 *
	 * @return start and end offsets in {@code card.getName()}
	 */
	public static int[] shownNamePart(IMagicCard card) {
		return shownNamePart(card, otherFaces(card).size() + 1);
	}

	static int[] shownNamePart(IMagicCard card, int faces) {
		String name = card.getName();
		boolean back = isBackFace(card);
		int end = back ? withoutLayoutNote(name).length() : name.length();
		String[] parts = name.substring(0, end).split(" // ", -1);
		int face = back ? card.getSide() : 0;
		int perFace = parts.length / faces;
		if (faces < 2 || perFace == 0 || face >= faces)
			return new int[] { 0, end };
		int firstSize = parts.length - perFace * (faces - 1);
		int from = face == 0 ? 0 : firstSize + perFace * (face - 1);
		int to = from + (face == 0 ? firstSize : perFace);
		int start = 0;
		for (int i = 0; i < from; i++)
			start += parts[i].length() + " // ".length();
		return new int[] { start, start + String.join(" // ", java.util.Arrays.copyOfRange(parts, from, to)).length() };
	}

	/** The first face of the card: {@code card} itself unless it is another face whose first one is found. */
	public static IMagicCard firstFace(IMagicCard card, Function<String, ? extends IMagicCard> lookup) {
		if (card == null || !isBackFace(card))
			return card;
		for (IMagicCard face : otherFaces(card, lookup)) {
			if (!isBackFace(face))
				return face;
		}
		return card;
	}
}
