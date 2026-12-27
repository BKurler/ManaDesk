/*
 * Contributors:
 *     Rémi Dutil (2026) - avoid re-fetching exchange rates several times per session
 *     Rémi Dutil (2026) - dropped the "Work Offline" check; no web = one
 *                         quiet log line, cached rates kept.
 *     Rémi Dutil (2026) - fixed compilation warnings (generics, static access, unused imports)
 *     Rémi Dutil (2026) - removed the unused private rate loader of the old currency service
 *     Rémi Dutil (2026) - load(InputStream) package-private for unit tests
 *     Rémi Dutil (2026) - user-selectable display currency: supported list,
 *                         canConvert() / displayCurrency(); fetched rates are
 *                         saved, and EUR-based rates win over saved direct ones
 *     Rémi Dutil (2026) - the rates are downloaded without blocking the conversions: a slow
 *                         server froze the application after a currency change
 */
package com.reflexit.magiccards.core.sync;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.URL;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Currency;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.FileUtils;
import com.reflexit.magiccards.core.MagicLogger;

public class CurrencyConvertor {
	public static String EUR = "EUR";
	public static Currency USD = Currency.getInstance("USD");
	private static final String FILE = "currency.txt";
	private static HashMap<String, Double> rates = new HashMap<>();
	private static HashMap<String, Date> dates = new HashMap<>();
	private static Currency currency = USD;
	private static SimpleDateFormat DATE_PARSER = new SimpleDateFormat("MM/dd/yyyy hh:mmaa", Locale.ENGLISH);
	private static String EURO_BANK = "https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml";
	/** The currencies offered to the user: the euro and those the European Central Bank publishes rates for. */
	private static final String[] SUPPORTED = { "AUD", "BRL", "CAD", "CHF", "CNY", "CZK", "DKK", "EUR", "GBP",
			"HKD", "HUF", "IDR", "ILS", "INR", "ISK", "JPY", "KRW", "MXN", "MYR", "NOK", "NZD", "PHP", "PLN", "RON",
			"SEK", "SGD", "THB", "TRY", "USD", "ZAR" };

	/** The codes of the currencies the user can pick. */
	public static String[] getSupportedCurrencies() {
		return SUPPORTED.clone();
	}

	/** Whether a rate from {@code from} into {@code to} is known. Never fetches. */
	public static synchronized boolean canConvert(String from, String to) {
		return findRate(from, to) != null;
	}

	/**
	 * The currency to show prices in: {@code chosen} when it is supported and the price source's currency
	 * {@code source} can be converted into it, else {@code source} - a price is never shown under a currency
	 * it could not be converted into.
	 *
	 * @param chosen
	 *            the user's currency code, empty for "same as the price source"
	 */
	public static String displayCurrency(String chosen, String source) {
		if (chosen == null || !Arrays.asList(SUPPORTED).contains(chosen) || !canConvert(source, chosen))
			return source;
		return chosen;
	}

	public static double loadRate(String from, String to) {
		if (rates.get(convertCu(EUR, "USD")) == null) {
			update();
		}
		return calculateRate(from, to);
	}

	private static synchronized Double calculateRate(String from, String to) {
		Double rate = findRate(from, to);
		if (rate != null)
			return rate;
		MagicLogger.log("Cannot convert currency "+from+" "+to);
		return 1.0;
	}

	/**
	 * The rate, or null when unknown. Goes through the euro first: those are the rates that get refreshed, so a
	 * direct rate saved in currency.txt (the old fallbacks) must not win over them.
	 */
	private static Double findRate(String from, String to) {
		if (from.equals(to))
			return 1.0;
		Double one = from.equals(EUR) ? Double.valueOf(1.0) : rates.get(convertCu(from, EUR));
		Double two = to.equals(EUR) ? Double.valueOf(1.0) : rates.get(convertCu(EUR, to));
		if (one != null && two != null)
			return one * two;
		return rates.get(convertCu(from, to));
	}

	/** When {@link #loadEuroBankRates()} last succeeded, to avoid re-fetching the
	 *  ECB rates several times per session (the split, the price store and the
	 *  "check for updates" job all trigger currency loading). */
	private static volatile long lastRatesFetch = 0L;
	private static final long RATES_TTL_MS = 6L * 60L * 60L * 1000L; // 6 hours

	/**
	 * Held while downloading, so that only one download runs at a time. Never the class lock: every price shown
	 * needs that one, so holding it would freeze the user interface until the server answers.
	 */
	private static final Object FETCH_LOCK = new Object();

	public static void update() {
		update(false);
	}

	public static void update(boolean force) {
		update(force, () -> WebUtils.openUrlText(new URL(EURO_BANK)));
	}

	/** Package-private so that a slow or failing download can be unit tested. */
	static void update(boolean force, Callable<String> download) {
		synchronized (FETCH_LOCK) {
			if (!force && hasFreshRates())
				return; // already have fresh rates this session
			loadEuroBankRates(download);
		}
	}

	private static synchronized boolean hasFreshRates() {
		return System.currentTimeMillis() - lastRatesFetch < RATES_TTL_MS && rates.get(convertCu(EUR, "USD")) != null;
	}

	private static Pattern ratePattern = Pattern.compile("currency='([^']*)' rate='([^']*)'");

	private static void loadEuroBankRates(Callable<String> download) {
		try {
			applyEuroBankRates(download.call()); // the download itself without the class lock
		} catch (Exception e) {
			if (WebUtils.isWebUnavailable(e))
				MagicLogger.log("Currency rates not refreshed: " + e.getMessage()); // keep the cached ones
			else
				MagicLogger.log(e);
		}
	}

	private static synchronized void applyEuroBankRates(String res) throws IOException {
		Date date = Calendar.getInstance().getTime();
		try (BufferedReader st = FileUtils.openBufferedReader(res)) {
			String line;
			while ((line = st.readLine()) != null) {
				Matcher matcher = ratePattern.matcher(line);
				if (matcher.find()) {
					String cur = matcher.group(1);
					String srate = matcher.group(2);
					double rate = Double.parseDouble(srate);
					saveRate(EUR, cur, rate, date);
				}
			}
		}
		lastRatesFetch = System.currentTimeMillis();
		save(); // so that the next start, even offline, has them
	}

	private static void saveRate(String from, String to, Double rate, Date date) {
		if (rate == null || rate == 0.0)
			return;
		saveRate(convertCu(from, to), rate, date);
		saveRate(convertCu(to, from), 1.0 / rate, date);
	}

	private static void saveRate(String cu, Double rate, Date date) {
		if (date == null)
			date = Calendar.getInstance().getTime();
		rates.put(cu, rate);
		dates.put(cu, date);
		MagicLogger.trace("Convertion rate " + cu + "=" + rate);
	}

	public static void main(String[] args) {
		update();
	}

	static {
		try {
			load();
		} catch (IOException e) {
			MagicLogger.log(e);
		}
	}

	public static synchronized void save() throws FileNotFoundException {
		File file = getCurrencyFile();
		save(file);
	}

	public static File getCurrencyFile() {
		File file = new File(DataManager.getInstance().getTablesDir(), FILE);
		return file;
	}

	public synchronized static void save(File file) throws FileNotFoundException {
		PrintStream st = new PrintStream(file);
		try {
			Date date = Calendar.getInstance().getTime();
			for (String cu : rates.keySet()) {
				double rate = rates.get(cu);
				st.print(cu + "|" + rate + "|" + DATE_PARSER.format(date));
				st.print('\n');
			}
		} finally {
			st.close();
		}
	}

	private static synchronized void load() throws IOException {
		File file = getCurrencyFile();
		if (!file.exists()) {
			initialize();
			save();
		} else {
			// initialize()'s hard-coded fallbacks were persisted the first run, so
			// the file already carries them - re-seeding here just re-put every
			// rate a second time.
			try (InputStream st = new FileInputStream(file)) {
				load(st);
			}
		}
	}

	private static synchronized void initialize() throws IOException, FileNotFoundException {
		Date date;
		try {
			date = DATE_PARSER.parse("08/08/2020 8:42pm");
		} catch (ParseException e) {
			date = new Date();
		}
		saveRate("USD", EUR, 0.89, date);
		saveRate("USD", "CAD", 1.36, date);
		saveRate("USD", "RUB", 70.0, date);
	}

	/** Package-private so that the record parsing can be unit tested. */
	static synchronized void load(InputStream st) throws IOException {
		BufferedReader r = new BufferedReader(new InputStreamReader(st));
		try {
			String line;
			while ((line = r.readLine()) != null) {
				try {
					String[] attrs = line.split("\\|", 3);
					String cu = attrs[0].trim();
					String srate = attrs.length >= 2 ? attrs[1].trim() : "0";
					String sdate = attrs.length >= 3 ? attrs[2].trim() : "";
					double rate = Double.valueOf(srate);
					Date date;
					try {
						date = DATE_PARSER.parse(sdate);
					} catch (ParseException e) {
						date = new Date();
					}
					if (rate != 0) {
						cu = convertCu(cu);
						if (!cu.isEmpty()) {
							saveRate(cu, rate, date);
						}
					}
				} catch (Exception e) {
					MagicLogger.log("bad currency record: " + line);
					MagicLogger.log(e);
				}
			}
		} finally {
			r.close();
		}
	}

	private static String convertCu(String from, String to) {
		return from + "_" + to;
	}

	private static String convertCu(String cu) {
		if (cu == null || cu.isEmpty())
			return "";
		if (cu.length() == 6) {
			return cu.substring(0, 3) + "_" + cu.substring(3);
		}
		if (cu.contains("_"))
			return cu;
		return "";
	}

	public static void setCurrency(String string) {
		currency = Currency.getInstance(string);
	}

	public static void setCurrency(Currency string) {
		currency = string;
	}

	public static Currency getCurrency() {
		return currency;
	}

	public static float convertFromInto(float price, Currency from, Currency cur) {
		if (from == cur)
			return price;
		return (float) (price * calculateRate(from.getCurrencyCode(), cur.getCurrencyCode()));
	}

	public static double getRate(Currency c1, Currency c2) {
		return calculateRate(c1.getCurrencyCode(), c2.getCurrencyCode());
	}
}
