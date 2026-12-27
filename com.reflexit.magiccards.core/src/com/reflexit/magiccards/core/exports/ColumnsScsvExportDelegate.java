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

/** Semicolon-separated variant of {@link ColumnsCsvExportDelegate}. */
public class ColumnsScsvExportDelegate extends ColumnsCsvExportDelegate {
	@Override
	public String getSeparator() {
		return ";";
	}
}
