

/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - typed generics and removed unused code to fix compilation warnings
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - F1 opens the help of this window
 *     Rémi Dutil (2026) - lists the Columns CSV formats, with their fixed example
 *     Rémi Dutil (2026) - hardcoded formats marked "(Hardcoded)"; "Configure..." also shows their settings
 *     Rémi Dutil (2026) - the page keeps its help context, so the help panel is not empty
 */

package com.reflexit.magiccards.ui.preferences;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.exports.ExporterSettings;
import com.reflexit.magiccards.core.exports.IExportDelegate;
import com.reflexit.magiccards.core.exports.ImportExportFactory;
import com.reflexit.magiccards.core.exports.ReportType;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.Location;
import com.reflexit.magiccards.core.model.MagicCardPhysical;
import com.reflexit.magiccards.core.model.storage.IDbCardStore;
import com.reflexit.magiccards.core.model.storage.IFilteredCardStore;
import com.reflexit.magiccards.core.model.storage.MemoryFilteredCardStore;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.dialogs.EditExporterDialog;
import com.reflexit.magiccards.ui.jobs.ExportDeckJob;
import com.reflexit.magiccards.ui.preferences.feditors.ListEditor2;
import com.reflexit.magiccards.ui.preferences.feditors.StringListFieldEditor;
import com.reflexit.magiccards.ui.utils.HelpContexts;

public class ExportersPreferencePage extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {
	private ListEditor2 listEditor;
	private Text previewText;

	public ExportersPreferencePage() {
		super(GRID);
	}

	@Override
	protected void createFieldEditors() {
		final Composite parent = getFieldEditorParent();
		listEditor = new StringListFieldEditor("exp", "Exporters", parent) {
			@Override
			protected String getNewInputObject() {
				String newType = createNewExportType();
				return newType;
			}

			@Override
			protected String editElement(String string) {
				return editType(string);
			}

			@Override
			protected void editElements(String[] selection) {
				if (selection.length == 0)
					return;
				selection[0] = editElement(selection[0]);
			}

			@Override
			protected boolean removeElements(String[] selection) {
				if (selection.length == 0)
					return false;
				ReportType type = ExporterSettings.byListLabel(selection[0]);
				if (type.isCustom()) {
					try {
						type.delete();
						return true;
					} catch (IOException e) {
						// ignore
						e.printStackTrace();
					}
				}
				return false;
			}

			@Override
			protected void selectionChanged() {
				super.selectionChanged();
				String[] selection = list.getSelection();
				boolean custom = true;
				for (String string : selection) {
					ReportType type = ExporterSettings.byListLabel(string);
					if (!type.isCustom())
						custom = false;
				}
				getEditButton().setEnabled(selection.length == 1);
				getRemoveButton().setEnabled(selection.length > 0 && custom);
				updatePreview(selection);
			}
		};
		((StringListFieldEditor) listEditor).getEditButton().setText("Configure...");
		IPreferenceStore store = getPreferenceStore();
		Collection<ReportType> types = ImportExportFactory.getListExportTypes();
		String ids[] = new String[types.size()];
		int i = 0;
		for (Iterator<?> iterator = types.iterator(); iterator.hasNext(); i++) {
			ReportType reportType = (ReportType) iterator.next();
			ids[i] = ExporterSettings.listLabel(reportType);
		}
		String value = createList(ids);
		store.setDefault(listEditor.getPreferenceName(), value);
		store.setValue(listEditor.getPreferenceName(), createList(ids));
		addField(listEditor);
		listEditor.getListControl(parent).addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				// TODO Auto-generated method stub
				updatePreview(listEditor.getListControl(parent).getSelection());
			}
		});
		createPreviewGroup(getFieldEditorParent());
	}

	protected String editType(String string) {
		ReportType type = ExporterSettings.byListLabel(string);
		EditExporterDialog dialog = new EditExporterDialog(previewText.getShell(), type);
		if (!type.isCustom()) {
			dialog.open(); // read only
			return string;
		}
		if (dialog.open() == Window.OK) {
			type = dialog.getReportType();
		}
		return type.getLabel();
	}

	protected String createNewExportType() {
		EditExporterDialog dialog = new EditExporterDialog(previewText.getShell(), null);
		if (dialog.open() == Window.OK) {
			ReportType type = dialog.getReportType();
			return type.getLabel();
		}
		return null;
	}

	protected void createPreviewGroup(Composite parent) {
		Group previewGroup = new Group(parent, SWT.NONE);
		GridLayout layout = new GridLayout();
		previewGroup.setLayout(layout);
		GridData ld1 = new GridData(GridData.FILL_BOTH);
		ld1.horizontalSpan = 2;
		previewGroup.setLayoutData(ld1);
		previewGroup.setText("Example");
		previewGroup.setFont(parent.getFont());
		previewText = new Text(previewGroup, SWT.READ_ONLY | SWT.MULTI | SWT.V_SCROLL | SWT.H_SCROLL);
		previewText.setText("Select an exporter to see example of output");
		GridData layoutData = new GridData(GridData.FILL_BOTH);
		layoutData.heightHint = 100;
		previewText.setLayoutData(layoutData);
	}

	protected void updatePreview(String[] selection) {
		if (previewText == null)
			return;
		if (selection.length == 0) {
			previewText.setText("");
		} else {
			ReportType type = ExporterSettings.byListLabel(selection[0]);
			previewText.setText(exampleOf(type));
		}
	}

	/** The output of a format on a few example cards, or the reason there is none. */
	public static String exampleOf(ReportType type) {
		try {
			IExportDelegate<?> delegate = type.getExportDelegate();
			// no list here to take the columns from: that format shows its fixed example
			return delegate != null && delegate.isScreenColumns() ? delegate.getExample()
					: exportDeck(new NullProgressMonitor(), type, true, true);
		} catch (Exception e) {
			return "Error: " + e;
		}
	}

	@Override
	public void init(IWorkbench workbench) {
		setPreferenceStore(MagicUIActivator.getDefault().getPreferenceStore());
	}

	public String createList(String[] items) {
		return Arrays.toString(items).replace(", ", ",").replaceAll("[\\[\\]]", "");
	}

	public static String exportDeck(IProgressMonitor monitor, ReportType reportType, boolean header, boolean sideboard)
			throws FileNotFoundException, IOException, InvocationTargetException, InterruptedException {
		final ByteArrayOutputStream outStream = new ByteArrayOutputStream();
		IFilteredCardStore<IMagicCard> filteredLibrary = createExample(sideboard);
		new ExportDeckJob(outStream, reportType, header, filteredLibrary).syncRun();
		outStream.close();
		return outStream.toString();
	}

	private static IFilteredCardStore<IMagicCard> createExample(boolean sideboard) {
		IFilteredCardStore<IMagicCard> store = new MemoryFilteredCardStore<IMagicCard>();
		Location xxx = Location.createLocation("xxx");
		store.setLocation(xxx);
		IDbCardStore<IMagicCard> db = DataManager.getInstance().getMagicDBStore();
		IMagicCard card = db.getCard("942cf220-472c-48f6-8f60-993939ea5ab8");
		IMagicCard card2 = db.getCard("a78ab8fe-4499-4860-87d3-f8707398c00c");
		IMagicCard card3 = db.getCard("f9349fdc-3d9c-4fa9-88b6-a7bc782bfd44");
		store.getCardStore().add(new MagicCardPhysical(card, xxx));
		MagicCardPhysical mcp = new MagicCardPhysical(card2, xxx);
		mcp.setCount(4);
		store.getCardStore().add(mcp);
		store.getCardStore().add(new MagicCardPhysical(card3, Location.createLocation("xxx-sideboard")));
		store.update();
		return store;
	}

	@Override
	public void performHelp() {
		HelpContexts.show(this);
	}

	@Override
	public void setVisible(boolean visible) {
		super.setVisible(visible);
		if (visible)
			HelpContexts.attachPage(this);
	}
}
