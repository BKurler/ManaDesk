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
package com.reflexit.magiccards.core.locale;

import java.util.Arrays;
import java.util.Locale;

import junit.framework.TestCase;

/**
 * Characterization of {@link NLSLocal}: how a bundle name and a locale turn into property files and how
 * the values land in the public fields of a class (static) or of an object (instance). Written before the
 * deprecated {@code AccessController}/{@code SecurityManager} code in {@code initializeMessages} is
 * replaced, so the loading behavior is pinned down first. Pure logic: runs as plain JUnit or as a
 * JUnit Plug-in Test; uses its own {@code NLSLocalTestMessages*.properties} files, never the real card text.
 * <p>
 * Note: the {@code AccessController.doPrivileged} branch only runs when a SecurityManager is installed,
 * which Java 17 does not allow by default, so it cannot be exercised here.
 */
public class NLSLocalTest extends TestCase {
	private static final String BUNDLE = "com.reflexit.magiccards.core.locale.NLSLocalTestMessages";

	/** Static fields, filled when the loaded object is the class itself. */
	public static class StaticMsgs {
		public static String Hello;
		public static String OnlyDefault;
		public static String OnlyFr;
		public static String Greeting;
		public static String Missing;
		public static final String FIXED = "fixed";
	}

	/** Instance fields, filled when the loaded object is an instance (as {@link LocalizedText} does). */
	public static class InstanceMsgs {
		public String Hello;
		public String OnlyDefault;
		public String Missing;
	}

	@Override
	protected void setUp() {
		StaticMsgs.Hello = null;
		StaticMsgs.OnlyDefault = null;
		StaticMsgs.OnlyFr = null;
		StaticMsgs.Greeting = null;
		StaticMsgs.Missing = null;
	}

	public void testSuffixesLanguageAndCountry() {
		assertEquals(Arrays.asList("_fr_CA.properties", "_fr.properties", ".properties"),
				Arrays.asList(NLSLocal.buildNlSuffixes(new Locale("fr", "CA"))));
	}

	public void testSuffixesLanguageOnly() {
		assertEquals(Arrays.asList("_en.properties", ".properties"),
				Arrays.asList(NLSLocal.buildNlSuffixes(Locale.ENGLISH)));
	}

	public void testSuffixesRootLocale() {
		assertEquals(Arrays.asList("_.properties", ".properties"),
				Arrays.asList(NLSLocal.buildNlSuffixes(Locale.ROOT)));
	}

	public void testDefaultFileFillsStaticFields() {
		NLSLocal.initializeMessages(BUNDLE, StaticMsgs.class, Locale.ENGLISH);
		assertEquals("Hello", StaticMsgs.Hello);
		assertEquals("Only default", StaticMsgs.OnlyDefault);
	}

	public void testSpecificFileOverridesDefault() {
		NLSLocal.initializeMessages(BUNDLE, StaticMsgs.class, new Locale("de"));
		assertEquals("Hallo", StaticMsgs.Hello);
		// a key missing from the specific file comes from the default one
		assertEquals("Only default", StaticMsgs.OnlyDefault);
	}

	public void testUnicodeEscapesAreDecoded() {
		NLSLocal.initializeMessages(BUNDLE, StaticMsgs.class, new Locale("de"));
		assertEquals("Gr\u00fc\u00dfe", StaticMsgs.Greeting);
	}

	public void testMostSpecificVariantWins() {
		NLSLocal.initializeMessages(BUNDLE, StaticMsgs.class, new Locale("fr", "CA"));
		assertEquals("Allo", StaticMsgs.Hello); // _fr_CA beats _fr
		assertEquals("Seulement", StaticMsgs.OnlyFr); // only in _fr
		assertEquals("Only default", StaticMsgs.OnlyDefault);
	}

	public void testLanguageVariantWhenCountryFileMissing() {
		NLSLocal.initializeMessages(BUNDLE, StaticMsgs.class, new Locale("fr", "BE"));
		assertEquals("Bonjour", StaticMsgs.Hello);
	}

	public void testUnknownLocaleFallsBackToDefault() {
		NLSLocal.initializeMessages(BUNDLE, StaticMsgs.class, Locale.JAPANESE);
		assertEquals("Hello", StaticMsgs.Hello);
	}

	public void testKeyWithoutFieldIsIgnoredAndFieldWithoutKeyStaysNull() {
		// the files contain "NoSuchField", which has no field: ignored, no failure
		NLSLocal.initializeMessages(BUNDLE, StaticMsgs.class, Locale.ENGLISH);
		assertNull(StaticMsgs.Missing);
	}

	public void testFinalFieldIsNeverOverwritten() {
		NLSLocal.initializeMessages(BUNDLE, StaticMsgs.class, Locale.ENGLISH);
		assertEquals("fixed", StaticMsgs.FIXED);
	}

	public void testInstanceFieldsFilledWhenObjectIsAnInstance() {
		InstanceMsgs msgs = new InstanceMsgs();
		NLSLocal.initializeMessages(BUNDLE, msgs, new Locale("de"));
		assertEquals("Hallo", msgs.Hello);
		assertEquals("Only default", msgs.OnlyDefault);
		assertNull(msgs.Missing);
	}

	public void testMissingBundleLeavesFieldsUntouched() {
		NLSLocal.initializeMessages("com.reflexit.magiccards.core.locale.NoSuchBundle", StaticMsgs.class,
				Locale.ENGLISH);
		assertNull(StaticMsgs.Hello);
	}

	public void testRealEnglishCardText() {
		CardTextLocal text = CardTextLocal.getCardText(Locale.ENGLISH);
		assertEquals("Artifact", text.Type_Artifact);
		assertEquals("Bloodrush", text.Ability_Bloodrush);
		assertEquals("Artifact", text.getFieldValue("Type_Artifact"));
	}
}
