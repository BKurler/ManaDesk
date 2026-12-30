/*
 * Contributors:
 *     Rémi Dutil (2026) - updated for ManaDesk creation and Eclipse 2.0 migration
 *     Rémi Dutil (2026) - setText() no longer downloads the card image (the
 *                         caller does that on a background thread)
 *     Rémi Dutil (2026) - proxy copies: greyed image + diagonal "Proxy" watermark
 *     Rémi Dutil (2026) - card image downloaded through WebUtils (fails fast,
 *                         via a .part file); no web = "image not available"
 *                         picture, nothing logged; external links no longer
 *                         blocked by "Work Offline".
 *     Rémi Dutil (2026) - proxy copies: "Proxy copy" badge above the image
 *                         and a dashed frame around it, replacing the greyed
 *                         image + watermark (Scryfall image guidelines).
 *     Rémi Dutil (2026) - the "Proxy" badge moved UNDER the image, same look
 *                         as the gallery view.
 *     Rémi Dutil (2026) - "Flip" on a physical copy keeps the copy (proxy
 *                         badge, finish, ...): flipOf() shows a display-only
 *                         clone on the other face instead of the bare printing.
 *     Rémi Dutil (2026) - getOracle(): a card with no rules text no longer shows "Oracle: null"
 *     Rémi Dutil (2026) - removed the unused image scaling fields (imageUpdatePending, MIN_DISPLAY_WIDTH, SCALE_THRESHOLD_PX, IMAGE_BORDER)
 *     Rémi Dutil (2026) - removed the unused DEBUG flag
 *     Rémi Dutil (2026) - removed commented-out code
 *     Rémi Dutil (2026) - the name is bold; only the shown face's part of it
 */

package com.reflexit.magiccards.ui.views.card;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.viewers.IPostSelectionProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.browser.LocationAdapter;
import org.eclipse.swt.browser.LocationEvent;
import org.eclipse.swt.custom.StackLayout;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Text;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.core.MagicLogger;
import com.reflexit.magiccards.core.model.CardFaces;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardField;
import com.reflexit.magiccards.core.model.storage.ICardStore;
import com.reflexit.magiccards.core.sync.CardCache;
import com.reflexit.magiccards.core.sync.GatherHelper;
import com.reflexit.magiccards.core.sync.ScryfallRulings;
import com.reflexit.magiccards.core.sync.WebUtils;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.utils.ImageCreator;
import com.reflexit.magiccards.ui.utils.StoredSelectionProvider;
import com.reflexit.magiccards.ui.utils.SymbolRenderer;
import com.reflexit.magiccards.ui.views.columns.PowerColumn;

class CardDescComposite extends Composite {
	/** Trace flag: context menus blocked on the card view. */
	static boolean TRACE_MENU = false;

	private final CardDescView cardDescView;
	private Browser textBrowser;
	private Text textBackup;
	private Composite details;
	private IMagicCard card;
	private PowerColumn powerProvider;
	private PowerColumn toughProvider;
	int width = 265, hight = 370;
	private StoredSelectionProvider selectionProvider = new StoredSelectionProvider();

	public CardDescComposite(CardDescView cardDescView1, Composite parent, int style) {
		super(parent, style | SWT.INHERIT_DEFAULT);
		// UI
		this.cardDescView = cardDescView1;
		Composite panel = this;
		panel.setLayout(new GridLayout());

		this.powerProvider = new PowerColumn(MagicCardField.POWER, null, null);
		this.toughProvider = new PowerColumn(MagicCardField.TOUGHNESS, null, null);
		details = new Composite(panel, SWT.INHERIT_DEFAULT);
		GridDataFactory.fillDefaults()//
				.align(SWT.FILL, SWT.FILL)//
				.grab(true, true)//
				.applyTo(details);
		details.setLayout(new StackLayout());
		this.textBackup = new Text(details, SWT.WRAP | SWT.INHERIT_DEFAULT);
		try {
			this.textBrowser = new Browser(details, SWT.WRAP | SWT.INHERIT_FORCE);
			textBrowser.addLocationListener(new LocationAdapter() {
				@Override
				public void changing(LocationEvent event) {
					String location = event.location;
					if (CardDescView.DEBUG)
						CardDescView.trace("browser changing to '" + location + "' top=" + event.top + ", shown", card);
					if (location.equals("about:blank"))
						return;
					try {
						if (ScryfallRulings.isRulingsUrl(location)) {
							// Show a formatted rulings page in the dedicated
							// Rulings view instead of dumping raw JSON to an
							// external browser.
							event.doit = false;
							RulingsView.show(location, card == null ? null : card.getName());
							return;
						}
						if (location.contains("https:")) {
							// Linux: open links natively. java.awt.Desktop starts AWT's own GTK
							// integration inside SWT's GTK process (Gdk-CRITICAL
							// gdk_threads_set_lock_functions, and a known cause of hangs).
							if ("gtk".equals(org.eclipse.swt.SWT.getPlatform())) {
								org.eclipse.swt.program.Program.launch(location);
							} else if (Desktop.isDesktopSupported()
									&& Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
								URI url = new URI(location);
								Desktop.getDesktop().browse(url);
							}

							// Nothing else to do
							event.doit = false;
						} else {

							String cardId = GatherHelper.extractCardIdFromURL(new URL(location));
							if (cardId != null) {
								event.doit = false;
								ICardStore<IMagicCard> magicDBStore = DataManager.getCardHandler().getMagicDBStore();
								IMagicCard card2 = magicDBStore.getCard(cardId);
								CardDescView.trace("flip link id=" + cardId + " -> other face", card2);
								if (card2 != null) {
									cardDescView.showFlipped(flipOf(card, card2));
								}
							}
						}
					} catch (MalformedURLException e) {
						MagicLogger.log(e);
					} catch (IOException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					} catch (URISyntaxException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				}
			});
			swapVisibility(textBrowser, textBackup);

		} catch (Throwable e) {
			textBrowser = null;
			MagicUIActivator.log(e);
			swapVisibility(textBackup, textBrowser);
		}
	}

	private boolean logOnce = false;

	public void setCard(IMagicCard card) {
		this.card = card;
		if (card == IMagicCard.DEFAULT || card == null) {
			selectionProvider.setSelection(new StructuredSelection());
		} else {
			selectionProvider.setSelection(new StructuredSelection(card));
		}
	}

	private Menu forcedMenu;

	@Override
	public void setMenu(Menu menu) {
		// If this is the menu we installed, accept it
		if (forcedMenu == null || menu == forcedMenu) {
			forcedMenu = menu;
			super.setMenu(menu);

			if (textBrowser != null && !textBrowser.isDisposed()) {
				textBrowser.setMenu(menu);
			}
			if (textBackup != null && !textBackup.isDisposed()) {
				textBackup.setMenu(menu);
			}
		} else {
			// Eclipse is trying to override our menu → block it
			if (TRACE_MENU)
				MagicLogger.log("[CardInfo] blocked external menu: " + menu);
		}
	}

	private void downloadCardImage(IMagicCard card, String path) throws IOException {
		URL url = CardCache.createRemoteImageURL(card);
		if (url == null) {
			return;
		}

		// through WebUtils: fails fast (no hang) when the web is not accessible
		// via a .part file, so a connection lost mid-way never leaves a truncated image
		java.nio.file.Path target = Paths.get(path);
		java.nio.file.Path part = Paths.get(path + ".part");
		try (InputStream in = WebUtils.openUrl(url, 1)) {
			Files.copy(in, part, StandardCopyOption.REPLACE_EXISTING);
			Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(part);
		}
	}

	/**
	 * Download the card image to the local cache if it is not there yet. This does
	 * blocking network I/O - call it from a background thread, never the UI thread.
	 */
	void ensureCardImageCached(IMagicCard card) {
		try {
			String path = ImageCreator.getInstance().createCardPath(card, false, false);
			if (path == null || path.isEmpty()) {
				MagicUIActivator.log("Image path is null for card: " + card);
				return;
			}

			File file = new File(path);
			if (file.exists()) {
				return;
			}

			// --- THIS is the missing piece ---
			downloadCardImage(card, path);

		} catch (Exception e) {
			if (WebUtils.isWebUnavailable(e))
				return; // no web: the "image not available" picture is shown instead
			MagicUIActivator.log("Failed to cache card image for " + card, e);
		}
	}

	public void setText(IMagicCard card) {
		if (card == IMagicCard.DEFAULT) {
			return;
		}
		this.card = card; // keep current, e.g. for the rulings "back" link

		// Note: the image is cached on disk by CardDescView.LoadCardJob (a
		// background thread) before this runs. Do NOT download it here - setText()
		// is called on the UI thread.

		try {
			if (textBrowser != null) {
				String links = getLinks(card);
				String data = getCardDataHtml(card, links);
				String text = getText(card);

				String oracle = getOracle(card, text);
				String rulings = getCardRulingsHtml(card);

				String raw = data + oracle + text + rulings;
				String html = SymbolRenderer.wrapHtml(raw, textBrowser);
				this.textBrowser.setText(html);

				swapVisibility(textBrowser, textBackup);
				return;
			}
		} catch (Exception e) {
			if (logOnce == false) {
				MagicUIActivator.log(e);
				logOnce = true;
			}
		}

		String data = getCardDataText(card);
		String text = getText(card);
		text = text.replaceAll("<br>", "\n");
		this.textBackup.setText(data + text);
		swapVisibility(textBackup, textBrowser);
	}

	protected String getText(IMagicCard card) {
		String text = card.getText();
		if (text == null || text.length() == 0)
			text = card.getOracleText();
		if (text == null || text.length() == 0)
			text = "";
		return text;
	}

	protected String getOracle(IMagicCard card, String text) {
		String oracle = card.getOracleText();
		if (oracle == null || oracle.isEmpty())
			return ""; // a card with no rules text (Crimson Kobolds...) showed "Oracle: null"
		if (text != null && text.length() != 0 && !text.equals(oracle)) {
			oracle = "Oracle:<br>" + oracle + "<br><br>";
		} else {
			oracle = "";
		}
		return oracle;
	}

	/**
	 * The other face to show for {@code shown}. A physical copy keeps being that
	 * copy (proxy, finish, count, ...): a display-only clone pointing at the
	 * other face's printing - never added to any store.
	 */
	static IMagicCard flipOf(IMagicCard shown, IMagicCard otherFace) {
		if (shown instanceof com.reflexit.magiccards.core.model.MagicCardPhysical
				&& otherFace instanceof com.reflexit.magiccards.core.model.MagicCard) {
			com.reflexit.magiccards.core.model.MagicCardPhysical copy = (com.reflexit.magiccards.core.model.MagicCardPhysical) ((com.reflexit.magiccards.core.model.MagicCardPhysical) shown)
					.cloneCard();
			if (copy != null) {
				copy.setMagicCard((com.reflexit.magiccards.core.model.MagicCard) otherFace);
				return copy;
			}
		}
		return otherFace;
	}

	protected String getLinks(IMagicCard card) {
		String links = "";
		String flipId = card.getFlipId();
		if (flipId != null) {
			if (flipId.equals(card.getCardId())) {
				MagicLogger.log("Same flip id for " + card.getCardId());
				flipId = "-" + flipId;
			}
			links = "<a href=\"" + GatherHelper.createImageDetailURL(flipId) + "\">Flip</a><br><br>";
		}
		return links;
	}

	private void swapVisibility(Control con1, Control con2) {
		((StackLayout) details.getLayout()).topControl = con1;
		details.layout(true, true);
		redraw();
	}

	private String getCardDataText(IMagicCard card) {
		String pt = "";
		if (card.getToughness() != null && card.getToughness().length() > 0) {
			pt = powerProvider.getText(card) + "/" + toughProvider.getText(card);
		}
		String data = card.getName() + "\n" + getType(card);
		if (pt.length() > 0) {
			data += "\n" + pt;
		} else {
			data += "\n";
		}
		String num = getCollectorNumber(card);

		String abbr = card.getEdition().getIconAbbreviation();
		data += "\n{SETICON:" + abbr + "-" + getRarity(card) + "} [" + abbr + "] " + card.getSet() + " ("
				+ getRarity(card) + ") " + num + "\n";

		return data;
	}

	public String getRarity(IMagicCard card) {
		return card.getRarity() == null ? "Unknown Rarity" : card.getRarity();
	}

	public String getType(IMagicCard card) {
		return card.getType() == null ? "Unknown Type" : card.getType();
	}

	private String getCardDataHtml(IMagicCard card, String links) {
		StringBuilder sb = new StringBuilder();

		// 1. Card image (local cache or remote URL, else "image not available")
		try {
			URL imgUrl = CardCache.getImageURL(card);
			String src = imgUrl != null ? imgUrl.toExternalForm() : ImageCreator.getInstance().getCardNotFoundImageURL();
			if (!src.isEmpty()) {
				boolean proxy = card instanceof com.reflexit.magiccards.core.model.MagicCardPhysical
						&& ((com.reflexit.magiccards.core.model.MagicCardPhysical) card).isProxy();
				// a proxy copy: dashed frame around the image + "Proxy" badge UNDER
				// it, as in the gallery - the image itself is never altered or
				// covered (Scryfall guidelines)
				sb.append("<div class=\"cardimagebox\">");
				sb.append("<img src=\"").append(src).append("\" class=\"cardimage").append(proxy ? " proxyimage" : "")
						.append("\"").append(ImageCreator.getInstance().getCardNotFoundOnError()).append("/>");
				if (proxy)
					sb.append("<div class=\"badges\"><span class=\"badge proxy-badge\">Proxy</span></div>");
				sb.append("</div>");
			}
		} catch (Exception e) {
			// ignore, no image available
		}

		// 2. Existing text formatting, wrapped in a block
		String text = boldName(card, getCardDataText(card));
		text = text.replaceAll("\n", "<br/>\n");

		sb.append("<div class='cardtext'>");
		sb.append(links);
		sb.append(text);
		sb.append("</div>");

		sb.append("<p/>");

		return sb.toString();
	}

	/** The card data with its name in bold: for a card of several faces, only the shown one's part. */
	private static String boldName(IMagicCard card, String data) {
		if (card.getName() == null)
			return data;
		int[] part = CardFaces.shownNamePart(card);
		return data.substring(0, part[0]) + "<b>" + data.substring(part[0], part[1]) + "</b>" + data.substring(part[1]);
	}

	public String getCollectorNumber(IMagicCard card) {
		String num = (String) card.get(MagicCardField.COLLNUM);
		if (num != null)
			num = "[" + num + "]";
		return num;
	}

	private String getCardRulingsHtml(IMagicCard card) {
		String srulings = card.getRulings();
		if (srulings == null || srulings.length() == 0) {
			return "";
		}
		String data = "<p>Rulings:<ul>";
		String rulings[] = srulings.split("\\n");
		for (String ruling : rulings) {
			data += "<li>" + ruling + "</li>";
		}
		data += "</ul><p/>";
		return data;
	}

	@Override
	public void dispose() {
		super.dispose();
	}

	public IMagicCard getCard() {
		return this.card;
	}

	public IPostSelectionProvider getSelectionProvider() {
		return selectionProvider;
	}
}