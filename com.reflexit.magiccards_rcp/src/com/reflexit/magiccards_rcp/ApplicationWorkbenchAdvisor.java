/*
 * Contributors:
 *     Rémi Dutil (2026) - postStartup(): first-run "download the card database" prompt
 *     Rémi Dutil (2026) - postStartup(): WhatsNew upgrade notice (adds the new
 *                         views to an existing layout, lists the new features)
 *     Rémi Dutil (2026) - postStartup(): HiddenCommands removes the dead stock commands
 *     Rémi Dutil (2026) - postStartup(): UiStallWatchdog logs where a UI freeze is (diagnosis)
 *     Rémi Dutil (2026) - starts and stops the MCP server
 */
package com.reflexit.magiccards_rcp;

import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.application.IWorkbenchConfigurer;
import org.eclipse.ui.application.IWorkbenchWindowConfigurer;
import org.eclipse.ui.application.WorkbenchAdvisor;
import org.eclipse.ui.application.WorkbenchWindowAdvisor;

import com.manadesk.mcp.McpService;
import com.manadesk.mcp.ui.McpUi;
import com.reflexit.magiccards.ui.PerspectiveFactoryMagic;
import com.reflexit.magiccards.ui.commands.CheckForUpdateDbHandler;
import com.reflexit.magiccards.ui.utils.UiStallWatchdog;

public class ApplicationWorkbenchAdvisor extends WorkbenchAdvisor {
	@Override
	public WorkbenchWindowAdvisor createWorkbenchWindowAdvisor(IWorkbenchWindowConfigurer configurer) {
		return new ApplicationWorkbenchWindowAdvisor(configurer);
	}

	@Override
	public void postStartup() {
		super.postStartup();
		// drop the stock Eclipse commands that mean nothing here (Keys page, key bindings)
		HiddenCommands.apply(PlatformUI.getWorkbench());
		// logs the UI thread's stack when it freezes for more than a second (TRACE_STALL)
		UiStallWatchdog.start();
		// Runs once the workbench is fully up and the splash has closed - the
		// right moment for the first-run "download the card database" prompt.
		CheckForUpdateDbHandler.checkInitialDatabase();
		// after an upgrade: add the new views to the restored layout and present
		// the new features (never on a new install - that's the prompt above)
		WhatsNew.checkOnStartup();
		// lets AI apps read the decks, when the user turned it on for this workspace
		McpUi.startup();
	}

	@Override
	public void postShutdown() {
		McpService.stop();
		super.postShutdown();
	}

	@Override
	public String getInitialWindowPerspectiveId() {
		return PerspectiveFactoryMagic.PERSPECTIVE_ID;
	}

	@Override
	public void initialize(IWorkbenchConfigurer configurer) {
		super.initialize(configurer);
		configurer.setSaveAndRestore(true);
	}
}
