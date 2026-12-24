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
package com.reflexit.magiccards.core;

import java.io.File;
import java.io.IOException;
import java.net.URL;

/**
 * File lookups on a workspace URL, kept here (not in the rcp plug-in, which has no tests) so they can be
 * tested. They read the path with {@link URL#getFile()}, as the code they replace did: the workspace URLs
 * given by Eclipse are not percent-encoded, so a folder name with a space stays a valid path.
 */
public final class WorkspaceUrls {
	private WorkspaceUrls() {
	}

	/**
	 * Finds, and optionally creates, the file <code>fileName</code> in the folder <code>folderName</code> under
	 * <code>baseUrl</code>.
	 *
	 * @param create
	 *            whether a missing folder and file are created
	 * @return the file, or <code>null</code> if <code>baseUrl</code> is null, if the folder or file does not
	 *         exist and was not (or could not be) created, or on an I/O error
	 */
	public static File findOrCreateFile(URL baseUrl, String folderName, String fileName, boolean create) {
		if (baseUrl == null) {
			return null;
		}
		try {
			File dir = new File(new URL(baseUrl, folderName).getFile());
			if (!dir.exists() && (!create || !dir.mkdir())) {
				return null;
			}
			File file = new File(dir, fileName);
			if (!file.exists() && (!create || !file.createNewFile())) {
				return null;
			}
			return file;
		} catch (IOException e) {
			return null;
		}
	}

	/**
	 * Same as {@link #findOrCreateFile(URL, String, String, boolean)}, as a URL of the file (percent-encoded,
	 * so it always reads back with <code>new File(url.toURI())</code>).
	 */
	public static URL findOrCreateFileUrl(URL baseUrl, String folderName, String fileName, boolean create) {
		File file = findOrCreateFile(baseUrl, folderName, fileName, create);
		if (file == null) {
			return null;
		}
		try {
			return file.toURI().toURL();
		} catch (IOException e) {
			return null;
		}
	}
}
