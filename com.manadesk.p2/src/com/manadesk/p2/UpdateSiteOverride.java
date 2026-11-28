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
package com.manadesk.p2;

import java.io.File;
import java.net.URI;
import java.net.URISyntaxException;

/**
 * Lets a developer point the self-update at another p2 repository - a folder such as
 * <code>com.reflexit.magiccards.product/target/repository</code>, or a web address - without a UI: start the
 * application with <code>-Dma.repo=&lt;folder or address&gt;</code> (in <code>manadesk.ini</code>, under
 * <code>-vmargs</code>). Nothing changes when the property is absent.
 */
public final class UpdateSiteOverride {
	/** The system property naming the update site to use for testing. */
	public static final String PROPERTY = "ma.repo";

	private UpdateSiteOverride() {
	}

	/** The update site named by {@link #PROPERTY}, or <code>null</code> when it is not set (or not usable). */
	public static URI current() {
		return parse(System.getProperty(PROPERTY));
	}

	/**
	 * Turns a property value into a repository address: an http(s)/ftp/file address is kept, anything else is a
	 * folder on this computer (Windows <code>C:\...</code> paths included). The result always ends with a slash.
	 * Surrounding quotes are ignored; <code>null</code> for a blank or unusable value.
	 */
	public static URI parse(String value) {
		if (value == null) {
			return null;
		}
		String text = value.trim();
		if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
			text = text.substring(1, text.length() - 1).trim();
		}
		if (text.isEmpty()) {
			return null;
		}
		try {
			URI uri;
			if (text.matches("(?i)(https?|ftp|file):.*")) {
				uri = new URI(text);
			} else {
				uri = new File(text).toURI();
			}
			String asText = uri.toString();
			if (!asText.endsWith("/")) {
				uri = new URI(asText + "/");
			}
			return uri;
		} catch (URISyntaxException e) {
			return null;
		}
	}
}
