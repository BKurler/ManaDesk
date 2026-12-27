/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *    Rémi Dutil (2026) - ability groups / stats from the card's Scryfall keywords (Abilities.of)
 *    Rémi Dutil (2026) - buildGameChangers() / buildManaSources() for the deck info; printingsByOracleId()
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - removed an unused local variable
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - max repeats of a deck count the main deck and sideboard together
 *     Rémi Dutil (2026) - repeats leave out the cards whose text allows more copies (Relentless Rats)
 *     Rémi Dutil (2026) - buildDeckColors(): the colors of a main deck and its sideboard together
 *******************************************************************************/
package com.reflexit.magiccards.core.model.utils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.locale.CardText;
import com.reflexit.magiccards.core.model.Abilities;
import com.reflexit.magiccards.core.model.CardGroup;
import com.reflexit.magiccards.core.model.CardTypes;
import com.reflexit.magiccards.core.model.Colors;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardCountable;
import com.reflexit.magiccards.core.model.abs.ICardGroup;
import com.reflexit.magiccards.core.model.storage.ICardStore;

/**
 * @author Alena
 *
 */
public final class CardStoreUtils {
	private static final String OTHERS = "Others";

	public synchronized static CardStoreUtils getInstance() {
		if (instance == null)
			instance = new CardStoreUtils();
		return instance;
	}

	public static CardStoreUtils instance;
	private static CardTypes MTYPES = CardTypes.getInstance();

	private CardStoreUtils() {
	}

	public static ICardGroup buildManaCurveGroup(Iterable<?> iterable) {
		CardGroup manaNode = new CardGroup(MagicCardField.COST, "Mana Curve");
		CardGroup zeroNode = new CardGroup(MagicCardField.COST, "0");
		CardGroup oneNode = new CardGroup(MagicCardField.COST, "1");
		CardGroup twoNode = new CardGroup(MagicCardField.COST, "2");
		CardGroup threeNode = new CardGroup(MagicCardField.COST, "3");
		CardGroup fourNode = new CardGroup(MagicCardField.COST, "4");
		CardGroup fiveNode = new CardGroup(MagicCardField.COST, "5");
		CardGroup sixNode = new CardGroup(MagicCardField.COST, "6");
		CardGroup sevenOrMoreNode = new CardGroup(MagicCardField.COST, "7+");
		CardGroup[] cardGroups = { zeroNode, oneNode, twoNode, threeNode, fourNode, fiveNode, sixNode,
				sevenOrMoreNode };
		for (Iterator<?> iterator = iterable.iterator(); iterator.hasNext();) {
			IMagicCard elem = (IMagicCard) iterator.next();
			int cost = elem.getCmc();
			if (elem.getCost() == null || elem.getCost().length() == 0)
				continue; // land
			else if (cost < 7 && cost >= 0)
				cardGroups[cost].add(elem);
			else if (cost >= 7)
				cardGroups[7].add(elem);
		}
		ICardGroup root = new CardGroup(MagicCardField.COST, ""); //$NON-NLS-1$
		for (CardGroup cardGroup : cardGroups) {
			manaNode.add(cardGroup);
		}
		root.add(manaNode);
		return root;
	}

	public static String buildColors(Iterable<?> store) {
		String res = "";
		if (store == null)
			return res;
		HashSet<String> colors = new HashSet<String>();
		for (Object element : store) {
			IMagicCard elem = (IMagicCard) element;
			String cost = elem.getCost();
			if (cost == null || cost.isEmpty())
				continue;
			Collection<String> colorIdentify = Colors.getColorPresense(cost);
			if (colorIdentify.isEmpty())
				colors.add(Colors.ManaColor.COLORLESS.tag());
			else
				colors.addAll(colorIdentify);
		}
		for (String tag : Colors.sortTags(colors)) {
			res += "{" + tag + "}";
		}
		return res;
	}

	/** {@link #buildColors} of a deck: main deck and sideboard together. */
	public static String buildDeckColors(Iterable<?> main, Iterable<?> sideboard) {
		List<Object> all = new ArrayList<>();
		if (main != null)
			for (Object card : main)
				all.add(card);
		if (sideboard != null)
			for (Object card : sideboard)
				all.add(card);
		return buildColors(all);
	}

	public static ICardGroup buildCreatureGroups(Iterable<?> iterable) {
		CardGroup unknownNode = new CardGroup(MagicCardField.TYPE, CardText.Type_Unknown);
		CardGroup creatureNode = new CardGroup(MagicCardField.TYPE, CardText.Type_Creature);
		for (Iterator<?> iterator = iterable.iterator(); iterator.hasNext();) {
			IMagicCard elem = (IMagicCard) iterator.next();
			try {
				String type = elem.getType();
				if (type == null) {
					unknownNode.add(elem);
					continue;
				}
				if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Creature)) {
					String subAnsSuperTypes[] = type.split("[:-]+", 2); // : in
																		// french
					String creatureSuperType = subAnsSuperTypes[0].trim();
					String creatureSubType = subAnsSuperTypes.length > 1 ? subAnsSuperTypes[1].trim() : "";
					if (!creatureSuperType.isEmpty()) {
						CardGroup superCardGroup = creatureNode.getSubGroup(creatureSuperType);
						if (superCardGroup == null) {
							superCardGroup = new CardGroup(MagicCardField.TYPE, creatureSuperType);
							creatureNode.add(superCardGroup);
						}
						if (!creatureSubType.isEmpty()) {
							String subTypes[] = creatureSubType.split("[ ,]+");
							for (int i = 0; i < subTypes.length; i++) {
								String key = subTypes[i];
								CardGroup subTypeCardGroup = superCardGroup.getSubGroup(key);
								if (subTypeCardGroup == null) {
									subTypeCardGroup = new CardGroup(MagicCardField.TYPE, key);
									superCardGroup.add(subTypeCardGroup);
								}
								subTypeCardGroup.add(elem);
							}
						} else {
							superCardGroup.add(elem);
						}
					} else {
						creatureNode.add(elem);
					}
				}
			} catch (Exception e) {
				unknownNode.add(elem);
			}
		}
		ICardGroup root = new CardGroup(MagicCardField.TYPE, ""); //$NON-NLS-1$
		root.add(creatureNode);
		if (unknownNode.getCount() > 0)
			root.add(unknownNode);
		return root;
	}

	public static class Pair {
		public String key;
		public int value;

		public Pair(String key, int value) {
			super();
			this.key = key;
			this.value = value;
		}
	}

	public static Map<String, Integer> top(int n, HashMap<String, Integer> stats) {
		List<Pair> list = new ArrayList<Pair>();
		for (Iterator<String> iterator = stats.keySet().iterator(); iterator.hasNext();) {
			String key = iterator.next();
			if (!key.equals(OTHERS)) {
				list.add(new Pair(key, stats.get(key)));
			}
		}
		Collections.sort(list, new Comparator<Pair>() {
			@Override
			public int compare(Pair o1, Pair o2) {
				return o2.value - o1.value;
			}
		});
		LinkedHashMap<String, Integer> res = new LinkedHashMap<String, Integer>();
		int i = 0;
		Integer iothers = stats.get(OTHERS);
		int others = iothers == null ? 0 : iothers;
		for (Iterator<?> iterator = list.iterator(); iterator.hasNext(); i++) {
			Pair pair = (Pair) iterator.next();
			if (i < n)
				res.put(pair.key, pair.value);
			else
				others += pair.value;
		}
		if (others > 0)
			res.put(OTHERS, others);
		return res;
	}

	public static HashMap<String, Integer> buildCreatureStats(ICardStore<?> store) {
		HashMap<String, Integer> subCreaturesCount = new HashMap<String, Integer>();
		for (Iterator<?> iterator = store.iterator(); iterator.hasNext();) {
			IMagicCard elem = (IMagicCard) iterator.next();
			int count = 1;
			try {
				String type = elem.getType();
				if (type == null) {
					continue;
				}
				if (elem instanceof ICardCountable) {
					count = ((ICardCountable) elem).getCount();
				}
				if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Creature)) {
					String subAnsSuperTypes[] = type.split("[:-]+", 2); // : in
																		// french
					String creatureSubType = subAnsSuperTypes.length > 1 ? subAnsSuperTypes[1].trim() : "";
					if (!creatureSubType.isEmpty()) {
						String subTypes[] = creatureSubType.split("[ ,]+");
						for (int i = 0; i < subTypes.length; i++) {
							String key = subTypes[i];
							inc(subCreaturesCount, key, count);
						}
					} else {
						inc(subCreaturesCount, OTHERS, count);
					}
				}
			} catch (Exception e) {
				MagicLogger.log(e);
			}
		}
		return subCreaturesCount;
	}

	private static void inc(HashMap<String, Integer> subCreaturesCount, String key, int count) {
		if (!subCreaturesCount.containsKey(key)) {
			subCreaturesCount.put(key, count);
		} else {
			subCreaturesCount.put(key, subCreaturesCount.get(key) + count);
		}
	}

	/**
	 * mana curve is array 0 .. 7 of card counts, where non-land is counted,
	 * arr[7] - is 7+
	 *
	 * @param store
	 * @return mana curve for given store
	 */
	public static int[] buildManaCurveStats(ICardStore<?> store) {
		int bars[] = new int[8];
		for (Iterator<?> iterator = store.iterator(); iterator.hasNext();) {
			IMagicCard elem = (IMagicCard) iterator.next();
			int cost = elem.getCmc();
			if (elem.getCost().length() == 0)
				continue; // land
			int count;
			if (elem instanceof ICardCountable) {
				count = ((ICardCountable) elem).getCount();
			} else {
				count = 1;
			}
			if (cost < 7 && cost >= 0)
				bars[cost] += count;
			else if (cost >= 7)
				bars[7] += count;
		}
		return bars;
	}

	public static ICardGroup buildSpellColorGroups(Iterable<?> store) {
		CardGroup colorNode = new CardGroup(MagicCardField.COST, "Color");
		for (Object element : store) {
			IMagicCard elem = (IMagicCard) element;
			if (isLand(elem))
				continue;
			String scost = elem.getCost();
			String name = Colors.getColorName(scost);
			colorNode.addToSubGroup(name, elem);
		}
		ICardGroup root = new CardGroup(MagicCardField.COST, ""); //$NON-NLS-1$
		root.add(colorNode);
		return root;
	}

	public static boolean isLand(IMagicCard elem) {
		return elem.getType() == null || MTYPES.hasType(elem, CardTypes.TYPES.Type_Land);
	}

	public static HashMap<String, Integer> countStats(ICardGroup group) {
		HashMap<String, Integer> groupsList = new HashMap<String, Integer>();
		for (ICard elem : group) {
			int count = 1;
			if (elem instanceof ICardCountable) {
				count = ((ICardCountable) elem).getCount();
			}
			groupsList.put(elem.getName(), count);
		}
		return groupsList;
	}

	public static HashMap<String, Integer> buildSpellColorStats(Iterable<?> store) {
		return countStats((ICardGroup) buildSpellColorGroups(store).getChildAtIndex(0));
	}

	public static CardGroup buildTypeGroups(Iterable<?> iterable) {
		CardGroup typeNode = new CardGroup(MagicCardField.TYPE, "Type");
		CardGroup landNode = new CardGroup(MagicCardField.TYPE, CardText.Type_Land);
		typeNode.add(landNode);
		CardGroup unknownNode = new CardGroup(MagicCardField.TYPE, CardText.Type_Unknown);
		CardGroup basic = new CardGroup(MagicCardField.TYPE, CardText.Type_Basic);
		landNode.add(basic);
		CardGroup nonbasic = new CardGroup(MagicCardField.TYPE, CardText.Type_Non_Basic);
		landNode.add(nonbasic);
		CardGroup noncreatureNode = new CardGroup(MagicCardField.TYPE, CardText.Type_Non_Creature);
		typeNode.add(noncreatureNode);
		CardGroup creatureNode = new CardGroup(MagicCardField.TYPE, CardText.Type_Creature);
		typeNode.add(creatureNode);
		CardGroup instant = new CardGroup(MagicCardField.TYPE, CardText.Type_Instant);
		noncreatureNode.add(instant);
		CardGroup sorcery = new CardGroup(MagicCardField.TYPE, CardText.Type_Sorcery);
		noncreatureNode.add(sorcery);
		CardGroup ench = new CardGroup(MagicCardField.TYPE, CardText.Type_Enchantment);
		noncreatureNode.add(ench);
		CardGroup artifact = new CardGroup(MagicCardField.TYPE, CardText.Type_Artifact);
		noncreatureNode.add(artifact);
		CardGroup walker = new CardGroup(MagicCardField.TYPE, CardText.Type_Planeswalker);
		noncreatureNode.add(walker);
		for (Iterator<?> iterator = iterable.iterator(); iterator.hasNext();) {
			IMagicCard elem = (IMagicCard) iterator.next();
			try {
				String type = elem.getType();
				if (type == null) {
					unknownNode.add(elem);
					continue;
				}
				if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Land)) {
					if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Basic)) {
						basic.add(elem);
					} else {
						nonbasic.add(elem);
					}
				} else {
					if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Creature)) {
						String trimmedType = elem.getType().trim();
						int subTypeSeparatorPos = trimmedType.indexOf("-");
						String creatureSubTypeText = "";
						String creatureSubSubTypeText = "";
						if (subTypeSeparatorPos >= 0) {
							creatureSubTypeText = trimmedType.substring(0, subTypeSeparatorPos).trim();
							creatureSubSubTypeText = trimmedType.substring(subTypeSeparatorPos + 1).trim();
							int subSubTypeSeparatorPos = creatureSubSubTypeText.indexOf(" ");
							if (subSubTypeSeparatorPos >= 0) {
								creatureSubSubTypeText = creatureSubSubTypeText.substring(0,
										subSubTypeSeparatorPos).trim();
							}
						}
						if (!creatureSubTypeText.isEmpty()) {
							CardGroup subTypeCardGroup = creatureNode.getSubGroup(creatureSubTypeText);
							if (subTypeCardGroup == null) {
								subTypeCardGroup = new CardGroup(MagicCardField.TYPE, creatureSubTypeText);
								creatureNode.add(subTypeCardGroup);
							}
							if (!creatureSubSubTypeText.isEmpty()) {
								CardGroup subSubTypeCardGroup = subTypeCardGroup
										.getSubGroup(creatureSubSubTypeText);
								if (subSubTypeCardGroup == null) {
									subSubTypeCardGroup = new CardGroup(MagicCardField.TYPE,
											creatureSubSubTypeText);
									subTypeCardGroup.add(subSubTypeCardGroup);
								}
								subSubTypeCardGroup.add(elem);
							} else {
								subTypeCardGroup.add(elem);
							}
						} else {
							creatureNode.add(elem);
						}
					} else {
						if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Instant)) {
							instant.add(elem);
						} else if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Enchantment)) {
							ench.add(elem);
						} else if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Sorcery)) {
							sorcery.add(elem);
						} else if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Artifact)) {
							artifact.add(elem);
						} else if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Planeswalker)) {
							walker.add(elem);
						} else {
							unknownNode.add(elem);
						}
					}
				}
			} catch (Exception e) {
				unknownNode.add(elem);
			}
		}
		CardGroup root = new CardGroup(MagicCardField.TYPE, ""); //$NON-NLS-1$

		root.add(typeNode);

		if (unknownNode.getCount() > 0)
			typeNode.add(unknownNode);
		return root;
	}

	public static int[] buildTypeStats(ICardStore<?> store) {
		int bars[] = new int[3]; // land, creatures, non-creatures
		for (Iterator<?> iterator = store.iterator(); iterator.hasNext();) {
			IMagicCard elem = (IMagicCard) iterator.next();
			String type = elem.getType();
			if (type == null)
				continue;
			int count = 1;
			if (elem instanceof ICardCountable) {
				count = ((ICardCountable) elem).getCount();
			}
			if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Land)) {
				bars[0] += count;
			} else if (MTYPES.hasType(elem, CardTypes.TYPES.Type_Creature)) {
				bars[1] += count;
			} else {
				bars[2] += count;
			}
		}
		return bars;
	}

	public static int countCards(Iterable<?> store) {
		int count = 0;
		synchronized (store) {
			for (Object element : store) {
				if (element instanceof ICardCountable) {
					count += ((ICardCountable) element).getCount();
				} else {
					count++;
				}
			}
			return count;
		}
	}

	public static int getManaCost(Iterable<?> store) {
		if (store == null)
			return 0;
		int sum = 0;
		for (Object card : store) {
			IMagicCard elem = (IMagicCard) card;
			int cost = elem.getCmc();
			int count;
			if (elem instanceof ICardCountable) {
				count = ((ICardCountable) elem).getCount();
			} else {
				count = 1;
			}
			sum += cost * count;
		}
		return sum;
	}

	public static int getCount(Iterable<?> store) {
		if (store == null)
			return 0;
		int sum = 0;
		for (Object card : store) {
			IMagicCard elem = (IMagicCard) card;
			int count;
			if (elem instanceof ICardCountable) {
				count = ((ICardCountable) elem).getCount();
			} else {
				count = 1;
			}
			sum += count;
		}
		return sum;
	}

	public static ICardGroup buildAbilityGroups(Iterable<?> iterable) {
		// what Scryfall says each card has (Abilities.of), in sorted order
		Map<String, CardGroup> abilityGroups = new TreeMap<String, CardGroup>(String.CASE_INSENSITIVE_ORDER);
		for (Iterator<?> iterator = iterable.iterator(); iterator.hasNext();) {
			IMagicCard elem = (IMagicCard) iterator.next();
			for (String name : Abilities.of(elem)) {
				CardGroup group = abilityGroups.get(name);
				if (group == null) {
					group = new CardGroup(MagicCardField.TEXT, name);
					abilityGroups.put(name, group);
				}
				group.add(elem);
			}
		}
		ICardGroup root = new CardGroup(MagicCardField.TEXT, ""); //$NON-NLS-1$
		CardGroup abilityNode = new CardGroup(MagicCardField.TEXT, "Ability");
		CardGroup abilityKeywordNode = new CardGroup(MagicCardField.TEXT, "Keyword Ability");
		root.add(abilityNode);
		abilityNode.add(abilityKeywordNode);
		for (CardGroup cardGroup : abilityGroups.values()) {
			abilityKeywordNode.add(cardGroup);
		}
		return root;
	}

	public static HashMap<String, Integer> buildAbilityStats(ICardStore<?> store) {
		HashMap<String, Integer> abilityCount = new HashMap<String, Integer>();
		for (Iterator<?> iterator = store.iterator(); iterator.hasNext();) {
			IMagicCard elem = (IMagicCard) iterator.next();
			int count = 1;
			if (elem instanceof ICardCountable) {
				count = ((ICardCountable) elem).getCount();
			}
			for (String name : Abilities.of(elem)) {
				Integer prev = abilityCount.get(name);
				abilityCount.put(name, prev == null ? count : prev + count);
			}
		}
		return abilityCount;
	}

	/**
	 * The Commander "Game Changers" among the cards (Scryfall's {@code game_changer}
	 * flag), by name, with how many copies there are.
	 */
	public static Map<String, Integer> buildGameChangers(Iterable<? extends IMagicCard> cards) {
		Map<String, Integer> res = new TreeMap<String, Integer>(String.CASE_INSENSITIVE_ORDER);
		for (IMagicCard card : cards) {
			if (!"true".equals(card.get(MagicCardField.GAME_CHANGER)))
				continue;
			Integer prev = res.get(card.getName());
			res.put(card.getName(), (prev == null ? 0 : prev) + countOf(card));
		}
		return res;
	}

	/**
	 * How many cards can produce each kind of mana (W, U, B, R, G, C), counting every
	 * copy - Scryfall's {@code produced_mana}, so a land, a mana rock and a creature
	 * that taps for mana all count. Always has the six keys, in that order.
	 */
	public static Map<String, Integer> buildManaSources(Iterable<? extends IMagicCard> cards) {
		Map<String, Integer> res = new LinkedHashMap<String, Integer>();
		for (String tag : new String[] { "W", "U", "B", "R", "G", "C" })
			res.put(tag, 0);
		for (IMagicCard card : cards) {
			Object produced = card.get(MagicCardField.PRODUCED_MANA);
			if (produced == null)
				continue;
			int count = countOf(card);
			for (String tag : res.keySet().toArray(new String[0])) {
				if (produced.toString().contains("{" + tag + "}"))
					res.put(tag, res.get(tag) + count);
			}
		}
		return res;
	}

	private static int countOf(IMagicCard card) {
		return card instanceof ICardCountable ? ((ICardCountable) card).getCount() : 1;
	}

	/**
	 * Every printing of a card: all the cards that share its oracle id (Scryfall's id for
	 * "this card", the same whatever the printing's set, language or name spelling).
	 * Used instead of matching on the card name, which fails when a name changes or two
	 * different cards share one.
	 *
	 * @param all the card database (or any collection of cards)
	 * @return the matches in the order met; empty when {@code oracleId} is null or unknown
	 */
	public static List<IMagicCard> printingsByOracleId(Iterable<? extends IMagicCard> all, String oracleId) {
		List<IMagicCard> res = new ArrayList<IMagicCard>();
		if (oracleId == null || oracleId.isEmpty())
			return res;
		for (IMagicCard card : all) {
			if (oracleId.equals(card.get(MagicCardField.ORACLE_ID)))
				res.add(card);
		}
		return res;
	}

	public static int getMaxRepeats(Iterable<?> store) {
		CountersMap buildRepeats = buildRepeats(store, null);
		return buildRepeats.max();
	}

	public static CountersMap buildRepeats(Iterable<?> store, CountersMap nameToCount) {
		if (nameToCount == null)
			nameToCount = new CountersMap();
		if (store != null) {
			for (Object card : store) {
				if (card instanceof IMagicCard && card instanceof ICardCountable) {
					IMagicCard mc = (IMagicCard) card;
					// basic lands, and cards whose text says how many a deck can have
					if (Format.ownCopyLimit(mc.getBase()) >= 0) {
						continue;
					}
					nameToCount.inc(mc.getName(), ((ICardCountable) mc).getCount());
				}
			}
		}
		return nameToCount;
	}

	public static CardGroup buildGroup(ICardStore<IMagicCard> mainStore, ICardStore<IMagicCard> sideboardStore) {
		CardGroup group = new CardGroup(MagicCardField.ID, "...");
		group.addAll(mainStore);
		group.addAll(sideboardStore);
		return group;
	}

	public static class CardStats {
		public int mainCount;
		public int sideboardCount;
		public String mainColors;
		public String sideboardColors;
		public int maxRepeats;

		public CardStats(ICardStore<IMagicCard> store) {
			super();
			calculate(store);
		}

		private void calculate(ICardStore<IMagicCard> store) {
			Location location = store.getLocation();
			Location sideboard = location.toSideboard();
			ICardStore<IMagicCard> sideboardStore = DataManager.getInstance().getCardStore(sideboard);
			ICardStore<IMagicCard> mainStore = DataManager.getInstance().getCardStore(location.toMainDeck());
			if (mainStore == null)
				mainStore = store;
			sideboardCount = getCount(sideboardStore);
			mainCount = getCount(mainStore);
			mainColors = CardStoreUtils.buildColors(mainStore);
			sideboardColors = CardStoreUtils.buildColors(sideboardStore);
			// a card's copies in the main deck and the sideboard count together
			maxRepeats = CardStoreUtils.buildRepeats(sideboardStore, buildRepeats(mainStore, null)).max();
		}
	}
}
