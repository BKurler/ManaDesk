/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - the decks'/collections' preference node prefixes are built
 *                         on demand (listNodePrefixes()), not in a static field:
 *                         that loaded the UI plug-in before checkInstanceLocation()
 *                         and the "Select a workspace" dialog was never shown
 *     Rémi Dutil (2026) - checkInstanceLocation(): guard against a null first
 *                         entry in the recent-workspaces list (new File(null)
 *                         threw an uncaught NPE - seen launching headless via
 *                         maven, with no -data argument and no prior
 *                         workspace history to draw a valid entry from)
 *     Rémi Dutil (2026) - start(): pin org.eclipse.swt.browser.EdgeDataDir to
 *                         a workspace-scoped folder once the real workspace
 *                         is resolved, so the "Browse Website..." embedded
 *                         browser (see com.reflexit.magiccards.ui.web) gets a
 *                         persistent WebView2 profile instead of an
 *                         undocumented default - a live JUnit Plug-in Test
 *                         harness pins the same property to the same path
 *                         formula so it shares this exact profile/cookies
 *                         rather than starting cold every run
 *     Rémi Dutil (2026) - resetFiltersAndSorting() leaves the decks' and
 *                         collections' own settings alone: they are restored
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *     Rémi Dutil (2026) - replaced the deprecated Platform.endSplash() and Location.setURL()
 */

/*******************************************************************************
 * Copyright (c) 2003, 2011 IBM Corporation and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * Contributors:
 *     IBM Corporation - initial API and implementation
 *******************************************************************************/
package com.reflexit.magiccards_rcp;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Map;
import java.util.Properties;

import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExecutableExtension;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.equinox.app.IApplication;
import org.eclipse.equinox.app.IApplicationContext;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.osgi.service.datalocation.Location;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.MessageBox;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.internal.WorkbenchPlugin;
import org.osgi.service.prefs.BackingStoreException;
import org.osgi.service.prefs.Preferences;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.FileUtils;
import com.reflexit.magiccards.ui.preferences.CollectionViewPreferencePage;
import com.reflexit.magiccards.ui.preferences.DeckViewPreferencePage;

/**
 * The "main program" for the Eclipse IDE.
 * 
 * @since 3.0
 */
public class MAApplication implements IApplication, IExecutableExtension {
	/**
	 * The name of the folder containing metadata information for the workspace.
	 */
	public static final String METADATA_FOLDER = ".metadata"; //$NON-NLS-1$
	private static final String VERSION_FILENAME = "version.ini"; //$NON-NLS-1$
	private static final String WORKSPACE_VERSION_KEY = "org.eclipse.core.runtime"; //$NON-NLS-1$
	private static final String WORKSPACE_VERSION_VALUE = "1"; //$NON-NLS-1$
	private static final String PROP_EXIT_CODE = "eclipse.exitcode"; //$NON-NLS-1$
	/**
	 * A special return code that will be recognized by the launcher and used to restart the workbench.
	 */
	private static final Integer EXIT_RELAUNCH = Integer.valueOf(24);
	/**
	 * A special return code that will be recognized by the PDE launcher and used to show an error dialog if the
	 * workspace is locked.
	 */
	private static final Integer EXIT_WORKSPACE_LOCKED = Integer.valueOf(15);

	/**
	 * Creates a new IDE application.
	 */
	public MAApplication() {
		// There is nothing to do for IDEApplication
	}

	/*
	 * (non-Javadoc)
	 * 
	 * @see org.eclipse.equinox.app.IApplication#start(org.eclipse.equinox.app. IApplicationContext context)
	 */
	@Override
	@SuppressWarnings("restriction") // internal workbench API, no public equivalent
	public Object start(IApplicationContext appContext) throws Exception {
		System.setProperty("file.encoding", "utf-8");
		// The card group tree is sorted while the background DataManager.reconcile()
		// is still filling in card data, so a comparison value can change between
		// two calls within one Arrays.sort() pass. TimSort turns that into a fatal
		// "Comparison method violates its general contract"; the legacy merge sort
		// tolerates it (the order just self-corrects on the next stable refresh).
		System.setProperty("java.util.Arrays.useLegacyMergeSort", "true");
		installLinuxGtkCss();
		Display display = createDisplay();
		// Linux: AWT is only used for off-screen image work there (set icons) - links,
		// mail and paste go through SWT. A non-headless AWT loads GTK a second time
		// inside SWT's process on first use (Gdk-CRITICAL gdk_threads_set_lock_functions,
		// a known cause of hangs). Set after the display exists, so AwtFatalErrorDialog
		// still works if SWT cannot start; -Djava.awt.headless=false overrides it (the
		// SWTBot drag-and-drop tests use java.awt.Robot).
		if ("gtk".equals(SWT.getPlatform()) && System.getProperty("java.awt.headless") == null)
			System.setProperty("java.awt.headless", "true");
		// processor must be created before we start event loop
		try {
			// look and see if there's a splash shell we can parent off of
			Shell shell = WorkbenchPlugin.getSplashShell(display);
			if (shell != null) {
				// should should set the icon and message for this shell to be
				// the
				// same as the chooser dialog - this will be the guy that lives
				// in
				// the task bar and without these calls you'd have the default
				// icon
				// with no message.
				shell.setText(ChooseWorkspaceDialog.getWindowTitle());
				shell.setImages(Dialog.getDefaultImages());
			}
			Object instanceLocationCheck = checkInstanceLocation(shell, appContext.getArguments());
			if (instanceLocationCheck != null) {
				WorkbenchPlugin.unsetSplashShell(display);
				// same as the deprecated Platform.endSplash(), which calls this on the main-thread context
				appContext.applicationRunning();
				return instanceLocationCheck;
			}
			resetFiltersAndSorting();
			// Give the embedded "Browse Website..." Edge/WebView2 browser a
			// persistent, workspace-scoped profile directory instead of
			// whatever undocumented default WebView2 would otherwise pick -
			// this is what lets a login on a deck site survive across app
			// restarts. Must be set only once the real workspace is known
			// (checkInstanceLocation() above is what resolves it), and
			// before any Browser widget is ever constructed. Not set if
			// something upstream (e.g. a test harness) already pinned it.
			if (System.getProperty("org.eclipse.swt.browser.EdgeDataDir") == null) {
				System.setProperty("org.eclipse.swt.browser.EdgeDataDir",
						FileUtils.getWorkspaceFile(".metadata/.plugins/" + DataManager.ID + "/browser-profile")
								.getAbsolutePath());
			}
			// create the workbench with this advisor and run it until it exits
			// N.B. createWorkbench remembers the advisor, and also registers
			// the workbench globally so that all UI plug-ins can find it using
			// PlatformUI.getWorkbench() or AbstractUIPlugin.getWorkbench()
			int returnCode = PlatformUI.createAndRunWorkbench(display, new ApplicationWorkbenchAdvisor());
			// the workbench doesn't support relaunch yet (bug 61809) so
			// for now restart is used, and exit data properties are checked
			// here to substitute in the relaunch return code if needed
			if (returnCode != PlatformUI.RETURN_RESTART) {
				return EXIT_OK;
			}
			// if the exit code property has been set to the relaunch code, then
			// return that code now, otherwise this is a normal restart
			return EXIT_RELAUNCH.equals(Integer.getInteger(PROP_EXIT_CODE)) ? EXIT_RELAUNCH : EXIT_RESTART;
		} finally {
			if (display != null) {
				display.dispose();
			}
			Location instanceLoc = Platform.getInstanceLocation();
			if (instanceLoc != null)
				instanceLoc.release();
		}
	}

	/** Preference key prefix of every saved filter value (FilterField.getPrefConstant()). */
	private static final String FILTER_KEY_PREFIX = "com.reflexit.magiccards.core.filter.";
	/** The grouping is kept: it is part of the view layout, not a filter. */
	private static final String GROUP_KEY_PART = ".filter.group_field.";
	/** PreferenceConstants.SORT_ORDER */
	private static final String SORT_ORDER_KEY = "com.reflexit.magiccards.ui.sortorder";

	/**
	 * Node name prefixes of the decks' and collections' own settings (filter,
	 * presentation, grouping, sort): restored as they were, never reset.
	 * <p>
	 * Built on demand, NOT kept in a static field: reading DeckViewPreferencePage.PPID
	 * loads that preference page class, and a static initializer here runs as soon as
	 * MAApplication is loaded - before checkInstanceLocation(). Loading the UI plug-in
	 * that early fixes the workspace location to its default, so the "Select a
	 * workspace" dialog was never shown.
	 */
	private static String[] listNodePrefixes() {
		return new String[] { DeckViewPreferencePage.PPID + ".deck.", CollectionViewPreferencePage.PPID + ".deck." };
	}

	/**
	 * Every run starts with no filter and the default sort order, in every view
	 * but the deck and collection tabs (listNodePrefixes()), which come back as
	 * they were left:
	 * removes the saved filter values and sort orders from all ManaDesk
	 * preference nodes before the workbench creates any view. Columns,
	 * presentation and grouping are kept. (A per-view reset missed views that
	 * share a preference page id but keep their filter in their own store, such
	 * as a deck page's "...deck.main" node.)
	 */
	private static boolean isListNode(String name) {
		for (String prefix : listNodePrefixes())
			if (name.startsWith(prefix))
				return true;
		return false;
	}

	private static void resetFiltersAndSorting() {
		try {
			Preferences root = Platform.getPreferencesService().getRootNode().node(InstanceScope.SCOPE);
			for (String name : root.childrenNames()) {
				if (!name.startsWith("com.reflexit.magiccards") || isListNode(name))
					continue;
				Preferences node = root.node(name);
				boolean changed = false;
				for (String key : node.keys()) {
					boolean filter = key.startsWith(FILTER_KEY_PREFIX) && !key.contains(GROUP_KEY_PART);
					if (filter || key.equals(SORT_ORDER_KEY)) {
						node.remove(key);
						changed = true;
					}
				}
				if (changed)
					node.flush();
			}
		} catch (BackingStoreException | RuntimeException e) {
			Activator.log("Could not reset the saved filters: " + e);
		}
	}

	/**
	 * On Linux, makes SWT load css/gtk-linux.css on top of the GTK theme so the
	 * UI density is closer to Windows. SWT reads this property when the Display
	 * is created, so it must be called before createDisplay(). Not set if the
	 * user (or a launch config) already supplied their own GTK stylesheet.
	 */
	private void installLinuxGtkCss() {
		final String prop = "org.eclipse.swt.internal.gtk.cssFile";
		if (!Platform.OS_LINUX.equals(Platform.getOS()) || System.getProperty(prop) != null)
			return;
		try {
			URL url = FileLocator.find(Activator.getDefault().getBundle(), new Path("css/gtk-linux.css"), null);
			if (url != null)
				System.setProperty(prop, new File(FileLocator.toFileURL(url).getPath()).getAbsolutePath());
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	/**
	 * Creates the display used by the application.
	 * 
	 * @return the display used by the application
	 */
	protected Display createDisplay() {
		try {
			return PlatformUI.createDisplay();
		} catch (UnsatisfiedLinkError e) {
			try {
				String osarch = System.getProperty("os.arch");
				String libarch = System.getProperty("osgi.arch");
				AwtFatalErrorDialog.openError("Error: Java/App platform mismatch. Java " + osarch + ", App " + libarch
						+ "\nThis is likely 32/64 bit mismatch\nPlease check installation guide for solution.");
			} catch (Throwable e1) {
				// ignore
				e1.printStackTrace();
			}
			throw e;
		} catch (Error e) {
			try {
				AwtFatalErrorDialog
						.openError("Error: " + e.getMessage() + ". Please check installation guide for solution.");
			} catch (Throwable e1) {
				// ignore
			}
			throw e;
		}
	}

	/*
	 * (non-Javadoc)
	 * 
	 * @see org.eclipse.core.runtime.IExecutableExtension#setInitializationData(org. eclipse.core.runtime
	 * .IConfigurationElement, java.lang.String, java.lang.Object)
	 */
	@Override
	public void setInitializationData(IConfigurationElement config, String propertyName, Object data) {
		// There is nothing to do for IDEApplication
	}

	/**
	 * Return <code>null</code> if a valid workspace path has been set and an exit code otherwise. Prompt for and set
	 * the path if possible and required.
	 * 
	 * @param applicationArguments
	 *            the command line arguments
	 * @return <code>null</code> if a valid instance location has been set and an exit code otherwise
	 */
	private Object checkInstanceLocation(Shell shell, Map<?,?> applicationArguments) {
		// -data @none was specified but an ide requires workspace
		Location instanceLoc = Platform.getInstanceLocation();
		if (instanceLoc == null) {
			MessageDialog.openError(shell, MAWorkbenchMessages.IDEApplication_workspaceMandatoryTitle,
					MAWorkbenchMessages.IDEApplication_workspaceMandatoryMessage);
			return EXIT_OK;
		}
		// -data "/valid/path", workspace already set
		if (instanceLoc.isSet()) {
			// make sure the meta data version is compatible (or the user has
			// chosen to overwrite it).
			if (!checkValidWorkspace(shell, instanceLoc.getURL())) {
				return EXIT_OK;
			}
			// at this point its valid, so try to lock it and update the
			// metadata version information if successful
			try {
				if (instanceLoc.lock()) {
					writeWorkspaceVersion();
					return null;
				}
				// we failed to create the directory.
				// Two possibilities:
				// 1. directory is already in use
				// 2. directory could not be created
				File workspaceDirectory = new File(instanceLoc.getURL().getFile());
				if (workspaceDirectory.exists()) {
					if (isDevLaunchMode(applicationArguments)) {
						return EXIT_WORKSPACE_LOCKED;
					}
					MessageDialog.openError(shell, MAWorkbenchMessages.IDEApplication_workspaceCannotLockTitle,
							MAWorkbenchMessages.IDEApplication_workspaceCannotLockMessage);
				} else {
					MessageDialog.openError(shell, MAWorkbenchMessages.IDEApplication_workspaceCannotBeSetTitle,
							MAWorkbenchMessages.IDEApplication_workspaceCannotBeSetMessage);
				}
			} catch (IOException e) {
				Activator.log("Could not obtain lock for workspace location");
				MessageDialog.openError(shell, MAWorkbenchMessages.InternalError, e.getMessage());
			}
			return EXIT_OK;
		}
		// -data @noDefault or -data not specified, prompt and set
		ChooseWorkspaceData launchData = new ChooseWorkspaceData(instanceLoc.getDefault());

		boolean force = false;

		// If the stored workspace no longer exists, force the dialog to open
		String[] recent = launchData.getRecentWorkspaces();
		if (recent != null && recent.length > 0) {
			// recent[0] can itself be null (e.g. a corrupted/empty recent-workspaces
			// entry, seen when launching headless with no prior workspace history) -
			// treat that the same as "doesn't exist" instead of crashing on new File(null)
			if (recent[0] == null || !new File(recent[0]).exists()) {
				force = true;
			}
		}

		while (true) {
			URL workspaceUrl = promptForWorkspace(shell, launchData, force);
			if (workspaceUrl == null) {
				return EXIT_OK;
			}
			// if there is an error with the first selection, then force the
			// dialog to open to give the user a chance to correct
			force = false;
			try {
				// the operation will fail if the url is not a valid
				// instance data area, so other checking is unneeded
				if (setInstanceLocation(instanceLoc, workspaceUrl)) {
					launchData.writePersistedData();
					writeWorkspaceVersion();
					return null;
				}
			} catch (IllegalStateException e) {
				MessageDialog.openError(shell, MAWorkbenchMessages.IDEApplication_workspaceCannotBeSetTitle,
						MAWorkbenchMessages.IDEApplication_workspaceCannotBeSetMessage);
				return EXIT_OK;
			}
			// by this point it has been determined that the workspace is
			// already in use -- force the user to choose again
			MessageDialog.openError(shell, MAWorkbenchMessages.IDEApplication_workspaceInUseTitle,
					MAWorkbenchMessages.IDEApplication_workspaceInUseMessage);
		}
	}

	/**
	 * Locks and sets the instance location. Same as the deprecated Location.setURL(url, true),
	 * which is Location.set(url, true) with an IOException turned into <code>false</code> (the
	 * caller then reports the workspace as unusable/in use and lets the user choose again).
	 */
	private static boolean setInstanceLocation(Location instanceLoc, URL workspaceUrl) throws IllegalStateException {
		try {
			return instanceLoc.set(workspaceUrl, true);
		} catch (IOException e) {
			return false;
		}
	}

	private static boolean isDevLaunchMode(Map<?,?> args) {
		// see org.eclipse.pde.internal.core.PluginPathFinder.isDevLaunchMode()
		if (Boolean.getBoolean("eclipse.pde.launch")) //$NON-NLS-1$
			return true;
		return args.containsKey("-pdelaunch"); //$NON-NLS-1$
	}

	/**
	 * Open a workspace selection dialog on the argument shell, populating the argument data with the user's selection.
	 * Perform first level validation on the selection by comparing the version information. This method does not
	 * examine the runtime state (e.g., is the workspace already locked?).
	 * 
	 * @param shell
	 * @param launchData
	 * @param force
	 *            setting to true makes the dialog open regardless of the showDialog value
	 * @return An URL storing the selected workspace or null if the user has canceled the launch operation.
	 */
	private URL promptForWorkspace(Shell shell, ChooseWorkspaceData launchData, boolean force) {
		URL url = null;
		do {
			// okay to use the shell now - this is the splash shell
			new ChooseWorkspaceDialog(shell, launchData, false, true).prompt(force);
			String instancePath = launchData.getSelection();
			if (instancePath == null) {
				return null;
			}
			// the dialog is not forced on the first iteration, but is on every
			// subsequent one -- if there was an error then the user needs to be
			// allowed to fix it
			force = true;
			// 70576: don't accept empty input
			if (instancePath.length() <= 0) {
				MessageDialog.openError(shell, MAWorkbenchMessages.IDEApplication_workspaceEmptyTitle,
						MAWorkbenchMessages.IDEApplication_workspaceEmptyMessage);
				continue;
			}
			// create the workspace if it does not already exist
			File workspace = new File(instancePath);
			if (!workspace.exists()) {
				workspace.mkdir();
			}
			try {
				// Don't use File.toURL() since it adds a leading slash that
				// Platform does not
				// handle properly. See bug 54081 for more details.
				String path = workspace.getAbsolutePath().replace(File.separatorChar, '/');
				url = new URL("file", null, path); //$NON-NLS-1$
			} catch (MalformedURLException e) {
				MessageDialog.openError(shell, MAWorkbenchMessages.IDEApplication_workspaceInvalidTitle,
						MAWorkbenchMessages.IDEApplication_workspaceInvalidMessage);
				continue;
			}
		} while (!checkValidWorkspace(shell, url));
		return url;
	}

	/**
	 * Return true if the argument directory is ok to use as a workspace and false otherwise. A version check will be
	 * performed, and a confirmation box may be displayed on the argument shell if an older version is detected.
	 * 
	 * @return true if the argument URL is ok to use as a workspace and false otherwise.
	 */
	private boolean checkValidWorkspace(Shell shell, URL url) {
		// a null url is not a valid workspace
		if (url == null) {
			return false;
		}
		String version = readWorkspaceVersion(url);
		// if the version could not be read, then there is not any existing
		// workspace data to trample, e.g., perhaps its a new directory that
		// is just starting to be used as a workspace
		if (version == null) {
			return true;
		}
		final int ide_version = Integer.parseInt(WORKSPACE_VERSION_VALUE);
		int workspace_version = Integer.parseInt(version);
		// equality test is required since any version difference (newer
		// or older) may result in data being trampled
		if (workspace_version == ide_version) {
			return true;
		}
		// At this point workspace has been detected to be from a version
		// other than the current ide version -- find out if the user wants
		// to use it anyhow.
		String title = MAWorkbenchMessages.IDEApplication_versionTitle;
		String message = NLS.bind(MAWorkbenchMessages.IDEApplication_versionMessage, url.getFile());
		MessageBox mbox = new MessageBox(shell, SWT.OK | SWT.CANCEL | SWT.ICON_WARNING | SWT.APPLICATION_MODAL);
		mbox.setText(title);
		mbox.setMessage(message);
		return mbox.open() == SWT.OK;
	}

	/**
	 * Look at the argument URL for the workspace's version information. Return that version if found and null
	 * otherwise.
	 */
	private static String readWorkspaceVersion(URL workspace) {
		File versionFile = getVersionFile(workspace, false);
		if (versionFile == null || !versionFile.exists()) {
			return null;
		}
		try {
			// Although the version file is not spec'ed to be a Java properties
			// file, it happens to follow the same format currently, so using
			// Properties to read it is convenient.
			Properties props = new Properties();
			FileInputStream is = new FileInputStream(versionFile);
			try {
				props.load(is);
			} finally {
				is.close();
			}
			return props.getProperty(WORKSPACE_VERSION_KEY);
		} catch (IOException e) {
			Activator.log("Could not read version file");
			return null;
		}
	}

	/**
	 * Write the version of the metadata into a known file overwriting any existing file contents. Writing the version
	 * file isn't really crucial, so the function is silent about failure
	 */
	private static void writeWorkspaceVersion() {
		Location instanceLoc = Platform.getInstanceLocation();
		if (instanceLoc == null || instanceLoc.isReadOnly()) {
			return;
		}
		File versionFile = getVersionFile(instanceLoc.getURL(), true);
		if (versionFile == null) {
			return;
		}
		OutputStream output = null;
		try {
			String versionLine = WORKSPACE_VERSION_KEY + '=' + WORKSPACE_VERSION_VALUE;
			output = new FileOutputStream(versionFile);
			output.write(versionLine.getBytes("UTF-8")); //$NON-NLS-1$
		} catch (IOException e) {
			Activator.log("Could not write version file");
		} finally {
			try {
				if (output != null) {
					output.close();
				}
			} catch (IOException e) {
				// do nothing
			}
		}
	}

	/**
	 * The version file is stored in the metadata area of the workspace. This method returns an URL to the file or null
	 * if the directory or file does not exist (and the create parameter is false).
	 * 
	 * @param create
	 *            If the directory and file does not exist this parameter controls whether it will be created.
	 * @return An url to the file or null if the version file does not exist or could not be created.
	 */
	private static File getVersionFile(URL workspaceUrl, boolean create) {
		if (workspaceUrl == null) {
			return null;
		}
		try {
			// make sure the directory exists
			File metaDir = new File(workspaceUrl.getPath(), METADATA_FOLDER);
			if (!metaDir.exists() && (!create || !metaDir.mkdir())) {
				return null;
			}
			// make sure the file exists
			File versionFile = new File(metaDir, VERSION_FILENAME);
			if (!versionFile.exists() && (!create || !versionFile.createNewFile())) {
				return null;
			}
			return versionFile;
		} catch (IOException e) {
			// cannot log because instance area has not been set
			return null;
		}
	}

	/*
	 * (non-Javadoc)
	 * 
	 * @see org.eclipse.equinox.app.IApplication#stop()
	 */
	@Override
	public void stop() {
		final IWorkbench workbench = PlatformUI.getWorkbench();
		if (workbench == null)
			return;
		final Display display = workbench.getDisplay();
		display.syncExec(new Runnable() {
			@Override
			public void run() {
				if (!display.isDisposed())
					workbench.close();
			}
		});
	}
}
