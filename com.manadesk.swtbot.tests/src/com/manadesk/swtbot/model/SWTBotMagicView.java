package com.manadesk.swtbot.model;

import org.eclipse.jface.bindings.keys.KeyStroke;
import org.eclipse.jface.bindings.keys.ParseException;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swtbot.eclipse.finder.SWTWorkbenchBot;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotMenu;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotToolbarDropDownButton;
import org.eclipse.ui.IViewReference;

import com.reflexit.magiccards.ui.views.Presentation;

public class SWTBotMagicView extends SWTBotView {
	private static KeyStroke esckey;
	static {
		try {
			esckey = KeyStroke.getInstance("ESC");
		} catch (ParseException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}


	public SWTBotMagicView(IViewReference partReference, SWTWorkbenchBot bot) {
		super(partReference, bot);
	}

	/** True when the view has a tab folder with a "Cards" tab (a deck or a collection; the card database has none). */
	private boolean hasCardsTab() {
		return org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable.syncExec(
				new org.eclipse.swtbot.swt.finder.results.Result<Boolean>() {
					@Override
					public Boolean run() {
						return findCardsTab(getWidget());
					}
				});
	}

	private static boolean findCardsTab(org.eclipse.swt.widgets.Widget control) {
		if (control instanceof org.eclipse.swt.custom.CTabFolder)
			for (org.eclipse.swt.custom.CTabItem item : ((org.eclipse.swt.custom.CTabFolder) control).getItems())
				if ("Cards".equals(item.getText()))
					return true;
		if (control instanceof org.eclipse.swt.widgets.Composite)
			for (org.eclipse.swt.widgets.Control child : ((org.eclipse.swt.widgets.Composite) control).getChildren())
				if (findCardsTab(child))
					return true;
		return false;
	}

	public void switchPresentation(Presentation pres) {
		if (hasCardsTab())
			bot().cTabItem("Cards").activate();
		setFocus();
		clickToolbarDropDownButtonMenu("View As", pres.getLabel());
	}

	public void clickToolbarDropDownButtonMenu(String buttolTip, String label) {
		SWTBotToolbarDropDownButton groupBy = toolbarDropDownButton(buttolTip);
		final SWTBotMenu menuItem;
		try {
			menuItem = groupBy.menuItem(label);
		} catch (RuntimeException e) {
			// show what the drop-down really contains
			StringBuilder sb = new StringBuilder();
			try {
				for (SWTBotMenu m : groupBy.menuItems(new AnyMenuItem()))
					sb.append('"').append(m.getText()).append("\" ");
			} catch (RuntimeException e2) {
				sb.append("(cannot list: ").append(e2).append(')');
			}
			System.out.println("[swtbot] '" + buttolTip + "' enabled=" + groupBy.isEnabled() + ", no item '" + label
					+ "'; items = " + sb);
			throw e;
		}
		menuItem.setFocus();
		// clicking the item closes the drop-down: no ESC key press (SWTBot's keyboard needs a layout
		// file for the OS language, which does not exist for every locale)
		menuItem.click();
	}

	/** Matches every menu item (to list them all). */
	private static class AnyMenuItem extends org.eclipse.swtbot.swt.finder.matchers.AbstractMatcher<org.eclipse.swt.widgets.MenuItem> {
		@Override
		protected boolean doMatch(Object item) {
			return true;
		}

		@Override
		public void describeTo(org.hamcrest.Description description) {
			description.appendText("any menu item");
		}
	}

	public void syncExec(final Runnable runnable) {
		Display.getDefault().syncExec(new Runnable() {
			@Override
			public void run() {
				runnable.run();
			}
		});
	}
}
