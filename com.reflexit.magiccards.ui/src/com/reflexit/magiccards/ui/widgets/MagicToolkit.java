/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - removed commented-out code
 *******************************************************************************/
package com.reflexit.magiccards.ui.widgets;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.forms.FormColors;
import org.eclipse.ui.forms.widgets.FormToolkit;

public class MagicToolkit extends FormToolkit {
	private static MagicToolkit instance;

	private MagicToolkit() {
		super(new FormColors(Display.getCurrent()) {
			@Override
			protected void initialize() {
				background = display.getSystemColor(SWT.COLOR_WIDGET_BACKGROUND);
				foreground = display.getSystemColor(SWT.COLOR_WIDGET_FOREGROUND);
				initializeColorTable();
				updateBorderColor();
			}
		});
	}

	public static MagicToolkit getInstance() {
		if (instance == null)
			instance = new MagicToolkit();
		return instance;
	}

	@Override
	public Label createLabel(Composite parent, String text) {
		Label label = super.createLabel(parent, text);
		label.setBackground(parent.getBackground());
		return label;
	}
	
	public Button createButton(Composite parent, String text, int style, ISingleSelectionListener lis) {
		Button button = new Button(parent, style);
		if (text != null)
			button.setText(text);
		if ((style & SWT.RADIO) == 0) {
			adapt(button, false, false);
		} else {
			button.setForeground(parent.getForeground());
		}
		if (lis != null)
			button.addSelectionListener(lis);
		return button;
	}

	public Composite createGroup(Composite parent, String string) {
		Group group = new Group(parent, SWT.BORDER);
		group.setText(string);
		adapt(group, false, false);
		return group;
	}
}
