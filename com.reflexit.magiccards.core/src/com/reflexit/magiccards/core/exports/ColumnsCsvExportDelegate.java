/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *******************************************************************************/
package com.reflexit.magiccards.core.exports;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.LegalityMap;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.abs.ICardField;

/**
 * "ManaDesk Columns CSV": like the Full CSV, but the columns are those shown by the list being exported, in its
 * order. The screen gives them with {@link #setColumns}, so only a screen that has columns (a deck's or
 * collection's Export tab) offers it; with none given it writes the Full CSV columns. It exports the lines of that
 * list only: no sideboard or extra list is added.
 */
public class ColumnsCsvExportDelegate extends CsvExportDelegate {
	@Override
	public boolean isScreenColumns() {
		return true;
	}

	@Override
	public boolean isMultipleLocationSupported() {
		return false;
	}

	/** Fixed: the columns are those of a list, which the Exporters preference page does not have. */
	@Override
	public String getExample() {
		String s = getSeparator();
		return String.join(s, "COUNT", "NAME", "SET", "COLLNUM", "FINISH") + "\n"
				+ String.join(s, "1", "Abandon Hope", "Tempest", "107", "Nonfoil") + "\n"
				+ String.join(s, "4", "Abaddon the Despoiler", escape("Warhammer 40,000 Commander"), "171", "Foil") + "\n";
	}

	@Override
	public Object getObjectByField(IMagicCard card, ICardField field) {
		Object value = super.getObjectByField(card, field);
		// card database columns the Full CSV does not carry
		if (value instanceof LegalityMap)
			return ((LegalityMap) value).getLabel();
		if (field == MagicCardField.SET_RELEASE && value instanceof Date)
			return new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format((Date) value);
		if (field == MagicCardField.DIGITAL) {
			if (Boolean.parseBoolean(String.valueOf(value)))
				return "Digital";
			return Boolean.parseBoolean(String.valueOf(card.get(MagicCardField.ONLINE))) ? "Also online" : "";
		}
		return value;
	}
}
