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
package com.reflexit.magiccards.ui.commands;

import org.eclipse.core.commands.Command;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IParameter;
import org.eclipse.core.commands.NotEnabledException;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.commands.Parameterization;
import org.eclipse.core.commands.ParameterizedCommand;
import org.eclipse.core.commands.common.NotDefinedException;
import org.eclipse.core.runtime.Status;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;

public class CommandUtil {
	public static Object executeCommandWithParameter(String commId, String paramId, String paramValue)
			throws ExecutionException,
			NotDefinedException, NotEnabledException, NotHandledException {
		ICommandService commandService = PlatformUI.getWorkbench().getService(
				ICommandService.class);
		IHandlerService handlerService = PlatformUI.getWorkbench().getService(
				IHandlerService.class);
		Command command = commandService.getCommand(commId);
		IParameter param = command.getParameter(paramId);
		Parameterization parm = new Parameterization(param, paramValue);
		ParameterizedCommand parmCommand = new ParameterizedCommand(command, new Parameterization[] { parm });
		return handlerService.executeCommand(parmCommand, null);
	}

	public static boolean executeCommand(String id) {
		IHandlerService handlerService = PlatformUI.getWorkbench().getService(
				IHandlerService.class);
		try {
			Object result = handlerService.executeCommand(id, null);
			if (result == Status.OK_STATUS)
				return true;
		} catch (Exception ex) {
			throw new IllegalArgumentException();
		}
		return false;
	}
}
