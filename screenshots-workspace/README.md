# Screenshots workspace

A ManaDesk workspace used only to capture the pictures of the help pages.

- In Eclipse: Run > Run Configurations... > Eclipse Application > **Screenshots**.
- The first start downloads the card database. It stays here and is ignored by git.
- Use made-up decks and collections: what is committed here is public.
- After a session, review the changes in Git: stage what should stay, revert the rest.
  Close ManaDesk first, it saves the window layout and preferences when it exits.
- The list of pictures is in `com.reflexit.magiccards.help/SCREENSHOTS.md`.

## Demo data

**Enable digital cards** is off, as the pictures expect.

| List | What it is |
|---|---|
| Muldrotha Graveyard (+ sideboard, extra) | owned, legal three colour Commander deck: tokens, Game Changers |
| Selesnya Tokens (+ sideboard, extra) | owned Modern deck with everything ready |
| Goblin Raid (+ sideboard) | owned, tokens needed but no extra list |
| Unfinished Brew | owned, not legal (too few cards) |
| Krenko Commander | virtual, not legal (colour identity: Llanowar Elves) |
| Dimir Control (+ sideboard) | boxed, proxies in the sideboard |
| Boros Proxies | boxed, proxies in the main deck |
| Izzet Ideas | virtual |
| Arena Elves | digital deck |
| Archived Flyers | read-only deck |
| Main | main collection, one proxy |
| Rares | foil, proxy, conditions, user price, comment, signed; second copies of deck cards |
| Binder | unsorted collection; ends with proxies for the Collector |
| Trades | For Trade collection |
| ToBuy | Wishlist / To Print |
| Arena Collection | digital collection |

## Which data for which picture (numbers of SCREENSHOTS.md)

| Pictures | Use |
|---|---|
| 1 window, 6 markers, 27 location picker, 28 My Cards, 29 collector | everything |
| 14-16 card info, rulings, printings; 17 instances | Sol Ring or Llanowar Elves |
| 20 collection properties; 21 Main properties | Rares; Main |
| 22 edit card, 23 columns, 24 move to, 26 split, 42b proxy badge | Rares |
| 25 become own | move a ToBuy card to Rares |
| 30 unsorted positions | Binder |
| 32 deck properties, 32b materialize | Dimir Control (Opt, Think Twice are also in Rares and Main) |
| 33-38b, 40, 41 deck view tabs; 50b sideboard list | Muldrotha Graveyard (50b: Selesnya Tokens) |
| 39 legality | Krenko Commander |
| 42 Proxier view | Izzet Ideas, Krenko Commander (not boxed) |
| 42c deck info proxies | Dimir Control |
| 42e Count Proxies | Binder (its proxies) |
| 42d wishlist, 43 buyer | ToBuy |
| 44 import source | copy `import/short_list.txt` |
| 45 import preview | `import/list_with_error.txt` |
| 46 language warning | `import/manabox_french_card.csv` |
| 49 export wizard, 50 print proxies | any two decks |

Not covered by this data: 2 and 3 need a new, empty workspace; 47 needs a deck page on a web site;
48 is taken on a phone.

Press Cancel in the dialogs that would change the data (move, split, materialize, import).
