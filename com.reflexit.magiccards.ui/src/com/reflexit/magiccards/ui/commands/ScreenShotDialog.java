/*
 * Contributors:
 *     Rémi Dutil (2026) - rewritten: the picture sits in a scrolled area capped to the screen (it was cut off on
 *                         the right / bottom when the window was bigger than the screen), a region can be dragged
 *                         in any direction, Crop is only enabled with a region, the fixed 600x400 frame is gone,
 *                         the previous image is disposed on Crop / Restore, double-buffered canvas (no flicker while dragging)
 */
package com.reflexit.magiccards.ui.commands;

import java.io.File;
import java.io.IOException;

import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.DialogSettings;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.ImageTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;

import com.reflexit.magiccards.ui.MagicUIActivator;

/**
 * Shows a screenshot of the window: drag a region with the mouse and Crop to keep only that, Restore to start
 * again, Save As... to write a PNG (the picture also goes to the clipboard).
 */
public final class ScreenShotDialog extends Dialog {
	private static final int SAVE_ID = IDialogConstants.CLIENT_ID + 1;
	private static final int CROP_ID = IDialogConstants.CLIENT_ID + 2;
	private static final int RESTORE_ID = IDialogConstants.CLIENT_ID + 3;
	private final Image imageOrig;
	private Image image;
	private IDialogSettings dialogSettings;
	private Canvas canvas;
	private Button cropButton;
	/** Selected region, in image coordinates; empty when nothing is selected. */
	private Rectangle selection = new Rectangle(0, 0, 0, 0);
	/** Where the mouse went down, null when not dragging. */
	private Point anchor;

	public ScreenShotDialog(Shell parentShell, Image image) {
		super(parentShell);
		try {
			dialogSettings = MagicUIActivator.getDefault().getDialogSettings("screenShot");
		} catch (Exception e) {
			dialogSettings = new DialogSettings("screenShot");
		}
		this.imageOrig = image;
		this.image = new Image(parentShell.getDisplay(), imageOrig.getImageData());
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	@Override
	protected void configureShell(Shell newShell) {
		super.configureShell(newShell);
		newShell.setText("Screenshot");
	}

	@Override
	public boolean close() {
		if (image != null && !image.isDisposed())
			image.dispose();
		return super.close();
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite composite = (Composite) super.createDialogArea(parent);
		Label hint = new Label(composite, SWT.WRAP);
		hint.setText("Drag with the mouse to select a region, then Crop to keep only that region.");
		hint.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		ScrolledComposite scroll = new ScrolledComposite(composite, SWT.H_SCROLL | SWT.V_SCROLL | SWT.BORDER);
		GridData gd = new GridData(SWT.FILL, SWT.FILL, true, true);
		// as big as the picture, but never bigger than most of the screen: the rest scrolls
		Rectangle screen = parent.getMonitor().getClientArea();
		Rectangle bounds = image.getBounds();
		gd.widthHint = Math.min(bounds.width + 4, screen.width * 8 / 10);
		gd.heightHint = Math.min(bounds.height + 4, screen.height * 7 / 10);
		scroll.setLayoutData(gd);
		// double buffered: the picture is repainted on every mouse move while a region is dragged, unbuffered it flickers
		canvas = new Canvas(scroll, SWT.DOUBLE_BUFFERED);
		scroll.setContent(canvas);
		canvas.setSize(bounds.width, bounds.height);
		canvas.addListener(SWT.MouseDown, this::mouse);
		canvas.addListener(SWT.MouseMove, this::mouse);
		canvas.addListener(SWT.MouseUp, this::mouse);
		canvas.addListener(SWT.Paint, this::paint);
		return composite;
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		createButton(parent, SAVE_ID, "Save As...", true);
		cropButton = createButton(parent, CROP_ID, "Crop", false);
		cropButton.setEnabled(false);
		createButton(parent, RESTORE_ID, "Restore", false);
		createButton(parent, IDialogConstants.OK_ID, "Copy to Clipboard", false);
		createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, false);
	}

	@Override
	protected void buttonPressed(int buttonId) {
		if (buttonId == SAVE_ID) {
			save();
		} else if (buttonId == CROP_ID) {
			crop();
		} else if (buttonId == RESTORE_ID) {
			replaceImage(new Image(getShell().getDisplay(), imageOrig.getImageData()));
		} else if (buttonId == IDialogConstants.OK_ID) {
			saveToClipboard(image);
			super.buttonPressed(buttonId);
		} else {
			super.buttonPressed(buttonId);
		}
	}

	private void save() {
		saveToClipboard(image);
		String fileStr = dialogSettings.get("file");
		File defaultFile = fileStr == null ? null : new File(fileStr);
		File file = getFile(getShell(), defaultFile);
		if (file == null)
			return;
		ImageLoader loader = new ImageLoader();
		loader.data = new ImageData[] { image.getImageData() };
		loader.save(file.getPath(), SWT.IMAGE_PNG);
		dialogSettings.put("file", file.getPath());
		try {
			MagicUIActivator.getDefault().saveDialogSetting(dialogSettings);
		} catch (IOException e) {
			MagicUIActivator.log(e);
		}
		okPressed();
	}

	private void crop() {
		if (selection.isEmpty())
			return;
		Image cropped = new Image(getShell().getDisplay(), selection.width, selection.height);
		GC gc = new GC(cropped);
		gc.drawImage(image, selection.x, selection.y, selection.width, selection.height, 0, 0, selection.width,
				selection.height);
		gc.dispose();
		replaceImage(cropped);
	}

	/** Shows {@code newImage} instead of the current one (which is disposed), nothing selected. */
	private void replaceImage(Image newImage) {
		Image old = image;
		image = newImage;
		old.dispose();
		clearSelection();
		Rectangle bounds = image.getBounds();
		canvas.setSize(bounds.width, bounds.height);
		canvas.redraw();
	}

	private void clearSelection() {
		selection = new Rectangle(0, 0, 0, 0);
		anchor = null;
		cropButton.setEnabled(false);
	}

	public void saveToClipboard(final Image image) {
		Clipboard clipboard = new Clipboard(Display.getDefault());
		try {
			ImageTransfer imageTransfer = ImageTransfer.getInstance();
			clipboard.setContents(new Object[] { image.getImageData() }, new Transfer[] { imageTransfer });
		} finally {
			clipboard.dispose();
		}
	}

	public Rectangle getSelection() {
		return selection;
	}

	private void mouse(Event event) {
		Rectangle bounds = image.getBounds();
		// the pointer may leave the picture while dragging: keep the region inside it
		int x = Math.max(0, Math.min(bounds.width, event.x));
		int y = Math.max(0, Math.min(bounds.height, event.y));
		switch (event.type) {
			case SWT.MouseDown:
				if (event.button == 1) {
					anchor = new Point(x, y);
					selection = new Rectangle(x, y, 0, 0);
					cropButton.setEnabled(false);
					canvas.redraw();
				}
				break;
			case SWT.MouseMove:
				if (anchor != null) {
					selection = region(anchor, x, y);
					canvas.redraw();
				}
				break;
			case SWT.MouseUp:
				if (anchor != null) {
					selection = region(anchor, x, y);
					anchor = null;
					cropButton.setEnabled(!selection.isEmpty());
					canvas.redraw();
				}
				break;
			default:
				break;
		}
	}

	/** The rectangle between two corners, whichever way the mouse was dragged. */
	static Rectangle region(Point from, int toX, int toY) {
		int x = Math.min(from.x, toX);
		int y = Math.min(from.y, toY);
		return new Rectangle(x, y, Math.abs(toX - from.x), Math.abs(toY - from.y));
	}

	private void paint(Event e) {
		GC gc = e.gc;
		gc.drawImage(image, 0, 0);
		if (selection.isEmpty())
			return;
		Rectangle bounds = image.getBounds();
		// dim the picture, then draw the selected region back in full colour
		gc.setBackground(Display.getDefault().getSystemColor(SWT.COLOR_BLACK));
		gc.setAlpha(100);
		gc.fillRectangle(0, 0, bounds.width, bounds.height);
		gc.setAlpha(255);
		gc.drawImage(image, selection.x, selection.y, selection.width, selection.height, selection.x, selection.y,
				selection.width, selection.height);
		gc.setForeground(Display.getDefault().getSystemColor(SWT.COLOR_WHITE));
		gc.setLineStyle(SWT.LINE_DASH);
		gc.drawRectangle(selection.x, selection.y, selection.width - 1, selection.height - 1);
	}

	private File getFile(Shell shell, File defaultFile) {
		FileDialog dialog = new FileDialog(shell, SWT.SAVE | SWT.SHEET);
		if (defaultFile != null) {
			dialog.setFileName(defaultFile.getPath());
			dialog.setFilterPath(defaultFile.getParent());
		}
		dialog.setFilterExtensions(new String[] { "*.png" });
		String file = dialog.open();
		if (file != null) {
			file = file.trim();
			if (file.length() > 0) {
				return new File(file);
			}
		}
		return null;
	}
}
