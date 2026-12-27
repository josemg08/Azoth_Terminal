# Azoth v1 plan

> For agents: use superpowers (`.claude/skills/executing-plans`, `test-driven-development`, `verification-before-completion`) and ponytail. Do not install or add a dependency without user approval.

**Goal:** the v1 spec in `docs/spec.md`.
**Stack:** Kotlin, Compose Desktop, JediTerm, pty4j. Package root `azoth`.
**Layout:** `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `src/main/kotlin/azoth/{Main.kt, Wiring.kt, core/, storage/, icons/, platform/, term/, app/, ui/}` (layers in `CLAUDE.md`; file paths in the tasks below are as first planned), `src/test/kotlin/azoth/`.

## Task 1: Skeleton, empty window [x]
- Files: `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/*`, `src/main/kotlin/azoth/Main.kt`
- Steps: pinned Compose plugin, `application { mainClass }`, `Window { }` with black background.
- Verify: `./gradlew run` opens an empty black window; `./gradlew build` passes.

## Task 2: One terminal tab (JediTerm + pty4j + PowerShell) [x]
- Files: `term/TerminalSession.kt`, `term/TerminalView.kt`, `platform/ShellLauncher.kt`
- Steps: spawn `powershell.exe` through pty4j, embed JediTerm (Swing interop via `SwingPanel`), black/white settings.
- Verify: `./gradlew run`, type `echo hi`; output shows white on black. Test: `ShellLauncherTest` builds the right command line.

## Task 3: Safe keys, cursor, clipboard [x]
- Files: `term/KeyPolicy.kt`, `term/Clipboard.kt`, `src/test/.../KeyPolicyTest.kt`
- Steps: pure `KeyPolicy` (Ctrl+C copy if selection else interrupt, Ctrl+V paste, block Ctrl+D exit, repeated Ctrl never closes); right-click paste; click-to-place, Home/End, Ctrl+arrows.
- Verify: unit tests for `KeyPolicy`; manual: hold Ctrl and mash keys, shell stays alive; long line edits work.

## Task 4: Tabs and pinning [x]
- Files: `core/TabList.kt` (pure), `tabs/{TabBar,TabHost,TabsController,ConfirmDialog}.kt`, `TabListTest.kt`
- Steps: tab list state, new/close, pin (no close button, confirm dialog, sorted left), right-click menu (Pin/Unpin, Change colors, Close).
- Verify: tests for pin ordering and close-confirm rule; manual: open 3 tabs, pin one, it moves left and asks before closing.

## Task 5: Colours [x]
- Files: `colors/Palette.kt`, `colors/Palettes.kt`, `colors/CustomizeScreen.kt`, `colors/ColorStore.kt` (JSON in `%APPDATA%\Azoth\colors.json`), `ColorStoreTest.kt`
- Steps: built-in terminal palettes in `colors/Palettes.kt` (Campbell, One Half Dark, Tango Dark, Solarized Dark, Gruvbox Dark, Dracula, Nord, Monokai, Vintage, Azoth default; each = background, foreground, cursor, selection, 16 ANSI colours; check each value against the scheme's official source before use), customize (background, text, 16-colour palette), apply live, save per tab id. Sizes use a `Fib` helper (`ui/Fib.kt`: 2,3,5,8,13,21,34,55 dp) for spacing, padding and tab height; no Material colour roles.
- Verify: round-trip JSON test; manual: change colours, restart, same colours return.

## Task 6: History and reopen [x]
- Files: `history/HistoryStore.kt` (`%APPDATA%\Azoth\history.json`), `history/HistoryPanel.kt`, `platform/CwdTracker.kt`, tests
- Steps: record closed tabs (id, cwd, colours); history button lists them; click, "open again?", reopen in same cwd if `exists()` else show "folder no longer exists"; same colours.
- Done: the shells are started with a prompt hook (PowerShell `prompt` wrapper, cmd `PROMPT`) that prints OSC 9;9 and a title marker (`OSC 0;AZOTHCWD:<dir>`); the hook sends both, because a console layer can drop OSC 9;9 but still pass the title (the first one used here, winpty, did; the app now uses ConPTY); `core/CwdOscFilter` parses and hides all three forms (9;9, OSC 7, marker). History is `%APPDATA%\Azoth\history.json` (200 entries, one per terminal id; open tabs are restored at startup).
- Caveat: cmd and PowerShell do not report the folder. Use a PowerShell prompt hook (our startup `-Command` wraps `prompt` to emit OSC 7 / OSC 9;9) and parse it in JediTerm; cmd via `PROMPT $E]9;9;$P$E\$P$G`. Fallback: last known start folder.
- Verify: `cd` in a tab, close, reopen from history: lands in that folder; delete the folder first: message shown.

## Task 7: Packaging and CI [x]
- Files: `build.gradle.kts` (jpackage via Compose `nativeDistributions`), `.github/workflows/ci.yml`
- Steps: `packageMsi`/`packageExe`, CI runs `build` + tests on Windows, dependency verification on.
- Verify: `./gradlew packageExe` makes an installer that launches on a clean-ish profile; CI green.

## Task 8: Tab colours, SVG icon, background watermark [x]
- Files: `core/TabLook.kt` (TabLook, IconColor, TabShade), `core/Icons.kt` (IconRules, SvgCheck, IconGeometry, IconStore), `icons/IconRaster.kt` (Skia), `term/WatermarkGraphics.kt`, `colors/CustomizeScreen.kt` ("Tab" and "Icon" sections), `tabs/TabBar.kt`, tests `TabLookTest`, `IconTest`, `IconRasterTest`.
- Steps: each tab has its own tab background and text colour (active as chosen with the green underline; inactive and hover derived by `TabShade`: darker toward black, hover lifted toward the text colour). Customize gets a Tab section (two hex fields) and an Icon section (Choose SVG... via native `FileDialog`, Remove icon, icon colour `#RRGGBB` or `#RRGGBBAA`, default `#6EE86A40`). The SVG is checked (.svg, 1 byte to 512 KB, well-formed XML with an svg root, no script, no external href or url(), Skia can draw it), copied to `%APPDATA%\Azoth\icons\<sha256>.svg` and only that name is saved. `TabLook` lives in `colors.json` and `history.json` (defaults when missing, so old files load). Icon on the left of the tab name (21 dp, opaque colour). Watermark: Skia rasterises the SVG to an alpha mask, tinted with the icon colour and its alpha, cached per size and colour; drawn square, 60% of the smaller side of the terminal panel, centered, behind the text (JediTerm fills the panel and every text run with its own background, so `WatermarkGraphics` draws the picture after the first full fill and skips later fills in exactly the default background colour).
- Safety: Skia's SVG DOM draws only; it runs no scripts and fetches nothing (no resource provider is set). `SvgCheck` rejects scripts and external references anyway; DOCTYPE is allowed but external DTDs and entities are never loaded.
- Verify: unit tests (shades, hex, file rules, geometry, store dedupe/cleanup, JSON round trip incl. old format, raster tint and aspect). Manual (done on a private APPDATA): tab colours live and applied, icon in the tab and watermark, 60% square at two window shapes, icon colour change, close, reopen from History, restart restore.

## Risks
1. JediTerm look: Swing-based, less polished than native Compose; may need theming or a custom renderer later.
2. ConPTY / pty4j: native DLLs ship inside the jar and are extracted at run time; check antivirus and jpackage bundling.
3. JDK needed to build (bundled runtime when packaged).
4. Supply chain: pin exact versions, `gradle --write-verification-metadata sha256`, dependency lockfiles, few dependencies, no install-time scripts.

## What we need to install (needs user approval)
- JDK 21+ (found: Java 18.0.2 on PATH, too old; Android Studio JBR 25.0.4 exists and could be used instead, no install).
- Gradle via the wrapper (downloads Gradle 9.x on first run; KouraiKhryseai already pins 9.4.1).
- Libraries: Compose Desktop plugin, JediTerm, pty4j, a JSON library (kotlinx.serialization).
