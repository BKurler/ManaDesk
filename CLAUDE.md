# ManaDesk - instructions for Claude

ManaDesk is a Magic: The Gathering collection and deck manager: an Eclipse RCP
application (Eclipse 4.26, SWT/JFace, Tycho 3 Maven build) forked from Magic
Assistant. It ships for **Windows, Linux and macOS**.

## Git - the user commits, never Claude

- Never run `git add`, `git commit`, `git mv`, `git rm`, `git stash`, `git reset`,
  `git push` or anything else that changes the index or history. Use plain `mv` /
  `rm` for files; leave every change unstaged.
- One task = one branch. The user creates the branch, reviews, stages and commits.
- When a task is done, give a commit message (title line + short sections).

## Before changing behavior

- Ask first - describing how it works today - before removing or relaxing an
  existing rule, protection or confirmation, or changing a behavior the user did
  not ask to change.
- When a request reverses an earlier decision, follow the latest one.

## Java and code style

- Plug-ins build at **Java 17** (parent `pom.xml`; the manifests require
  `JavaSE-17`), so Java 9-17 **APIs** (`List.of`, `String.isBlank`, ...) are fine.
  Careful with newer **syntax** (`var`, records, text blocks, switch expressions):
  several Eclipse projects (`core`, `ui`, `magiccards_rcp`...) still have
  `compiler.compliance=1.8` in `.settings/org.eclipse.jdt.core.prefs`, and Eclipse
  then rejects it. Use it only in a project whose setting was raised to 17.
- Match the surrounding code: naming, comment density, tabs.
- **New files** start with the full header (current year), then `package`:

```
/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *******************************************************************************/
```

- **Existing files** keep their header; add one contributor line describing the
  change: ` *     Rémi Dutil (2026) - <what changed>`. If the header has no `Contributors:`
  block, add one (only the contributor line) before the closing `*****/` line.
- **Existing files with no header** (a file that has existed for a long time in GitHub, i.e. not
  created by the user - most of the inherited Magic Assistant code, whatever the first git commit
  says) get this **modification header**, which does not claim the whole file, above `package`
  (an empty Eclipse `/** * */` stub is not a header: put the header above it):

```
/*******************************************************************************
 * Modifications copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil (2026) - <what changed>
 *******************************************************************************/
```

- A file the user creates is a **new file**: full header, never the modification one.
- Before finishing a task, check every modified/new `.java` file for its header (new: full; existing
  with header: contributor line; existing without: modification header). Scripts that add the line
  must report the files they skip - never skip silently.
- Help pages (`com.reflexit.magiccards.help/html/**`) carry the copyright + EPL
  text as an HTML comment right after `<!DOCTYPE html>`; `help.css` as a `/* */`
  comment. Not `toc.xml`, `contexts.xml` or the generated `toc.html`.
- Debug traces stay in the code behind a `static boolean` flag (e.g.
  `TRACE_VIEW_RESTORE`, `DeckTextExtractor.TRACE_WEB_IMPORT`), off when committed.
  Never delete them - flip the flag to diagnose.
- **When you add a new trace, enable it by default** (flag `= true`, no launch argument or
  system property needed) so the user sees it on the next run. The user switches the flags
  off before committing. Say in the hand-off which flags are on, so none is forgotten.

## Windows, Linux and macOS

Every change must work on all three. In particular:

- File names are case-sensitive on Linux and macOS: a resource path in code must
  match the file name exactly.
- Build paths with `File` / `Path`, never hard-coded `C:/...` or `\\`; use the
  workspace or user home, not fixed folders.
- Open links, mail and files with SWT `Program.launch`, and use the SWT
  `Clipboard` - not AWT (AWT is kept off GTK: `java.awt.headless=true`).
- The embedded `Browser` differs per platform (Edge or IE on Windows, WebKit on
  Linux and macOS): plain HTML/CSS that works in all of them; HTML meant for the
  Windows preview uses tables, not CSS grid.
- GTK lays out widgets differently: no fixed pixel sizes that assume Windows
  fonts; let layouts compute sizes.
- Line endings: Git uses `core.autocrlf=true` on the Windows machine, so working
  files there are **CRLF** - write CRLF when editing them. `*.sh` files are
  **always LF** (`.gitattributes`); a CRLF launcher script does not run on Linux.
  Bulk edits (`sed -i`, scripted rewrites) can silently turn CRLF into LF: after one,
  check `git diff --stat` for whole-file changes and `git ls-files --eol`, and restore
  CRLF (not on `*.sh`). A file whose line endings changed shows as modified in Git Gui
  and a rescan never clears it.
- **Never convert line endings of a binary file** (`*.png`, `*.gif`, `*.jpg`, `*.ico`,
  `*.icns`, `*.bmp`, `*.jar`, `*.zip`...): it corrupts it (8 help screenshots were once
  committed with every line feed turned into CRLF). Run `sed`, `unix2dos` or a script
  only on text files named one by one or filtered by extension - never on a whole folder,
  `*`, or an unfiltered `git status` / `git diff --name-only` list.
- After a task that ran a bulk edit or touched pictures, check them before finishing:
  a PNG must start with the bytes `89 50 4E 47 0D 0A 1A 0A` (damaged ones read
  `... 0D 0A 1A 0D`), and open each new or changed picture to see it displays.
  `git diff` shows nothing useful for binaries, so look at `git status` for any that
  changed unexpectedly.
- Linux and macOS launchers in the release archives must stay executable
  (`com.reflexit.magiccards.product/FixTarModes.java`, run by `releases.xml`).

## Unit tests

- Every fix or feature comes with unit tests where the logic can be tested.
  Extract the logic into a small (package-private, static if possible) method
  when that makes it testable.
- Core tests: `com.reflexit.magiccards.core.test` (suite `AllLocalTests` = offline, what Maven runs;
  `AllCoreTests` = it plus `AllOnlineTests`, the network/timing tests).
  `AllCoreTests.launch` sets `-Dosgi.instance.area` to a temp folder, so tests never write to the real
  ManaDesk folder; a test that reaches `DataManager` or a store must still use test-owned files/locations
  (see `DbMultiFileCardStoreHandlerTest`). Online tests hit Scryfall with a few small requests only (never the
  bulk file) and fail, with the reason, when Scryfall cannot be reached.
- UI tests: `com.reflexit.magiccards.ui.tests`, a **fragment** of the UI plug-in -
  a test in the same package can call package-private code. Add each new test
  class to `com.reflexit.magiccards.ui.tests/.../tests/AllTests.java`.
  Run it with `com.reflexit.magiccards.ui.tests/AllUiTests.launch` (JUnit Plug-in Test on a temp workspace
  folder, `manadesk-ui-tests`, cleared on each launch - never the real ManaDesk folder).
- Tests that need the Eclipse runtime (preferences, workbench) only run as a
  JUnit Plug-in Test or under Maven/Tycho (`eclipse-test-plugin`); pure-logic
  tests also run as plain JUnit. Say which kind each new test is.
- **Every new test class is registered in an existing suite that has a launcher and runs under Maven** - never
  left standalone: core -> `AllLocalTests` (offline) or `AllOnlineTests` (network), launched by `AllCoreTests.launch`;
  UI -> `com.reflexit.magiccards.ui.tests/.../AllTests.java`, launched by `AllUiTests.launch`. A new suite gets its own
  `.launch` and a pom include. Say which launcher to run. (The rcp plug-in has no test project: put testable logic in a
  plug-in that has one, or ask.)
- Tests use JUnit (`junit.framework.TestCase` style, as the existing ones). Never
  touch real user settings or files: unique preference ids / temp folders,
  cleaned up in `tearDown`.
- When reworking existing code, add new tests where possible. **Never change an existing test** (assertion,
  expected value, setup, or deleting/disabling it) without confirming with the user first: say which test,
  what you want to change and why (e.g. behavior changed on purpose vs. test was wrong). Adding new tests
  or new test methods needs no confirmation.
- Report results faithfully, including failures and tests that could not be run.

## Testing the self-update

- Installed copies update from the p2 site in `magic.p2.inf` (GitHub). To test an upgrade without
  publishing: build (`mvn verify`, no `clean` afterwards - it wipes the repository), unzip an **older**
  release from `releases/` to a short path, and add under `-vmargs` in its `manadesk.ini`:
  `-Dma.repo=<com.reflexit.magiccards.product/target/repository>` (a folder or a web address) and
  `-Dosgi.instance.area=file:/C:/temp/manadesk-test-ws/` (never the real workspace). Then run
  Help > Check for Software Updates... (`UpdateSiteOverride`, p2 plug-in).
- The `-Dma.repo` support exists only in builds that contain it: for a release older than that, edit the
  `org.eclipse.equinox.p2.*.repository.prefs` files under `p2/org.eclipse.equinox.p2.engine/` of the unzipped
  copy to replace the GitHub site by the local folder.
- The product ID (`com.reflexit.magiccards_rcp.product`), the RCP feature ID and the update site address are
  what installed copies track: renaming any of them breaks the update for existing users.

## Release check: a first start

- Before publishing a release, unzip its Windows archive to a short path and start `manadesk` **without**
  `-data`: the "Select a workspace" dialog must open, and OK must open the application. Use an empty temp
  folder as the workspace, never the real one (the choice is remembered only in that unzipped copy).
- Nothing else covers this: the Eclipse launch configs and the tests all pass a workspace, so the dialog
  never opens there.
- Nothing that runs before the workspace is set (the dialog, `MAApplication` before
  `checkInstanceLocation()`) may use a UI or core class: loading that plug-in fixes the workspace to its
  default and choosing one fails ("Workspace Cannot Be Created"). `WorkspaceChooserDependenciesTest`
  checks the dialog only.

## What's New and the help - part of every user-visible change

- **What's New**: `com.reflexit.magiccards_rcp/src/com/reflexit/magiccards_rcp/WhatsNew.java`
  (`FEATURES` entries: topic, title, one or two plain sentences). Add or update
  the entry for every change a user can see - new features and visible fixes.
  Entries of a released version are closed: new ones go in the next release - bump
  `FEATURES_VERSION` by one, add the release heading to `RELEASES`, use that number
  as `since`. A task is not done without its entry (ask for the heading if unknown).
- **Help**: `com.reflexit.magiccards.help/html/**`. Update the pages a change
  touches. A task is not done without its screenshot check (below).
- **Screenshots** (`com.reflexit.magiccards.help/SCREENSHOTS.md`), for every user-visible change:
  - Open the pictures that may show what changed (`html/images/`): don't answer from memory or from the
    checklist alone. A change often shows outside its own page: a new preference page is missing from the tree
    in every picture of the whole Preferences window; a new view or tab, from the pictures showing the tabs;
    Card Info appears in several pictures.
  - Mark each out-of-date picture **RETAKE** in `SCREENSHOTS.md`, in both places: its row in **All pictures**
    and its entry in **How to capture each picture**, with why. The entry must be complete on its own. No
    separate to-do list. Remove the marks of pictures already retaken.
  - A new window, page or view gets its own picture: add the `<img>` to its help page, then its row and its
    capture entry, both marked **NEW** (the user takes the picture).
  - In the hand-off, list the pictures to take or retake, or say that you checked and none changed.
- Document only features that are enabled in the app today.
- Do not promote other tools or apps: for an import/export format of another
  app, say "already using it? import easily", one help page per supported app.

## Product facts

- Proxies and sideboard lists print smaller than real cards: at most 60 mm wide,
  83.8 mm high, printed at 100%, 9 per Letter sheet.
- Bug / feature reports by email go to BKurler-Manadesk@outlook.com. The user's
  own email address is only for identification - never put it in the app or in
  requests to other services.

## Repository map

- `com.reflexit.magiccards.core` - model, storage, import/export, Scryfall sync.
- `com.reflexit.magiccards.ui` - views, dialogs, wizards, preferences.
- `com.reflexit.magiccards_rcp` - application, workbench, What's New, splash.
- `com.reflexit.magiccards.help` - online help (Eclipse help system).
- `com.reflexit.magiccards.product` - product, release archives.
- `com.manadesk.monetization` - support dialog and Buyer view.
- `com.manadesk.mcp` - MCP server that lets AI apps read the decks and create new virtual decks and
  wishlists (never change or delete anything: keep it that way); tests in `com.manadesk.mcp.tests`
  (suite `AllMcpTests`, launcher `AllMcpTests.launch`). Tried with the Claude app (the `.mcpb` extension), the
  ChatGPT desktop app and GitHub Copilot in VS Code: check all three still connect after changing the protocol,
  the settings or the bridge.
