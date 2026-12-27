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

import java.util.EnumSet;
import java.util.Properties;
import java.util.Set;

import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.abs.ICardField;

/** What the Card Export preference page shows about an export format, hardcoded ones included. */
public final class ExporterSettings {
	/** Follows, in the list, the name of a format built into ManaDesk (not defined by the user). */
	public static final String HARDCODED_MARK = " (Hardcoded)";
	/** The "Method" of a hardcoded format that is not a separated-fields one. */
	public static final String BUILT_IN_METHOD = "Built-in";
	/** The "Fields" of a format that exports the columns of the list on screen. */
	public static final String SHOWN_COLUMNS = "The columns shown in the Cards tab";

	private static final Set<MagicCardField> NUMBERS = EnumSet.of(MagicCardField.CMC, MagicCardField.CMC_FLIP,
			MagicCardField.GATHERERID, MagicCardField.TCGID, MagicCardField.UNIQUE_COUNT, MagicCardField.SIZE,
			MagicCardField.SIDE, MagicCardField.HASHCODE, MagicCardField.COUNT, MagicCardField.FORTRADECOUNT,
			MagicCardField.OWN_COUNT, MagicCardField.OWN_TOTAL, MagicCardField.OWN_UNIQUE,
			MagicCardField.CREATURE_COUNT, MagicCardField.COUNT4, MagicCardField.EDHREC_RANK,
			MagicCardField.GENUINE_OWN_COUNT, MagicCardField.GENUINE_OWN_UNIQUE,
			MagicCardField.UNIQUE_COUNT_BY_FINISH, MagicCardField.OWN_UNIQUE_BY_FINISH,
			MagicCardField.GENUINE_OWN_UNIQUE_BY_FINISH, MagicCardField.COUNT4_BY_FINISH,
			MagicCardField.GENUINE_COUNT4, MagicCardField.GENUINE_COUNT4_BY_FINISH);
	private static final Set<MagicCardField> DECIMALS = EnumSet.of(MagicCardField.PRICE, MagicCardField.DBPRICE,
			MagicCardField.PERCENT_COMPLETE, MagicCardField.PERCENT4_COMPLETE,
			MagicCardField.PERCENT_COMPLETE_GENUINE, MagicCardField.PERCENT_COMPLETE_BY_FINISH,
			MagicCardField.PERCENT_COMPLETE_GENUINE_BY_FINISH, MagicCardField.PERCENT4_COMPLETE_BY_FINISH,
			MagicCardField.PERCENT4_COMPLETE_GENUINE, MagicCardField.PERCENT4_COMPLETE_GENUINE_BY_FINISH);
	private static final Set<MagicCardField> YES_NO = EnumSet.of(MagicCardField.OWNERSHIP, MagicCardField.SIDEBOARD,
			MagicCardField.EXTRA, MagicCardField.PROXY);
	private static final Set<MagicCardField> DATES = EnumSet.of(MagicCardField.DATE, MagicCardField.SET_RELEASE);

	/**
	 * What kind of value a field holds, for the one who writes a format: "Number" (%d), "Decimal" (%.2f),
	 * "Yes/No", "Date" or "Text". Power and toughness are text: a card can have "*".
	 */
	public static String fieldType(ICardField field) {
		if (NUMBERS.contains(field))
			return "Number";
		if (DECIMALS.contains(field))
			return "Decimal";
		if (YES_NO.contains(field))
			return "Yes/No";
		return DATES.contains(field) ? "Date" : "Text";
	}

	private ExporterSettings() {
	}

	public static String listLabel(ReportType type) {
		return type.isCustom() ? type.getLabel() : type.getLabel() + HARDCODED_MARK;
	}

	/** The format of a line of the list, see {@link #listLabel}. */
	public static ReportType byListLabel(String item) {
		ReportType type = ImportExportFactory.getByLabel(item);
		if (type == null && item != null && item.endsWith(HARDCODED_MARK))
			type = ImportExportFactory.getByLabel(item.substring(0, item.length() - HARDCODED_MARK.length()));
		return type;
	}

	/**
	 * The settings of a hardcoded format, keyed as those of a custom one ({@link CustomExportDelegate}). A CSV
	 * format tells its method, separator, header line and fields; any other has its extension only, as its layout
	 * is code.
	 *
	 * @param example
	 *            the output of the format, with its header row
	 */
	public static Properties describe(ReportType type, String example) {
		Properties res = new Properties();
		res.setProperty(ReportType.EXT_PROP, type.getExtension());
		String method = BUILT_IN_METHOD;
		String separator = "";
		String header = "";
		String fields = "";
		IExportDelegate<?> delegate = type.getExportDelegate();
		if (delegate instanceof CsvExportDelegate) {
			method = CustomExportDelegate.getFormatLabels()[CustomExportDelegate.FORMAT_SEP_QUOT];
			separator = ((CsvExportDelegate) delegate).getSeparator();
			if (delegate.isScreenColumns()) {
				fields = SHOWN_COLUMNS;
			} else if (example != null) {
				header = example.split("\r?\n", 2)[0];
				fields = header.replace("\"", "").replace(separator, ", ");
			}
		}
		res.setProperty(CustomExportDelegate.ROW_FORMAT_TYPE, method);
		res.setProperty(CustomExportDelegate.ROW_FORMAT, separator);
		res.setProperty(CustomExportDelegate.HEADER, header);
		res.setProperty(CustomExportDelegate.ROW_FIELDS, fields);
		res.setProperty(CustomExportDelegate.FOOTER, "");
		res.setProperty(CustomExportDelegate.SB_HEADER, "");
		res.setProperty(CustomExportDelegate.SB_FIELD, "");
		return res;
	}
}
