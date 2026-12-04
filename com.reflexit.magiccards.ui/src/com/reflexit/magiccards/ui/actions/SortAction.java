package com.reflexit.magiccards.ui.actions;

import java.util.function.Consumer;

import org.eclipse.jface.action.Action;

import com.reflexit.magiccards.core.model.GroupOrder;
import com.reflexit.magiccards.core.model.SortOrder;
import com.reflexit.magiccards.core.model.abs.ICardField;

public class SortAction extends Action {
	private ICardField sortField;
	private String name;
	private SortOrder sortOrder;
	private Consumer<SortOrder> callback;
	private GroupOrder groupOrder;
	/** For the "Unsorted" entries (no sort field): show the entry order backwards. */
	protected boolean newestFirst;

	public SortAction(String name, ICardField sortField, SortOrder porder, GroupOrder primary,
			Consumer<SortOrder> run) {
		this(name, sortField, porder, primary, run, Action.AS_PUSH_BUTTON);
	}

	protected SortAction(String name, ICardField sortField, SortOrder porder, GroupOrder primary,
			Consumer<SortOrder> run, int style) {
		super(name, style);
		this.sortField = sortField;
		this.name = name;
		this.sortOrder = porder == null ? new SortOrder() : porder;
		this.callback = run;
		this.groupOrder = primary;
		update();
	}

	public final SortOrder getSortOrder() {
		return sortOrder;
	}

	public Consumer<SortOrder> getCallback() {
		return callback;
	}

	public final ICardField getSortField() {
		return sortField;
	}

	@Override
	public void run() {
		if (sortField == null) {
			sortOrder.clear();
			if (newestFirst)
				sortOrder.setNewestFirst(true);
		} else {
			boolean newOrder = !sortOrder.isAccending(sortField);
			sortOrder.setSortField(sortField, newOrder);
		}
		if (groupOrder != null)
			groupOrder.sortByGroupOrder(sortOrder);
		if (sortField == null && newestFirst && sortOrder.isEmpty())
			sortOrder.setNewestFirst(true);
		if (getCallback() != null)
			getCallback().accept(sortOrder);
	}

	public void update() {
		ICardField sf = getSortField();
		if (sf == null)
			return;
		boolean acc = getSortOrder().isAccending(sf);
		int pos = getSortOrder().getPosition(sf);
		int gpos = groupOrder == null ? -1 : groupOrder.getPosition(sf);
		String g = gpos == -1 ? (pos >= 0 ? pos + "" : "") : (gpos + 1) + "";
		if (!g.isEmpty()) {
			String sortLabel = (acc ? "ACC" : "DEC");
			setText(name + " (#" + g + " " + (gpos >= 0 ? " Group " : "") + sortLabel + ")");
		} else
			setText(name);
	}

	public void force() {
		run();
	}
}
