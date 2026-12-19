package com.reflexit.magiccards.core.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardField;

public class MagicCardGame extends AbstractMagicCard implements IMagicCard {
	public enum MagicCardGameField implements ICardField {
		ZONE,
		TAPPED,
		DRAWID,
		NOTE,
		COUNTERS,
		/** a token or an emblem made during the game: it is not a card of the deck */
		TOKEN,
		EMBLEM,
		/** when the card arrived in the graveyard or the exile: the last to arrive is on top of the pile */
		ARRIVAL;
		@Override
		public boolean isTransient() {
			return true;
		}

		@Override
		public String getLabel() {
			String name = name();
			name = name.charAt(0) + name.substring(1).toLowerCase(Locale.ENGLISH);
			name = name.replace('_', ' ');
			return name;
		}

		@Override
		public Object aggregateValueOf(ICard card) {
			return card.get(this);
		}
	};

	public enum Zone {
		BATTLEFIELD,
		HAND,
		SCRY,
		STACK,
		GRAVEYARD,
		EXILE,
		LIBRARY,
		SIDEBOARD;
		public String getLabel() {
			String name = name();
			name = name.charAt(0) + name.substring(1).toLowerCase(Locale.ENGLISH);
			name = name.replace('_', ' ');
			return name;
		}
	}

	private MagicCard card;
	private HashMap<ICardField, Object> properties;

	public MagicCardGame(IMagicCard elem) {
		card = elem.getBase();
		properties = new HashMap<ICardField, Object>(3);
		set(MagicCardGameField.ZONE, Zone.LIBRARY);
	}

	@Override
	public MagicCard getBase() {
		return card;
	}

	@Override
	public Object get(ICardField field) {
		if (field instanceof MagicCardGameField)
			return properties.get(field);
		return card.get(field);
	}

	@Override
	public boolean set(ICardField field, Object value) {
		if (field instanceof MagicCardGameField) {
			if (value == null)
				properties.remove(field);
			else
				properties.put(field, value);
			return true;
		} else
			return card.set(field, value);
	}

	@Override
	public void setLocation(Location location) {
		throw new UnsupportedOperationException();
	}

	@Override
	public String getName() {
		return card.getName();
	}

	public Zone getZone() {
		return (Zone) get(MagicCardGameField.ZONE);
	}

	public void setZone(Zone zone) {
		if (getZone() != zone) {
			set(MagicCardGameField.ZONE, zone);
			setTapped(false);
			clearCounters(); // counters stay on a card only where they were put
		}
	}

	public void setTapped(boolean value) {
		if (value)
			set(MagicCardGameField.TAPPED, value);
		else
			set(MagicCardGameField.TAPPED, null);
	}

	public boolean isTapped() {
		return getBoolean(MagicCardGameField.TAPPED);
	}

	/** @return the counters on this card (name -> how many, at least 1), in the order they were added; never null */
	@SuppressWarnings("unchecked")
	public Map<String, Integer> getCounters() {
		Object o = properties.get(MagicCardGameField.COUNTERS);
		if (o == null)
			return Collections.emptyMap();
		return Collections.unmodifiableMap((Map<String, Integer>) o);
	}

	public int getCounter(String name) {
		Integer n = getCounters().get(name);
		return n == null ? 0 : n;
	}

	/**
	 * Adds (or, when negative, removes) counters of a kind; the count never goes under zero and a kind with no
	 * counter left is dropped.
	 */
	@SuppressWarnings("unchecked")
	public void addCounter(String name, int delta) {
		if (name == null || name.isEmpty() || delta == 0)
			return;
		int n = Math.max(0, getCounter(name) + delta);
		Object o = properties.get(MagicCardGameField.COUNTERS);
		Map<String, Integer> map = o == null ? new LinkedHashMap<String, Integer>() : (Map<String, Integer>) o;
		if (n == 0)
			map.remove(name);
		else
			map.put(name, n);
		if (map.isEmpty())
			properties.remove(MagicCardGameField.COUNTERS);
		else
			properties.put(MagicCardGameField.COUNTERS, map);
	}

	/** Sets how many counters of a kind the card has; zero removes them. */
	public void setCounter(String name, int count) {
		addCounter(name, Math.max(0, count) - getCounter(name));
	}

	public void removeCounters(String name) {
		addCounter(name, -getCounter(name));
	}

	public void clearCounters() {
		properties.remove(MagicCardGameField.COUNTERS);
	}

	public boolean hasCounters() {
		return !getCounters().isEmpty();
	}

	/** A land card (a token is not): a land is played, it does not use the stack. */
	public boolean isLand() {
		return !isToken() && typeHas(getType(), "Land");
	}

	/**
	 * A card that stays on the battlefield once it resolves from the stack: everything but an instant or a sorcery,
	 * which go to the graveyard.
	 */
	public boolean isPermanentCard() {
		return !(typeHas(getType(), "Instant") || typeHas(getType(), "Sorcery"));
	}

	static boolean typeHas(String type, String word) {
		return type != null && type.contains(word);
	}

	/** A token (or an emblem) made during the game: it exists only on the battlefield. */
	public boolean isToken() {
		return getBoolean(MagicCardGameField.TOKEN);
	}

	public boolean isEmblem() {
		return getBoolean(MagicCardGameField.EMBLEM);
	}

	/** Marks this card as a token made during the game, or as an emblem. */
	public void setToken(boolean emblem) {
		set(MagicCardGameField.TOKEN, true);
		if (emblem)
			set(MagicCardGameField.EMBLEM, true);
	}

	public int getArrival() {
		return getInt(MagicCardGameField.ARRIVAL);
	}

	public void setArrival(int i) {
		set(MagicCardGameField.ARRIVAL, i);
	}

	public int getDrawId() {
		return getInt(MagicCardGameField.DRAWID);
	}

	public void setDrawId(int i) {
		set(MagicCardGameField.DRAWID, i);
	}

	@Override
	public String toString() {
		return card.getName() + " " + properties;
	}
}
