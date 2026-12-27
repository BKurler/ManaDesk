/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - "Configure Exporter"; read only, with Cancel alone, for a hardcoded format
 *     Rémi Dutil (2026) - same opening size for every format, wrapped Header and Fields, no more Preview button
 *     Rémi Dutil (2026) - Header greyed out for the separated methods, which do not use it
 *     Rémi Dutil (2026) - the format is empty by default
 */

package com.reflexit.magiccards.ui.dialogs;

import java.io.IOException;
import java.util.Arrays;
import java.util.Properties;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.util.PropertyChangeEvent;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import com.reflexit.magiccards.core.exports.CustomExportDelegate;
import com.reflexit.magiccards.core.exports.ExporterSettings;
import com.reflexit.magiccards.core.exports.ImportExportFactory;
import com.reflexit.magiccards.core.exports.ReportType;
import com.reflexit.magiccards.ui.preferences.ExportersPreferencePage;

public class EditExporterDialog extends MagicDialog {
	public static final String PROP_NAME = "name";
	public static final String PROP_EXT = "ext";
	private boolean newexporter;
	/** A format built into ManaDesk: its settings are shown, nothing can be changed. */
	private boolean readOnly;
	private Text previewText;
	private ReportType origType;
	private Combo comboFormatMethod;
	private Label formatLabel;
	private Text format;
	private Text mainHeader;
	private Text sbHeader;
	private Text footer;

	public EditExporterDialog(Shell parentShell, ReportType orig) {
		super(parentShell, new PreferenceStore());
		this.newexporter = orig == null;
		this.origType = orig;
		store.setDefault(PROP_NAME, "My Format");
		store.setDefault(PROP_EXT, ImportExportFactory.TEXT_DECK_CLASSIC.getExtension());
		store.setDefault(CustomExportDelegate.ROW_FIELDS, "COUNT,NAME");
		store.setDefault(CustomExportDelegate.ROW_FORMAT, "");
		store.setDefault(CustomExportDelegate.ROW_FORMAT_TYPE, "C Printf Format");
		store.setDefault(CustomExportDelegate.ROW_FORMAT_TYPE_NUM, "1");
		store.setDefault(CustomExportDelegate.HEADER, "# " + CustomExportDelegate.DECK_NAME_VAR);
		store.setDefault(CustomExportDelegate.SB_HEADER, "Sideboard");
		store.setDefault(CustomExportDelegate.ROW_FORMAT + ".0", "");
		store.setDefault(CustomExportDelegate.ROW_FORMAT + ".1", "");
		store.setDefault(CustomExportDelegate.ROW_FORMAT + ".2", ",");
		store.setDefault(CustomExportDelegate.ROW_FORMAT + ".3", ",");
		store.setDefault(CustomExportDelegate.ROW_FORMAT + ".4", ",");
		this.readOnly = orig != null && !orig.isCustom();
		if (readOnly) {
			showHardcoded(orig);
		} else if (orig != null) {
			copyFromType(orig);
		}
	}

	private void showHardcoded(ReportType type) {
		Properties settings = ExporterSettings.describe(type, ExportersPreferencePage.exampleOf(type));
		String method = settings.getProperty(CustomExportDelegate.ROW_FORMAT_TYPE);
		for (String key : settings.stringPropertyNames())
			store.setValue(key, settings.getProperty(key));
		// the separator field reads the entry of the selected method
		int index = Arrays.asList(CustomExportDelegate.getFormatLabels()).indexOf(method);
		if (index < 0)
			index = CustomExportDelegate.getFormatLabels().length;
		store.setValue(CustomExportDelegate.ROW_FORMAT + "." + index, settings.getProperty(CustomExportDelegate.ROW_FORMAT));
		store.setValue(PROP_NAME, type.getLabel());
	}

	@Override
	protected void createBodyArea(Composite area1) {
		getShell().setText(newexporter ? "New Exporter" : "Configure Exporter");
		if (readOnly) {
			setTitle("Export Format Settings");
			setMessage("This format is built into ManaDesk:\nits settings cannot be changed.");
		} else {
			setTitle("Define Export Format");
			setMessage("Define the format either with a format string or using field separator.\n"
					+ "Define fields and their order using 'Fields' input control.");
		}
		Composite area = new Composite(area1, SWT.NONE);
		area.setLayout(new GridLayout(4, false));
		GridData gda = new GridData(GridData.FILL_BOTH);
		// the opening size comes from here, never from the length of a value: one size for every format. The dialog
		// stays resizable, the help opens inside it
		gda.widthHint = convertWidthInCharsToPixels(110);
		area.setLayoutData(gda);
		Text name = createTextFieldEditor(area, "Name", PROP_NAME);
		createTextFieldEditor(area, "File Extension", PROP_EXT, "Default file extension for exported file");
		createFormatterControl(area);
		mainHeader = createWrappedField(area, "Header", CustomExportDelegate.HEADER, 3, 3);
		mainHeader.setToolTipText("Text written once at the top of the file, leave empty to omit.\n"
				+ "Support variable ${DECK.NAME} which is replaced with current deck name.\n"
				+ "User can also disable it from export dialog using 'Generate header row' checkbox.\n"
				+ "Not used by the separated methods: their header row holds the field names.");
		footer = createTextFieldEditor(area, "Footer", CustomExportDelegate.FOOTER,
				"File footer, " + "leave empty to ommit.\n"
						+ "Support variable ${DECK.NAME} which is replaced with current deck name.\n"
						+ "User can also disable it from export dialog using 'Generate header row' checkbox");
		((GridData) footer.getLayoutData()).horizontalSpan = 3;
		sbHeader = createTextFieldEditor(area, "Sideboard Header", CustomExportDelegate.SB_HEADER,
				"Line separating sideboard from the deck, leave empty to ommit");
		createTextFieldEditor(area, "Sideboard Field", CustomExportDelegate.SB_FIELD,
				"When using separated field how to output sideboard field, i.e. Yes/No, true/false, SB");
		createFieldsControl(area);
		for (Control control : area.getChildren())
			if (control instanceof Text || control instanceof Combo)
				((GridData) control.getLayoutData()).widthHint = convertWidthInCharsToPixels(10);
		GridData ld1 = new GridData(GridData.FILL_BOTH);
		ld1.horizontalSpan = 4;
		createPreviewGroup(area).setLayoutData(ld1);
		updateFormatterControls();
		if (readOnly) {
			makeReadOnly(area);
			return;
		}
		// the format string, fields list, header/footer, separators, name and
		// extension all write through the shared store, so one listener on it
		// keeps the preview in sync with every change (the Method combo already
		// refreshes via updateFormatterControls()).
		store.addPropertyChangeListener(new IPropertyChangeListener() {
			@Override
			public void propertyChange(PropertyChangeEvent evt) {
				schedulePreviewRefresh();
			}
		});
		name.setFocus();
	}

	/** Text stays enabled, so its whole value can be scrolled, selected and copied. */
	private void makeReadOnly(Composite area) {
		for (Control control : area.getChildren()) {
			if (control instanceof Text) {
				((Text) control).setEditable(false);
				control.setEnabled(true); // a hardcoded CSV header must stay scrollable
			} else if (control instanceof Combo || control instanceof Button)
				control.setEnabled(false);
		}
	}

	/** A field that shows a long value on several lines; the value itself has no line break. */
	private Text createWrappedField(Composite area, String label, String property, int lines, int columns) {
		Text text = createTextFieldEditor(area, label, property,
				SWT.BORDER | SWT.MULTI | SWT.WRAP | SWT.V_SCROLL);
		GridData data = (GridData) text.getLayoutData();
		data.horizontalSpan = columns;
		data.heightHint = convertHeightInCharsToPixels(lines);
		text.addVerifyListener(e -> e.text = e.text.replaceAll("[\\r\\n]", ""));
		// Tab and Enter leave the field as in a single line one
		text.addTraverseListener(e -> {
			if (e.detail == SWT.TRAVERSE_TAB_NEXT || e.detail == SWT.TRAVERSE_TAB_PREVIOUS
					|| e.detail == SWT.TRAVERSE_RETURN)
				e.doit = true;
		});
		return text;
	}

	private boolean previewRefreshQueued;

	/** Coalesce a burst of edits into a single preview refresh on the next UI tick. */
	private void schedulePreviewRefresh() {
		if (previewText == null || previewText.isDisposed() || previewRefreshQueued)
			return;
		previewRefreshQueued = true;
		previewText.getDisplay().asyncExec(new Runnable() {
			@Override
			public void run() {
				previewRefreshQueued = false;
				if (previewText != null && !previewText.isDisposed())
					updatePreview();
			}
		});
	}

	public void createFieldsControl(Composite area) {
		Text fields = createWrappedField(area, "Fields", CustomExportDelegate.ROW_FIELDS, 5, 2);
		fields.setEditable(false); // chosen with the button
		Button change = createPushButton(area, "Change...");
		change.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				new MagicFieldSelectorDialog(getShell(), store).open();
				validate();
				fields.setText(store.getString(CustomExportDelegate.ROW_FIELDS));
			}
		});
	}

	public void createFormatterControl(Composite area) {
		String[] values = CustomExportDelegate.getFormatLabels();
		comboFormatMethod = createComboFieldEditor(area, "Method", CustomExportDelegate.ROW_FORMAT_TYPE, //
				values);
		formatLabel = createTextLabel(area, "Formatter");
		format = createTextFieldEditor(area, null, CustomExportDelegate.ROW_FORMAT, "");
		format.addModifyListener(new ModifyListener() {
			@Override
			public void modifyText(ModifyEvent e) {
				int index = comboFormatMethod.getSelectionIndex();
				store.setValue(CustomExportDelegate.ROW_FORMAT + "." + index, format.getText());
			}
		});
		comboFormatMethod.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				updateFormatterControls();
			}
		});
	}

	public void updateFormatterControls() {
		formatLabel.setText(comboFormatMethod.getText().startsWith("Separated") ? "Separator" : "Format    ");
		int index = comboFormatMethod.getSelectionIndex();
		mainHeader.setEnabled(true);
		footer.setEnabled(true);
		sbHeader.setEnabled(true);
		switch (index) {
		case 0:
			format.setToolTipText(
					"Java Formatter for fields values, i.e '{0} x {1}', would result in '3 x Naturalize', if fields set to 'COUNT,NAME'.\n"
						+ "Leave empty to write the fields with a space between them.");
			break;
		case 1:
			format.setToolTipText(
					"C printf formatter, i.e. '%d x %s', would result in '3 x Naturalize', if fields set to 'COUNT,NAME'.\n"
						+ "Leave empty to write the fields with a space between them.");
			break;
		default:
			format.setToolTipText("Separator for the fields, i.e. ',' or '|' or ' ', etc");
			mainHeader.setEnabled(false);
			footer.setEnabled(false);
			sbHeader.setEnabled(false);
			break;
		}
		format.setText(store.getString(CustomExportDelegate.ROW_FORMAT + "." + index));
		formatLabel.setToolTipText(format.getToolTipText());
		updatePreview();
	}

	protected Group createPreviewGroup(Composite parent) {
		Group previewGroup = new Group(parent, SWT.NONE);
		GridLayout layout = new GridLayout();
		previewGroup.setLayout(layout);
		previewGroup.setText("Preview");
		previewGroup.setFont(parent.getFont());
		previewText = new Text(previewGroup, SWT.READ_ONLY | SWT.MULTI | SWT.V_SCROLL | SWT.H_SCROLL);
		previewText.setText("");
		GridData layoutData = new GridData(GridData.FILL_BOTH);
		layoutData.heightHint = convertHeightInCharsToPixels(9);
		layoutData.widthHint = convertWidthInCharsToPixels(10);
		previewText.setLayoutData(layoutData);
		return previewGroup;
	}

	@Override
	protected void createButtonsForButtonBar(Composite parent) {
		if (readOnly) {
			createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, true);
			return;
		}
		super.createButtonsForButtonBar(parent);
	}

	protected void updatePreview() {
		if (previewText == null || previewText.isDisposed())
			return;
		if (readOnly) {
			previewText.setText(ExportersPreferencePage.exampleOf(origType));
			return;
		}
		ReportType type = getReportType("preview");
		String text;
		try {
			text = ExportersPreferencePage.exportDeck(new NullProgressMonitor(), type, true, true);
		} catch (Exception e) {
			// exportDeck wraps the real failure in an InvocationTargetException
			Throwable cause = e.getCause() != null ? e.getCause() : e;
			text = "Error: " + cause.getMessage();
		} finally {
			// always drop the throwaway "preview" report type, even on failure,
			// so a leftover doesn't get reused by the next refresh
			try {
				type.delete();
			} catch (Exception ignore) {
				// nothing to do
			}
		}
		previewText.setText(text);
	}

	@Override
	protected void validate() {
		setErrorMessage(null);
		String name = store.getString(PROP_NAME);
		if (newexporter) {
			if (ImportExportFactory.getByLabel(name) != null) {
				setErrorMessage("Type '" + name + "'already exists");
			}
		}
		String ext = store.getString(PROP_EXT);
		if (ext == null || ext.length() == 0) {
			setErrorMessage("File extension should not be empty");
		}
	}

	@Override
	protected void okPressed() {
		validate();
		if (getErrorMessage() != null)
			return;
		ReportType type = getReportType();
		if (type != origType && origType != null) {
			try {
				origType.delete();
			} catch (IOException e) {
				setErrorMessage(e.getMessage());
				return;
			}
		}
		try {
			type.save();
		} catch (IOException e) {
			setErrorMessage(e.getMessage());
			return;
		}
		super.okPressed();
	}

	public ReportType getReportType() {
		String name = store.getString(EditExporterDialog.PROP_NAME);
		return getReportType(name);
	}

	public ReportType getReportType(String name) {
		ReportType type = ImportExportFactory.createReportType(name);
		type.setCustom(true);
		copyFromStore(type);
		type.setExportDelegate(new CustomExportDelegate(type));
		return type;
	}

	public void copyFromStore(ReportType type) {
		String[] preferenceNames = store.preferenceNames();
		for (int i = 0; i < preferenceNames.length; i++) {
			String key = preferenceNames[i];
			type.setProperty(key, store.getString(key));
		}
	}

	public void copyFromType(ReportType type) {
		String[] preferenceNames = type.getProperties().keySet().toArray(new String[type.getProperties().size()]);
		for (int i = 0; i < preferenceNames.length; i++) {
			String key = preferenceNames[i];
			store.setValue(key, type.getProperty(key));
		}
		// the format field shows the entry of the selected method: fill it with the saved format
		String saved = type.getProperty(CustomExportDelegate.ROW_FORMAT);
		if (saved != null) {
			String num = type.getProperty(CustomExportDelegate.ROW_FORMAT_TYPE_NUM);
			store.setValue(CustomExportDelegate.ROW_FORMAT + "." + (num == null ? "1" : num), saved);
		}
		store.setValue(EditExporterDialog.PROP_NAME, type.getLabel());
	}
}
