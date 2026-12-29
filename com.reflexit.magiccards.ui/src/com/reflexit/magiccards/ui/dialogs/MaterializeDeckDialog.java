/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - F1 opens the help of this window
 *     Rémi Dutil (2026) - the copies a protected (read-only) deck needs are shown as unavailable
 *******************************************************************************/
package com.reflexit.magiccards.ui.dialogs;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.SWTException;
import org.eclipse.swt.custom.BusyIndicator;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.events.SelectionListener;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageDataProvider;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;

import com.reflexit.magiccards.core.MagicException;
import com.reflexit.magiccards.core.model.CardFinish;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.DeckMaterializer;
import com.reflexit.magiccards.core.model.nav.DeckMaterializer.Plan;
import com.reflexit.magiccards.core.model.nav.DeckMaterializer.Requirement;
import com.reflexit.magiccards.core.model.nav.DeckMaterializer.Slot;
import com.reflexit.magiccards.core.model.nav.DeckMaterializer.Source;
import com.reflexit.magiccards.core.sync.CardCache;
import com.reflexit.magiccards.ui.utils.HelpContexts;

/**
 * Where the owned copies of a deck being materialized are chosen. The upper table lists the cards of the deck; the
 * lower one every copy you own of the selected card - any printing and finish, proxies marked - with its image. A
 * card can be filled from as many of them as needed. "Materialize" is available once every card is covered. The
 * dialog only edits the {@link Plan}; the caller applies it.
 */
public class MaterializeDeckDialog extends TitleAreaDialog {
	private static final String TITLE = "Materialize Deck";
	/** Off in the tests: the preview would download card images. */
	static boolean previewImages = true;

	private final Plan plan;
	/** The deck's cards in display order: missing first, then those to choose, then the ready ones. */
	private final List<Requirement> rows;
	private TableViewer cards;
	private TableViewer copies;
	private Group copiesGroup;
	private Canvas preview;
	/** The pictures shown so far, by card id; null when a card has none. Disposed with the dialog. */
	private final Map<String, Image> images = new HashMap<>();
	private final Set<String> loading = new HashSet<>();
	private Label summary;
	private Button onlyOpen;
	private Button addOne;
	private Button removeOne;
	private Button addAll;
	private Button removeAll;
	/** The requirement the lower table shows. */
	private Requirement current;

	public MaterializeDeckDialog(Shell shell, Plan plan) {
		super(shell);
		this.plan = plan;
		plan.chooseObvious();
		rows = new ArrayList<>(plan.getRequirements());
		rows.sort(Comparator.comparingInt(MaterializeDeckDialog::rank)); // stable: by name inside a group
		setShellStyle(getShellStyle() | SWT.RESIZE | SWT.MAX);
	}

	private static int rank(Requirement r) {
		return r.getMissing() > 0 ? 0 : r.isComplete() ? 2 : 1;
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		HelpContexts.attach(shell, this);
		shell.setText(TITLE);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		setTitle("Choose the cards that go into \"" + plan.deck.getName() + "\"");
		setMessage("Select a card of the deck, then say below which of your copies fill it. They are moved out of the"
				+ " lists they are in. This cannot be undone.");
		Composite area = (Composite) super.createDialogArea(parent);
		Composite comp = new Composite(area, SWT.NONE);
		comp.setLayoutData(new GridData(GridData.FILL_BOTH));
		comp.setLayout(new GridLayout(3, false));

		Button rest = push(comp, "Fill the Rest Automatically", () -> {
			plan.chooseRemaining();
			refresh();
		});
		rest.setToolTipText("Keeps your choices and fills the other cards: the printing the deck lists first, then"
				+ " genuine copies before proxies and collections before owned decks.");
		push(comp, "Clear Choices", () -> {
			plan.clearChoices();
			refresh();
		});
		onlyOpen = new Button(comp, SWT.CHECK);
		onlyOpen.setText("Only show cards that are not ready");
		onlyOpen.addSelectionListener(SelectionListener.widgetSelectedAdapter(e -> {
			cards.refresh();
			select();
		}));

		SashForm sash = new SashForm(comp, SWT.VERTICAL);
		GridDataFactory.fillDefaults().span(3, 1).grab(true, true)
				.hint(convertWidthInCharsToPixels(150), convertHeightInCharsToPixels(36)).applyTo(sash);
		createCards(sash);
		createCopies(sash);
		sash.setWeights(new int[] { 4, 5 }); // the lower part holds the card picture

		summary = new Label(comp, SWT.WRAP);
		GridDataFactory.fillDefaults().span(3, 1).grab(true, false).hint(convertWidthInCharsToPixels(80), SWT.DEFAULT)
				.applyTo(summary);

		cards.setInput(rows);
		select();
		return comp;
	}

	private static Button push(Composite parent, String text, Runnable action) {
		Button button = new Button(parent, SWT.PUSH);
		button.setText(text);
		button.addSelectionListener(SelectionListener.widgetSelectedAdapter(e -> action.run()));
		return button;
	}

	private void createCards(Composite parent) {
		Group group = new Group(parent, SWT.NONE);
		group.setText("Cards of the deck");
		group.setLayout(new GridLayout());
		cards = table(group);
		column(cards, "Card", 26, r -> ((Requirement) r).card.getName());
		column(cards, "Printing listed", 30, r -> printing((Requirement) r));
		column(cards, "In", 18, r -> lists((Requirement) r));
		column(cards, "Needed", 11, r -> String.valueOf(((Requirement) r).getNeeded()));
		column(cards, "Selected", 12, r -> String.valueOf(((Requirement) r).getChosen()));
		column(cards, "Proxies", 11, r -> {
			int n = ((Requirement) r).getChosenProxies();
			return n == 0 ? "" : String.valueOf(n);
		});
		column(cards, "Status", 24, r -> status((Requirement) r));
		column(cards, "Selected copies", 60, r -> chosenText((Requirement) r));
		cards.addFilter(new ViewerFilter() {
			@Override
			public boolean select(Viewer v, Object p, Object element) {
				return !onlyOpen.getSelection() || !((Requirement) element).isComplete();
			}
		});
		cards.addSelectionChangedListener(e -> show((Requirement) e.getStructuredSelection().getFirstElement()));
	}

	private void createCopies(Composite parent) {
		copiesGroup = new Group(parent, SWT.NONE);
		copiesGroup.setLayout(new GridLayout(2, false));
		copies = table(copiesGroup);
		Color proxyColor = parent.getDisplay().getSystemColor(SWT.COLOR_DARK_MAGENTA);
		TableViewerColumn use = column(copies, "Use", 7, s -> String.valueOf(((Source) s).getChosen()));
		use.setEditingSupport(new UseEditingSupport());
		copyColumn("Proxy", 9, proxyColor, s -> s.pile.isProxy() ? "PROXY" : "no");
		copyColumn("Printing", 14, proxyColor, MaterializeDeckDialog::matchText);
		copyColumn("Set", 28, proxyColor, s -> s.pile.getSet());
		copyColumn("#", 6, proxyColor, s -> s.pile.getBase().getCollNumber());
		copyColumn("Finish", 10, proxyColor, s -> s.pile.getFinish().getLabel());
		copyColumn("From", 30, proxyColor, s -> listLabel(s.list));
		copyColumn("Free", 10, proxyColor, s -> s.getFree() + " of " + s.available);
		copyColumn("Condition", 14, proxyColor,
				s -> s.pile.getCondition() == null ? "" : String.valueOf(s.pile.getCondition()));
		copyColumn("Comment", 20, proxyColor, s -> s.pile.getComment() == null ? "" : s.pile.getComment());
		copies.addSelectionChangedListener(e -> {
			updateButtons();
			preview.redraw();
		});
		copies.addDoubleClickListener(e -> change(1));

		preview = new Canvas(copiesGroup, SWT.DOUBLE_BUFFERED);
		GridDataFactory.fillDefaults().span(1, 2).grab(false, true)
				.hint(convertWidthInCharsToPixels(42), convertHeightInCharsToPixels(20)).applyTo(preview);
		preview.addPaintListener(e -> paintPreview(e.gc));
		preview.addDisposeListener(e -> images.values().forEach(image -> {
			if (image != null)
				image.dispose();
		}));

		Composite buttons = new Composite(copiesGroup, SWT.NONE);
		buttons.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		GridLayout layout = new GridLayout(4, false);
		layout.marginWidth = 0;
		layout.marginHeight = 0;
		buttons.setLayout(layout);
		addOne = push(buttons, "Add 1", () -> change(1));
		removeOne = push(buttons, "Remove 1", () -> change(-1));
		addAll = push(buttons, "Add All Possible", () -> change(Integer.MAX_VALUE));
		removeAll = push(buttons, "Remove All", () -> change(-Integer.MAX_VALUE));
	}

	private TableViewer table(Composite parent) {
		TableViewer viewer = new TableViewer(parent,
				SWT.BORDER | SWT.SINGLE | SWT.FULL_SELECTION | SWT.V_SCROLL | SWT.H_SCROLL);
		GridDataFactory.fillDefaults().grab(true, true)
				.hint(convertWidthInCharsToPixels(100), convertHeightInCharsToPixels(8)).applyTo(viewer.getControl());
		viewer.getTable().setHeaderVisible(true);
		viewer.getTable().setLinesVisible(true);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		return viewer;
	}

	private TableViewerColumn column(TableViewer viewer, String title, int chars, Function<Object, String> text) {
		return column(viewer, title, chars, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return text.apply(element);
			}
		});
	}

	/** A column of the lower table: a proxy's row is coloured, on top of saying so. */
	private void copyColumn(String title, int chars, Color proxyColor, Function<Source, String> text) {
		column(copies, title, chars, new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				return text.apply((Source) element);
			}

			@Override
			public Color getForeground(Object element) {
				return ((Source) element).pile.isProxy() ? proxyColor : null;
			}
		});
	}

	private TableViewerColumn column(TableViewer viewer, String title, int chars, ColumnLabelProvider labels) {
		TableViewerColumn column = new TableViewerColumn(viewer, SWT.LEFT);
		column.getColumn().setText(title);
		column.getColumn().setWidth(convertWidthInCharsToPixels(chars));
		column.getColumn().setResizable(true);
		column.setLabelProvider(labels);
		return column;
	}

	private class UseEditingSupport extends EditingSupport {
		private final TextCellEditor editor;

		UseEditingSupport() {
			super(copies);
			editor = new TextCellEditor(copies.getTable());
		}

		@Override
		protected CellEditor getCellEditor(Object element) {
			return editor;
		}

		@Override
		protected boolean canEdit(Object element) {
			return true;
		}

		@Override
		protected Object getValue(Object element) {
			return String.valueOf(((Source) element).getChosen());
		}

		@Override
		protected void setValue(Object element, Object value) {
			try {
				current.choose((Source) element, Integer.parseInt(String.valueOf(value).trim()));
			} catch (NumberFormatException e) {
				return; // not a number: keep what was there
			}
			update();
		}
	}

	/** Selects the first card shown, unless the selected one still is. */
	private void select() {
		if (!cards.getStructuredSelection().isEmpty())
			return;
		if (cards.getTable().getItemCount() > 0)
			cards.setSelection(new StructuredSelection(cards.getElementAt(0)), true);
		else
			show(null);
	}

	private void show(Requirement r) {
		current = r;
		if (r == null) {
			copiesGroup.setText("Your copies");
			copies.setInput(new Object[0]);
		} else {
			String none = "";
			if (r.getSources().isEmpty())
				none = " - none" + unavailable(r);
			copiesGroup.setText("Your copies of " + r.card.getName() + none);
			copies.setInput(r.getSources().toArray());
			if (!r.getSources().isEmpty())
				copies.setSelection(new StructuredSelection(r.getSources().get(0)));
		}
		updateButtons();
		preview.redraw();
	}

	private Source selectedCopy() {
		return (Source) ((IStructuredSelection) copies.getSelection()).getFirstElement();
	}

	/** Takes {@code delta} more (or fewer) copies from the selected pile. */
	private void change(int delta) {
		Source source = selectedCopy();
		if (current == null || source == null)
			return;
		long wanted = (long) source.getChosen() + delta;
		current.choose(source, (int) Math.max(0, Math.min(Integer.MAX_VALUE, wanted)));
		update();
	}

	/** After a choice: the labels change, the rows stay where they are. */
	private void update() {
		cards.update(rows.toArray(), null);
		copies.refresh();
		updateState();
		updateButtons();
	}

	/** After many choices at once: the filter is applied again. */
	private void refresh() {
		cards.refresh();
		select();
		update();
	}

	private void updateButtons() {
		Source source = selectedCopy();
		boolean more = source != null && source.getFree() > 0 && !current.isComplete();
		boolean less = source != null && source.getChosen() > 0;
		addOne.setEnabled(more);
		addAll.setEnabled(more);
		removeOne.setEnabled(less);
		removeAll.setEnabled(less);
	}

	private void updateState() {
		summary.setText(summaryText(plan.getNeeded(), plan.getChosen(), plan.getChosenProxies(), plan.getMissing()));
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null)
			ok.setEnabled(plan.isComplete());
	}

	/** The image of the selected copy's printing, or of the deck's card when there is none. */
	private void paintPreview(GC gc) {
		if (!previewImages || current == null)
			return;
		Source source = selectedCopy();
		MagicCard card = (source != null ? source.pile : current.card).getBase();
		String id = card.getCardId();
		if (!images.containsKey(id)) {
			load(card);
			gc.drawText("Loading image...", 0, 0, true);
			return;
		}
		Image image = images.get(id);
		if (image == null) {
			gc.drawText("Image not available", 0, 0, true);
			return;
		}
		Rectangle from = image.getBounds();
		Rectangle to = preview.getClientArea();
		// one point less than the bounds: rounded at some zooms, they can exceed the picture, which SWT refuses
		int fromWidth = Math.max(1, from.width - 1);
		int fromHeight = Math.max(1, from.height - 1);
		double scale = Math.min((double) to.width / fromWidth, (double) to.height / fromHeight);
		int width = (int) (fromWidth * scale);
		int height = (int) (fromHeight * scale);
		gc.setAntialias(SWT.ON);
		gc.setInterpolation(SWT.HIGH);
		gc.drawImage(image, 0, 0, fromWidth, fromHeight, (to.width - width) / 2, 0, width, height);
	}

	/** Reads (or downloads) a card's picture in the background, then repaints. */
	private void load(MagicCard card) {
		String id = card.getCardId();
		if (!loading.add(id))
			return;
		Display display = preview.getDisplay();
		Job job = Job.create("Loading the image of " + card.getName(), monitor -> {
			ImageData data = imageData(card);
			if (display.isDisposed())
				return;
			display.asyncExec(() -> {
				if (preview.isDisposed())
					return;
				// the same full-size data at every display zoom: SWT would otherwise enlarge it (coarsely) on a
				// scaled display, only for it to be shrunk again when drawn
				images.put(id, data == null ? null : new Image(display, (ImageDataProvider) zoom -> data));
				preview.redraw();
			});
		});
		job.setSystem(true);
		job.schedule();
	}

	/**
	 * The picture of a card, from the image cache or downloaded into it. Does blocking I/O: not for the UI thread.
	 *
	 * @return null when there is none (no web, no address, unreadable file)
	 */
	static ImageData imageData(MagicCard card) {
		try {
			return new ImageData(CardCache.downloadAndSaveImage(card, true, false).getPath());
		} catch (IOException | SWTException e) {
			return null;
		}
	}

	static String summaryText(int needed, int chosen, int proxies, int missing) {
		if (needed == 0)
			return "No card needs a copy: press Materialize to make this an owned deck.";
		String text = chosen + " of " + needed + " card" + (needed == 1 ? "" : "s") + " selected";
		if (proxies > 0)
			text += ", " + proxies + (proxies == 1 ? " of them a proxy" : " of them proxies");
		text += ".";
		if (missing > 0)
			return text + " " + missing + " missing: add " + (missing == 1 ? "it" : "them")
					+ " to a collection, then materialize again.";
		return chosen == needed ? text + " Ready to materialize." : text;
	}

	/** Why there are copies that cannot be chosen, or "". */
	private static String unavailable(Requirement r) {
		List<String> why = new ArrayList<>();
		if (r.getReadOnlyCopies() > 0)
			why.add(r.getReadOnlyCopies() + " in read-only lists");
		if (r.getProtectedCopies() > 0)
			why.add(r.getProtectedCopies() + " protected by read-only decks");
		return why.isEmpty() ? "" : " (" + String.join(", ", why) + ")";
	}

	static String status(Requirement r) {
		int missing = r.getMissing();
		if (missing > 0)
			return "Missing " + missing + unavailable(r);
		if (r.isComplete())
			return "Ready";
		return "Choose " + (r.getNeeded() - r.getChosen()) + " more";
	}

	/** "2 x SET #12 PROXY (Binder), 1 x ..." */
	private static String chosenText(Requirement r) {
		List<String> res = new ArrayList<>();
		for (Source s : r.getSources()) {
			if (s.getChosen() == 0)
				continue;
			res.add(s.getChosen() + " x " + s.pile.getSet() + " #" + s.pile.getBase().getCollNumber()
					+ finishLabel(s.pile.getFinish()) + (s.pile.isProxy() ? " PROXY" : "") + " ("
					+ listLabel(s.list) + ")");
		}
		return String.join(", ", res);
	}

	private static String printing(Requirement r) {
		return r.card.getSet() + " #" + r.card.getBase().getCollNumber() + finishLabel(r.finish);
	}

	/** "Main 3, Sideboard 1". */
	private static String lists(Requirement r) {
		int main = 0;
		int side = 0;
		int extra = 0;
		for (Slot slot : r.getSlots()) {
			if (slot.location.isSideboard())
				side += slot.count;
			else if (slot.location.isExtra())
				extra += slot.count;
			else
				main += slot.count;
		}
		List<String> in = new ArrayList<>();
		if (main > 0)
			in.add("Main " + main);
		if (side > 0)
			in.add("Sideboard " + side);
		if (extra > 0)
			in.add("Extra " + extra);
		return String.join(", ", in);
	}

	private static String matchText(Source s) {
		switch (s.match) {
		case SAME_PRINT:
			return "As listed";
		case OTHER_FINISH:
			return "Other finish";
		default:
			return "Other print";
		}
	}

	private static String finishLabel(CardFinish finish) {
		return finish == CardFinish.NONFOIL ? "" : ", " + finish.getLabel();
	}

	private static String listLabel(CardCollection list) {
		Location loc = list.getLocation();
		String name = loc.toMainDeck().getName();
		if (loc.isSideboard())
			name += " (Sideboard)";
		else if (loc.isExtra())
			name += " (Extra)";
		return name + (list.isDeck() ? " - owned deck" : " - collection");
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, IDialogConstants.OK_ID, "Materialize", false);
		createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, true);
		updateState();
	}

	/** Whether the "Materialize" button can be pressed (for the tests). */
	boolean isMaterializeEnabled() {
		return getButton(IDialogConstants.OK_ID).isEnabled();
	}

	/** What the confirmation shown before this dialog says. */
	static String explanation(String deckName) {
		return "Materialize turns the boxed virtual deck \"" + deckName + "\" into an owned deck.\n\n"
				+ "- You choose which of your own copies fill each card of the deck, its sideboard and its extra list:"
				+ " the printing the deck lists or any other one, proxies included.\n"
				+ "- Those copies are removed from the collections and owned decks they are in now, and put in this deck."
				+ " The deck takes their printing, condition, comment and price; notes on the deck's own lines are lost.\n"
				+ "- The deck is no longer virtual or boxed. Cards can then only leave it by being moved out.\n\n"
				+ "This cannot be undone. Nothing changes until you press Materialize in the next window. Continue?";
	}

	/**
	 * What applying {@code plan} takes out of each list, with the list's card count before and after. Ask before
	 * applying: the counts are read from the lists as they are.
	 */
	static String movedText(Plan plan) {
		Map<CardCollection, Integer> taken = new LinkedHashMap<>();
		for (Requirement r : plan.getRequirements())
			for (Source s : r.getSources())
				if (s.getChosen() > 0)
					taken.merge(s.list, s.getChosen(), Integer::sum);
		StringBuilder text = new StringBuilder("\"" + plan.deck.getName() + "\" is now an owned deck.");
		if (taken.isEmpty())
			return text + " No card was taken from your lists.";
		text.append("\n\nMoved out of your lists into the deck:");
		taken.forEach((list, count) -> {
			int before = 0;
			for (IMagicCard c : list.getStore())
				if (c instanceof MagicCardPhysical)
					before += ((MagicCardPhysical) c).getCount();
			text.append("\n- ").append(listLabel(list)).append(": ").append(count)
					.append(count == 1 ? " card (it had " : " cards (it had ").append(before).append(", now ")
					.append(before - count).append(')');
		});
		return text.toString();
	}

	/**
	 * The whole of "Materialize...": explain and confirm, let the user choose the copies, apply. Errors are shown.
	 *
	 * @return true when the deck was materialized
	 */
	public static boolean materialize(Shell shell, CardCollection deck) {
		if (!MessageDialog.openConfirm(shell, TITLE, explanation(deck.getName())))
			return false;
		try {
			Plan plan = DeckMaterializer.plan(deck);
			if (new MaterializeDeckDialog(shell, plan).open() != Window.OK)
				return false;
			String report = movedText(plan); // before the lists change
			BusyIndicator.showWhile(shell.getDisplay(), () -> DeckMaterializer.apply(plan));
			MessageDialog.openInformation(shell, TITLE, report);
			return true;
		} catch (MagicException e) {
			MessageDialog.openError(shell, TITLE, e.getMessage());
			return false;
		}
	}
}
