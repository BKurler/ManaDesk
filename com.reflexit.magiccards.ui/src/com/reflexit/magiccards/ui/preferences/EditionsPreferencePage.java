/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - deleting a set that has cards is refused (sets can no longer be hidden)
 *     Rémi Dutil (2026) - removed the Add/Remove set buttons (the dropped
 *                         "Extending Card Database" activity gated them)
 */
package com.reflexit.magiccards.ui.preferences;

import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.views.editions.EditionsComposite;

public class EditionsPreferencePage extends PreferencePage implements IWorkbenchPreferencePage {
	private EditionsComposite comp;

	public EditionsPreferencePage() {
		setTitle("Scryfall Card Sets");
		setDescription("You can edit set information using inline cell editor");
	}

	@Override
	public void setPreferenceStore(IPreferenceStore store) {
		super.setPreferenceStore(store);
		if (comp != null)
			comp.initialize();
	}

	@Override
	protected Control createContents(Composite parent) {
		this.comp = new EditionsComposite(parent, SWT.BORDER | SWT.FULL_SELECTION | SWT.MULTI, false);
		this.comp.setPreferenceStore(getPreferenceStore());
		this.comp.initialize();
		return comp;
	}

	@Override
	public boolean performOk() {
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

	@Override
	public void init(IWorkbench workbench) {
		setPreferenceStore(MagicUIActivator.getDefault().getPreferenceStore());
	}
}
