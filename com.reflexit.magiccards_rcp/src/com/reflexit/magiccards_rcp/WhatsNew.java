/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *     Rémi Dutil (2026) - "What's New": the list of features added since 0.9.7,
 *                         grouped by topic. Help > What's New... shows it all,
 *                         any time. After an upgrade that brings new entries
 *                         (FEATURES_VERSION bumped), the first start adds the
 *                         new views (Proxier, Buyer) to the restored layout and
 *                         pops up the unseen entries once. A clean install
 *                         never pops it up.
 *     Rémi Dutil (2026) - major vs minor: each release lists its "Highlights"
 *                         (bold, more room) before "Also new" (by topic).
 *     Rémi Dutil (2026) - new views are placed by ViewZones (in their zone)
 *     Rémi Dutil (2026) - entries for collection types, ownership following
 *                         the list, and the "Main" collection
 *     Rémi Dutil (2026) - entry for the currency choice
 *     Rémi Dutil (2026) - "Materialize a boxed deck" entry
 *     Rémi Dutil (2026) - "F1 help in more places" entry
 *     Rémi Dutil (2026) - "Set lists" entry (alphabetical / release date)
 *     Rémi Dutil (2026) - "Report a bug or request a feature" entry (+ by email,
 *                         webmail, log file)
 *     Rémi Dutil (2026) - Export entry: printable sheets, append, page count
 *     Rémi Dutil (2026) - "Symbols and keywords stay current" entry
 *     Rémi Dutil (2026) - "More card facts" entry
 *     Rémi Dutil (2026) - "ManaBox" entry (import / export)
 *     Rémi Dutil (2026) - "Deckbox" entry (import / export)
 *     Rémi Dutil (2026) - "Cockatrice" entry (import / export)
 *     Rémi Dutil (2026) - "Moxfield" entry (import / export)
 *     Rémi Dutil (2026) - "Deckstats" entry (import / export)
 *     Rémi Dutil (2026) - "TappedOut" entry (import / export)
 *     Rémi Dutil (2026) - "Archidekt" entry (import / export)
 *     Rémi Dutil (2026) - "Import preview" entry
 *     Rémi Dutil (2026) - "New help" and "Deck statistics" entries, Export entry
 *                         mentions the printable preview
 *     Rémi Dutil (2026) - "Extra list" and "Collector" entries; Proxies, Filters
 *                         and sorting, Printings and Instances entries updated
 *     Rémi Dutil (2026) - Export entry: the Export tab follows the Cards tab's
 *                         sort and filter
 *     Rémi Dutil (2026) - FEATURES_VERSION 3: "Newest cards first" and "Tabs stay where you put them" entries
 *     Rémi Dutil (2026) - FEATURES_VERSION 3: sorts remembered, Collector by set, export order and Gallery entries
 *     Rémi Dutil (2026) - 0.9.9 (FEATURES_VERSION 2): "Proxy sort" fix entry; the upgrade
 *                         popup shows the release headings when it spans several releases
 *     Rémi Dutil (2026) - the import/export and For Trade entries added after 0.9.8 shipped moved
 *                         from the 0.9.8 heading (since 1) to 0.9.9 (since 2)
 *     Rémi Dutil (2026) - Filters and sorting (several levels, each deck and
 *                         collection keeps its own), Collector (faster), new
 *                         Gallery and Linux entries
 *     Rémi Dutil (2026) - "Digital cards" entry
 *     Rémi Dutil (2026) - "Sets coming soon" entry
 *     Rémi Dutil (2026) - "Java included" entry (bundled runtime, Apple Silicon build)
 *     Rémi Dutil (2026) - FEATURES_VERSION 3: "Columns of each view" entry (no card face columns in Collector / Instances, Finish, Sort By)
 *     Rémi Dutil (2026) - FEATURES_VERSION 3: "Update says up to date only when it is" entry
 *     Rémi Dutil (2026) - FEATURES_VERSION 3: "New keyboard shortcuts", "Insert adds a copy", "Add from the Collector" and "Faster adding" entries
 *     Rémi Dutil (2026) - FEATURES_VERSION 3: "Software updates at startup" entry
 *     Rémi Dutil (2026) - FEATURES_VERSION 3: "Rulings follow the selection" entry
 *     Rémi Dutil (2026) - FEATURES_VERSION 3: "Save the table position" entry
 *     Rémi Dutil (2026) - FEATURES_VERSION 3: "Draw: choose the game, stack, new buttons" entry
 *     Rémi Dutil (2026) - FEATURES_VERSION 3: "Draw on a table" entry, counters on cards in play, tokens, emblems and markers
 *     Rémi Dutil (2026) - F1 opens the help of this window
 *     Rémi Dutil (2026) - "Sanctioned play readiness", "Copy limit" and "Deck colors" entries
 *     Rémi Dutil (2026) - What's New entries: Printings spelling, Buyer tree, solo End Turn, export columns
 *     Rémi Dutil (2026) - What's New entry: export the columns you see
 *     Rémi Dutil (2026) - What's New entries: deck statistics stay up to date, New Deck wizard
 *     Rémi Dutil (2026) - What's New entry: a token added to an extra list replaces its count-0 entry
 *     Rémi Dutil (2026) - What's New entry: splitting a pile can no longer freeze ManaDesk
 *     Rémi Dutil (2026) - What's New entry: an extra list is updated when it opens
 *     Rémi Dutil (2026) - What's New entry: the Deck Overview view
 *     Rémi Dutil (2026) - What's New entry: proxies of boxed decks
 *     Rémi Dutil (2026) - What's New entry: protected decks
 *     Rémi Dutil (2026) - What's New entry: boxed and owned decks in the Proxier and Buyer
 *     Rémi Dutil (2026) - FEATURES_VERSION 3: "Ask an AI app about your decks" entry
 *     Rémi Dutil (2026) - What's New entry: the Collector counts two-faced cards once
 *     Rémi Dutil (2026) - What's New entry: the Collector leaves out cards with 0 copies
 *     Rémi Dutil (2026) - What's New entry: price totals leave out digital copies
 *     Rémi Dutil (2026) - What's New entry: multi-faced cards are listed once
 *******************************************************************************/
package com.reflexit.magiccards_rcp;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.preference.IPersistentPreferenceStore;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.views.IViewDescriptor;

import com.reflexit.magiccards.core.DataManager;
import com.reflexit.magiccards.ui.MagicUIActivator;
import com.reflexit.magiccards.ui.utils.WaitUtils;
import com.reflexit.magiccards.ui.utils.HelpContexts;

/**
 * The "What's New" list. Each {@link Feature} carries the
 * {@link #FEATURES_VERSION} it arrived with; the last version the user has seen
 * is kept in the preferences.
 * <p>
 * To announce new features in a release: add them to {@link #FEATURES} with
 * {@code since = FEATURES_VERSION + 1}, bump {@link #FEATURES_VERSION} and add
 * the release's heading to {@link #RELEASES}.
 */
final class WhatsNew {
	/** Bump whenever {@link #FEATURES} gets new entries. */
	static final int FEATURES_VERSION = 3;
	/** The heading of each features version, index = version - 1. */
	private static final String[] RELEASES = { "New in ManaDesk 0.9.8 (since 0.9.7)", "New in ManaDesk 0.9.9",
			"New in ManaDesk 0.9.10" };
	private static final String SEEN_KEY = "whatsNew.seenVersion";

	private static final String PROXIER_VIEW = "com.reflexit.magiccards.ui.views.proxier.ProxierView";
	private static final String BUYER_VIEW = "com.manadesk.monetization.BuyerView";
	private static final String DECK_OVERVIEW_VIEW = "com.reflexit.magiccards.ui.views.overview.DeckOverviewView";

	private static final boolean MAJOR = true;
	private static final boolean MINOR = false;

	private static final String TABS = "New tabs";
	private static final String CARDS = "Your cards";
	private static final String DECKS = "Decks and collections";
	private static final String IMPORT = "Import and export";
	private static final String DATABASE = "Card database and prices";
	private static final String BROWSING = "Searching and browsing";
	private static final String GENERAL = "General";

	/** One feature: a short title and one or two lines of text. */
	private static final class Feature {
		final int since;
		/** A major addition (listed under "Highlights") or a smaller improvement ("Also new"). */
		final boolean major;
		final String group;
		final String title;
		final String text;
		/** A new view, added to the layout on upgrade (shown with its icon); else {@code null}. */
		final String viewId;

		Feature(int since, boolean major, String group, String title, String text, String viewId) {
			this.since = since;
			this.major = major;
			this.group = group;
			this.title = title;
			this.text = text;
			this.viewId = viewId;
		}
	}

	private static final Feature[] FEATURES = {
			// --- since 0.9.7
			new Feature(1, MAJOR, TABS, "Proxier", "Check several decks at once: what you own, what boxed decks already"
					+ " use, and which proxies to print.", PROXIER_VIEW),
			new Feature(1, MAJOR, TABS, "Buyer", "What your decks still need, with prices, ready to paste into TCGplayer,"
					+ " Cardmarket and other stores.", BUYER_VIEW),
			new Feature(1, MAJOR, TABS, "Accessories", "In every deck and collection: the tokens, emblems, counters,"
					+ " markers and dice your cards need.", null),
			new Feature(1, MAJOR, CARDS, "Finish", "Non-foil, foil and etched copies are tracked separately, each with its"
					+ " own price.", null),
			new Feature(1, MINOR, CARDS, "Condition", "Grade your copies, from Near Mint to Damaged.", null),
			new Feature(1, MINOR, CARDS, "Proxies", "Mark copies as proxies, shown with a red Proxy badge - collection"
					+ " value, completion and owned counts leave them out (unless you turn on Count Proxies in the"
					+ " Collector), a deck's info shows how many it has and what replacing them would cost, and the"
					+ " Legality tab warns when a legal deck uses proxies.", null),
			new Feature(1, MINOR, CARDS, "Quick edits", "Change the set or collector number right in the list, and"
					+ " \"Split & move to\" moves part of a pile to another deck or collection.", null),
			new Feature(1, MINOR, CARDS, "Unsorted boxes", "Card positions in unsorted collections: find a card without"
					+ " sorting the box first.", null),
			new Feature(1, MINOR, CARDS, "Safer deleting", "Deleting cards asks for a confirmation first.", null),
			new Feature(1, MINOR, DECKS, "Owned decks", "Decks stay virtual by default. Uncheck Virtual when you create"
					+ " a deck to make an owned deck, for cards you really own: it starts empty (no import) and you move"
					+ " owned cards into it from your Standard or For Trade collections. Adding from the database, copying,"
					+ " pasting, importing, changing a count and deleting cards are refused in it - cards only leave by"
					+ " being moved out - so the number of cards you own never changes by mistake. Its sideboard and extra"
					+ " list are owned too, and the Proxier and the Buyer leave it out and count its cards as in use."
					+ " The choice can be changed in Edit Properties, but only while the deck is empty.", null),
			new Feature(1, MINOR, CARDS, "More card facts", "A new Traits column (Reserved List, Game Changer,"
					+ " Reprint, and how a printing looks: Showcase, Borderless, Full Art, an old frame, a stamp, Oversized,"
					+ " a watermark, Prerelease, Playtest, Surge Foil...; the card text lists them too), an EDHREC Rank column to sort by popularity, a Produced Mana column (also a \"Produced\""
					+ " choice next to Identity and Extended Identity in the Colors filter) and, in the card text under"
					+ " the finishes, those traits plus the mana the card produces; search the traits"
					+ " with brackets ([reserved], [showcase], [full art]...; type \"[\" in the Text field for suggestions, which no longer pop up while you type plain words). The Extended Color Identity is now"
					+ " Scryfall's identity plus the colors a card can fetch (fetch lands, Farseek...) or shows in its"
					+ " reminder text (Extort...), no longer a guess from the text. A deck's Info tab lists its Game Changers and its mana sources. The Printings view"
					+ " now finds a card's printings by Scryfall's own id, not by its name. A card's Color is now"
					+ " Scryfall's own (a color indicator counts, a devoid card or a land is colorless), and your decks"
					+ " and collections follow cards Scryfall merged into others. Update the card database once to"
					+ " fill it all in.", null),
			new Feature(1, MINOR, CARDS, "Color identity", "Now taken straight from Scryfall, so it is always"
					+ " right (it used to be guessed from the card text, which got some cards wrong), and groups"
					+ " show all their colors. New: an Extended Color Identity column and filter that also catch"
					+ " cards that only touch a color, like a fetch land that finds a Forest.", null),
			new Feature(1, MAJOR, DECKS, "Decks and collections apart", "Each with its own New Deck / New Collection"
					+ " wizard; add a deck's sideboard and extra lists from its properties.", null),
			new Feature(1, MAJOR, DECKS, "Collection types", "Each collection is Standard, For Trade or Wishlist/To"
					+ " Print. Wishlist/To Print holds the cards to buy or the proxies to print; moving one to a"
					+ " Standard collection marks it as owned.", null),
			new Feature(1, MAJOR, DECKS, "Formats and legality", "Pick a deck's format: legality now covers every"
					+ " format (Brawl, Oathbreaker, Pauper Commander, Old School...), and commander decks are"
					+ " checked against the commander's color identity. The Legality tab shows its verdict in"
					+ " green (legal), yellow (legal, with proxies) or red (not legal).", null),
			new Feature(1, MINOR, DECKS, "Status at a glance", "Small colored markers on deck tabs, in the"
					+ " navigator and in the dialogs: virtual (blue), read-only (red), unsorted (green) and boxed"
					+ " (black). Moving or copying cards where they can't go is blocked.", null),
			new Feature(1, MINOR, DECKS, "Boxed decks", "Mark a built deck as boxed: its cards count as in use,"
					+ " so the Proxier and Buyer don't count on them for other decks. ManaDesk asks you to confirm,"
					+ " because boxed means every card of the deck is really in the box.", null),
			new Feature(1, MINOR, CARDS, "Columns stay in place", "A deck, a collection or My Cards now shows the same"
					+ " columns in every View As (table, tree, split tree): the split tree used the card database's"
					+ " columns, without Count, Ownership or Condition, and reshuffled the ones you chose. Count stays"
					+ " first, except in a tree, whose first column is always Name (Restore Defaults once on the"
					+ " column page if yours were already shuffled).", null),
			new Feature(1, MINOR, DECKS, "Ownership follows the list", "A card is owned in a Standard or For Trade"
					+ " collection and virtual in a deck or a Wishlist/To Print collection - no need to set it card"
					+ " by card. Imports follow the destination too, and virtual cards imported into a collection"
					+ " are marked as proxies.", null),
			new Feature(1, MINOR, DECKS, "Deck statistics", "The average mana cost counts the main deck only,"
					+ " like the Mana and Types tabs; cleaner percentages; and the Export tab shows text formats"
					+ " line by line.", null),
			new Feature(1, MINOR, DECKS, "Extra list", "A deck's extra list is created with the tokens, emblems and"
					+ " markers the deck needs, at count 0. After you change the deck, Refresh (F5) in the extra list"
					+ " adds what is now needed and removes what is not - the counts you set are kept.", null),
			new Feature(1, MINOR, DECKS, "Main collection", "Renamed \"Main\"; it is always there, sorted and"
					+ " writable.", null),
			new Feature(1, MAJOR, IMPORT, "Import from a website", "Moxfield, Archidekt, TappedOut, MTGGoldfish, TCGplayer"
					+ " and more - or any card list from the clipboard or a file, with a preview to fix unknown"
					+ " cards.", null),
			new Feature(1, MAJOR, IMPORT, "ManaBox", "Already using the ManaBox app? Import its CSV exports into a"
					+ " collection: each card keeps its exact printing, finish, condition,"
					+ " purchase price, proxy and misprint / altered / signed marks, and its language when"
					+ " ManaDesk knows that printing. Decks and collections can also be exported for ManaBox.",
					null),
			new Feature(1, MINOR, IMPORT, "Export", "Several decks at once, in one file or one per deck, a printable"
					+ " sideboard list, and export formats you can edit with a live preview. Proxies and"
					+ " sideboard lists print at 100%, 9 per page, on the same sheets; \"Append to the existing"
					+ " file\" fills a sheet you already exported (or a CSV with the same columns), and the"
					+ " preview counts the pages. A deck's or collection's Export tab now follows the Cards"
					+ " tab's sort (several columns) and filter, so you save the list as you see it; saving over a"
					+ " file offers Overwrite or Append.", null),
			new Feature(1, MAJOR, DATABASE, "Card database from Scryfall", "Downloaded on first start (or imported from a"
					+ " file when offline), a full update in under a minute, and a backup before each update.",
					null),
			new Feature(1, MINOR, DATABASE, "Symbols and keywords stay current", "Updating the card database also"
					+ " refreshes the mana symbols, keyword abilities, ability words and card types from Scryfall, so"
					+ " new ones appear without a new ManaDesk release. The Abilities tab and the [ability] search now use"
					+ " the abilities Scryfall lists for each card - keyword abilities, ability words and keyword"
					+ " actions (Scry, Surveil...) - so a card that only mentions the word no longer counts. Update"
					+ " the card database once to fill them in.", null),
			new Feature(1, MAJOR, DATABASE, "Prices", "From TCGplayer (US$) or Cardmarket (€), non-foil and foil; the"
					+ " card info links to both stores.", null),
			new Feature(1, MINOR, BROWSING, "Filters and sorting", "A filter dialog with tabs and ranges, quick filters in"
					+ " My Cards, sort by several columns, and column sizes are remembered. Restore Defaults on a"
					+ " view's preference page also resets its grouping and sorting. Each deck and collection"
					+ " remembers its own View As, grouping, sort and filter, even after a restart; columns stay"
					+ " the same for all decks, and for all collections.", null),
			new Feature(1, MINOR, BROWSING, "Collector", "Opens much faster, grouped by set by default, sets in"
					+ " alphabetical order; Count Proxies and Count Finishes Separately are also on its preference"
					+ " page.", null),
			new Feature(1, MINOR, BROWSING, "Gallery", "Scrolls on to the end of long lists without getting stuck,"
					+ " and keeps the selected card in view.", null),
			new Feature(1, MINOR, BROWSING, "Printings and Instances", "Sortable, with their own choice of columns;"
					+ " Instances shows Name, Count, Set, Num and Location first.", null),
			new Feature(1, MINOR, BROWSING, "Rulings", "Shown formatted, in their own view.", null),
			new Feature(1, MINOR, BROWSING, "Find", "Next / previous, and * as a wildcard in Find and in the name"
					+ " filter.", null),
			new Feature(1, MAJOR, DECKS, "Digital cards", "Turn on Enable digital cards in the ManaDesk"
					+ " preferences to bring in the MTGO and Arena cards and sets (then restart, and update the card"
					+ " database once). A deck or collection can be Digital: it only takes cards that exist on MTGO or"
					+ " Arena, and nothing moves between a digital and a paper list. The Card Kind filter (Paper / Digital)"
					+ " shows one kind or both; Collector has a D button to collect the"
					+ " digital cards instead.", null),
			new Feature(1, MINOR, BROWSING, "Sets coming soon", "The sets that are not released yet appear as soon as Scryfall has their cards,"
					+ " shown as \"Star Trek (coming soon)\" in the set lists, the Set column and the set filter. Their cards can be"
					+ " browsed, wished and added to your lists; the label disappears at the release date. Update the card"
					+ " database to get them.", null),
			new Feature(1, MINOR, BROWSING, "Set lists", "Lists of sets are alphabetical, or by release date"
					+ " (oldest first) if you prefer - see the ManaDesk preferences.", null),
			new Feature(1, MAJOR, GENERAL, "New help", "Rewritten from scratch, with screenshots: getting started,"
					+ " collections and decks, wishlists, proxies and buying, import and export, backups and cloud"
					+ " sync. Press F1 in a view to open its page.", null),
			new Feature(1, MINOR, GENERAL, "Faster startup", "The splash screen shows the real progress, and the"
					+ " window opens ready to use.", null),
			new Feature(1, MINOR, GENERAL, "Linux", "The Linux version starts right from its archive, with a more"
					+ " compact look, and its toolbars draw correctly under Wayland.", null),
			new Feature(1, MINOR, GENERAL, "No more Work Offline", "Without internet, ManaDesk keeps working and"
					+ " quietly skips what needs the web.", null),
			new Feature(1, MINOR, GENERAL, "Report a bug or request a feature", "From the Help menu: describe it,"
					+ " and ManaDesk opens the report on GitHub, ready to submit - or, without a GitHub account, as"
					+ " an email to the developer, in your mail app or in Gmail / Outlook.com. For a bug, ManaDesk"
					+ " prepares its log as a file to attach.", null),
			// --- since 0.9.8 (announced as "New in ManaDesk 0.9.9")
			new Feature(2, MAJOR, DECKS, "For Trade", "A pile is for trade when it has the fortrade Special tag; the"
					+ " For Trade column is now read-only and only shows it. A For Trade collection gives the tag to every card"
					+ " that comes in, or is already in it when opened, and keeps it (it cannot be removed), and refuses proxies, which"
					+ " can't be traded. Importing into one warns, in red, that every card gets the tag - and that a Deckbox Inventory's Tradelist Count is ignored.", null),
			new Feature(2, MAJOR, IMPORT, "Deckbox", "Already using Deckbox? Import its Inventory and Wishlist CSV files into a"
					+ " collection: count, cards for trade, condition (a \"Proxy\" becomes a proxy copy), foil, price and the"
					+ " signed / proof / altered / misprint marks come across. Decks and collections can also be exported as a Deckbox Inventory or"
					+ " Wishlist CSV, with the columns Deckbox needs (including the Scryfall ID, Tags and Proxy condition).", null),
			new Feature(2, MAJOR, IMPORT, "Cockatrice", "Already playing on Cockatrice? Import its .cod deck files (the main"
					+ " zone becomes the deck, the side zone its sideboard), and export a deck as a Cockatrice deck."
					+ " Cockatrice only knows card names, so ManaDesk picks the printing.", null),
			new Feature(2, MAJOR, IMPORT, "Moxfield", "Already using Moxfield? Import the deck text of \"Copy for Moxfield\""
					+ " (each card keeps its printing and foil, the sideboard goes to the sideboard) and your collection CSV, and export a"
					+ " deck or a collection for Moxfield's own import.", null),
			new Feature(2, MAJOR, IMPORT, "Deckstats", "Already using Deckstats? Import its deck text (each card keeps its printing,"
					+ " the sideboard section becomes the sideboard) and your collection CSV, and export a deck or a collection for"
					+ " Deckstats' own import.", null),
			new Feature(2, MAJOR, IMPORT, "TappedOut", "Already using TappedOut? Import its deck CSV (the sideboard goes to the"
					+ " sideboard) and export a deck for TappedOut's own import.", null),
      new Feature(2, MAJOR, IMPORT, "Archidekt", "Already using Archidekt? Import its deck text (each card keeps its printing,"
					+ " the Sideboard category becomes the sideboard) and your collection CSV, and export a deck or a collection"
					+ " for Archidekt's own import.", null),    
			new Feature(2, MINOR, IMPORT, "Import preview", "Sorting by Language puts the cards imported as English although"
					+ " the file gave another language together, and sorting by Error works. A card with no set no longer shows"
					+ " a made-up set. \"Auto complete using first match\" also fixes the \"Mismatched info\" rows from the"
					+ " file's name and set. A set code (any case) is used before the set name when the file has no Scryfall id. A card imported"
					+ " in English although the file gave another language keeps that language in its Special tags, as lang=French. A condition the file gives that ManaDesk does not know is"
					+ " left empty, on a yellow background, with a warning.",
					null),
			new Feature(2, MAJOR, GENERAL, "Java included", "ManaDesk now brings its own Java, so there is nothing else to install"
					+ " on Windows, Linux or macOS, and there is a native download for Macs with an Apple chip.", null),
			new Feature(2, MINOR, CARDS, "Proxy sort", "Sorting by the Proxy column now lists the genuine copies"
					+ " first, then the proxies.", null),
			// --- since 0.9.9 (announced as "New in ManaDesk 0.9.10")
			new Feature(3, MAJOR, GENERAL, "Ask an AI app about your decks", "Turn on AI Assistant (MCP) in the"
					+ " preferences, and an AI app on this computer can search your cards, read your decks and answer questions about"
					+ " them. It can also create new virtual decks and wishlists, in your folders and with a note of why, but"
					+ " never changes what you have, and it reads this help to understand ManaDesk. Tried with the Claude app, the ChatGPT"
					+ " desktop app and GitHub Copilot in"
					+ " Visual Studio Code.", null),
			new Feature(3, MINOR, TABS, "Multi-faced cards are listed once", "A double-faced, adventure or split card is"
					+ " one card everywhere: searches and filters look at all its faces, Flip in Card Info turns through them"
					+ " (the name of the face shown is in bold),"
					+ " and copies listed on another face move to the first. Update the card database to get every face.",
					null),
			new Feature(3, MINOR, TABS, "Collector leaves out cards you have 0 of", "A card listed with 0 copies no"
					+ " longer counts in Own Unique or in the completion of its set.", null),
			new Feature(3, MINOR, TABS, "Price totals leave out digital copies", "In grouped lists, the price total no"
					+ " longer adds a paper price for the cards of your digital decks and collections.", null),
			new Feature(3, MINOR, TABS, "Buyer and Proxier count new decks", "Checking a deck created after the view was"
					+ " opened now shows what it needs, without pressing Refresh first.", null),
			new Feature(3, MAJOR, TABS, "My Decks", "All your decks side by side: legality, readiness, the proxies"
					+ " you can replace with cards you own and what the rest costs to buy, and each deck's value. Choose"
					+ " the columns in the View: My Decks preferences.", DECK_OVERVIEW_VIEW),
			new Feature(3, MAJOR, DECKS, "Protect a deck's cards", "Tick Read Only on a boxed or owned deck and its"
					+ " cards cannot be taken by another deck: they do not count to replace its proxies, Materialize cannot"
					+ " choose them, and they cannot be moved from a collection into a"
					+ " deck, deleted or marked as a proxy. My Decks counts them In r-o decks.", null),
			new Feature(3, MINOR, DECKS, "Boxed and owned decks in the Proxier and Buyer", "Both can be"
					+ " checked, to see what they still lack. Decks show their readiness marks, and an extra list card with"
					+ " a quantity of 0 now counts as one to print or buy. On Windows, their trees indent each level less."
					+ " Boxed counts every boxed and owned deck, checked or not, and a number above what you own is now red text with a ? that explains itself.", null),
			new Feature(3, MINOR, CARDS, "Buyer: the selected card", "Select a card in the Buyer: Card Info, Printings,"
					+ " Instances and Rulings now show it.", null),
			new Feature(3, MINOR, CARDS, "Tokens are not their cards", "A token and the card of the same name are now"
					+ " counted apart: in the Proxier and the Buyer, in the number you own, and for proxies to replace. Importing"
					+ " by name picks the card, and the Printings and Instances views, Set and CollNum keep to the card or the token.", null),
			new Feature(3, MINOR, DECKS, "Not enough copies", "A boxed or owned deck now shows ? instead of a star"
					+ " when your boxed and owned decks list more copies of one of its cards than you own. Point at the"
					+ " deck, or its Playability in My Decks, to see which card.", null),
			new Feature(3, MINOR, DECKS, "Delete and the Accessories tab", "Delete no longer acts while the"
					+ " Accessories tab is shown: that tab only lists what the deck needs.", null),
			new Feature(3, MINOR, DECKS, "Unneeded extra cards", "A deck's extra list is no longer marked ready"
					+ " while it holds a card the deck does not need.", null),
			new Feature(3, MINOR, DECKS, "Proxies of boxed decks", "In the Deck Info tab of a boxed deck, the real"
					+ " cards already in the deck no longer count as cards that can replace its own proxies. The line \"you own for real\" is now \"you own\".", null),
			new Feature(3, MINOR, DECKS, "Newest cards first", "In a deck or collection, Sort By now offers"
					+ " \"Unsorted (oldest first)\" and \"Unsorted (newest first)\": the newest cards at the top."
					+ " Each list remembers its choice. Everywhere else (Scryfall Database, My Cards, Gallery,"
					+ " Collector, Printings, Instances) Unsort is now \"Default order\": back to the list's usual order - by name, release"
					+ " date, set and number in the database; by location first in My Cards and Instances.", null),
			new Feature(3, MINOR, GENERAL, "Tabs stay where you put them", "A tab you drag to another area stays there,"
					+ " also after a restart, until you close it; opening it again puts it back in its usual area.", null),
			new Feature(3, MINOR, CARDS, "Your sorts are remembered", "The sort you choose in a list is now saved at once"
					+ " and is still there after a restart. Clicking a column header keeps the other sort levels"
					+ " instead of replacing them.", null),
			new Feature(3, MINOR, CARDS, "Collector by set", "The Collector lists each set by collector number,"
					+ " without grouping the cards of the same name.", null),
			new Feature(3, MINOR, DECKS, "Export in the order you see", "Exporting a deck or collection from its"
					+ " Export tab follows the sort of its Cards tab: the main deck, the sideboard and the extra list"
					+ " stay one after the other, each in that order.", null),
			new Feature(3, MINOR, CARDS, "Gallery", "The Gallery has its own filter and sort, no longer shared with"
					+ " the Scryfall Database, and the same right-click menu and keys (add to the active deck or"
					+ " collection). Adding a card no longer makes it flicker, and a selected card far down the list is"
					+ " shown right away after a sort or a filter, with a bar at the top to go back to the first card.",
					null),
			new Feature(3, MINOR, CARDS, "Columns of each view", "The Collector and Instances views no longer offer the"
					+ " card face columns (cost, type, texts, colors, legality), like Printings: only what differs between"
					+ " printings and copies. Finish is now shown by default in the Scryfall Database and in decks, and"
					+ " Sort By only lists the columns of the view you are in.", null),
			new Feature(3, MINOR, DATABASE, "Update says \"up to date\" only when it is", "Update Card Database no longer"
					+ " tells you the card database is up to date when Scryfall's newer card file was only downloaded"
					+ " in the background at startup: it checks that your database was built from that file, and"
					+ " offers to update when it was not. The first update after this version always rebuilds once.",
					null),
			new Feature(3, MINOR, GENERAL, "New keyboard shortcuts", "Ctrl+Shift+M moves, Ctrl+Shift+C copies,"
					+ " Ctrl+Shift+S splits and moves, Ctrl+Shift+P splits a pile and Ctrl+Shift+6 resets the filter:"
					+ " one key press, and you choose the destination in a list of your decks and collections. The"
					+ " Keys preferences page now lists only the shortcuts that do something in ManaDesk.", null),
			new Feature(3, MINOR, CARDS, "Insert adds a copy", "Insert on a card you already own (in My Cards) adds"
					+ " one more copy to the Main collection - same finish, condition and comment - instead of"
					+ " showing an error.", null),
			new Feature(3, MINOR, CARDS, "Add from the Collector", "Right-click a card in the Collector to add it to"
					+ " the Main collection, to the active deck or collection, or to any list you choose, like in the"
					+ " Scryfall Database.", null),
			new Feature(3, MINOR, GENERAL, "Faster adding", "Pressing = or Insert on a card no longer freezes ManaDesk"
					+ " for seconds with the full card database loaded: only the changed rows are updated and the"
					+ " Collector keeps its groups open.", null),
			new Feature(3, MAJOR, DECKS, "Draw on a table", "The Draw tab of a deck now shows the cards as images on a"
					+ " table: the battlefield, your hand and the piles of the library, graveyard and exile. Right-click"
					+ " a card to play it, tap it or send it to another zone; double-click plays a card of the hand or"
					+ " taps one on the battlefield. Only what applies is offered, the library has its own menu (draw,"
					+ " scry, shuffle, put a scried card back on top or bottom), hiding the library offers to shuffle it, and"
					+ " New Game asks for a confirmation."
					+ " Lands go in a row of their own on the battlefield, next to your hand."
					+ " Cards of the battlefield and of the exile can carry counters (time for suspend, +1/+1,"
					+ " loyalty...) from the right-click Counters menu; they are lost when the card changes zone."
					+ " Tokens and emblems your deck makes, and markers such as the monarch or energy, can be added from the"
					+ " right-click menu of the battlefield."
					+ " New Game lets you play alone or against another deck (open or not) to play test one against the other:"
					+ " both share their counters, tokens and markers, and New Game starts both again. The two tables can be put"
					+ " side by side or one above the other (switch any time from the Table menu, which also ends the game and puts"
					+ " the tabs back). Against another deck, the first player is chosen at random, and Mulligan reshuffles all"
					+ " the cards of one deck and draws 7 without restarting the game, only just after it started. Maximizing a table keeps the Card Info"
					+ " shown at its left. With the table selected, single keys act on the selected cards: P play, H hand, G graveyard,"
					+ " E exile, T tap or untap, L library top, B library bottom, Enter the quick move of a double-click.",
					null),
			new Feature(3, MINOR, GENERAL, "Software updates at startup", "ManaDesk can look for a new version when it"
					+ " starts and offer to install it. It is on by default; turn it off with Check for software updates"
					+ " on startup in the General preferences.", null),
			new Feature(3, MINOR, BROWSING, "Rulings follow the selection", "The Rulings view now refreshes by itself"
					+ " when you select another card, no need to click the Rulings link again.", null),
			new Feature(3, MINOR, DECKS, "Save the table position", "In the Table menu of a Draw tab, Save Table Position remembers where the window is"
					+ " (for example spread over several screens) and the size and order of the two tables, separately for Side by Side"
					+ " and for Top and Bottom. Every new game against another deck restores it and maximizes the two tables with the Card Info; Restore Table Position does it on demand, and ending the game puts the window and the other views back.", null),
			new Feature(3, MINOR, DECKS, "Draw: choose the game, stack, new buttons", "The Draw tab no longer deals a hand by itself: it first asks"
					+ " whether to play alone or against another deck (decks are listed with their format). Against another deck, the"
					+ " active player is shown in the middle of the battlefield and the End Turn button passes the turn. The Stack is"
					+ " shared: double-clicking a spell in the hand (or right-click, Stack, or the S key; not lands) pile up on the active player's table,"
					+ " coloured by who cast them, and resolve to the battlefield or the graveyard. Untap / Upkeep, Draw and End Turn"
					+ " buttons next to the library replace the Next Turn button. With two tables side by side, the status text and the toolbar line up with the"
					+ " battlefield, and the Rulings view is shown under the Card Info while a table is maximized. With two tables top and bottom, the"
					+ " battlefield is a single row of cards (lands included), sharing the height with the hand, so the cards are bigger (the stack is then a column at the right of the tables). The active player's table has a frame in the player's colour and the other one is darkened. Selecting the top card of the library does not reveal it in Card Info or Rulings, and Open Sideboard / Open Extra are greyed while a game is played. The cards of the hand get a little smaller to overlap less, and overlap by their left part, so the cost of every card shows.", null),
			new Feature(3, MINOR, DECKS, "Last destination first", "Move to, Copy to and Split & move to list the deck or collection you used last at the top of the destinations.", null),
			new Feature(3, MINOR, DATABASE, "Choose your currency", "Preferences has a new \"Show prices in\" list: keep"
					+ " the price source's currency, or convert the prices into another one with the European Central"
					+ " Bank's daily rates. Card Info shows each store's own price, TCGplayer's marked US$ once you update the card database.", null),
			new Feature(3, MAJOR, DECKS, "Materialize a boxed deck", "Edit Properties of a deck has a new Materialize"
					+ " button, for a boxed virtual deck: pick which of your copies are in the box (any printing,"
					+ " proxies marked), and they move from your collections into the deck, which becomes owned.", null),
			new Feature(3, MINOR, CARDS, "F1 help in more places", "F1 now also opens help from dialogs, wizards and"
					+ " preference pages, about the window you are in.", null),
			new Feature(3, MINOR, CARDS, "Printings count spelled right", "The line above the Printings view now says"
					+ " \"different versions\".", null),
			new Feature(3, MINOR, CARDS, "Exports follow the chosen format", "The columns of an export are those of its"
					+ " format, wherever you export from. The columns shown in your lists no longer change them, except"
					+ " with the Columns CSV formats.",
					null),
			new Feature(3, MINOR, DECKS, "Export the columns you see", "A deck's or collection's Export tab has two new"
					+ " formats, ManaDesk Columns CSV and Columns CSV Semicolon. They export the lines and columns of"
					+ " your Cards tab, without the sideboard or extra list. The tab now opens with ManaDesk Full CSV.",
					null),
			new Feature(3, MINOR, GENERAL, "See how a format is set up", "In the Card Export preferences, the formats"
					+ " built into ManaDesk are marked (Hardcoded). Configure... (formerly Edit...) shows their settings"
					+ " too. The dialog keeps one size, and its preview updates by itself, so the Preview button is gone."
					+ " Header is greyed out for the separated methods, which do not use it."
					+ " The field chooser has a title and shows the type of each field."
					+ " The format of a new exporter is empty (fields separated by spaces), and an empty value no longer"
					+ " gives an error.",
					null),
			new Feature(3, MINOR, GENERAL, "Help beside Preferences and wizards", "The help panel of the Preferences and"
					+ " wizard windows now explains the page you are on, instead of asking you to click on a workbench part.",
					null),
			new Feature(3, MINOR, TABS, "Buyer tree", "Decks and Collections are at the top of the Buyer's tree,"
					+ " without My Cards above them.", null),
			new Feature(3, MINOR, DECKS, "Draw: End Turn when playing alone", "Alone, End Turn now starts your next turn:"
					+ " it untaps your cards and draws one.", null),
			new Feature(3, MINOR, DECKS, "Deck statistics stay up to date", "The Mana, Types, Creatures, Colors and"
					+ " Abilities tabs of a deck no longer become empty when a card or a display preference changes: they"
					+ " show the change at once.", null),
			new Feature(3, MINOR, DECKS, "New Deck and Import wizards", "Typing the name right after opening the wizard is no"
					+ " longer interrupted, and pressing Next quickly no longer disturbs the import.", null),
			new Feature(3, MINOR, DECKS, "Better copy limit check", "A card's copies in the main deck and sideboard now count"
					+ " together, and cards like Relentless Rats are no longer reported as too many.", null),
			new Feature(3, MINOR, DECKS, "Tokens in the extra list", "A token you add or move to an extra list now takes"
					+ " the place of the same token listed at count 0, even from another set.", null),
			new Feature(3, MINOR, DECKS, "Extra list updated when it opens", "Opening an extra list now does what"
					+ " Refresh does: adds the missing tokens at count 0 and removes the count-0 lines you don't need.",
					null),
			new Feature(3, MINOR, DECKS, "Splitting a pile", "Fixed a rare freeze of ManaDesk when splitting a pile"
					+ " of cards.", null),
			new Feature(3, MINOR, DECKS, "Deck colors in the Card Navigator", "Each deck shows its mana colors,"
					+ " sideboard included, right after its name.", null),
			new Feature(3, MINOR, DECKS, "More room in the Card Navigator", "Decks and Collections are now at the"
					+ " top of the tree, without My Cards above them. On Windows, each level is indented less.", null),
			new Feature(3, MAJOR, DECKS, "Sanctioned play readiness", "The Card Navigator marks each deck as legal or not in"
					+ " its format, with a star, or a P when proxies are used, for each part of an owned or boxed deck"
					+ " ready for sanctioned play. Point at a deck for the details.",
					null), };

	private WhatsNew() {
	}

	// ------------------------------------------------------------ triggers

	/**
	 * Called once the workbench is up. Pops up only after an upgrade that brings
	 * entries the user has not seen ({@link #FEATURES_VERSION} above the saved
	 * one) and only for someone who already used ManaDesk (cards in their decks /
	 * collections). A clean install just records the current version. While the
	 * card database still waits for its first download (an upgrade from 0.9.7,
	 * which had it built in), it waits for a later start - never on top of the
	 * download prompt.
	 */
	static void checkOnStartup() {
		if (MagicUIActivator.TRACE_TESTING || MagicUIActivator.isJunitRunning())
			return;
		final IPreferenceStore prefs = Activator.getDefault().getPreferenceStore();
		final int seen = prefs.getInt(SEEN_KEY);
		if (seen >= FEATURES_VERSION)
			return;
		new Job("Checking what's new") {
			@Override
			protected IStatus run(IProgressMonitor monitor) {
				try {
					DataManager dm = DataManager.getInstance();
					// decks / collections loaded first - else a user's cards look like none
					if (!WaitUtils.waitForLibrary())
						return Status.OK_STATUS; // can't tell: next start
					if (seen == 0 && dm.getLibraryCardStore().size() == 0) {
						markSeen(prefs); // clean install (or never used): nothing to announce
						return Status.OK_STATUS;
					}
					if (dm.getMagicDBStore().size() == 0)
						return Status.OK_STATUS; // download prompt first; next start
				} catch (RuntimeException e) {
					return Status.OK_STATUS;
				}
				Display.getDefault().asyncExec(() -> showUpgradeNotice(prefs, seen));
				return Status.OK_STATUS;
			}
		}.schedule(3000);
	}

	private static void markSeen(IPreferenceStore prefs) {
		prefs.setValue(SEEN_KEY, FEATURES_VERSION);
		if (prefs instanceof IPersistentPreferenceStore) {
			try {
				((IPersistentPreferenceStore) prefs).save();
			} catch (Exception e) {
				Activator.log(e);
			}
		}
	}

	private static void showUpgradeNotice(IPreferenceStore prefs, int seen) {
		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		if (window == null || window.getActivePage() == null)
			return; // try again next start
		List<Feature> news = features(seen);
		markSeen(prefs);
		if (news.isEmpty())
			return;
		for (Feature f : news)
			if (f.viewId != null)
				addView(window, f.viewId);
		new WhatsNewDialog(window.getShell(), news, false).open();
	}

	/** Help > What's New...: every feature, newest release first. */
	static void open(Shell shell) {
		new WhatsNewDialog(shell, features(0), true).open();
	}

	/** The features newer than {@code seen}, newest release first; a view whose plug-in isn't installed is left out. */
	private static List<Feature> features(int seen) {
		List<Feature> list = new ArrayList<>();
		for (int v = FEATURES_VERSION; v > seen; v--)
			for (Feature f : FEATURES)
				if (f.since == v && (f.viewId == null || viewDescriptor(f.viewId) != null))
					list.add(f);
		return list;
	}

	private static IViewDescriptor viewDescriptor(String id) {
		return PlatformUI.getWorkbench().getViewRegistry().find(id);
	}

	/**
	 * Adds the view as a tab in its zone (see {@link ViewZones}), without
	 * activating it.
	 */
	private static void addView(IWorkbenchWindow window, String viewId) {
		try {
			ViewZones.apply(window); // gives the view its place in its zone
			window.getActivePage().showView(viewId, null, IWorkbenchPage.VIEW_CREATE);
		} catch (Exception e) {
			Activator.log(e);
		}
	}

	// ------------------------------------------------------------ dialog

	/** Release heading (menu only), topic headings, then a bold title + a line or two per feature. */
	private static final class WhatsNewDialog extends Dialog {
		private final List<Feature> features;
		private final boolean all;
		private final List<Image> images = new ArrayList<>();

		WhatsNewDialog(Shell parent, List<Feature> features, boolean all) {
			super(parent);
			this.features = features;
			this.all = all;
		}

		@Override
		protected boolean isResizable() {
			return true;
		}

		@Override
		protected void configureShell(Shell shell) {
			super.configureShell(shell);
		HelpContexts.attach(shell, this);
			shell.setText(all ? "What's New in ManaDesk" : "New in ManaDesk");
			shell.addDisposeListener(e -> {
				for (Image i : images)
					i.dispose();
			});
		}

		@Override
		protected Control createDialogArea(Composite parent) {
			Composite area = (Composite) super.createDialogArea(parent);
			ScrolledComposite scroll = new ScrolledComposite(area, SWT.V_SCROLL);
			scroll.setExpandHorizontal(true);
			scroll.setExpandVertical(true);
			GridDataFactory.fillDefaults().grab(true, true).hint(540, 460).applyTo(scroll);

			Composite body = new Composite(scroll, SWT.NONE);
			GridLayoutFactory.swtDefaults().numColumns(2).spacing(10, 2).margins(12, 8).applyTo(body);

			if (!all)
				heading(body, "This version brings:", 0);
			// the menu always names the releases; the upgrade popup only when it spans several
			int releasesShown = 0;
			for (int release = 1; release <= FEATURES_VERSION; release++)
				for (Feature f : features)
					if (f.since == release) {
						releasesShown++;
						break;
					}
			boolean namedReleases = all || releasesShown > 1;
			// per release: "Highlights" (the major additions, bold, with room
			// around them), then "Also new" (smaller improvements, by topic)
			for (int release = FEATURES_VERSION; release >= 1; release--) {
				List<Feature> majors = new ArrayList<>();
				List<Feature> minors = new ArrayList<>();
				for (Feature f : features)
					if (f.since == release)
						(f.major ? majors : minors).add(f);
				if (majors.isEmpty() && minors.isEmpty())
					continue;
				if (namedReleases)
					heading(body, RELEASES[release - 1], 2);
				if (!majors.isEmpty()) {
					heading(body, "Highlights", 1);
					for (Feature f : majors)
						entry(body, f, true);
				}
				if (!minors.isEmpty()) {
					heading(body, majors.isEmpty() ? "New" : "Also new", 1);
					String group = null;
					for (Feature f : minors) {
						if (!f.group.equals(group)) {
							group = f.group;
							Label g = heading(body, group, 0);
							g.setFont(JFaceResources.getFontRegistry().getItalic(JFaceResources.DIALOG_FONT));
						}
						entry(body, f, false);
					}
				}
			}
			scroll.setContent(body);
			Point size = body.computeSize(520, SWT.DEFAULT);
			scroll.setMinSize(size);
			scroll.addListener(SWT.Resize, e -> {
				int w = scroll.getClientArea().width;
				scroll.setMinSize(body.computeSize(w, SWT.DEFAULT));
			});
			return area;
		}

		/**
		 * One feature: icon column (new views only), then a wrapped, read-only
		 * paragraph. A major one: bold title, a little more room; a minor one:
		 * plain title, text in the dimmer color.
		 */
		private void entry(Composite body, Feature f, boolean major) {
			Label icon = new Label(body, SWT.NONE);
			Image img = imageOf(f);
			if (img != null)
				icon.setImage(img);
			GridDataFactory.swtDefaults().align(SWT.CENTER, SWT.BEGINNING).hint(24, SWT.DEFAULT)
					.indent(8, major ? 6 : 1).applyTo(icon);
			StyledText text = new StyledText(body, SWT.WRAP | SWT.READ_ONLY);
			text.setText(f.title + " - " + f.text);
			text.setEditable(false);
			text.setCaret(null); // reads as text, not as an input field
			text.setBackground(body.getBackground());
			text.setForeground(body.getForeground());
			StyleRange title = new StyleRange();
			title.start = 0;
			title.length = f.title.length();
			title.fontStyle = SWT.BOLD;
			if (major) {
				text.setStyleRange(title);
			} else {
				StyleRange rest = new StyleRange();
				rest.start = f.title.length();
				rest.length = text.getCharCount() - rest.start;
				rest.foreground = body.getDisplay().getSystemColor(SWT.COLOR_WIDGET_DARK_SHADOW);
				text.setStyleRange(rest);
			}
			GridDataFactory.fillDefaults().grab(true, false).hint(460, SWT.DEFAULT).indent(0, major ? 6 : 1)
					.applyTo(text);
		}

		/** level 2: release heading; 1: "Highlights" / "Also new"; 0: topic or intro line. */
		private Label heading(Composite body, String text, int level) {
			Label l = new Label(body, SWT.WRAP);
			l.setText(text);
			if (level == 2)
				l.setFont(JFaceResources.getFontRegistry().getBold(JFaceResources.HEADER_FONT));
			else if (level == 1)
				l.setFont(JFaceResources.getFontRegistry().getBold(JFaceResources.BANNER_FONT));
			GridDataFactory.fillDefaults().span(2, 1).indent(0, level == 2 ? 4 : level == 1 ? 14 : 8).applyTo(l);
			return l;
		}

		/** A new view gets its own icon; the other features none. */
		private Image imageOf(Feature f) {
			if (f.viewId == null)
				return null;
			try {
				IViewDescriptor v = viewDescriptor(f.viewId);
				ImageDescriptor d = v == null ? null : v.getImageDescriptor();
				Image img = d == null ? null : d.createImage(false);
				if (img != null)
					images.add(img);
				return img;
			} catch (RuntimeException e) {
				return null;
			}
		}

		@Override
		protected void createButtonsForButtonBar(Composite parent) {
			createButton(parent, IDialogConstants.OK_ID, IDialogConstants.OK_LABEL, true);
		}
	}
}
