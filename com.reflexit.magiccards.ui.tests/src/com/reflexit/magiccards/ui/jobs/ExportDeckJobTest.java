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
package com.reflexit.magiccards.ui.jobs;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.List;

import com.reflexit.magiccards.core.exports.ImportExportFactory;
import com.reflexit.magiccards.core.exports.ReportType;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.core.model.storage.MemoryFilteredCardStore;

import junit.framework.TestCase;

/** An export takes its columns from the exporter, whatever the shared delegate was given before. */
public class ExportDeckJobTest extends TestCase {
	public void testColumnsOfAPreviousRunAreForgotten() throws Exception {
		ReportType type = ImportExportFactory.getByLabel("ManaDesk Full CSV");
		assertNotNull(type);
		type.getExportDelegate().setColumns(new ICardField[] { MagicCardField.COUNT });
		MagicCard base = new MagicCard();
		base.setName("Card");
		IFilteredCardStore<IMagicCard> store = new MemoryFilteredCardStore<>();
		store.setLocation(Location.createLocation("xxx"));
		store.getCardStore().add(new MagicCardPhysical(base, Location.createLocation("xxx")));
		store.update();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		new ExportDeckJob(out, type, true, store).syncRun();
		List<String> header = Arrays.asList(out.toString().split("\r?\n")[0].split(","));
		assertTrue(header.toString(), header.containsAll(Arrays.asList("NAME", "COUNT", "SIDEBOARD")));
	}
}
