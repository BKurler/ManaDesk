# ManaDesk help - screenshots

Every image used by the help pages, with how to capture it. Use it when a window changes: find the
images of that window here, retake them with the same setup and overwrite the file.

- Files are in `html/images/`, PNG, referenced by the pages as `../images/<file>`.
- Capture from the screenshots workspace (launch configuration **Screenshots**, see
  `screenshots-workspace/README.md`), so the pictures share the same data and layout.
- Window at a normal size (about 1280x800), default light theme.
- **Setup** says which data to show; any of your own decks / collections works.
- Keep each file name: the pages use it.
- Only features enabled in the app are documented (and shown).

| # | File | Used in | What to capture | Setup |
|---|---|---|---|---|
| 1 | `window_overview.png` | start/window, start/welcome | The whole ManaDesk window, every zone visible | A deck open in the top zone, a card selected |
| 2 | `workspace_dialog.png` | start/first_start | The workspace selection dialog at startup | — |
| 3 | `db_download_prompt.png` | start/first_start | The first-start "download the card database" prompt | New, empty workspace |
| 4 | `db_update_progress.png` | database/update | Update Card Database running (progress) | — |
| 5 | `whats_new.png` | start/first_start | Help ▸ What's New dialog | — |
| 6 | `status_markers.png` | start/window, collection/concepts | Card Navigator close-up showing the colored markers (virtual, read-only, unsorted, boxed) | Decks / collections with each marker (the digital one too, with Enable digital cards on; Unsorted is top left with Boxed, Read-only is a red dot at the bottom right, Digital a letter D in the centre) |
| 7 | `scryfall_db_view.png` | find/browse | Scryfall Database view with a few columns and a group | Group by set, a card selected |
| 8 | `find_bar.png` | find/filter | The find bar, opened with the **Find...** button (magnifier in the view's toolbar): the "search..." box, Previous / Next arrows, W (Whole word) | Type e.g. `Lightning*`, a matching card selected |
| 9 | `quick_filter.png` | find/filter, collection/my_cards | My Cards quick filter bar | — |
| 10 | `filter_dialog_basic.png` | find/filter | Filter dialog, **Main Filter** tab, opened from **My Cards** (the fullest form: it also has Condition, Ownership, Proxy, Count, User Price, Comment, Special). The page explains the other forms in a table, so no other picture is needed. Colors group shows the **Produced** checkbox | Some ranges filled, a few colors checked |
| 12 | `filter_dialog_text.png` | find/filter | Same dialog (from My Cards): the **Text** field with its suggestion list open - suggestions appear only after a `[` (abilities and traits) | Type `[fl` in the Text field |
| 13 | `filter_dialog_sets.png` | find/filter | Filter dialog, Sets tab ("X of N sets selected") | A few sets checked |
| 14 | `card_info.png` | find/card_details | Card Info view: image, prices, finishes, the new **Traits:** and **Produces:** lines under the finishes, store links, legality | A card with prices and traits (a Commander staple, or a showcase / prerelease printing) |
| 15 | `rulings_view.png` | find/card_details | Rulings view | A card with rulings |
| 16 | `printings_view.png` | find/card_details | Printings view | A card with many printings |
| 17 | `instances_view.png` | find/card_details | Instances view | A card you own in several places |
| 18 | `gallery_view.png` | find/gallery | Gallery view | — |
| 19 | `new_collection_wizard.png` | collection/create_collection | New Collection wizard, Type choice visible | — |
| 20 | `edit_collection_properties.png` | collection/concepts | Edit Properties of a collection (Collection Type, Unsorted) | A Standard collection |
| 21 | `edit_main_collection.png` | collection/concepts | Edit Properties of the Main collection (locked fields, description) | — |
| 22 | `edit_card_dialog.png` | collection/edit_cards | Edit Card dialog (condition, finish, proxy, special, price) | One card selected |
| 23 | `collection_list_columns.png` | collection/edit_cards, reference/columns | A collection opened in its tab (the **Cards** page of the collection view, not a dialog), with the columns **O**, **Proxy**, **Finish**, **Condition**, **Num** and **User Price** visible | A Standard collection with a few varied copies (a foil, a proxy, a non-NM card, a user price). Missing columns: right-click a column header to show them |
| 24 | `move_to_menu.png` | collection/move_copy | Right-click ▸ Move to, with a greyed (not allowed) destination | Owned cards selected |
| 25 | `become_own_confirm.png` | collection/move_copy, plan/wishlist | "Virtual Cards Become Own" confirmation | Move a wished card to a Standard collection |
| 26 | `split_dialog.png` | collection/move_copy | Split & move dialog | A pile of 4+ cards |
| 27 | `location_picker.png` | collection/move_copy | Location column picker (20 rows, "Include sideboards…" checkbox) | — |
| 28 | `my_cards_view.png` | collection/my_cards | My Cards view | — |
| 29 | `collector_view.png` | collection/collector | Collector view with completion % | Group by set |
| 30 | `unsorted_positions.png` | collection/unsorted | An unsorted collection in its manual order (a card found with Find, showing its position) | An unsorted collection |
| 31 | `new_deck_wizard.png` | decks/create_deck | New Deck wizard (the new **Virtual** checkbox above Name, checked; Empty / Clipboard / File / Website, Default Format, sideboard / extra) | — |
| 32 | `edit_deck_properties.png` | decks/create_deck, decks/boxed | Edit Properties of a deck (Boxed, sideboard / extra, Default Format) | — |
| 32a | `materialize_confirm.png` | decks/boxed | The confirmation shown when pressing **Materialize...** | A boxed virtual deck. Press Cancel after capturing |
| 32b | `materialize_dialog.png` | decks/boxed | The **Materialize Deck** window: the cards of the deck above, your copies of the selected card below with its picture | A boxed virtual deck; a card owned in two places or printings, one of them a proxy. Press Cancel after capturing |
| 33 | `deck_view_cards.png` | decks/deck_view | Deck view, Cards tab | A full deck |
| 34 | `deck_tab_info.png` | decks/deck_view | Info tab, with the new **Game Changers** and **Mana sources** lines | A Commander deck with a Game Changer or two |
| 35 | `deck_tab_draw.png` | decks/deck_view | Draw tab | Same deck |
| 36 | `deck_tab_mana.png` | decks/deck_view | Mana curve tab | Same deck |
| 37 | `deck_tab_types.png` | decks/deck_view | Types tab | Same deck |
| 37b | `deck_tab_creatures.png` | decks/deck_view | Creatures tab | Same deck |
| 38 | `deck_tab_colors.png` | decks/deck_view | Colors tab | Same deck |
| 38b | `deck_tab_abilities.png` | decks/deck_view | Abilities tab: official keyword abilities, ability words and keyword actions | Same deck |
| 39 | `deck_tab_legality.png` | decks/legality | Legality tab, a format with an illegal card | e.g. a Commander deck with a color-identity issue |
| 40 | `deck_tab_accessories.png` | decks/sideboard_extra | Accessories tab | A deck with tokens |
| 41 | `deck_tab_export.png` | transfer/export | Deck Export tab | — |
| 42 | `proxier_view.png` | plan/proxier | Proxier view with several decks | Virtual decks that are **not** boxed (boxed and owned decks are not planned) |
| 42b | `proxy_badge.png` | plan/proxies | Card Info (or Gallery) showing the red Proxy badge | A copy marked as proxy |
| 42c | `deck_info_proxies.png` | plan/proxies | Deck Info tab: proxy count and cost to replace them | A deck with proxies of cards you do not own |
| 42d | `wishlist_collection.png` | plan/wishlist | A Wishlist/To Print collection in the Card Navigator and its list | e.g. "ToBuy" |
| 42e | `collector_count_proxies.png` | plan/proxies | Collector view with the "Count Proxies" toggle | — |
| 43 | `buyer_view.png` | plan/buyer | Buyer view with the store copy panel | — |
| 43b | `my_decks_view.png` | decks/deck_overview | My Decks view | Decks that are legal and not, one with proxies to buy, a boxed one |
| 44 | `import_source.png` | transfer/import | The **New Deck** wizard, Import from Clipboard selected, Freeform Text format, the "N cards found" line | A short list copied to the clipboard |
| 45 | `import_preview.png` | transfer/import | Import preview: an error row (red), an auto-filled cell (green), the zone below | A list with one unknown card |
| 46 | `import_preview_warnings.png` | transfer/import, transfer/manabox | Import preview with the language warning and a yellow Language cell | ManaBox file with a French card, imported into a new collection |
| 47 | `browse_website.png` | transfer/import_website | Browse Website dialog on a deck page | e.g. a Moxfield deck |
| 48 | `manabox_export.png` | transfer/manabox | (On the phone) ManaBox's export screen — optional | — |
| 49 | `export_wizard.png` | transfer/export | Export wizard (format list, options, preview) | Two decks selected |
| 50 | `print_proxies.png` | transfer/export | Export wizard with **Print Proxies HTML Mobile** selected: the rendered preview (card images) | A few cards in a deck or collection |
| 50b | `print_sideboard_list.png` | transfer/export | Export wizard with **Print Sideboard List** selected: the rendered preview (card-sized sideboard list) | A deck with a sideboard (and an extra list, "Include extra" checked) |
| 51 | `card_export_prefs.png` | transfer/custom_export | Preferences ▸ Card Export | — |
| 52 | `edit_exporter.png` | transfer/custom_export | Configure Exporter dialog with live preview | — |
| 53 | `prices_prefs.png` | database/prices, reference/preferences | ManaDesk preferences page (price source, set order, …) | — |
| 53b | `card_navigator_prefs.png` | reference/preferences | Preferences ▸ View: Card Navigator | Both options checked |
| 54 | `file_locations_prefs.png` | data/workspace | Preferences ▸ File Locations | — |
| 55 | `report_issue.png` | support/report | Report a Bug or Request a Feature dialog | — |
| 56 | `support_dialog.png` | support/support | Help ▸ Support ManaDesk | — |

## Capture checklist

Full pass with the screenshots workspace (launch **Screenshots**), in the order that needs the fewest
changes of screen. Tick a box when the file is saved.

**Only the pictures marked [!] are required**: what they show has changed. The others are still right;
retake them when you want the whole help to show the same demo data.

### Before you start

- Window about 1280x800, default light theme, **Enable digital cards** off (the digital deck and
  collection still show, with their **D** marker).
- Save every picture as PNG in `com.reflexit.magiccards.help/html/images/`, same name.
- Crop to what **Show** says; no desktop or other window around it.
- No personal path or email in a picture: use `C:\Temp` for output files, black out what remains.
- Dialogs that change data (move, split, materialize, import, new): press **Cancel** after capturing.
  After the session, revert the demo data changes you do not want to keep (Git Gui).
- Open a deck or collection by double-clicking it in the Card Navigator.

### 1. Window and Navigator

- [ ] **[!]** `window_overview.png` - **Open:** Muldrotha Graveyard; click a creature in it. **Show:** the
  whole window: Card Info (left), the deck tab (top), Scryfall Database (bottom), Card Navigator and
  Printings (right). In the Navigator: Collections, Decks and Scryfall Database at the top, mana symbols
  and legality tags after the deck names. Widen the Navigator so no tag is cut. The bottom tabs include
  **My Decks**, between My Cards and Collector.
- [ ] `status_markers.png` - **Show:** the Card Navigator view only, with its title tab, both
  folders expanded. All markers must be visible: virtual (Izzet Ideas, ToBuy), boxed (Dimir Control),
  unsorted (Binder), read-only (Archived Flyers), digital (Arena Elves, Arena Collection).

### 2. Deck view (Muldrotha Graveyard)

Capture the deck tab area only: the row of tabs at the top to the row of page tabs at the bottom.
The page tabs are Cards, Info, Draw, Mana, Types, Creatures, Colors, Abilities, Legality, Accessories, Export.

- [ ] `deck_view_cards.png` - **Cards** page. **Show:** the list with its toolbar; columns Name, Count,
  Set, Num, O, Proxy, Type.
- [ ] `deck_tab_info.png` - **Info** page. **Show:** the description box and all the lines, including
  **Game Changers** and **Mana sources**.
- [ ] `deck_tab_draw.png` - **Draw** page. Press **New Game**, play a card to the battlefield and tap it,
  add a couple of counters (right-click the card > Counters). **Show:** also the Card Info view on the
  left, with battlefield, hand, library and graveyard. Skip if the current picture still matches.
- [ ] `deck_tab_mana.png` - **Mana** page: the table and the curve chart.
- [ ] `deck_tab_types.png` - **Types** page: tree with Land expanded, and the pie chart.
- [ ] `deck_tab_creatures.png` - **Creatures** page: tree expanded one level, and the pie chart.
- [ ] `deck_tab_colors.png` - **Colors** page: table and pie chart.
- [ ] `deck_tab_abilities.png` - **Abilities** page: **Keyword Ability** expanded, and the pie chart.
- [ ] `deck_tab_accessories.png` - **Accessories** page: the list of tokens (Have, Name, Type, Deck
  Cards); select one token so the cards that need it show on the right.
- [ ] `deck_tab_export.png` - **Export** page, format **ManaDesk Full CSV**.

### 3. Legality

- [ ] `deck_tab_legality.png` - **Open:** Krenko Commander, **Legality** page, format Commander.
  **Show:** the card list with the illegal card (Llanowar Elves) visible and its error, and the format
  panel on the right with the **Sanctioned Play** line (it reads `-` for an illegal deck).

### 4. Collections and cards (Rares)

- [ ] `collection_list_columns.png` - **Open:** Rares, **Cards** page. **Show:** columns **O**, **Proxy**,
  **Finish**, **Condition**, **Num** and **User Price** (right-click a column header to show a missing
  one), with the foil, proxy and priced copies visible.
- [ ] `edit_card_dialog.png` - Right-click **Serra Angel** (the foil) > **Edit Card...**. **Show:** the
  whole dialog, with the card picture loaded.
- [ ] `edit_collection_properties.png` - Right-click Rares in the Navigator > **Edit Properties...**.
  **Show:** the whole dialog (Collection Type, Read Only, Unsorted).
- [ ] `move_to_menu.png` - Select the owned cards, right-click > **Move to...**. **Show:** the menu and
  its submenu, with some destinations greyed.
- [ ] `split_dialog.png` - Select **Doubling Season** (a pile of 6), right-click > **Split & move to** >
  a collection (not **Split Pile...**, which is another dialog). **Show:** the dialog titled
  **Split & Move**, with **Move half**. Press **Cancel**.
- [ ] `become_own_confirm.png` - **Open:** ToBuy, select one card, **Move to...** > Rares. **Show:** the
  **Virtual Cards Become Own** message. Press **Cancel**.
- [ ] `proxy_badge.png` - In Rares click the proxy **Demonic Tutor**. **Show:** the Card Info view, from
  its title tab to the bottom of the picture, with the red **Proxy** badge.

### 5. Boxed decks and proxies

- [ ] `edit_deck_properties.png` - Right-click Dimir Control > **Edit Properties...**. **Show:** the whole
  dialog, **Boxed** checked, **Materialize...** and Default Format visible.
- [x] `materialize_confirm.png` - In that dialog press **Materialize...**. **Show:** the confirmation
  message only. (Already saved.)
- [ ] `materialize_dialog.png` - Press **OK** on the confirmation; select **Opt** in the upper list.
  **Show:** the whole window: the cards of the deck, your copies of Opt below (a proxy among them) and
  the card picture. **Cancel**.
- [ ] `proxier_view.png` - **Proxier** tab (bottom zone). Check Izzet Ideas and Krenko Commander (virtual,
  not boxed: the Proxier does not plan boxed or owned decks). **Show:** the deck tree, the list with To
  Print, and the lower table (select a card).
- [ ] **[!]** `deck_info_proxies.png` - **Open:** Dimir Control, **Info** page (nothing to change in the
  deck). **Show:** all the lines: **Proxies** 4 / 68 (in red), **...you own** 0 of 4, **Cost to
  acquire the rest** with an amount (4 cards), **Game Changers** and **Mana sources**.
- [ ] `collector_count_proxies.png` - **Collector** tab, grouped by set in name order, **Count Proxies**
  (the **P**) pressed. No scrolling needed: the end of **Binder** holds proxies from the Heroes of the
  Realm sets at the top, so those rows show a completion with **P** pressed and 0 without it. **Show:**
  the toolbar with the pressed button, the column headers, the **All** line and about ten sets.

### 6. Views

Bottom zone views: capture from the row of view tabs down.

- [x] `my_decks_view.png` - **My Decks** tab (**Window > Show View** if the layout lacks it). **Show:** the
  summary line and all the decks with the default columns. (Already saved.)
- [ ] `my_cards_view.png` - **My Cards** tab, no filter, or type `el` in the quick filter. **Show:** the
  toolbar and a good number of rows with varied O, Finish and Proxy values.
- [ ] `quick_filter.png` - **My Cards** tab, type `serra` in the quick filter. **Show:** the quick filter
  bar and the few matching rows.
- [ ] `find_bar.png` - **Open:** Binder, press **Find...** (magnifier), type `s`. **Show:** the tab, the
  find bar (arrows, W) and the list with a match selected.
- [ ] `collector_view.png` - **Collector** tab, grouped by set, **Count Proxies** not pressed. **Show:**
  toolbar and the first sets with their completion.
- [ ] `unsorted_positions.png` - **Open:** Binder, **Find...** a card in the middle. **Show:** the list in
  its manual order and the line "Position x of y".
- [ ] `location_picker.png` - **My Cards** tab, show the **Location** column, click the cell of an owned
  card, then its **...** button. **Show:** the whole picker with **Include sideboards and extra lists**.
- [ ] `wishlist_collection.png` - **Open:** ToBuy, and click it in the Card Navigator. **Show:** one
  picture with both: the ToBuy tab with its card list, and the Card Navigator at its right with ToBuy
  selected. Cut from the left edge of the list to the right edge of the Navigator, and from the tab titles
  down to the bottom of the list: no Card Info view, no bottom views.
- [ ] `card_info.png` - In My Cards click **Sol Ring**. **Show:** the Card Info view from top to the
  legality lines: picture, prices, finishes, traits, **Produces**, store links. Make the view tall.
- [ ] `printings_view.png` - Sol Ring selected, **Printings** view only, columns Name, Set, Num, price.
- [ ] `instances_view.png` - Select **Llanowar Elves**, **Instances** view only.
- [ ] `rulings_view.png` - Select **Muldrotha, the Gravetide**, **Rulings** view only.
- [ ] `buyer_view.png` - **Buyer** tab, check **ToBuy** and **Krenko Commander**. **Show:** the tree, the
  To buy list and the store copy panel (**Copy the list for**).

### 7. Import and export

These windows have not changed: this session is for the demo data, and to get personal folder paths out
of `new_deck_wizard`, `import_source`, `export_wizard` and the two print pictures.
The files to import are in `screenshots-workspace/import/`.

- [ ] `new_deck_wizard.png` - **New Deck**, nothing filled in: **Virtual** checked, **Empty deck**.
- [ ] `import_source.png` - Copy the text of `short_list.txt`. **New Deck**, name `FromClipboard`, **Import
  from Clipboard**, format **Freeform Text**. **Show:** the whole page with the "cards found" line.
- [ ] `import_preview.png` - Same with `list_with_error.txt`, press **Next**. **Show:** the preview with
  the error row (red). Select it so the explanation below shows.
- [ ] `import_preview_warnings.png` - **New Collection**, **Import from File**,
  `manabox_french_card.csv`, format ManaBox CSV, **Next**. **Show:** the language warning and the yellow
  Language cell.
- [ ] `export_wizard.png` - Select Muldrotha Graveyard and Selesnya Tokens, **Export**, format **ManaDesk
  Minimum CSV**, output in `C:\Temp`. **Show:** the whole wizard with its preview.
- [ ] `print_proxies.png` - Same wizard, **Print Proxies HTML Mobile** on Boros Proxies; wait for the card
  images in the preview.
- [ ] `print_sideboard_list.png` - **Print Sideboard List** on Selesnya Tokens, **Include extra** checked.

### 8. Preferences

Required: the new **View: My Decks** page is missing from the tree in the pictures of the whole window.
Window > Preferences > **ManaDesk Preferences** expanded, so **View: My Decks** shows in the tree.

- [ ] **[!]** `card_export_prefs.png` - **Card Export** page, **ManaDesk Full CSV (Hardcoded)** selected, its
  example visible. **Show:** the whole window, with the **Configure...** button.
- [ ] `edit_exporter.png` - On that page press **New...**, then type `%d %s` in **Format**. **Show:**
  the whole **New Exporter** or **Configure Exporter** dialog of a custom format, C Printf Format,
  `%d %s`, fields COUNT,NAME, with its preview. Press **Cancel**.
- [ ] **[!]** `file_locations_prefs.png` - **File Locations** page. Black out the workspace path.

- [ ] **[!]** `card_navigator_prefs.png` - **View: Card Navigator** page. **Show:** the whole
  Preferences window, the tree with that page selected, **Show deck colors** and **Show legality and
  sanctioned play readiness** both checked.

### Keep as they are

Not affected by recent changes: `workspace_dialog`, `db_download_prompt`, `db_update_progress` (need a
new, empty workspace to retake), `whats_new` (retake at release), `new_collection_wizard`,
`edit_main_collection`, `prices_prefs`, `report_issue`, `support_dialog`,
`filter_dialog_basic`, `filter_dialog_text`, `filter_dialog_sets`, `browse_website` (needs a web page),
`manabox_export` (taken on a phone), `scryfall_db_view`, `gallery_view`.
