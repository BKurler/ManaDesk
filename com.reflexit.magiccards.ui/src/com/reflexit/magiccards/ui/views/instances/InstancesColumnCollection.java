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
package com.reflexit.magiccards.ui.views.instances;

import java.util.EnumSet;
import java.util.List;

import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.ui.views.columns.AbstractColumn;
import com.reflexit.magiccards.ui.views.columns.MagicColumnCollection;

/**
 * Columns offered by the Instances view: the printing facts (as in Printings) plus
 * everything tied to an owned copy (count, location, ownership, condition, ...).
 * The card face - cost, type, P/T, texts, colors, legality - and the card-level
 * flags Digital and EDHREC Rank are the same on every copy of a card, so they are
 * not offered. Traits stays (it carries Reprint, as in Printings).
 */
public class InstancesColumnCollection extends MagicColumnCollection {
	static final EnumSet<MagicCardField> NOT_APPLICABLE_TO_INSTANCES = EnumSet.of(MagicCardField.COST,
			MagicCardField.TYPE, MagicCardField.POWER, MagicCardField.TOUGHNESS, MagicCardField.ORACLE,
			MagicCardField.TEXT, MagicCardField.COLOR, MagicCardField.CTYPE, MagicCardField.COLOR_IDENTITY,
			MagicCardField.COLOR_IDENTITY_EXTENDED, MagicCardField.PRODUCED_MANA, MagicCardField.LEGALITY,
			MagicCardField.DIGITAL, MagicCardField.EDHREC_RANK);

	public InstancesColumnCollection(String prefPageId) {
		super(prefPageId);
	}

	@Override
	protected void createColumns(List<AbstractColumn> columns) {
		super.createColumns(columns);
		columns.removeIf(c -> NOT_APPLICABLE_TO_INSTANCES.contains(c.getDataField()));
	}
}
