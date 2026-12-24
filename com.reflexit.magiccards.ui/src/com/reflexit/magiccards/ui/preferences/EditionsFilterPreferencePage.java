/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - removed the disabled 'only last set' and format combo code
 */
package com.reflexit.magiccards.ui.preferences;

import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Group;

import com.reflexit.magiccards.core.model.FilterField;
import com.reflexit.magiccards.ui.dialogs.CardFilterDialog;
import com.reflexit.magiccards.ui.views.editions.EditionsComposite;

public class EditionsFilterPreferencePage extends AbstractFilterPreferencePage {
	private EditionsComposite comp;

	public EditionsFilterPreferencePage(CardFilterDialog cardFilterDialog) {
		super(cardFilterDialog);
		setTitle("Set Filter");
		// setDescription("A demonstration of a preference page
		// implementation");
	}

	@Override
	public void setPreferenceStore(IPreferenceStore store) {
		store.setDefault(FilterField.FORMAT.getPrefConstant(), "");
		super.setPreferenceStore(store);
		if (comp != null)
			comp.initialize();
	}

	@Override
	protected Control createContents(Composite parent) {
		// editions
		Group editions = new Group(parent, SWT.NONE);
		editions.setFont(parent.getFont());
		editions.setText("Select visible sets");
		editions.setLayout(new FillLayout());
		this.comp = new EditionsComposite(editions, SWT.CHECK | SWT.BORDER | SWT.FULL_SELECTION, true);
		this.comp.setPreferenceStore(getPreferenceStore());
		this.comp.initialize();
		setPreferenceStore(getPreferenceStore());
		return editions;
	}

	@Override
	public boolean performOk() {
		super.performOk();
		if (this.comp != null) {
			this.comp.performApply();
		}
		return true;
	}

	@Override
	public void performDefaults() {
		if (this.comp != null) {
			comp.setToDefaults();
		}
		super.performDefaults();
	}
}
