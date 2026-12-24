/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - typed generics and added targeted warning suppressions (compilation warnings)
 *******************************************************************************/
package com.reflexit.magiccards_rcp;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.core.commands.Command;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.IParameter;
import org.eclipse.core.commands.IParameterValues;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.commands.ParameterValuesException;
import org.eclipse.core.commands.common.NotDefinedException;
import org.eclipse.core.commands.contexts.Context;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.bindings.Binding;
import org.eclipse.jface.bindings.Scheme;
import org.eclipse.jface.bindings.TriggerSequence;
import org.eclipse.jface.preference.IPreferenceNode;
import org.eclipse.jface.preference.PreferenceManager;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.activities.WorkbenchActivityHelper;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.contexts.IContextService;
import org.eclipse.ui.keys.IBindingService;

import com.reflexit.magiccards.core.MagicLogger;

/**
 * Removes the stock Eclipse commands that mean nothing in ManaDesk (Save, Undo, editor
 * commands...) from the command registry at startup, so they no longer appear in
 * Preferences &gt; General &gt; Keys and their key bindings do nothing.
 * <p>
 * Activities do not filter commands out of the Keys page (tried: both the bare command id and
 * the "plug-in/id" pattern forms had no effect), so the commands are undefined instead.
 * <p>
 * Also limits the "Preferences (...)" and "Show In (...)" rows to reachable pages / views, hides two unused key contexts and the Emacs scheme, and renames "Find and Replace" to "Find".
 * <p>
 * Debug: while {@link #TRACE_COMMANDS} is {@code true} the class logs, as {@code [cmd]} INFO lines, every defined command with its handler/enabled state and key
 * bindings, before and after the removal. Set to {@code false} before committing / for releases - never delete these
 * traces.
 */
public class HiddenCommands {
	/** Debug trace switch, see the class comment. */
	public static boolean TRACE_COMMANDS = false;

	/**
	 * Command ids that do nothing in ManaDesk (no editors, nothing saveable, no undo history).
	 * Extend this list as the review of the Keys page goes on.
	 */
	static final String[] HIDDEN_IDS = { //
			// Save family: no saveable part exists
			"org.eclipse.ui.file.save", "org.eclipse.ui.file.saveAs", "org.eclipse.ui.file.saveAll",
			"org.eclipse.ui.file.revert",
			// NOT undo / redo: they are handled while a text field has the focus (macOS needs them there)
			// editor area is hidden, there are no editors
			"org.eclipse.ui.window.hideShowEditors", "org.eclipse.ui.window.activateEditor",
			"org.eclipse.ui.file.close", "org.eclipse.ui.file.closeAll", "org.eclipse.ui.file.closeOthers",
			"org.eclipse.ui.file.closeAllSaved", "org.eclipse.ui.window.nextEditor",
			"org.eclipse.ui.window.previousEditor", "org.eclipse.ui.window.switchToEditor",
			"org.eclipse.ui.window.openEditorDropDown", "org.eclipse.ui.window.pinEditor",
			"org.eclipse.ui.window.newEditor", "org.eclipse.ui.window.splitEditor",
			"org.eclipse.ui.navigate.linkWithEditor",
			// navigation commands nothing handles. NOT backwardHistory / forwardHistory
			// (Alt+Left / Alt+Right): the Preferences dialog's back/forward arrows use them,
			// and undefining them logs "The command ... is undefined" on every open.
			"org.eclipse.ui.navigate.back", "org.eclipse.ui.navigate.forward",
			"org.eclipse.ui.navigate.up", "org.eclipse.ui.navigate.goInto", "org.eclipse.ui.navigate.next",
			"org.eclipse.ui.navigate.previous", "org.eclipse.ui.part.nextPage", "org.eclipse.ui.part.previousPage",
			"org.eclipse.ui.navigate.expandAll", "org.eclipse.ui.navigate.collapseAll",
			// no handler anywhere
			"org.eclipse.ui.edit.addBookmark", "org.eclipse.ui.edit.move", "org.eclipse.ui.file.print",
			// ManaDesk has a single perspective (Reset Perspective stays)
			"org.eclipse.ui.window.closePerspective", "org.eclipse.ui.window.closeAllPerspectives",
			"org.eclipse.ui.window.customizePerspective", "org.eclipse.ui.window.savePerspective",
			"org.eclipse.ui.window.nextPerspective", "org.eclipse.ui.window.previousPerspective",
			// no intro / Eclipse IDE help
			"org.eclipse.ui.help.quickStartAction", "org.eclipse.ui.help.tipsAndTricksAction",
			// Eclipse developer tools
			"org.eclipse.ui.window.spy", "org.eclipse.ui.activeContextInfo", "org.eclipse.ui.toggleShowKeys",
			// File > Import was removed
			"org.eclipse.ui.file.import",
			// window chrome / multi-window / IDE features ManaDesk does not support
			"org.eclipse.ui.window.fullscreenmode", "org.eclipse.ui.window.togglestatusbar",
			"org.eclipse.ui.ToggleCoolbarAction", "org.eclipse.ui.window.hidetrimbars",
			"org.eclipse.ui.window.lockToolBar", "org.eclipse.ui.window.newWindow",
			"org.eclipse.ui.file.restartWorkbench",
			// no handler anywhere (NOT cut / selectAll: they are handled while a text field has the focus)
			"org.eclipse.ui.edit.text.contentAssist.proposals", "org.eclipse.ui.edit.text.contentAssist.contextInformation",
			"org.eclipse.ui.navigate.nextSubTab", "org.eclipse.ui.navigate.previousSubTab",
			// Eclipse IDE / developer features: single perspective, no external browser, help-window internals
			"org.eclipse.ui.perspectives.showPerspective", "org.eclipse.ui.browser.openBrowser",
			"org.eclipse.ui.browser.openBundleResource", "org.eclipse.help.ui.closeTray",
			"org.eclipse.help.ui.ignoreMissingPlaceholders", "org.eclipse.help.ui.indexcommand",
			// no menu entry or button, no key: nothing in ManaDesk reaches them
			"org.eclipse.ui.window.showKeyAssist", "org.eclipse.ui.window.showSystemMenu",
			"org.eclipse.ui.help.displayHelp", "org.eclipse.ui.help.installationDialog", "org.eclipse.ui.views.showView",
			"com.manadesk.command.install",
			// stale commands kept alive by the persisted workbench model (workbench.xmi) of
			// existing installs: renamed (com.reflexit.magicassistant.command.* -> com.manadesk.command.*)
			// or removed (Move to Active Collection) - no plug-in defines them any more
			"com.reflexit.magicassistant.command.backup", "com.reflexit.magicassistant.command.install",
			"com.reflexit.magicassistant.command.update", "com.reflexit.magiccards.ui.commands.moveToDeck" };
	// NOT org.eclipse.ui.navigate.showIn: the "Show In" submenu of the card lists runs it.
	// NOT org.eclipse.ui.file.properties: Alt+Enter edits the selected card / deck (handled per view).

	/**
	 * Key contexts (the "When" list of the Keys page) nobody binds anything in. Matched by display
	 * name because the stock ids are internal; only leaf contexts - never a parent of a context in use.
	 */
	static final String[] HIDDEN_CONTEXT_NAMES = { "In Binding View", "Workbench Menu" };

	/** Key schemes that are removed from the Scheme drop-down of the Keys page (unless active). */
	static final String[] HIDDEN_SCHEMES = { "org.eclipse.ui.emacsAcceleratorConfiguration" };

	private HiddenCommands() {
	}

	/** Undefines {@link #HIDDEN_IDS}. Call once the workbench is up. */
	public static void apply(IWorkbench workbench) {
		ICommandService cs = workbench.getService(ICommandService.class);
		IBindingService bs = workbench.getService(IBindingService.class);
		if (cs == null) {
			MagicLogger.log("HiddenCommands: no ICommandService");
			return;
		}
		if (TRACE_COMMANDS) {
			dumpAll("before", cs, bs);
			traceExecutions(cs);
		}
		for (String id : HIDDEN_IDS) {
			Command c = cs.getCommand(id);
			if (!c.isDefined()) {
				trace("hide " + id + ": not defined, nothing to do");
				continue;
			}
			c.undefine();
			trace("hide " + id + ": undefined, defined now=" + c.isDefined());
		}
		hideSchemes(bs);
		renameCommands(cs);
		filterParameters(cs, workbench);
		hideContexts(workbench.getService(IContextService.class));
		if (TRACE_COMMANDS) {
			dumpAll("after", cs, bs);
			if (bs != null) {
				for (Binding b : bs.getBindings()) {
					if (b.getParameterizedCommand() != null && isHidden(b.getParameterizedCommand().getId()))
						trace("binding still present for hidden command: " + describe(b));
				}
			}
		}
	}

	/** Stock commands whose name promises more than ManaDesk does: id, new name. */
	static final String[][] RENAMED = { { "org.eclipse.ui.edit.findReplace", "Find" } };

	private static void renameCommands(ICommandService cs) {
		for (String[] r : RENAMED) {
			Command c = cs.getCommand(r[0]);
			try {
				if (!c.isDefined())
					continue;
				c.define(r[1], null, c.getCategory(), c.getParameters());
				trace("renamed " + r[0] + " to \"" + r[1] + "\", name now=" + c.getName());
			} catch (Exception e) {
				trace("rename " + r[0] + " failed: " + e);
			}
		}
	}

	/**
	 * "Preferences (...)" and "Show In (...)" are one command each with a "pick one" parameter, and the Keys
	 * page lists one row per offered value - every preference page and every view of the platform, even those
	 * ManaDesk hides or never offers. The parameter is redefined to offer only what the user can really reach.
	 */
	private static void filterParameters(ICommandService cs, IWorkbench workbench) {
		filterParameter(cs, "org.eclipse.ui.window.preferences", reachablePreferencePages(workbench));
		filterParameter(cs, "org.eclipse.ui.navigate.showIn", showInTargets());
	}

	/** Ids of the preference pages the Preferences dialog shows (activities such as hiddenpages not applied). */
	private static Set<String> reachablePreferencePages(IWorkbench workbench) {
		Set<String> ids = new HashSet<String>();
		for (IPreferenceNode node : workbench.getPreferenceManager().getElements(PreferenceManager.PRE_ORDER)) {
			if (!WorkbenchActivityHelper.filterItem(node))
				ids.add(node.getId());
		}
		return ids;
	}

	/** The views the perspective's "Show In" menu offers: the showInPart entries of its perspectiveExtensions. */
	private static Set<String> showInTargets() {
		Set<String> ids = new HashSet<String>();
		for (IConfigurationElement e : Platform.getExtensionRegistry()
				.getConfigurationElementsFor("org.eclipse.ui.perspectiveExtensions")) {
			if (!PERSPECTIVE_ID.equals(e.getAttribute("targetID")))
				continue;
			for (IConfigurationElement part : e.getChildren("showInPart"))
				ids.add(part.getAttribute("id"));
		}
		return ids;
	}

	static final String PERSPECTIVE_ID = "com.reflexit.magiccards.ui.perspective.magic";

	private static void filterParameter(ICommandService cs, String commandId, final Set<String> accepted) {
		Command c = cs.getCommand(commandId);
		try {
			if (!c.isDefined())
				return;
			IParameter[] original = c.getParameters();
			if (original == null || original.length == 0)
				return;
			IParameter[] wrapped = new IParameter[original.length];
			for (int i = 0; i < original.length; i++)
				wrapped[i] = new FilteredParameter(commandId, original[i], accepted);
			c.define(c.getName(), c.getDescription(), c.getCategory(), wrapped);
			trace("parameters of " + commandId + " limited to " + accepted.size() + " values");
		} catch (Exception e) {
			trace("filtering the parameters of " + commandId + " failed: " + e);
		}
	}

	/** Dropped parameter values already traced: the Keys page asks for the values many times. */
	private static final Set<String> TRACED_DROPS = new HashSet<String>();

	/** A command parameter that only offers the values in {@code accepted}. */
	private static final class FilteredParameter implements IParameter {
		private final String commandId;
		private final IParameter delegate;
		private final Set<String> accepted;

		FilteredParameter(String commandId, IParameter delegate, Set<String> accepted) {
			this.commandId = commandId;
			this.delegate = delegate;
			this.accepted = accepted;
		}

		@Override
		public String getId() {
			return delegate.getId();
		}

		@Override
		public String getName() {
			return delegate.getName();
		}

		@Override
		public boolean isOptional() {
			return delegate.isOptional();
		}

		@Override
		@SuppressWarnings({ "rawtypes", "unchecked" })
		public IParameterValues getValues() throws ParameterValuesException {
			final IParameterValues all = delegate.getValues();
			return new IParameterValues() {
				@Override
				public Map getParameterValues() {
					Map res = new LinkedHashMap();
					for (Object o : all.getParameterValues().entrySet()) {
						Map.Entry e = (Map.Entry) o;
						if (accepted.contains(e.getValue()))
							res.put(e.getKey(), e.getValue());
						else if (TRACE_COMMANDS && TRACED_DROPS.add(commandId + e.getValue()))
							trace(commandId + " parameter value dropped: " + e.getKey() + " = " + e.getValue());
					}
					return res;
				}
			};
		}
	}

	@SuppressWarnings("unchecked")
	private static void hideContexts(IContextService contexts) {
		if (contexts == null)
			return;
		for (Object id : new ArrayList<Object>(contexts.getDefinedContextIds())) {
			Context c = contexts.getContext((String) id);
			String name;
			try {
				name = c.getName();
			} catch (NotDefinedException e) {
				continue;
			}
			trace("context " + id + " | " + name + " | parent=" + parentOf(c));
			for (String hidden : HIDDEN_CONTEXT_NAMES) {
				if (hidden.equals(name)) {
					c.undefine();
					trace("hide context " + id + " (" + name + "): undefined");
				}
			}
		}
	}

	private static String parentOf(Context c) {
		try {
			return c.getParentId();
		} catch (NotDefinedException e) {
			return "?";
		}
	}

	private static void hideSchemes(IBindingService bs) {
		if (bs == null)
			return;
		for (String id : HIDDEN_SCHEMES) {
			Scheme s = bs.getScheme(id);
			if (s == null || !s.isDefined()) {
				trace("hide scheme " + id + ": not defined, nothing to do");
				continue;
			}
			if (bs.getActiveScheme() != null && id.equals(bs.getActiveScheme().getId())) {
				trace("hide scheme " + id + ": it is the active scheme, kept");
				continue;
			}
			s.undefine();
			trace("hide scheme " + id + ": undefined");
		}
	}

	/** Logs every ManaDesk command execution and every command that was invoked but had no handler. */
	private static void traceExecutions(ICommandService cs) {
		cs.addExecutionListener(new IExecutionListener() {
			@Override
			public void notHandled(String commandId, NotHandledException exception) {
				trace("exec NOT HANDLED " + commandId);
			}

			@Override
			public void postExecuteFailure(String commandId, ExecutionException exception) {
				trace("exec FAILED " + commandId + ": " + exception);
			}

			@Override
			public void postExecuteSuccess(String commandId, Object returnValue) {
				if (commandId.startsWith("com.reflexit") || commandId.startsWith("org.eclipse.ui.file.properties"))
					trace("exec ok " + commandId);
			}

			@Override
			public void preExecute(String commandId, ExecutionEvent event) {
				if (commandId.startsWith("com.reflexit") || commandId.startsWith("org.eclipse.ui.file.properties"))
					trace("exec start " + commandId);
			}
		});
	}

	static boolean isHidden(String id) {
		for (String h : HIDDEN_IDS)
			if (h.equals(id))
				return true;
		return false;
	}

	private static void trace(String msg) {
		if (TRACE_COMMANDS)
			MagicLogger.info("[cmd] " + msg);
	}

	private static String describe(Binding b) {
		TriggerSequence ts = b.getTriggerSequence();
		return ts + " ctx=" + b.getContextId() + " scheme=" + b.getSchemeId() + " platform=" + b.getPlatform()
				+ " type=" + (b.getType() == Binding.USER ? "user" : "system");
	}

	/** One {@code [cmd]} line per defined command, then one per binding. */
	private static void dumpAll(String phase, ICommandService cs, IBindingService bs) {
		List<Command> all = new ArrayList<Command>();
		Collection<?> defined = cs.getDefinedCommandIds();
		for (Object id : defined)
			all.add(cs.getCommand((String) id));
		Collections.sort(all, new Comparator<Command>() {
			@Override
			public int compare(Command a, Command b) {
				return a.getId().compareTo(b.getId());
			}
		});
		trace("---- " + phase + ": " + all.size() + " defined commands");
		for (Command c : all) {
			String name;
			String cat;
			try {
				name = c.getName();
				cat = c.getCategory() == null ? "-" : c.getCategory().getId();
			} catch (NotDefinedException e) {
				name = "?";
				cat = "?";
			}
			trace(phase + " command " + c.getId() + " | " + name + " | cat=" + cat + " | handled=" + c.isHandled()
					+ " enabled=" + c.isEnabled());
		}
		if (bs != null) {
			Binding[] bindings = bs.getBindings();
			trace("---- " + phase + ": " + bindings.length + " bindings");
			for (Binding b : bindings) {
				String id = b.getParameterizedCommand() == null ? "(unbind marker)"
						: b.getParameterizedCommand().getId();
				trace(phase + " binding " + id + " | " + describe(b));
			}
		}
	}
}
