# Azoth architecture cleanup plan

Source: read-only audit of HEAD 9a747a4 (Release 1.0.7), 2026-12-27. Run later with:
"Follow .claude/plans/architecture-cleanup.md, step by step."

## Rules for the whole plan
- Use the skills `clean-code-architecture` and `ponytail` (`.claude/skills`).
- One step = one commit. Build + tests + dependency verification green before each commit (`.\gradlew.bat build`; set `JAVA_HOME` to the Temurin 25 folder first).
- Behaviour unchanged. No new library, `gradle/verification-metadata.xml` must not change.
- Commit locally. Push or release only when the user says.
- Before step 4, re-check the "untested" list (the audit matched test names by file name and over-reports): grep each class name in `src/test`.
- Report after each step: commit id, lines before and after for touched files, tests added, what was not checked on screen.

## Step 1 — Write the rules down (10 min)
Add to Azoth `CLAUDE.md` and to `Mimir/.claude/skills/clean-code-architecture/SKILL.md` (and the Azoth copy of that skill):
- "Hard limit: no .kt file over 200 lines. Split at 150."
- "Every logic class (no UI) needs a test in the same commit."
- "core/ imports nothing from awt, swing, compose, jediterm, pty4j, java.io/java.nio file access or other azoth packages; adapters depend inward only (term, storage, platform -> core)."
Skill currently says ~150 lines; keep 150 as the warning and add 200 as the hard limit.
Done when: the three lines exist in all three files.

## Step 2 — Refresh the docs (30 min)
- `CLAUDE.md`: remove "Planning stage"; add a short layer map (core, platform, storage, term, tabs, colors, ui) and how to run/build/release.
- `README.md`: add an Architecture section (layers, dependency direction, Platform interface).
- `docs/spec.md`: tick finished boxes; add drag reorder, duplicate tab, colour picker, click-to-cursor in Claude Code, ConPTY, Platform interface.
- `docs/plan.md`: tick Task 7 (ci.yml and release.yml exist); fix "winpty" to ConPTY.
Done when: no stale statement from the audit remains (grep "Planning stage", "winpty").

## Step 3 — Put code in the right packages (45 min)
- Move `ColorStore` (colors/) and `HistoryStore` (history/) to `storage/`, next to `JsonFile`.
- Decouple `term/` from `colors/`: introduce a small settings interface in core (colours, selection, cursor) implemented by `AzothSettings`; `AzothPanel`, `AzothWidget`, `CursorGlyphPainter`, `TerminalTab`, `DarkSwing` use the interface (or receive colours as plain values).
- `tabs/TabsController`: inject the directory check (already a default argument) from `Main` instead of calling `File(it).isDirectory` in the UI package.
Done when: `grep -r "azoth.colors" src/main/kotlin/azoth/term` is empty; stores live in storage/.

## Step 4 — Add the missing tests (2 h)
Logic-heavy classes to cover (confirm each is really untested first):
- `TabSession`, `TabsController`, `LookController`, `HistoryController` (fake store, fake clock, fake shell start).
- `ClickCursorHandler`, `KeyRouter`, `SelectionOps` (real MouseEvent/KeyEvent style like `ClickCursorMouseTest`).
- `JsonFile`, `ColorStore`, `HistoryStore` (temp folder: write, read back, corrupt file, missing file, atomic replace).
- `IconStore` (hash name, cleanup).
Keep pure UI (Customize, picker, TabBar, overlays) out of unit tests; list them as manual checks in `docs/manual-checks.md` (drag, picker, Customize, overlays, real-mouse click).
Done when: every non-UI class has a test; test count goes up; build green.

## Step 5 — Take file access out of core (1 h)
- `IconStore` and `IconImport`'s file IO move to `storage/` (or take a small `FileSystem` interface in core); `SvgCheck` stays pure (no java.io).
- `core/TabList`: remove ".exe" and backslash handling; pass a title/path helper from `Platform`.
- `term/TerminalSession`: move the hardcoded `conhost.exe` / `openconsole.exe` names into `Platform` (`ignoredProcesses`).
Done when: `grep -rE "java.io|java.nio" src/main/kotlin/azoth/core` is empty.

## Step 6 — Split the big pieces (30 min)
- `TabBar` (192 lines): extract the icon raster and the tab cell into their own files; target under 150.
- `Main.kt`: split the 51-line function (window setup, app state, UI root).
- `TabSession` (116): separate shell start from tab state if the step 4 tests show mixed jobs.
Done when: no file over 150 lines, no function over 40 lines.

## Step 7 — Final check (15 min)
Re-run the audit questions: files over 200 / 150, core imports, untested logic classes, stale docs. Write the result to `docs/architecture-audit.md` with the date. Then ask the user about push/release.

## Not part of this plan
Mac and Linux port (about 6-8 days, see the estimate), signing, extra features. Do the cleanup first: step 5 and the Platform interface are what make the port cheaper.
