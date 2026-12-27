/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - tests of the empty values in number placeholders
 *******************************************************************************/
package com.reflexit.magiccards.core.exports;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.reflexit.magiccards.core.model.MagicCardField;

public class CustomExportDelegateTest extends AbstarctExportTest {
	private CustomExportDelegate exporter = new CustomExportDelegate();
	private ReportType rtype;

	@Override
	@Before
	public void setUp() throws Exception {
		super.setUp();
		rtype = ImportExportFactory.createReportType("test");
		rtype.setCustom(true);
		exporter.setReportType(rtype);
	}

	@After
	public void tearDown() throws Exception {
		rtype.delete();
	}

	@Test
	public void testDefaults() {
		run(exporter);
		assertEquals(3, lines.length);
		assertTrue("Does not match " + lines[0], lines[0].equals(card1.getCount() + " " + card1.getName()));
	}

	@Test
	public void testDefaultsSep() {
		card1.set(MagicCardField.NAME, "My Name");
		rtype.setProperty(CustomExportDelegate.ROW_FORMAT_TYPE_NUM, CustomExportDelegate.FORMAT_SEP_QUOT);
		run(exporter);
		assertEquals(4, lines.length);
		assertTrue(lines[0].startsWith("COUNT"));
		assertTrue("Does not match " + lines[1], lines[1].startsWith(card1.getCount() + "," + "My Name"));
	}

	@Test
	public void testSepPipe() {
		card1.set(MagicCardField.NAME, "My|Name");
		rtype.setProperty(CustomExportDelegate.ROW_FORMAT_TYPE_NUM, CustomExportDelegate.FORMAT_SEP);
		rtype.setProperty(CustomExportDelegate.ROW_FORMAT, "|");
		run(exporter);
		assertEquals(4, lines.length);
		assertTrue(lines[0].startsWith("COUNT"));
		assertTrue("Does not match " + lines[1], lines[1].startsWith(card1.getCount() + "|" + "My|Name"));
	}

	@Test
	public void testSepPipeQuot() {
		card1.set(MagicCardField.NAME, "My|Name");
		rtype.setProperty(CustomExportDelegate.ROW_FORMAT_TYPE_NUM, CustomExportDelegate.FORMAT_SEP_QUOT);
		rtype.setProperty(CustomExportDelegate.ROW_FORMAT, "|");
		run(exporter);
		assertEquals(4, lines.length);
		assertTrue(lines[0].startsWith("COUNT"));
		assertTrue("Does not match " + lines[1], lines[1].startsWith(card1.getCount() + "|" + "\"My|Name\""));
	}

	@Test
	public void testSepSbField() {
		card1.setLocation(card1.getLocation().toSideboard());
		rtype.setProperty(CustomExportDelegate.ROW_FORMAT_TYPE_NUM, CustomExportDelegate.FORMAT_SEP);
		rtype.setProperty(CustomExportDelegate.ROW_FIELDS, "COUNT,NAME,SIDEBOARD");
		rtype.setProperty(CustomExportDelegate.SB_FIELD, "Yes/No");
		run(exporter);
		assertEquals(4, lines.length);
		assertTrue(lines[0].startsWith("COUNT"));
		assertTrue("Does not match " + lines[1],
				lines[1].startsWith(card1.getCount() + "," + card1.getName() + ",Yes"));
	}

	@Test
	public void testSepSbField2() {
		card1.setLocation(card1.getLocation().toSideboard());
		rtype.setProperty(CustomExportDelegate.ROW_FORMAT_TYPE_NUM, CustomExportDelegate.FORMAT_SEP);
		rtype.setProperty(CustomExportDelegate.ROW_FIELDS, "COUNT,NAME,SIDEBOARD");
		rtype.setProperty(CustomExportDelegate.SB_FIELD, "SB");
		run(exporter);
		assertEquals(4, lines.length);
		assertEquals(card1.getCount() + "," + card1.getName() + ",SB", lines[1]);
		assertEquals(card2.getCount() + "," + card2.getName() + ",", lines[2]);
	}

	@Test
	public void testSbField() {
		card1.setLocation(card1.getLocation().toSideboard());
		rtype.setProperty(CustomExportDelegate.ROW_FORMAT_TYPE_NUM, CustomExportDelegate.FORMAT_PRINTF);
		rtype.setProperty(CustomExportDelegate.ROW_FIELDS, "SIDEBOARD,COUNT,NAME");
		rtype.setProperty(CustomExportDelegate.SB_FIELD, "SB: ");
		rtype.setProperty(CustomExportDelegate.ROW_FORMAT, "%s%d %s");
		rtype.setProperty(CustomExportDelegate.HEADER, "#start");
		run(exporter);
		assertEquals(4, lines.length);
		assertEquals("SB: " + card1.getCount() + " " + card1.getName(), lines[1]);
		assertEquals(card2.getCount() + " " + card2.getName(), lines[2]);
	}

	@Test
	public void testEmptyValueInANumberPlaceholderWritesNothing() {
		Object[] values = { "", "Sol Ring" };
		assertEquals("[] Sol Ring", String.format(CustomExportDelegate.printfFormatFor("[%d] %s", values), values));
		assertEquals("[     ] Sol Ring",
				String.format(CustomExportDelegate.printfFormatFor("[%05.2f] %s", values), values));
		assertEquals("Sol Ring []", String.format(CustomExportDelegate.printfFormatFor("%2$s [%1$d]", values), values));
		assertEquals("[] Sol Ring",
				java.text.MessageFormat.format(CustomExportDelegate.javaFormatFor("[{0,number,#}] {1}", values), values));
	}

	@Test
	public void testNumberPlaceholdersWithAValueAreKept() {
		Object[] values = { 4, "%d" };
		assertEquals("%d%% %s", CustomExportDelegate.printfFormatFor("%d%% %s", values));
		assertEquals("{0,number,#} {1}", CustomExportDelegate.javaFormatFor("{0,number,#} {1}", values));
	}
}
