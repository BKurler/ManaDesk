package com.manadesk.swtbot.model;

import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.results.VoidResult;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.intro.IIntroManager;
import org.eclipse.ui.intro.IIntroPart;
import org.eclipse.ui.PlatformUI;
import org.eclipse.swtbot.eclipse.finder.SWTWorkbenchBot;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;

import com.reflexit.magiccards.ui.PerspectiveFactoryMagic;
import com.reflexit.magiccards.ui.gallery.GalleryView;
import com.reflexit.magiccards.ui.preferences.MagicDbViewPreferencePage;
import com.reflexit.magiccards.ui.preferences.PreferenceConstants;
import com.reflexit.magiccards.ui.preferences.PreferenceInitializer;
import com.reflexit.magiccards.ui.views.MagicDbView;
import com.reflexit.magiccards.ui.views.lib.DeckView;

public class SWTMABot extends SWTWorkbenchBot {
	public SWTMABot() {
		System.setProperty("junit.testing", "true");
	}

	public void resetPrefs() {
		IPreferenceStore mdbStore = PreferenceInitializer.getMdbStore();
		PreferenceInitializer.setToDefault(mdbStore);
		PreferenceInitializer.setToDefault(PreferenceInitializer.getFilterStore(MagicDbViewPreferencePage.PPID));
		mdbStore.setValue(PreferenceConstants.GROUP_FIELD, "");
		IPreferenceStore deckStore = PreferenceInitializer.getDeckStore();
		PreferenceInitializer.setToDefault(deckStore);
		deckStore.setValue(PreferenceConstants.GROUP_FIELD, "");
		try {
			resetWorkbench();
		} catch (Exception e) {
			// ignore
		}
		showManaDeskPerspective();
	}

	/**
	 * The test workbench starts in the IDE default perspective (resetWorkbench
	 * resets that one), so the ManaDesk views are not there: switch to the
	 * ManaDesk perspective and make sure the card database view is open.
	 */
	public void showManaDeskPerspective() {
		closeWelcome();
		try {
			perspectiveById(PerspectiveFactoryMagic.PERSPECTIVE_ID).activate();
			resetActivePerspective();
			if (!isViewOpen(MagicDbView.ID)) {
				UIThreadRunnable.syncExec(new VoidResult() {
					@Override
					public void run() {
						try {
							PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage().showView(MagicDbView.ID);
						} catch (PartInitException e) {
							throw new IllegalStateException(e);
						}
					}
				});
			}
		} catch (RuntimeException e) {
			System.err.println("SWTBot: cannot show the ManaDesk perspective: " + e);
		}
	}

	/** The test workbench opens on the Eclipse Welcome page, which hides every view. */
	private void closeWelcome() {
		UIThreadRunnable.syncExec(new VoidResult() {
			@Override
			public void run() {
				try {
					IIntroManager intros = PlatformUI.getWorkbench().getIntroManager();
					IIntroPart intro = intros.getIntro();
					if (intro != null)
						intros.closeIntro(intro);
				} catch (RuntimeException e) {
					// nothing to close
				}
			}
		});
	}

	private boolean isViewOpen(String id) {
		try {
			return viewById(id) != null;
		} catch (RuntimeException e) {
			return false;
		}
	}

	public SWTBotMagicView deck(String title) {
		SWTBotMagicView swtBotDeckView = viewByTitle(title);
		swtBotDeckView.show();
		return swtBotDeckView;
	}

	public SWTBotMagicView deck() {
		SWTBotView deckView = viewById(DeckView.ID);
		return new SWTBotMagicView(deckView.getReference(), this);
	}

	public SWTBotMagicView db() {
		SWTBotView view = viewById(MagicDbView.ID);
		return new SWTBotMagicView(view.getReference(), this);
	}

	public SWTBotMagicView gallery() {
		return viewById(GalleryView.ID);
	}

	@Override
	public SWTBotMagicView viewById(String id) {
		SWTBotView view = super.viewById(id);
		return new SWTBotMagicView(view.getReference(), this);
	}

	@Override
	public SWTBotMagicView viewByTitle(String title) {
		SWTBotView view = super.viewByTitle(title);
		return new SWTBotMagicView(view.getReference(), this);
	}
}
