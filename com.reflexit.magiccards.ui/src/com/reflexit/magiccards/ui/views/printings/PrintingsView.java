/*******************************************************************************
 * Copyright (c) 2008 Alena Laskavaia.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *    Alena Laskavaia - initial API and implementation
 *******************************************************************************/

/*
 * Contributors:
 *     Rémi Dutil (2026) - also react to selections from ProxierView (not an
 *                         AbstractCardsView - it's a multi-deck pivot grid,
 *                         not a single filtered card list)
 *     Rémi Dutil (2026) - commented-out code removed; debug output behind a trace flag
 */
package com.reflexit.magiccards.ui.views.printings;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.ISelectionService;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchActionConstants;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.part.ShowInContext;

import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.actions.RefreshAction;
import com.reflexit.magiccards.ui.views.AbstractCardsView;
import com.reflexit.magiccards.ui.views.proxier.ProxierView;
import com.reflexit.magiccards.ui.views.AbstractSingleControlCardsView;
import com.reflexit.magiccards.ui.views.IMagicCardListControl;
import com.reflexit.magiccards.ui.views.instances.InstancesView;

/**
 * Shows different prints of the same card in different sets and per collection
 *
 */
public class PrintingsView extends AbstractSingleControlCardsView implements ISelectionListener {
	/** Trace flag: the card whose printings are shown. */
	static boolean TRACE_CARD = false;

	public static final String ID = PrintingsView.class.getName();
	private Action refresh;
	private Action showInstances;
	private IMagicCard card;

	/**
	 * The constructor.
	 */
	public PrintingsView() {
	}

	@Override
	public void createPartControl(Composite parent) {
		super.createPartControl(parent);
		((IMagicCardListControl) getMagicControl()).setStatus("Click on a card to populate the view");
		loadInitial();
	}

	@Override
	public String getHelpId() {
		return MagicUIActivator.helpId("viewprintings");
	}

	@Override
	protected void setGlobalHandlers(IActionBars bars) {
		super.setGlobalHandlers(bars);
	}

	@Override
	protected void fillLocalPullDown(IMenuManager manager) {
	}

	@Override
	protected void fillContextMenu(IMenuManager manager) {
		fillShowInMenu(manager);
		// Other plug-ins can contribute there actions here
		manager.add(new Separator(IWorkbenchActionConstants.MB_ADDITIONS));
	}

	@Override
	protected void fillLocalToolBar(IToolBarManager manager) {
		manager.add(refresh);
		manager.add(showInstances);
	}

	@Override
	protected void makeActions() {
		super.makeActions();
		this.refresh = new RefreshAction(this::updateViewer);
		this.showInstances = new Action("Show Instances") {
			{
				setImageDescriptor(MagicUIActivator.getImageDescriptor("icons/obj16/hand16.png"));
			}

			@Override
			public void run() {
				IWorkbench workbench = PlatformUI.getWorkbench();
				IWorkbenchWindow window = workbench.getActiveWorkbenchWindow();
				if (window != null) {
					IWorkbenchPage page = window.getActivePage();
					if (page != null) {
						try {
							page.showView(InstancesView.ID);
						} catch (PartInitException e) {
							MagicUIActivator.log(e);
						}
					}
				}
			}
		};
	}

	@Override
	public void init(IViewSite site) throws PartInitException {
		super.init(site);
		getSite().getPage().addSelectionListener(this);
	}

	@Override
	public void dispose() {
		getSite().getPage().removeSelectionListener(this);
		super.dispose();
	}

	protected void loadInitial() {
		try {
			ISelectionService s = getSite().getWorkbenchWindow().getSelectionService();
			ISelection sel = s.getSelection();
			if (sel != null)
				runLoadJob(sel);
		} catch (NullPointerException e) {
			// workbench of active window is null, just ignore then
		}
	}

	@Override
	public void selectionChanged(IWorkbenchPart part, ISelection sel) {
		if ((part instanceof AbstractCardsView || part instanceof ProxierView) && part != this && !sel.isEmpty())
			runLoadJob(sel);
	}

	private IMagicCard getCard(ISelection sel) {
		if (sel.isEmpty()) {
			return IMagicCard.DEFAULT;
		}
		if (sel instanceof IStructuredSelection) {
			IStructuredSelection ss = (IStructuredSelection) sel;
			Object firstElement = ss.getFirstElement();
			if (firstElement instanceof IMagicCard) {
				IMagicCard card = (IMagicCard) firstElement;
				return card;
			}
		}
		return IMagicCard.DEFAULT;
	}

	private synchronized void runLoadJob(ISelection sel) {
		IMagicCard cardSel = getCard(sel);
		if (cardSel == card)
			return;
		this.card = cardSel;
		if (TRACE_CARD)
			MagicLogger.log("Printings for " + card);
		((PrintingListControl) getMagicControl()).setCard(card);
		new Job("Printings reload") {
			@Override
			protected IStatus run(IProgressMonitor monitor) {
				reloadData();
				return Status.OK_STATUS;
			}
		}.schedule();
		MagicLogger.trace("printings selection done");
	}

	@Override
	protected PrintingListControl createViewControl() {
		return new PrintingListControl();
	}

	protected void updateViewer() {
		if (card != null)
			getSelectionProvider().setSelection(new StructuredSelection(card));
	}

	@Override
	protected String getPreferencePageId() {
		return ID;
	}

	@Override
	public String getId() {
		return ID;
	}

	@Override
	public ShowInContext getShowInContext() {
		IStructuredSelection selection = getSelection();
		return new ShowInContext(card,
				(selection.isEmpty() && card != null) ? new StructuredSelection(card) : selection);
	}
}