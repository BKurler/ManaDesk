

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - isDigitalList(): copies in a digital deck / collection get no Condition, Proxy or Etched
 *     Rémi Dutil (2026) - apply the Proxy field on OK
 *     Rémi Dutil (2026) - apply the Finish field on OK
 *     Rémi Dutil (2026) - Ownership follows OwnershipRules: only the values
 *                         matching the cards' deck / collection are offered
 *                         and applied
 *     Rémi Dutil (2026) - the Finish combo no longer offers "Auto" - always a
 *                         real value
 *     Rémi Dutil (2026) - in a For Trade collection the "fortrade" tag cannot be removed, nor a proxy set
 *     Rémi Dutil (2026) - a Count change is refused in an owned (non-virtual) deck
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 */

package com.reflexit.magiccards.ui.dialogs;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Link;
import org.eclipse.swt.widgets.Shell;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.model.CardCondition;
import com.reflexit.magiccards.core.model.CardFinish;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.ForTradeRules;
import com.reflexit.magiccards.core.model.OwnershipRules;
import com.reflexit.magiccards.core.model.abs.ICardField;

public class EditMagicCardPhysicalDialog extends EditCardsPropertiesDialog {
	private Collection<MagicCardPhysical> cards;

	public EditMagicCardPhysicalDialog(Shell parentShell, MagicCardPhysical card) {
		this(parentShell, Collections.singletonList(card));
	}

	public EditMagicCardPhysicalDialog(Shell parentShell, Collection<MagicCardPhysical> cards) {
		super(parentShell, new PreferenceStore());
		this.cards = cards;
		// populate store
		boolean first = true;
		for (Iterator<MagicCardPhysical> iterator = cards.iterator(); iterator.hasNext();) {
			MagicCardPhysical card = iterator.next();
			if (first) {
				ICardField[] allFields = MagicCardField.allFields();
				for (ICardField f : allFields) {
					Object value = card.get(f);
					String svalue = String.valueOf(value == null ? "" : value);
					store.setDefault(f.name(), svalue);
				}
				first = false;
			} else {
				ICardField[] allFields = MagicCardField.allFields();
				for (ICardField f : allFields) {
					Object value = card.get(f);
					String svalue = String.valueOf(value == null ? "" : value);
					if (!svalue.equals(store.getDefaultString(f.name()))) {
						store.setDefault(f.name(), UNCHANGED);
					}
				}
				store.setDefault(EditCardsPropertiesDialog.NAME_FIELD, "<Multiple Cards>: " + cards.size());
			}
		}
	}

	@Override
	protected boolean isDigitalList() {
		if (!com.reflexit.magiccards.core.model.DigitalSupport.isEnabled() || cards.isEmpty())
			return false;
		for (MagicCardPhysical card : cards)
			if (!com.reflexit.magiccards.core.model.DigitalRules.isDigital(card.getLocation()))
				return false;
		return true;
	}

	@Override
	protected void createBodyArea(Composite parent) {
		super.createBodyArea(parent);
		// !!! RD createLinkToCardPritingEditor();
	}

	public void createLinkToCardPritingEditor() {
		if (cards.size() > 0) {
			@SuppressWarnings("unused")
			Label label = new Label(area, SWT.NONE);
			Link link = new Link(area, SWT.NONE);
			link.setText("<a>Edit card printing instead</a>");
			link.addSelectionListener(new SelectionAdapter() {
				@Override
				public void widgetSelected(SelectionEvent e) {
					Object el = cards.iterator().next();
					if (el instanceof MagicCardPhysical) {
						MagicCard card = ((MagicCardPhysical) el).getBase();
						new EditMagicCardDialog(getShell(), card).open();
						close();
					}
				}
			});
		}
	}

	@Override
	@SuppressWarnings({ "unchecked", "rawtypes" })
	protected void okPressed() {
		String veto = countVeto();
		if (veto != null) {
			MessageDialog.openError(getShell(), "Count", veto);
			return;
		}
		veto = specialVeto();
		if (veto == null)
			veto = proxyVeto();
		if (veto != null) {
			MessageDialog.openError(getShell(), "For Trade", veto);
			return;
		}
		super.okPressed();
		new Job("Updating edited cards") {
			@Override
			protected IStatus run(IProgressMonitor monitor) {
				HashSet<ICardField> set = new HashSet<>();
				for (Iterator<MagicCardPhysical> iterator = cards.iterator(); iterator.hasNext();) {
					MagicCardPhysical card = iterator.next();
					editCard(card, store, false, set);
				}
				DataManager.getInstance().updateList((Collection) cards, set);
				// DataManager.reconcile();
				return Status.OK_STATUS;
			}
		}.schedule();
	}

	/** Why the edited Count cannot be applied (any change in an owned deck), or {@code null}. */
	private String specialVeto() {
		String edited = store.getString(EditCardsPropertiesDialog.SPECIAL_FIELD);
		if (UNCHANGED.equals(edited))
			return null;
		for (MagicCardPhysical card : cards) {
			String veto = ForTradeRules.specialVeto(card, edited);
			if (veto != null)
				return veto;
		}
		return null;
	}

	/** Why the edited proxy flag cannot be applied (a proxy in a For Trade collection), or {@code null}. */
	private String proxyVeto() {
		String edited = store.getString(EditCardsPropertiesDialog.PROXY_FIELD);
		if (UNCHANGED.equals(edited) || !Boolean.parseBoolean(edited))
			return null;
		for (MagicCardPhysical card : cards) {
			String veto = ForTradeRules.fieldVeto(DataManager.getInstance().getCardStore(card.getLocation()),
					MagicCardField.PROXY, Boolean.TRUE);
			if (veto != null)
				return veto;
		}
		return null;
	}

	private String countVeto() {
		String edited = store.getString(MagicCardField.COUNT.name());
		if (UNCHANGED.equals(edited))
			return null;
		int next;
		try {
			next = Integer.parseInt(edited.trim());
		} catch (NumberFormatException e) {
			return null; // reported as an invalid value when applied
		}
		for (MagicCardPhysical card : cards) {
			String veto = OwnershipRules.countChangeVeto(DataManager.getInstance().getCardStore(card.getLocation()),
					card.getCount(), next);
			if (veto != null)
				return veto;
		}
		return null;
	}

	private void editCard(MagicCardPhysical card, PreferenceStore store, boolean update, Set<ICardField> fieldSet) {
		boolean modified = false;
		modified = setField(card, store, MagicCardField.COUNT, fieldSet) || modified;
		modified = setField(card, store, MagicCardField.PRICE, fieldSet) || modified;
		modified = setField(card, store, MagicCardField.COMMENT, fieldSet) || modified;
		// ownership only changes towards the card's deck / collection
		if (OwnershipRules.canSetOwn(card, Boolean.parseBoolean(store.getString(MagicCardField.OWNERSHIP.name()))))
			modified = setField(card, store, MagicCardField.OWNERSHIP, fieldSet) || modified;
		String special = card.getSpecial();
		String especial = store.getString(EditCardsPropertiesDialog.SPECIAL_FIELD);
		if (!UNCHANGED.equals(especial) && !especial.equals(special)) {
			card.setSpecialTag(especial);
			fieldSet.add(MagicCardField.SPECIAL);
			modified = true;
		}
		String econd = store.getString(EditCardsPropertiesDialog.CONDITION_FIELD);
		if (!UNCHANGED.equals(econd)) {
			CardCondition next = CardCondition.resolve(econd); // "" -> null (not graded)
			if (card.getCondition() != next) {
				card.setCondition(next);
				fieldSet.add(MagicCardField.CONDITION);
				modified = true;
			}
		}
		String efinish = store.getString(EditCardsPropertiesDialog.FINISH_FIELD);
		if (!UNCHANGED.equals(efinish)) {
			// the combo only ever offers real labels now (no "Auto" choice), so this
			// always resolves to a real value in practice
			CardFinish next = CardFinish.resolve(efinish);
			if (next != null && card.getRawFinish() != next) {
				card.setFinish(next);
				fieldSet.add(MagicCardField.FINISH);
				modified = true;
			}
		}
		String eproxy = store.getString(EditCardsPropertiesDialog.PROXY_FIELD);
		if (!UNCHANGED.equals(eproxy)) {
			boolean next = Boolean.parseBoolean(eproxy);
			if (card.isProxy() != next) {
				card.setProxy(next);
				fieldSet.add(MagicCardField.PROXY);
				modified = true;
			}
		}
		if (modified && update) {
			DataManager.getInstance().update(card, fieldSet);
		}
	}

	@Override
	protected boolean allowOwnership(boolean own) {
		for (MagicCardPhysical card : cards) {
			if (OwnershipRules.canSetOwn(card, own))
				return true;
		}
		return false;
	}

	protected boolean setField(MagicCardPhysical card, PreferenceStore store, ICardField field,
			Set<ICardField> fieldSet) {
		Boolean modified = false;
		String orig = String.valueOf(card.get(field));
		String edited = store.getString(field.name());
		if (!UNCHANGED.equals(edited) && !edited.equals(orig)) {
			try {
				card.set(field, edited);
				modified = true;
			} catch (Exception e) {
				// was bad value
				MessageDialog.openError(getShell(), "Error", "Invalid value for " + field + ": " + edited);
			}
		}
		return modified;
	}
}
