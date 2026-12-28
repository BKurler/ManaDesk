/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Tym The Enchanter - initial API and implementation
 *    Alena Laskavaia - ui re-design
 *     Rémi Dutil (2026) - typed generics and removed unused code to fix compilation warnings
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *******************************************************************************/
/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration;
 *                         dropped the "Check Legality Online" toolbar action
 *                         (legality now comes from the Scryfall bulk data)
 *     Rémi Dutil (2026) - the combo's format is seeded once, from
 *                         IStorageInfo#getDefaultFormat() (the deck's own
 *                         Default Format, set in Edit Deck Properties) -
 *                         picking a different one here is session-only and
 *                         no longer writes back to storage. Previously
 *                         setFormat() persisted every pick directly under the
 *                         raw "format" property key, which is what
 *                         Default Format now deliberately owns; decks that
 *                         already had a value there (from having used this
 *                         combo before Default Format existed) keep it as
 *                         their starting default, but a same-session pick no
 *                         longer silently overwrites it
 *     Rémi Dutil (2026) - commander formats: cards outside the commander's
 *                         color identity read "Color Identity Invalid" (same
 *                         pink as the other errors) in the Legality column,
 *                         with the reason in the Error column; their group
 *                         (Main Deck) turns pink too; the format combo says so.
 *     Rémi Dutil (2026) - proxies: the Main Deck row reads "Using N proxies"
 *                         (main deck + sideboard - the sideboard row is usually
 *                         collapsed) and each proxy card reads "Proxy", both in
 *                         the Error column on yellow when there is no real
 *                         error - legal, but not for sanctioned play; the
 *                         status line says it too
 *     Rémi Dutil (2026) - the status line is colored: red when the deck is not
 *                         legal, yellow when legal with proxies, green when legal
 *     Rémi Dutil (2026) - a sideboard / extra list uses the main deck's default format (effectiveDefaultFormat)
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - "Sanctioned Play" row: readiness in the format picked in the list;
 *                         cards over the copy limit across main deck and sideboard are flagged
 *     Rémi Dutil (2026) - the Sanctioned Play row says which parts use proxies
 */
package com.reflexit.magiccards.ui.views.analyzers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.fieldassist.ControlDecoration;
import org.eclipse.jface.fieldassist.FieldDecorationRegistry;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.legality.CommanderFormat;
import com.reflexit.magiccards.core.legality.Format;
import com.reflexit.magiccards.core.legality.DeckReadiness;
import com.reflexit.magiccards.core.model.CardGroup;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Legality;
import com.reflexit.magiccards.core.model.LegalityMap;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardFilter;
import com.reflexit.magiccards.core.model.abs.ICard;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.core.model.abs.ICardGroup;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.model.storage.IStorageInfo;
import com.reflexit.magiccards.core.model.storage.MemoryFilteredCardStore;
import com.reflexit.magiccards.core.model.utils.CardStoreUtils;
import com.reflexit.magiccards.core.model.utils.CardStoreUtils.CardStats;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.actions.ImageAction;
import com.reflexit.magiccards.ui.actions.RefreshAction;
import com.reflexit.magiccards.ui.utils.SymbolRenderer;
import com.reflexit.magiccards.ui.views.IMagicColumnViewer;
import com.reflexit.magiccards.ui.views.analyzers.GroupListControl.GroupTreeViewer;
import com.reflexit.magiccards.ui.views.columns.AbstractColumn;
import com.reflexit.magiccards.ui.views.columns.CostColumn;
import com.reflexit.magiccards.ui.views.columns.CountColumn;
import com.reflexit.magiccards.ui.views.columns.GenColumn;
import com.reflexit.magiccards.ui.views.columns.GroupColumn;
import com.reflexit.magiccards.ui.views.columns.LegalityColumn;

public class DeckLegalityPage2 extends AbstractDeckListPage {
	private static final Format DEFAULT_FORMAT = Format.STANDARD;
	private Format format = DEFAULT_FORMAT;
	/** Seeded once from the deck's own Default Format on the first
	 *  {@link #refresh()} - a same-session combo pick after that must not be
	 *  clobbered by every later refresh() (card edits, the Refresh button, ...). */
	private boolean formatSeeded = false;
	private LegalityMap deckLegalities = LegalityMap.EMPTY; // format->legality
	private Combo comboLegality;
	protected TreeViewer tree;
	private ImageAction refresh;
	private Composite info;
	private Label readiness;
	/** Cards over the format's copy limit (main deck and sideboard together), by name. */
	private Map<String, String> copyErrors = Collections.emptyMap();
	private Label total;
	private Label totalSideboard;
	private Label colors;
	private Label colorsSideboard;
	private Label maxRepeats;
	private Label rarity;
	private CheckControlDecoration totalDeco;
	private CardStats stats;
	private CheckControlDecoration maxRepeastDeco;
	/** Commander formats: the cards outside the commander's color identity (same objects as the tree's). */
	private final Set<IMagicCard> identityOutside = Collections.newSetFromMap(new IdentityHashMap<>());
	/** The commander's colors, for the Error column ("Blue, Black, Green"). */
	private String identityColors = "";
	private static final String IDENTITY_INVALID = "Color Identity Invalid";

	@Override
	public void createPageContents(Composite area) {
		area.setLayout(new FillLayout());
		SashForm sashForm = new SashForm(area, SWT.HORIZONTAL);
		createMainControl(sashForm);
		createInfoPanel(sashForm);
		sashForm.setWeights(new int[] { 75, 25 });
		makeActions();
		setQuickFilterVisible(false);
	}

	abstract class CheckControlDecoration extends ControlDecoration {
		public CheckControlDecoration(Control control, int position) {
			super(control, position);
			FieldDecorationRegistry registry = FieldDecorationRegistry.getDefault();
			Image newImage = registry.getFieldDecoration(FieldDecorationRegistry.DEC_ERROR).getImage();
			setImage(newImage);
			hide();
		}

		public void updateVisibility() {
			String error = validate();
			if (error == null) {
				hide();
			} else {
				setDescriptionText(error);
				show();
			}
		}

		protected abstract String validate();
	}

	private void createInfoPanel(Composite parent) {
		info = new Composite(parent, SWT.BORDER);
		info.setLayout(new GridLayout(2, false));

		comboLegality = createLegalityCombo(info);
		comboLegality.setLayoutData(GridDataFactory.fillDefaults().span(2, 1).create());
		readiness = createTextLabel("Sanctioned Play: ",
				"Sanctioned play readiness: legality first, then the main deck, the sideboard and an extra list\n"
						+ "with every token the deck needs, noting proxies (owned or boxed decks only)");
		total = createTextLabel("Cards: ");
		totalSideboard = createTextLabel("Cards (Sideboard): ");
		maxRepeats = createTextLabel("Max Repeats: ",
				"How many time each card repeats, excluding basic land and cards a deck can hold more of (for legality purposes)");
		colors = createTextLabel("Colors: ");
		colorsSideboard = createTextLabel("Colors (Sideboard): ");
		rarity = createTextLabel("Rarity: ");
		totalDeco = new CheckControlDecoration(total, SWT.LEAD | SWT.CENTER) {
			@Override
			protected String validate() {
				if (stats == null)
					return null;
				String err = format.validateDeckCount(stats.mainCount);
				return err;
			}
		};
		maxRepeastDeco = new CheckControlDecoration(maxRepeats, SWT.LEAD | SWT.CENTER) {
			@Override
			protected String validate() {
				if (stats == null)
					return null;
				String err = format.validateCardCount(stats.maxRepeats);
				return err;
			}
		};
	}

	protected Combo createLegalityCombo(Composite parent) {
		final Combo comboLegality = new Combo(parent, SWT.READ_ONLY);
		comboLegality.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				setFormat(getFormat(comboLegality));
			}
		});
		reloadLegalityCombo(comboLegality);
		return comboLegality;
	}

	protected String getFormat(Combo combo) {
		return (String) combo.getData(combo.getText());
	}

	private Label createTextLabel(String string) {
		return createTextLabel(string, null);
	}

	private Label createTextLabel(String string, String tip) {
		Label label = createBlueLabel(string);
		Label text = new Label(info, SWT.NONE);
		GridData gd = new GridData(GridData.FILL_HORIZONTAL);
		text.setLayoutData(gd);
		if (tip != null) {
			label.setToolTipText(tip);
			text.setToolTipText(tip);
		}
		return text;
	}

	protected Label createBlueLabel(String string) {
		Label label = new Label(info, SWT.NONE);
		label.setText(string);
		label.setForeground(Display.getDefault().getSystemColor(SWT.COLOR_DARK_BLUE));
		return label;
	}

	@Override
	public void fillLocalToolBar(IToolBarManager manager) {
		manager.add(this.refresh);
	}

	@Override
	protected void makeActions() {
		super.makeActions();
		refresh = new RefreshAction(this::refresh);
	}

	@Override
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public void refresh() {
		setFStore();
		deckLegalities = LegalityMap.calculateDeckLegality((ICardStore) fstore.getCardStore());
		if (!formatSeeded) {
			// only the very first refresh() seeds from the deck's stored
			// Default Format - a later refresh() (card edit, Refresh button,
			// ...) must leave whatever format the user picked this session
			// alone, not silently revert it
			formatSeeded = true;
			IStorageInfo storageInfo = getStorageInfo();
			String f = com.reflexit.magiccards.core.model.nav.CardCollection.effectiveDefaultFormat(
					getCardStore().getLocation(), storageInfo); // a sideboard / extra list uses the main deck's
			format = (f != null && f.trim().length() > 0) ? Format.valueOf(f) : DEFAULT_FORMAT;
		}
		computeColorIdentity();
		if (comboLegality != null) {
			reloadLegalityCombo(comboLegality);
		}
		updateInfo();
		ICardGroup root = fstore.getCardGroupRoot();
		tree.setInput(root);
		tree.refresh(true);
		refreshViewer();
	}

	@Override
	public void activate() {
		super.activate();
		refresh();
	}

	private void updateInfo() {
		stats = new CardStoreUtils.CardStats(getCardStore());
		DeckReadiness level = DeckReadiness.of(getCardStore().getLocation(), format);
		// the readiness only: the format list above already gives the legality
		String text = level == null ? null : level.readinessText();
		readiness.setText(text == null ? "-" : text);
		copyErrors = fstore == null ? Collections.emptyMap() : format.copyErrors(allCards());
		totalSideboard.setText(String.valueOf(stats.sideboardCount));
		total.setText(String.valueOf(stats.mainCount));
		colors.setImage(SymbolRenderer.buildCostImage(stats.mainColors));
		colorsSideboard.setImage(SymbolRenderer.buildCostImage(stats.sideboardColors));
		maxRepeats.setText(String.valueOf(stats.maxRepeats));
		CardGroup types = CardStoreUtils.buildTypeGroups(getCardStore());
		CardGroup top = (CardGroup) types.getChildAtIndex(0);
		CardGroup landGroup = (CardGroup) top.getChildAtIndex(0);
		CardGroup basicLand = (CardGroup) landGroup.getChildAtIndex(0);
		landGroup.remove(basicLand); // remove basic land
		String nonBasicLandRarity = top.getRarity();

		if (nonBasicLandRarity != null) {
			rarity.setText(nonBasicLandRarity);
		} else {
			String basicLandRarity = basicLand.getRarity();
			if (basicLandRarity != null)
				rarity.setText(basicLandRarity);
			else
				rarity.setText("");
		}
		totalDeco.updateVisibility();
		maxRepeastDeco.updateVisibility();
	}

	/** The main deck and sideboard cards. */
	private List<IMagicCard> allCards() {
		List<IMagicCard> cards = new ArrayList<>();
		for (Object c : fstore.getCardStore())
			if (c instanceof IMagicCard)
				cards.add((IMagicCard) c);
		return cards;
	}

	/** The format's error for this row, including too many copies across the main deck and sideboard. */
	private String cardError(IMagicCard card) {
		String err = format.validateCardOrGroup(card);
		if (err == null && !(card instanceof CardGroup) && !card.isBasicLand())
			err = copyErrors.get(card.getName());
		return err;
	}

	/** The commander color identity rule for this deck (main deck vs. its sideboard = commander zone). */
	private void computeColorIdentity() {
		identityOutside.clear();
		identityColors = "";
		if (getCardStore() == null)
			return;
		Location loc = getCardStore().getLocation();
		ICardStore<IMagicCard> main = DataManager.getInstance().getCardStore(loc.toMainDeck());
		ICardStore<IMagicCard> zone = DataManager.getInstance().getCardStore(loc.toSideboard());
		if (main == null || zone == null)
			return;
		CommanderFormat.IdentityCheck check = CommanderFormat.checkColorIdentity(zone, main);
		if (check == null)
			return;
		identityOutside.addAll(check.outside);
		identityColors = check.colorNames();
	}

	/** A card outside the commander's colors. */
	private boolean isIdentityInvalid(Object element) {
		return format instanceof CommanderFormat && identityOutside.contains(element);
	}

	/** How many cards of this group (e.g. "Main Deck") are outside the commander's colors. */
	private int identityInvalidIn(Object element) {
		if (!(format instanceof CommanderFormat) || !(element instanceof CardGroup) || identityOutside.isEmpty())
			return 0;
		int n = 0;
		for (IMagicCard c : ((CardGroup) element).expand())
			if (identityOutside.contains(c))
				n++;
		return n;
	}

	/**
	 * Proxy copies to report on this row: on the Main Deck group, all the deck's
	 * proxies (main deck + sideboard); 0 on the Sideboard group and on cards.
	 */
	private int proxiesIn(Object element) {
		if (!(element instanceof CardGroup) || fstore == null)
			return 0;
		for (IMagicCard c : ((CardGroup) element).expand()) {
			if (c instanceof MagicCardPhysical && ((MagicCardPhysical) c).isSideboard())
				return 0; // the Sideboard group
			break;
		}
		int n = 0;
		for (Object c : fstore.getCardStore())
			if (isProxyCard(c))
				n += ((MagicCardPhysical) c).getCount();
		return n;
	}

	private static boolean isProxyCard(Object element) {
		return element instanceof MagicCardPhysical && ((MagicCardPhysical) element).isProxy();
	}

	/** A proxy warning (not an error) on this row: the Main Deck total or a proxy card. */
	private boolean hasProxyWarning(Object element) {
		return proxiesIn(element) > 0 || isProxyCard(element);
	}

	private static String proxyWarning(int n) {
		return "Using " + n + " prox" + (n == 1 ? "y" : "ies");
	}

	public void setFStore() {
		if (getCardStore() == null)
			return;
		MemoryFilteredCardStore<ICard> mstore = new MemoryFilteredCardStore<>();
		Location loc = getCardStore().getLocation();
		MagicCardFilter filter = (MagicCardFilter) getDeckView().getFilter().clone();
		ICardStore<? extends ICard> mainStore = DataManager.getInstance().getCardStore(loc.toMainDeck());
		ICardStore<? extends ICard> sideStore = DataManager.getInstance().getCardStore(loc.toSideboard());
		if (mainStore != null)
			mstore.getCardStore().addAll(mainStore.getCards());
		if (sideStore != null)
			mstore.getCardStore().addAll(sideStore.getCards());
		mstore.setLocation(loc.toMainDeck());
		filter.getSortOrder().setSortField(MagicCardField.LEGALITY, true);
		filter.getSortOrder().setSortField(MagicCardField.SIDEBOARD, true);
		filter.setGroupFields(MagicCardField.SIDEBOARD);
		mstore.update(filter);
		this.fstore = mstore;
	}

	/** Session-only: picking a format here no longer persists it as the
	 *  deck's Default Format - that's now a deliberate choice made in Edit
	 *  Deck Properties. {@code formatSeeded} (already true by now - the combo
	 *  can't be touched before the first {@link #refresh()} builds it) keeps
	 *  the {@link #refresh()} call below from reverting this pick. */
	public void setFormat(final String f) {
		format = Format.valueOf(f);
		refresh();
	}

	protected ICardField[] getGroupFields() {
		return null;
	}

	@Override
	public IMagicColumnViewer createViewer(Composite parent) {
		tree = new GroupTreeViewer(getPreferencePageId(), parent) {
			@Override
			protected void createCustomColumns(List<AbstractColumn> columns) {
				createPageCustomColumns(columns);
			}
		};
		tree.setAutoExpandLevel(2);
		return (IMagicColumnViewer) tree;
	}

	@Override
	protected String getPreferencePageId() {
		return null;
	}

	protected void createPageCustomColumns(List<AbstractColumn> columns) {
		columns.add(new GroupColumn(false, true, false));
		columns.add(new CountColumn() {
			@Override
			public Color getBackground(Object element) {
				if (element instanceof IMagicCard) {
					String err = cardError((IMagicCard) element);
					if (err != null)
						return MagicUIActivator.COLOR_PINKINSH;
				}
				return super.getBackground(element);
			}

			@Override
			public String getToolTipText(Object element) {
				if (element instanceof IMagicCard) {
					return cardError((IMagicCard) element);
				}
				return super.getToolTipText(element);
			}
		});
		columns.add(new CostColumn());
		columns.add(new LegalityColumn() {
			@Override
			public int getColumnWidth() {
				return 140; // room for "Color Identity Invalid"
			}

			@Override
			public String getText(Object element) {
				if (isIdentityInvalid(element))
					return IDENTITY_INVALID;
				return super.getText(element);
			}

			@Override
			public Color getBackground(Object element) {
				if (isIdentityInvalid(element) || identityInvalidIn(element) > 0)
					return MagicUIActivator.COLOR_PINKINSH; // same as the other errors
				if (element instanceof IMagicCard) {
					LegalityMap legalityMap = ((IMagicCard) element).getLegalityMap();
					Legality legality = legalityMap.get(format);
					switch (legality) {
					case UNKNOWN:
					case NOT_LEGAL:
					case BANNED:
						return MagicUIActivator.COLOR_PINKINSH;
					case LEGAL:
						return MagicUIActivator.COLOR_GREENISH;
					case RESTRICTED:
						return Display.getDefault().getSystemColor(SWT.COLOR_DARK_YELLOW);
					default:
						break;
					}
				}
				return super.getBackground(element);
			}
		});
		columns.add(new GenColumn(MagicCardField.ERROR, "Error") {
			@Override
			public int getColumnWidth() {
				return 250;
			}

			@Override
			public String getText(Object element) {
				if (element instanceof IMagicCard) {
					String err = cardError((IMagicCard) element);
					if (err == null && isIdentityInvalid(element))
						err = "Outside the commander's colors (" + identityColors + ")";
					int n = err == null ? identityInvalidIn(element) : 0;
					if (n > 0)
						err = n + " card" + (n == 1 ? "" : "s") + " outside the commander's colors (" + identityColors
								+ ")";
					if (err == null && proxiesIn(element) > 0)
						err = proxyWarning(proxiesIn(element)); // a warning, not an error
					else if (err == null && isProxyCard(element))
						err = "Proxy";
					return err;
				}
				return super.getToolTipText(element);
			}

			@Override
			public Color getBackground(Object element) {
				if (element instanceof IMagicCard && hasProxyWarning(element)
						&& cardError((IMagicCard) element) == null && identityInvalidIn(element) == 0
						&& !isIdentityInvalid(element))
					return MagicUIActivator.COLOR_YELLOWISH;
				return super.getBackground(element);
			}

			@Override
			public String getToolTipText(Object element) {
				if (hasProxyWarning(element))
					return "Legal for the format's card pool, but proxies are not allowed in sanctioned play";
				return super.getToolTipText(element);
			}
		});
	}

	protected void reloadLegalityCombo(Combo comboLegality) {
		comboLegality.removeAll();
		Map<Format, Legality> deckMap = this.deckLegalities.mapOfLegality();
		for (final Format f : deckMap.keySet()) {
			String label = getFormatLabel(f, deckMap.get(f));
			comboLegality.add(label);
			comboLegality.setData(label, f.name());
		}
		comboLegality.setText(getFormatLabel(format, deckMap.get(format)));
	}

	private String getFormatLabel(Format f, Legality legality) {
		// the card pool may be legal while the colors are not
		if (f instanceof CommanderFormat && !identityOutside.isEmpty())
			return f.name() + " - " + IDENTITY_INVALID;
		if (legality == Legality.UNKNOWN)
			return f.name();
		return f.name() + " - " + legality.getLabel();
	}

	/** Set with each {@link #getStatusMessage()}: red / yellow / green. */
	private volatile Color statusBackground;

	@Override
	protected Color getStatusBackground() {
		return statusBackground;
	}

	@Override
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public String getStatusMessage() {
		if (fstore == null || format == null || stats == null)
			return "";
		String err = format.validateLegality((ICardStore) fstore.getCardStore(), stats);
		if (err == null && !identityOutside.isEmpty() && format instanceof CommanderFormat)
			err = IDENTITY_INVALID;
		int proxies = 0;
		for (Object c : fstore.getCardStore())
			if (c instanceof MagicCardPhysical && ((MagicCardPhysical) c).isProxy())
				proxies += ((MagicCardPhysical) c).getCount();
		statusBackground = err != null ? MagicUIActivator.COLOR_PINKINSH
				: proxies > 0 ? MagicUIActivator.COLOR_YELLOWISH : MagicUIActivator.COLOR_GREENISH;
		if (err == null && proxies > 0)
			return "Format: " + format.name() + " is legal - " + proxyWarning(proxies).toLowerCase()
					+ " (not allowed in sanctioned play)";
		if (err == null)
			return "Format: " + format.name() + " is legal";
		else
			return "Format: " + format.name() + " - " + err;
	}
}
