/*
 * Contributors:
 *     Rémi Dutil (2026) - created for ManaDesk: proxy filter checkbox group
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 */
package com.reflexit.magiccards.ui.preferences.feditors;

import java.util.Collection;
import java.util.Iterator;

import org.eclipse.jface.preference.BooleanFieldEditor;
import org.eclipse.jface.preference.FieldEditor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Group;

import com.reflexit.magiccards.core.model.ISearchableProperty;
import com.reflexit.magiccards.core.model.Proxies;

public class ProxyPreferenceGroup extends MFieldEditorPreferencePage {
	private Group group;

	@Override
	protected void createFieldEditors() {
		this.group = new Group(getFieldEditorParent(), SWT.NONE);
		this.group.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
		this.group.setText("Proxy");
		this.group.setFont(getFieldEditorParent().getFont());
		Composite parent = this.group;
		Proxies proxies = Proxies.getInstance();
		for (Iterator<?> iterator = proxies.getIds().iterator(); iterator.hasNext();) {
			String id = (String) iterator.next();
			addCheckBox(id, proxies.getNameById(id), parent);
		}
	}

	public ISearchableProperty getSearchablePropery() {
		return Proxies.getInstance();
	}

	@Override
	public Collection<String> getIds() {
		return getSearchablePropery().getIds();
	}

	private FieldEditor addCheckBox(String id, String name, Composite parent) {
		BooleanFieldEditor editor = new BooleanFieldEditor(id, name, parent);
		addField(editor);
		return editor;
	}

	@Override
	protected void adjustGridLayout() {
		GridLayout layout = (GridLayout) this.group.getLayout();
		layout.marginHeight = 5;
		layout.marginWidth = 5;
		super.adjustGridLayout();
	}
}
