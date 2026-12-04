package com.reflexit.magiccards.ui.actions;

import java.util.function.Consumer;

import org.eclipse.jface.action.Action;

import com.reflexit.magiccards.core.model.GroupOrder;
import com.reflexit.magiccards.core.model.SortOrder;
import com.reflexit.magiccards.core.model.abs.ICardField;

/**
 * No column sort: the cards keep their entry order. In a deck / collection list the Sort By
 * menu offers it as a radio pair: oldest first (the order the cards were added) and newest
 * first (that order backwards, the latest added card at the top). Every other list has a
 * "Default order" entry instead: its usual sort (a chain of columns, the first one is the
 * main one), or, when the list orders its rows itself, no column sort at all.
 */
public class UnsortAction extends SortAction {
	public static final String OLDEST_FIRST = "Unsorted (oldest first)";
	public static final String NEWEST_FIRST = "Unsorted (newest first)";
	public static final String DEFAULT_ORDER = "Default order";
	private final boolean radio;
	/** For "Default order": the columns the list is sorted by, all ascending, main one first; else {@code null}. */
	private ICardField[] defaultFields;
	private boolean defaultLabel;

	/** The plain "Unsort" entry. */
	public UnsortAction(SortOrder order, GroupOrder groupOrder, Consumer<SortOrder> update) {
		super("Unsort", null, order, groupOrder, update);
		this.radio = false;
	}

	/**
	 * The "Default order" entry of a list that has no entry order worth showing: sorts by
	 * {@code defaultFields}, ascending, the first one being the main sort. With no fields the
	 * entry is "Default order" when {@code defaultLabel} is true (Printings, Instances: the list
	 * orders its rows itself, the entry only clears the sort), else the plain "Unsort".
	 */
	public UnsortAction(SortOrder order, GroupOrder groupOrder, Consumer<SortOrder> update,
			ICardField[] defaultFields, boolean defaultLabel) {
		super(defaultLabel ? DEFAULT_ORDER : "Unsort", null, order, groupOrder, update);
		this.radio = false;
		this.defaultFields = defaultFields == null || defaultFields.length == 0 ? null : defaultFields;
		this.defaultLabel = defaultLabel;
	}

	/** The saved text of the default sort {@code fields} (the form of the sort preference). */
	public static String defaultSortString(ICardField[] fields) {
		SortOrder def = new SortOrder();
		applyDefaultSort(def, fields);
		return def.getStringValue();
	}

	/** True when {@code order} is already the default one: no sort, or exactly {@code fields}, ascending. */
	public static boolean isDefaultSort(SortOrder order, ICardField[] fields) {
		if (fields == null || fields.length == 0)
			return order.isEmpty() && !order.isNewestFirst();
		return defaultSortString(fields).equals(order.getStringValue());
	}

	/** Puts {@code order} in the default state: no sort, or {@code fields} ascending, the first one being the main sort. */
	public static void applyDefaultSort(SortOrder order, ICardField[] fields) {
		order.clear();
		if (fields == null)
			return;
		// the last sort added is the main one
		for (int i = fields.length - 1; i >= 0; i--)
			order.setSortField(fields[i], true);
	}

	@Override
	public void run() {
		if (defaultFields == null) {
			super.run();
			return;
		}
		applyDefaultSort(getSortOrder(), defaultFields);
		if (getCallback() != null)
			getCallback().accept(getSortOrder());
	}

	/** One of the "Unsorted (oldest first)" / "Unsorted (newest first)" radio entries. */
	public UnsortAction(SortOrder order, GroupOrder groupOrder, Consumer<SortOrder> update, boolean newestFirst) {
		super(newestFirst ? NEWEST_FIRST : OLDEST_FIRST, null, order, groupOrder, update, Action.AS_RADIO_BUTTON);
		this.radio = true;
		this.newestFirst = newestFirst;
		SortOrder o = getSortOrder();
		setChecked(o.isEmpty() && o.isNewestFirst() == newestFirst);
	}

	@Override
	public String getToolTipText() {
		if (defaultFields != null)
			return "Back to the default order: sorted by " + describe(defaultFields);
		if (defaultLabel)
			return "Back to this list's default order";
		if (!radio)
			return "Restore default sorting order";
		return newestFirst ? "No sort: the latest added cards at the top"
				: "No sort: the cards in the order they were added (the latest at the end)";
	}

	/** "name, then release date, then set": the columns of a default sort, main one first. */
	public static String describe(ICardField[] fields) {
		StringBuilder sb = new StringBuilder();
		for (ICardField f : fields) {
			if (sb.length() > 0)
				sb.append(", then ");
			sb.append(f.getLabel().toLowerCase());
		}
		return sb.toString();
	}
}
