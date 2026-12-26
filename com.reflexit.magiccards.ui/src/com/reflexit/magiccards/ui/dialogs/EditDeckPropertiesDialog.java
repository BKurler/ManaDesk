/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *******************************************************************************/

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - create the deck's Sideboard / Extra list from this
 *                         dialog (checkboxes; checked+disabled when they already
 *                         exist, disabled for collections)
 *     Rémi Dutil (2026) - rename from this dialog; Type is shown read-only (a deck
 *                         stays a deck, a collection stays a collection)
 *     Rémi Dutil (2026) - field order is now Type, then Name, then the
 *                         checkboxes; the Sideboard/Extra group gets an
 *                         explanatory label and clearer checkbox wording
 *                         ("Create a Sideboard" / "Create an Extra list (...)")
 *     Rémi Dutil (2026) - "Boxed" checkbox (manual "physically boxed up"
 *                         marker for the Proxier view; independent of the
 *                         other checkboxes, no exclusivity/side effects)
 *     Rémi Dutil (2026) - "Default Format" combo (deck-only, like Boxed) -
 *                         the format the Legality tab validates against by
 *                         default, without the user re-picking it every
 *                         visit. Reuses the same storage DeckLegalityPage2
 *                         already wrote as a side effect of its own combo -
 *                         this just makes it a real, discoverable field
 *     Rémi Dutil (2026) - collection Type (Standard / For Trade / Wishlist/To Print) radios
 *     Rémi Dutil (2026) - becoming a For Trade collection tags every card "fortrade"
 *                         replace a collection's Virtual checkbox (the type
 *                         decides it); switching to/from Wishlist is offered only
 *                         when the cards allow it. A deck's Virtual checkbox
 *                         is one-way: a non-virtual (legacy) deck can be made
 *                         virtual, a virtual deck cannot be made non-virtual.
 *     Rémi Dutil (2026) - a deck's Virtual checkbox is now read-only for both
 *                         kinds (virtual / owned deck): the kind is chosen when
 *                         the deck is created.
 *     Rémi Dutil (2026) - Boxed is greyed for an owned (non-virtual) deck, and
 *                         turning it on for a virtual deck asks for a confirmation.
 *     Rémi Dutil (2026) - only the fields that apply are shown: a collection
 *                         gets Unsorted (Standard / For Trade only); a deck
 *                         gets Boxed, Default Format and the Sideboard /
 *                         Extra checkboxes, which now look like the New Deck
 *                         page's (no group box, same wording)
 *     Rémi Dutil (2026) - the main collection is locked: Standard only, never
 *                         Unsorted or Read Only, name and description not
 *                         editable (the description explains it)
 *     Rémi Dutil (2026) - "Digital" checkbox, read-only (chosen when the deck / collection is created); a new sideboard / extra list follows the deck
 *     Rémi Dutil (2026) - the collection type is locked while read only; owned <-> virtual (deck Virtual, collection type) only while empty
 *     Rémi Dutil (2026) - a sideboard / extra list uses the main deck's default format (effectiveDefaultFormat)
 *     Rémi Dutil (2026) - "Materialize..." button on a deck, enabled once it is virtual and Boxed; Boxed is
 *                         confirmed when ticked instead of on OK
 *     Rémi Dutil (2026) - the Virtual checkbox keeps one label; unticked for an owned deck
 *     Rémi Dutil (2026) - F1 opens the help of this window
 */

package com.reflexit.magiccards.ui.dialogs;

import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.layout.GridDataFactory;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicException;
import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.model.CollectionType;
import com.reflexit.magiccards.core.model.DeckAccessoriesPopulator;
import com.reflexit.magiccards.core.model.DigitalSupport;
import com.reflexit.magiccards.core.model.ForTradeRules;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.OwnershipRules;
import com.reflexit.magiccards.core.model.nav.CardCollection;
import com.reflexit.magiccards.core.model.nav.CollectionsContainer;
import com.reflexit.magiccards.core.model.nav.DeckMaterializer;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.magiccards.ui.utils.StatusDots;
import com.reflexit.magiccards.ui.utils.HelpContexts;

/**
 * Dialog to edit properties of a deck/collection
 */
public class EditDeckPropertiesDialog extends TitleAreaDialog {
	private IStorageInfo info;
	/** The edited element, when known - needed to create/detect its sideboard/extra. */
	private CardCollection deck;
	private Text nameText;
	private final boolean deckType;
	/** The main collection: always a sorted, writable Standard collection,
	 *  and it cannot be renamed. */
	private final boolean mainCollection;
	private static final String MAIN_COLLECTION_DESCRIPTION = "This is the main collection: it is always a sorted,"
			+ " writable Standard collection, and it cannot be renamed or deleted.";
	/** Deck only - a collection's virtual flag follows its type. */
	private Button virtual;
	/** Collection only - one radio per type. */
	private final Map<CollectionType, Button> typeRadios = new EnumMap<>(CollectionType.class);
	private Button unsorted;
	private Text text;
	private Button protection;
	private Button boxed;
	private Button materialize;
	/** "Digital" (MTGO / Arena cards only) - shown while the digital cards are enabled, or when the list already is digital. */
	private Button digital;
	private Button createSideboard;
	private Button createExtra;
	private boolean sideboardExists;
	private boolean extraExists;
	private Combo formatCombo;
	/** First combo entry - clears the stored default format on save. */
	private static final String NOT_SET_FORMAT = "(Not set)";

	public EditDeckPropertiesDialog(Shell shell, IStorageInfo info) {
		super(shell);
		if (info == null)
			throw new NullPointerException();
		this.info = info;
		this.deckType = IStorageInfo.DECK_TYPE.equals(info.getType());
		this.mainCollection = !deckType && OwnershipRules.isMainCollection(info);
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	public EditDeckPropertiesDialog(Shell shell, CardCollection deck) {
		this(shell, deck.getStorageInfo());
		this.deck = deck;
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		String kind = deckType ? "deck" : "collection";
		getShell().setText("Edit " + (deckType ? "Deck" : "Collection"));
		setTitle("Edit " + (deckType ? "Deck" : "Collection") + " Properties");
		setMessage("Modify this " + kind + "'s properties, then press OK to save.");
		Composite area = (Composite) super.createDialogArea(parent);
		Composite comp = new Composite(area, SWT.NONE);
		comp.setLayoutData(new GridData(GridData.FILL_BOTH));
		GridLayout layout = new GridLayout(4, false);
		comp.setLayout(layout);
		int cols = ((GridLayout) comp.getLayout()).numColumns;
		{
			// Type leads - a deck stays a deck and a collection stays a
			// collection, so it orients the rest of the dialog before the
			// editable fields below it
			Label label = new Label(comp, SWT.NONE);
			label.setText("Type:");
			Label typeLabel = new Label(comp, SWT.NONE);
			typeLabel.setText(deckType ? "Deck" : "Collection");
			GridData gd = new GridData(GridData.FILL_HORIZONTAL);
			gd.horizontalSpan = cols - 1;
			typeLabel.setLayoutData(gd);
		}
		if (!deckType)
			createCollectionTypeField(comp, cols);
		if (deck != null) {
			Label nl = new Label(comp, SWT.NONE);
			nl.setText("Name:");
			nameText = new Text(comp, SWT.BORDER | SWT.SINGLE);
			nameText.setText(deck.getName());
			nameText.setEditable(!mainCollection);
			GridData ngd = new GridData(GridData.FILL_HORIZONTAL);
			ngd.horizontalSpan = cols - 1;
			nameText.setLayoutData(ngd);
		}
		if (deckType)
			createDeckVirtualField(comp, cols);
		createDigitalField(comp);
		protection = StatusDots.check(comp, StatusDots.READ_ONLY, "Read Only");
		protection.setSelection(info.isReadOnly() && !mainCollection);
		protection.setEnabled(!mainCollection);
		protection.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				syncMaterialize();
			}
		});
		if (deckType) {
			// Boxed, Sideboard / Extra and Default Format are deck-only notions
			boxed = StatusDots.check(comp, StatusDots.BOXED, "Boxed (physically pulled together)");
			boxed.setSelection(info.isBoxed());
			if (!info.isVirtual()) {
				// an owned deck's cards are already in use: the Proxier and Buyer leave it out
				boxed.setEnabled(false);
				boxed.setToolTipText("Not needed for an owned deck: its cards are already in use.");
			}
			createMaterializeButton(comp, cols);
			createFamilyGroup(comp);
			createFormatField(comp, cols);
		} else {
			// Unsorted (manual card order) is a collection-only notion
			unsorted = StatusDots.check(comp, StatusDots.UNSORTED,
					"Unsorted - keep the manual card order and do not merge identical cards");
			unsorted.setSelection(info.isUnsorted());
			syncUnsorted();
		}
		createTextArea(comp);
		return comp;
	}

	/**
	 * "Materialize...": always there on a deck, enabled as soon as it is a virtual deck with Boxed ticked (saved or
	 * not), with the reason as its tooltip otherwise.
	 */
	private void createMaterializeButton(Composite comp, int cols) {
		materialize = new Button(comp, SWT.PUSH);
		materialize.setText("Materialize...");
		GridData gd = new GridData(SWT.BEGINNING, SWT.CENTER, false, false);
		gd.horizontalSpan = cols;
		materialize.setLayoutData(gd);
		materialize.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				runMaterialize();
			}
		});
		boxed.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				// confirmed as soon as it is ticked (the dialog stays open), unticked again if not confirmed
				if (needsBoxedConfirmation(info.isBoxed(), boxed.getSelection(), boxed.isEnabled()) && !confirmBoxed())
					boxed.setSelection(false);
				syncMaterialize();
			}
		});
		syncMaterialize();
	}

	private void syncMaterialize() {
		if (materialize == null || materialize.isDisposed())
			return;
		Location loc = deck == null ? null : deck.getLocation();
		String veto = loc == null ? "open the deck from the Card Navigator to use it"
				: materializeVeto(!loc.isSideboard() && !loc.isExtra(), virtual.getSelection(), boxed.getSelection(),
						protection.getSelection() || DeckMaterializer.hasReadOnlyList(deck));
		materialize.setEnabled(veto == null);
		materialize.setToolTipText(veto == null
				? "Turn this boxed deck into an owned deck, filled with cards from your collections. Cannot be undone."
				: "Not available: " + veto + ".");
	}

	/** Why "Materialize..." is greyed, or {@code null}. */
	static String materializeVeto(boolean mainDeck, boolean isVirtual, boolean isBoxed, boolean readOnly) {
		if (!mainDeck)
			return "it is done from the main deck, not from its sideboard or extra list";
		if (!isVirtual)
			return "this deck is already an owned deck";
		if (!isBoxed)
			return "tick Boxed first: the cards of the deck must be in its box";
		if (readOnly)
			return "the deck, its sideboard or its extra list is read only (unlock it and press OK first)";
		return null;
	}

	private void runMaterialize() {
		// Boxed ticked (and confirmed) but not saved yet: set for the materialization, taken back if nothing is done
		boolean wasBoxed = info.isBoxed();
		if (!wasBoxed)
			info.setBoxed(true);
		boolean done = false;
		try {
			done = MaterializeDeckDialog.materialize(getShell(), deck);
		} finally {
			if (!done && !wasBoxed)
				info.setBoxed(false);
		}
		if (done)
			showMaterialized();
	}

	private boolean confirmBoxed() {
		return MessageDialog.openConfirm(getShell(), "Boxed Deck",
				"Boxed means every card of this deck is really in its box.\n\n"
						+ "The Proxier and the Buyer will treat all its cards as in use, and leave the deck out.\n\n"
						+ "Is the deck completely put together in its box?");
	}

	/**
	 * The deck became owned while this dialog is open: show it, so that OK does not write the old Virtual and Boxed
	 * values back, and repaint the open tabs (Cancel does not undo it).
	 */
	private void showMaterialized() {
		virtual.setSelection(false);
		virtual.setEnabled(false);
		syncBoxed();
		syncMaterialize();
		for (CardCollection member : deckFamily())
			member.update();
		setMessage("The deck is now an owned deck: its cards were moved in from your collections.");
	}

	/**
	 * "Collection Type:" - Standard / For Trade / Wishlist/To Print, each with its meaning.
	 * The type decides the virtual flag, so there is no Virtual checkbox for a
	 * collection. A type the current cards do not allow (an owned card in a
	 * would-be Wishlist collection, a virtual card in a would-be Standard one) is
	 * disabled, with the reason as its tooltip.
	 */
	private void createCollectionTypeField(Composite comp, int cols) {
		Label label = new Label(comp, SWT.NONE);
		label.setText("Collection Type:");
		label.setLayoutData(new GridData(SWT.BEGINNING, SWT.BEGINNING, false, false));
		Composite types = new Composite(comp, SWT.NONE);
		GridLayout gl = new GridLayout(2, false);
		gl.marginWidth = 0;
		gl.marginHeight = 0;
		types.setLayout(gl);
		GridData tgd = new GridData(GridData.FILL_HORIZONTAL);
		tgd.horizontalSpan = cols - 1;
		types.setLayoutData(tgd);
		CollectionType current = info.getCollectionType();
		Iterable<?> cards = deck != null ? deck.getStore() : null;
		for (CollectionType t : CollectionType.values()) {
			Button radio = new Button(types, SWT.RADIO);
			radio.setText(t.getLabel());
			radio.setSelection(t == current);
			Label desc = new Label(types, SWT.NONE);
			desc.setText(t.getDescription());
			String veto = t == current ? null : OwnershipRules.collectionTypeVeto(cards, t);
			String changeVeto = OwnershipRules.typeChangeVeto(info, cards, t);
			if (changeVeto != null)
				veto = changeVeto;
			if (info.isReadOnly() && !mainCollection && veto == null)
				veto = "is read only (unlock it first)"; // the current type too: the choice is locked
			if (mainCollection && t != CollectionType.STANDARD)
				veto = "is the main collection, which is always Standard";
			if (veto != null) {
				radio.setEnabled(false);
				desc.setEnabled(false);
				String tip = "Not available: this collection " + veto + ".";
				radio.setToolTipText(tip);
				desc.setToolTipText(tip);
			}
			radio.addSelectionListener(new SelectionAdapter() {
				@Override
				public void widgetSelected(SelectionEvent e) {
					syncUnsorted();
				}
			});
			typeRadios.put(t, radio);
		}
		Label rules = new Label(comp, SWT.WRAP);
		rules.setText("Standard and For Trade collections only hold cards you own. A Wishlist/To Print collection is virtual"
				+ " (cards to buy, proxies to print): set a card to Own once bought or printed, then move it to a"
				+ " Standard collection. Only Standard and For Trade collections can be Unsorted.");
		GridData rgd = new GridData(GridData.FILL_HORIZONTAL);
		rgd.horizontalSpan = cols;
		rgd.widthHint = 400;
		rules.setLayoutData(rgd);
	}

	/** Only a Standard / For Trade collection can be Unsorted (not Wishlist/To Print). */
	private void syncUnsorted() {
		if (unsorted == null || unsorted.isDisposed())
			return;
		CollectionType t = selectedCollectionType();
		boolean allowed = !mainCollection && (t == null || !t.isVirtual());
		if (!allowed)
			unsorted.setSelection(false);
		unsorted.setEnabled(allowed);
	}

	private CollectionType selectedCollectionType() {
		for (Map.Entry<CollectionType, Button> e : typeRadios.entrySet()) {
			if (e.getValue().getSelection())
				return e.getKey();
		}
		return info.getCollectionType();
	}

	/**
	 * A deck's "Virtual" checkbox - shown for information only. It is chosen
	 * when the deck is created and cannot change afterwards: a virtual deck
	 * lists cards, an owned deck holds the cards you own.
	 */
	private void createDeckVirtualField(Composite comp, int cols) {
		boolean isVirtual = info.isVirtual();
		virtual = StatusDots.check(comp, StatusDots.VIRTUAL, "Virtual (a deck that lists the cards to play)");
		virtual.setSelection(isVirtual);
		// owned <-> virtual only while the deck (with its sideboard and extra list) is empty, never while read only
		String veto = deck == null ? "is not opened" : OwnershipRules.deckVirtualChangeVeto(info, deckHasCards(), !isVirtual);
		virtual.setEnabled(veto == null && !mainCollection);
		virtual.setToolTipText(veto == null
				? "A virtual deck lists the cards to play (the cards you own stay in your collections); an owned deck"
						+ " holds cards you own, moved in from a collection. It can only change while the deck is empty."
				: "Not available: this deck " + veto + ". A virtual deck lists the cards to play; an owned deck holds"
						+ " cards you own, moved in from a collection.");
		virtual.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				syncBoxed();
			}
		});
	}

	/** Boxed does not apply to an owned deck: its cards are already in use. */
	private void syncBoxed() {
		if (boxed == null || boxed.isDisposed())
			return;
		boolean isVirtual = virtual == null || virtual.getSelection();
		if (!isVirtual)
			boxed.setSelection(false);
		boxed.setEnabled(isVirtual);
		boxed.setToolTipText(isVirtual ? null : "Not needed for an owned deck: its cards are already in use.");
		syncMaterialize();
	}

	/** {@code deck} and, for a deck, its existing Sideboard / Extra list. */
	private java.util.List<CardCollection> deckFamily() {
		java.util.List<CardCollection> res = new java.util.ArrayList<CardCollection>();
		if (deck == null)
			return res;
		res.add(deck);
		if (deck.getParent() instanceof CollectionsContainer) {
			CollectionsContainer parent = (CollectionsContainer) deck.getParent();
			for (Location loc : new Location[] { deck.getLocation().toSideboard(), deck.getLocation().toExtra() })
				if (parent.findChield(loc) instanceof CardCollection)
					res.add((CardCollection) parent.findChield(loc));
		}
		return res;
	}

	/** Gives the "fortrade" tag to every card of a collection that just became a For Trade one, and saves them. */
	private static void tagForTrade(ICardStore<IMagicCard> store) {
		if (store != null && ForTradeRules.tagAll(store) > 0)
			DataManager.getInstance().update(store, Collections.singleton(MagicCardField.SPECIAL));
	}

	private boolean deckHasCards() {
		for (CardCollection member : deckFamily())
			if (member.getStore().iterator().hasNext())
				return true;
		return false;
	}

	/**
	 * "Default Format:" - which format the Legality tab validates this deck
	 * against by default (Standard/Modern/Commander/...), without the user
	 * re-picking it every visit. Deck-only, like Boxed - a collection has no
	 * notion of legality.
	 */
	private void createFormatField(Composite comp, int cols) {
		Label label = new Label(comp, SWT.NONE);
		label.setText("Default Format:");
		formatCombo = new Combo(comp, SWT.READ_ONLY);
		formatCombo.add(NOT_SET_FORMAT);
		for (Format f : Format.getFormats())
			formatCombo.add(f.name());
		// a sideboard / extra list has no format of its own: it shows the main deck's, which is edited there
		Location loc = deck == null ? null : deck.getLocation();
		boolean inherited = loc != null && (loc.isSideboard() || loc.isExtra());
		String current = CardCollection.effectiveDefaultFormat(loc, info);
		if (current != null && !current.trim().isEmpty()) {
			if (formatCombo.indexOf(current) < 0)
				formatCombo.add(current); // stale/unknown value - keep it visible & selected
			formatCombo.setText(current);
		} else {
			formatCombo.setText(NOT_SET_FORMAT);
		}
		GridData fgd = new GridData(GridData.FILL_HORIZONTAL);
		fgd.horizontalSpan = cols - 1;
		formatCombo.setLayoutData(fgd);
		if (inherited) {
			formatCombo.setEnabled(false);
			formatCombo.setToolTipText("The format is set on the main deck: its sideboard and extra list use the same one.");
		}
	}

	/**
	 * The "also create the Sideboard / Extra list" checkboxes. Shown only when the
	 * edited element is known. Each box:
	 * <ul>
	 * <li>is checked and disabled when that list already exists,</li>
	 * <li>is unchecked and enabled when the element is a deck and the list is
	 * missing (checking it creates the list on OK),</li>
	 * <li>is disabled when the edited deck is itself a sideboard / extra list.</li>
	 * </ul>
	 */
	private void createFamilyGroup(Composite comp) {
		if (deck == null || !deckType) // Sideboard / Extra are a deck-only notion
			return;
		Location loc = deck.getLocation();
		boolean member = loc.isSideboard() || loc.isExtra();
		CollectionsContainer parent = deck.getParent() instanceof CollectionsContainer
				? (CollectionsContainer) deck.getParent()
				: null;
		sideboardExists = !member && parent != null && parent.contains(loc.toSideboard());
		extraExists = !member && parent != null && parent.contains(loc.toExtra());

		// same look and wording as the New Deck page: two plain checkboxes,
		// set a little apart from the flags above (they create other lists)
		int cols = ((GridLayout) comp.getLayout()).numColumns;
		createSideboard = new Button(comp, SWT.CHECK);
		createSideboard.setText(sideboardExists ? "Sideboard (already created)" : "Also create a Sideboard");
		createSideboard.setToolTipText(
				"An empty, editable sideboard list alongside the deck. It never counts towards deck legality.");
		GridData sgd = new GridData(GridData.FILL_HORIZONTAL);
		sgd.horizontalSpan = cols;
		sgd.verticalIndent = 8;
		createSideboard.setLayoutData(sgd);

		createExtra = new Button(comp, SWT.CHECK);
		createExtra.setText(extraExists ? "Extra list (already created)"
				: "Also create an Extra list (tokens, emblems, markers)");
		createExtra.setToolTipText(
				"An editable extra list alongside the deck, pre-filled with the tokens / emblems / markers the deck needs at count 0. It never counts towards deck legality.");
		GridData egd = new GridData(GridData.FILL_HORIZONTAL);
		egd.horizontalSpan = cols;
		createExtra.setLayoutData(egd);

		boolean canCreate = !member;
		setFamilyCheck(createSideboard, sideboardExists, canCreate);
		setFamilyCheck(createExtra, extraExists, canCreate);
	}

	private static void setFamilyCheck(Button b, boolean exists, boolean canCreate) {
		if (exists) {
			b.setSelection(true);
			b.setEnabled(false); // already there - nothing to do
		} else {
			b.setEnabled(canCreate);
			if (!canCreate)
				b.setSelection(false); // collection / not a main deck: never offered
		}
	}

	/** True when the box is a live "please create it" request (enabled + checked). */
	private boolean isCreate(Button b) {
		return b != null && b.isEnabled() && b.getSelection();
	}

	private void createTextArea(Composite area) {
		Group group = new Group(area, SWT.NONE);
		group.setText("Description");
		GridData gd = new GridData(GridData.FILL_BOTH);
		gd.horizontalSpan = ((GridLayout) area.getLayout()).numColumns;
		group.setLayoutData(gd);
		group.setLayout(new GridLayout());
		text = new Text(group, SWT.WRAP | SWT.BORDER);
		text.setLayoutData(GridDataFactory.fillDefaults().hint(600, 200).create());
		if (mainCollection) {
			// fixed description, not editable
			text.setText(MAIN_COLLECTION_DESCRIPTION);
			text.setEditable(false);
		} else {
			text.setText(info.getComment() == null ? "" : info.getComment());
		}
	}

	/** The "Digital" checkbox, for information only: chosen when the deck / collection is created, it cannot be changed afterwards. */
	private void createDigitalField(Composite comp) {
		if (!DigitalSupport.isEnabled() && !info.isDigital())
			return;
		digital = StatusDots.checkDigital(comp, "Digital (MTGO / Arena cards only)");
		digital.setSelection(info.isDigital());
		digital.setEnabled(false);
		digital.setToolTipText("Chosen when the deck or collection is created; it cannot be changed afterwards."
				+ " A digital one only holds cards that exist on MTGO or Arena.");
	}

	/** True when ticking turns Boxed on for a deck that was not boxed: that is confirmed first. */
	static boolean needsBoxedConfirmation(boolean wasBoxed, boolean nowBoxed, boolean boxedEnabled) {
		return boxedEnabled && nowBoxed && !wasBoxed;
	}

	@Override
	protected void okPressed() {
		if (!applyRename())
			return;
		try {
			save();
		} catch (MagicException e) {
			MessageDialog.openError(getParentShell(), "Error", "Cannot save: " + e.getMessage());
			return;
		}
		createRequestedFamilyMembers();
		super.okPressed();
	}

	/** Rename the element (and its sideboard / extra) if the Name field changed.
	 *  Returns false (and keeps the dialog open) on an invalid name. */
	private boolean applyRename() {
		if (deck == null || nameText == null)
			return true;
		String newName = nameText.getText().trim();
		if (newName.equals(deck.getName()))
			return true;
		if (newName.isEmpty() || newName.contains("/") || newName.contains("\\") || newName.contains(".")) {
			setErrorMessage("Name cannot be empty or contain '.', '/' or '\\'");
			return false;
		}
		if (deck.getParent() != null && deck.getParent().findChieldByName(newName + ".xml") != null) {
			setErrorMessage("A deck or collection named \"" + newName + "\" already exists here");
			return false;
		}
		deck.renameWithRelated(newName);
		return true;
	}

	private void save() {
		boolean newRO = protection.getSelection();
		boolean oldRO = info.isReadOnly();

		// Case 1: disabling read-only → must disable first
		if (oldRO && !newRO) {
			info.setReadOnly(false);
		}

		// Apply all editable properties (Type is fixed - a deck stays a deck)
		if (!mainCollection)
			info.setComment(text.getText());
		if (deckType) {
			// owned <-> virtual: only while the deck is empty (the checkbox is enabled only then), with its sideboard and extra
			if (virtual != null && virtual.isEnabled() && virtual.getSelection() != info.isVirtual()
					&& OwnershipRules.deckVirtualChangeVeto(info, deckHasCards(), virtual.getSelection()) == null) {
				boolean toVirtual = virtual.getSelection();
				for (CardCollection member : deckFamily()) {
					member.getStorageInfo().setVirtual(toVirtual);
					if (!toVirtual)
						member.getStorageInfo().setBoxed(false);
				}
			}
		} else {
			CollectionType t = selectedCollectionType();
			if (t != null && t != info.getCollectionType() && OwnershipRules.typeChangeVeto(info, deck != null ? deck.getStore() : null, t) == null) {
				info.setCollectionType(t); // owned <-> virtual only while empty, never while read only
				if (t == CollectionType.FOR_TRADE && deck != null)
					tagForTrade(deck.getStore()); // every card of a For Trade collection is for trade (kept if it goes back)
			}
		}
		if (unsorted != null)
			info.setUnsorted(unsorted.isEnabled() && unsorted.getSelection());
		if (boxed != null)
			info.setBoxed(boxed.getSelection());
		if (formatCombo != null && formatCombo.isEnabled()) {
			String chosenFormat = formatCombo.getText();
			info.setDefaultFormat(NOT_SET_FORMAT.equals(chosenFormat) ? null : chosenFormat);
		}

		// Case 2: enabling read-only → must enable last
		if (!oldRO && newRO) {
			info.setReadOnly(true);
		}
	}

	/**
	 * Create the sideboard / extra sibling(s) the user asked for. Runs on the UI
	 * thread (this is {@code okPressed()}); {@link DeckAccessoriesPopulator#populate}
	 * fires card events that touch SWT, so it must not move to a background job.
	 */
	private void createRequestedFamilyMembers() {
		if (deck == null || (!isCreate(createSideboard) && !isCreate(createExtra)))
			return;
		CollectionsContainer parent = deck.getParent() instanceof CollectionsContainer
				? (CollectionsContainer) deck.getParent()
				: null;
		if (parent == null)
			return;
		boolean asVirtual = virtual.getSelection();
		boolean asDigital = info.isDigital(); // the sideboard and extra list follow the deck
		try {
			if (isCreate(createSideboard))
				createFamilyMember(parent, deck.getLocation().toSideboard(), asVirtual, asDigital);
			if (isCreate(createExtra)) {
				Location extraLoc = deck.getLocation().toExtra();
				if (createFamilyMember(parent, extraLoc, asVirtual, asDigital) != null)
					DeckAccessoriesPopulator.populate(extraLoc);
			}
		} catch (RuntimeException e) {
			MessageDialog.openError(getParentShell(), "Error",
					"The deck properties were saved, but its companion list could not be created:\n" + e.getMessage());
		}
	}

	/** Creates {@code loc} mirroring the deck's virtual flag, or returns null if it already exists. */
	private static CardCollection createFamilyMember(CollectionsContainer parent, Location loc, boolean virtual,
			boolean digital) {
		if (parent.contains(loc))
			return null;
		CardCollection created = parent.addDeck(loc.getBaseFileName(), true, virtual);
		created.persistDigital(digital);
		return created;
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		HelpContexts.attach(shell, this);
	}
}
