/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *******************************************************************************/
package com.reflexit.magiccards.core.model;

import java.util.LinkedHashMap;

import com.reflexit.magiccards.core.model.abs.ICardField;

public class MagicCardHash extends AbstractMagicCard {
	private LinkedHashMap<ICardField, Object> fields = new LinkedHashMap<ICardField, Object>();

	@Override
	public Object get(ICardField field) {
		return fields.get(field);
	}

	protected Object doGet(ICardField field) {
		return fields.get(field);
	}

	protected boolean containsKey(ICardField field) {
		return fields.containsKey(field);
	}

	@Override
	public String getName() {
		return (String) fields.get(MagicCardField.NAME);
	}

	@Override
	@SuppressWarnings("unchecked")
	public Object clone() throws CloneNotSupportedException {
		MagicCardHash obj = (MagicCardHash) super.clone();
		if (this.fields != null)
			obj.fields = (LinkedHashMap<ICardField, Object>) this.fields.clone();
		return obj;
	}

	@Override
	public boolean set(ICardField field, Object value) {
		fields.put(field, value);
		return true;
	}

	@Override
	public void setLocation(Location location) {
		fields.put(MagicCardField.LOCATION, location);
	}

	protected void clear() {
		fields.clear();
	}
}
