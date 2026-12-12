/*
 * Contributors:
 *     Rémi Dutil (2026) - TRACE_SCREENSHOT: [screenshot] line with the sizes involved
 */
package com.reflexit.magiccards.ui.commands;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.handlers.HandlerUtil;

import com.reflexit.magiccards.core.MagicLogger;

/**
 * Our sample handler extends AbstractHandler, an IHandler base class.
 * 
 * @see org.eclipse.core.commands.IHandler
 * @see org.eclipse.core.commands.AbstractHandler
 */
public class TakeScreenShotCommandHandler extends AbstractHandler {
	/** Debug trace switch: logs the sizes involved ([screenshot] line). Set to false before committing - never delete. */
	public static boolean TRACE_SCREENSHOT = false;

	/**
	 * The constructor.
	 */
	public TakeScreenShotCommandHandler() {
	}

	/**
	 * the command has been executed, so extract extract the needed information from the application context.
	 */
	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		IWorkbenchWindow window = HandlerUtil.getActiveWorkbenchWindowChecked(event);
		Display display = Display.getDefault();
		final Shell shell = display.getActiveShell();
		final Shell control = shell != null ? shell : window.getShell();
		final Rectangle bounds = control.getClientArea();
		GC gc = new GC(control);
		final Image image = new Image(control.getDisplay(), bounds.width, bounds.height);
		gc.copyArea(image, 0, 0);
		gc.dispose();
		if (TRACE_SCREENSHOT)
			MagicLogger.info("[screenshot] control=" + control.getClass().getSimpleName() + " bounds="
					+ control.getBounds() + " client=" + bounds + " image=" + image.getBounds() + " imageData="
					+ image.getImageData().width + "x" + image.getImageData().height + " dpi="
					+ display.getDPI() + " monitor=" + control.getMonitor().getClientArea());
		new ScreenShotDialog(control.getShell(), image).open();
		image.dispose();
		return null;
	}
}
