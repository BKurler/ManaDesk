/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - sync(): a retired price source saved in the
 *                         preferences falls back to the default source;
 *                         the display currency follows the source (Cardmarket
 *                         EUR, TCGplayer USD).
 *     Rémi Dutil (2026) - the user can pick the display currency (CURRENCY
 *                         preference); "same as the price source" by default
 *     Rémi Dutil (2026) - every open view recomputes its prices after a change
 *                         of currency, rates or price source
 */
package com.reflexit.magiccards.ui.preferences;

import java.util.Collection;
import java.util.Currency;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.seller.IPriceProvider;
import com.reflexit.magiccards.core.seller.IPriceProviderStore;
import com.reflexit.magiccards.core.seller.PriceSources;
import com.reflexit.magiccards.core.sync.CurrencyConvertor;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.views.AbstractCardsView;

public class PriceProviderManager implements IPropertyChangeListener {
	static private final PriceProviderManager instance = new PriceProviderManager();

	public static final PriceProviderManager getInstance() {
		return instance;
	}

	public String getProviderName() {
		String name = MagicUIActivator.getDefault().getPreferenceStore()
				.getString(PreferenceConstants.PRICE_PROVIDER);
		return name;
	}

	public void setProviderName(String name) {
		MagicUIActivator.getDefault().getPreferenceStore().setValue(PreferenceConstants.PRICE_PROVIDER, name);
	}

	@Override
	public void propertyChange(org.eclipse.jface.util.PropertyChangeEvent event) {
		String property = event.getProperty();
		Object newValue = event.getNewValue();
		if (property.equals(PreferenceConstants.PRICE_PROVIDER)) {
			if (newValue != null && !newValue.equals(event.getOldValue())) {
				useCurrency((String) newValue); // before the reload the switch triggers
				DataManager.getDBPriceStore().setProviderByName((String) newValue);
				refreshViews();
				refreshRates();
			}
		} else if (property.equals(PreferenceConstants.CURRENCY)) {
			applyCurrency();
			refreshRates();
		}
	}

	/** Shows prices in the currency now wanted, reloading them if it changed. */
	private void applyCurrency() {
		String before = CurrencyConvertor.getCurrency().getCurrencyCode();
		useCurrency(getProviderName());
		if (!before.equals(CurrencyConvertor.getCurrency().getCurrencyCode()))
			reloadPrices();
	}

	private void reloadPrices() {
		if (DataManager.getDBPriceStore().isInitialized())
			DataManager.getDBPriceStore().reloadPrices();
		refreshViews();
	}

	/** Recomputes the prices of every open view, once the current event (the preferences' OK) is done. */
	private static void refreshViews() {
		if (!PlatformUI.isWorkbenchRunning())
			return;
		PlatformUI.getWorkbench().getDisplay().asyncExec(() -> {
			for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows()) {
				for (IWorkbenchPage page : window.getPages()) {
					for (IViewReference ref : page.getViewReferences()) {
						IViewPart view = ref.getView(false); // never opens a view
						if (view instanceof AbstractCardsView) {
							try {
								((AbstractCardsView) view).refreshPrices();
							} catch (RuntimeException e) {
								MagicUIActivator.log(e); // the other views still refresh
							}
						}
					}
				}
			}
		});
	}

	/** The rate from the price source's currency into the one shown. */
	private double shownRate() {
		return CurrencyConvertor.getRate(Currency.getInstance(PriceSources.currencyOf(getProviderName())),
				CurrencyConvertor.getCurrency());
	}

	private static String getChosenCurrency() {
		return MagicUIActivator.getDefault().getPreferenceStore().getString(PreferenceConstants.CURRENCY);
	}

	/**
	 * When the user picked a currency: fetches today's rates off the UI thread, then applies it again - its rate
	 * may not have been known until now. Offline, the saved rates stay.
	 */
	private void refreshRates() {
		if (getChosenCurrency().isEmpty() || MagicUIActivator.isJunitRunning())
			return;
		Job job = new Job("Updating currency rates...") {
			@Override
			protected IStatus run(IProgressMonitor monitor) {
				double before = shownRate();
				CurrencyConvertor.update();
				Display.getDefault().asyncExec(() -> {
					String code = CurrencyConvertor.getCurrency().getCurrencyCode();
					applyCurrency(); // redraws when the currency changes
					if (code.equals(CurrencyConvertor.getCurrency().getCurrencyCode()) && before != shownRate())
						reloadPrices(); // same currency, newer rate
				});
				return Status.OK_STATUS;
			}
		};
		job.setSystem(true);
		job.schedule();
	}

	public void sync(IPreferenceStore preferenceStore) {
		// a source that no longer exists (old TCG Player Low, MOTL, ...): back to the default
		if (!com.reflexit.magiccards.core.seller.PriceSources.isKnown(getProviderName()))
			preferenceStore.setToDefault(PreferenceConstants.PRICE_PROVIDER);
		String providerName = getProviderName();
		if (providerName != null) {
			useCurrency(providerName);
			DataManager.getDBPriceStore().setProviderByName(providerName);
		}
		preferenceStore.addPropertyChangeListener(this);
		refreshRates();
	}

	/**
	 * Prices are shown in the currency the user picked, converted from the selected source's own (Cardmarket:
	 * EUR, TCGplayer: USD); by default, or when no rate is known, in the source's own.
	 */
	private static void useCurrency(String sourceName) {
		CurrencyConvertor.setCurrency(
				CurrencyConvertor.displayCurrency(getChosenCurrency(), PriceSources.currencyOf(sourceName)));
	}

	public Collection<IPriceProvider> getProviders() {
		return DataManager.getDBPriceStore().getProviders();
	}

	public IPriceProviderStore getDefaultProvider() {
		return getProviders().iterator().next();
	}
}
