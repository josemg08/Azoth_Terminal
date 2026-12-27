# Azoth architecture cleanup plan (v2)

Source: full read of all sources at 3b1a346 (Release 1.0.9), 2026-12-27, reviewed with Opus.
Replaces v1 (in git history), which was audited at 1.0.7.

## Findings

Good already: pure rules in `core/` with tests; one `Platform` interface; one JediTerm reflection file; no file over 200 lines; build and tests green.

Problems, by impact:
1. Dependency cycles: `colors` <-> `tabs` (labels, windows, stores); `term` -> `ui` and `colors`; UI code and controllers share `tabs/`; UI and data share `colors/`.
2. Controllers cannot be tested without real shells: `TabSession` constructs `TerminalTab` itself.
3. File access in `core/` (`IconStore`, `IconImport`).
4. Mixed jobs: `AzothPanel` (colours, mouse reports, watermark, paste), `TabSession` (tabs, busy timer, shell start), `TabBar` (bar, two menus), `Main` (window, app state, six dialogs), `CustomizeScreen` (76-line function holding the editing rules), `ClickCursorHandler` (event filter and screen reading).
5. Dead code: the single-row `ClickCursor.keys(..., textEnd)` is used only by tests. Two different `DialogButton`s.
6. Docs: "Planning stage", winpty (the app uses ConPTY), unticked done work.

## Target layout

```
azoth/Main.kt, Wiring.kt   composition root: window, real objects
  core/                rules, models, Platform. No UI, OS, files, JediTerm, pty4j, other azoth packages
  storage/             files on disk            -> core
  icons/               SVG rasterising          -> core
  platform/            Windows                  -> core
  term/                JediTerm + pty           -> core, icons
  app/                 controllers, no UI       -> core, storage, term
  ui/ (tabs, customize, history)  Compose       -> core, app, term, icons
```

## Rules
- One step = one commit, `.\gradlew.bat build` green first. Behaviour unchanged.
- No new library; `gradle/verification-metadata.xml` and serialized property names unchanged.
- Commit locally only. No push, tag, version bump or release.
- Never run the app against the real `%APPDATA%\Azoth` (set `APPDATA` to a temp folder).
- Check HEAD and status before each commit; stage by name.
- Hard limit 200 lines per .kt file, split at ~150; functions ~40 lines.
- Every logic class gets a test in the same commit.

## Steps
1. **[done e916768] Packages.** `git mv` into the target layout; fix imports only. Palettes and colour field helpers to `core/`, JediTerm settings to `term/`, stores to `storage/`, controllers to `app/`, shared widgets to `ui/`. `IconStore.isSafeName` becomes a core rule. `AzothPalette` is deleted (`Chrome` and `DarkSwing` convert `Palettes.azoth`).
2. **[done affa9a1] Terminal seam + controller tests.** `term/TabTerminal` interface and `TerminalStart` parameters; `TabsController` gets a factory. Tests for `TabsController`, `TabSession`, `LookController`, `HistoryController` with fake terminals, fake clock, real stores in a temp folder.
3. **[done 289507c] Split tab logic.** `BusyTracker` out of `TabSession`; `ShellContext` (shell, home, exists, clock) replaces repeated arguments; `TabHost` moves to `ui/tabs` so `app/` holds no views.
4. **[done 45502b9] Split Customize.** `CustomizeState` (edit, reset, cancel, validity, icon choice) and `PickerState`, both tested; composables under ~40 lines.
5. **[done 0c4ee0a] Split terminal and UI pieces.** `WheelReporter`, `WatermarkPainter`, `ClickArrows` in `core` (click to arrow keys, tested without a window); delete the dead `keys` overload; `TabMenus`, `AppDialogs`, `AppRoot`; drag maths to `core`; `History.kt` and `TabList.kt` split by type.
6. **[done 301a447] OS names.** Console host process names move to `Platform`.
7. **[done 892aebd] ArchitectureTest.** Plain kotlin.test: line limit, allowed package directions, no file/UI access in core. Prove it fails once.
8. **[done 0bfe080] Docs.** `CLAUDE.md` (layers, rules, run/build/release), README Architecture, spec, plan, `docs/manual-checks.md`, `docs/architecture-audit.md`.
9. **[done] Final check.** `gradlew build createDistributable`, smoke start with a temp `APPDATA`.

## Deliberately left out
- Store interfaces, use-case classes, DI library, Gradle modules: one implementation each, tests use real stores on temp folders.
- Splitting `WatermarkGraphics` (delegation only) or `Palettes` (data).
- `TabTitle` `.exe` / backslash parsing: pure string handling, works on any OS.
- Editing Mimir: it has no git and its rules say to ask first. Azoth's skill copy stays identical; Azoth rules live in `CLAUDE.md`.
- Mac and Linux port, signing, features.
