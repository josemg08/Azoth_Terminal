<p align="center"><img src="branding/azoth-logo.svg" alt="Azoth" width="128"></p>

<h1 align="center">Azoth</h1>

<p align="center"><b>A native terminal for Claude Code: tabs, colours, history.</b></p>

<p align="center"><img src="docs/screenshots/01-tabs.png" alt="Azoth with three tabs, one pinned with an icon and watermark" width="720"></p>

<p align="center"><img src="docs/screenshots/06-watermark.png" alt="Azoth with an SVG logo as the terminal background" width="720"><br><i>Your own SVG as a big centered background, set per tab.</i></p>

## Features
- **Tabs**, each with its own terminal. **Pin** the ones you keep.
- **Scrolling that works with Claude Code**: the wheel scrolls Claude's conversation without touching the input box, plus a dark scrollbar for the scrollback.
- **Shift+Enter in Claude Code** adds a new line to your prompt without sending it.
- **Busy indicator**: a tab pulses a small dot while Claude Code is working, also on background tabs.
- **Duplicate tab**: right-click a tab to open a new one in the same folder.
- **Colour picker**: click any colour square in Customize to pick a colour (square, hue, hex, alpha for the icon).
- **Drag to reorder**: drag a tab to move it; pinned tabs stay grouped on the left.
- **Themes per tab**: 4 built-in (Azoth, One Half Dark, Solarized Dark, Dracula) plus your own: **Customize** → **New theme** sets background, text, 16 ANSI colours, tab colours and icon, and **Save theme** keeps it for other tabs.
- **Icon and watermark per tab**: pick an SVG, it shows on the tab and faintly behind the text.
- **Programs keep their colours**: Claude Code's truecolor, 256-colour, bold and dim text show exactly as requested; palettes only set the base colours.
- **History**: reopen a closed terminal in the same folder, with the same colours. Tabs are restored on startup.
- **Safe keys**: pressing Ctrl never closes the terminal or ends the shell.
- **Normal editing**: click to place the cursor, Ctrl+C copies when text is selected, Ctrl+V and right-click paste.
- Built for **Claude Code**: native-drawn, no web view, no Node.

## Screenshots
| | |
|---|---|
| <img src="docs/screenshots/02-tab-menu.png" alt="Tab menu"><br>Right-click a tab: pin, colours, close. | <img src="docs/screenshots/03-palettes.png" alt="Palette list"><br>Pick a palette per tab. |
| <img src="docs/screenshots/04-customize.png" alt="Customize screen"><br>Customize: colours, tab, icon. | <img src="docs/screenshots/05-history.png" alt="History panel"><br>History: reopen where you left off. |

Logo files: `branding/azoth-logo.svg` and `branding/azoth-logo-mark.svg` (mark only, no disc; handy as a watermark).

## Download
Download from [GitHub Releases](https://github.com/josemg08/Azoth_Terminal/releases): a Windows installer (`.msi`) and a portable zip.

## Build from source
Needs JDK 25.
```
./gradlew.bat run
./gradlew.bat test
```

## Tech and supply chain
Kotlin, Compose Multiplatform Desktop, JediTerm, pty4j (ConPTY on Windows). Exact version pins, Gradle dependency verification and lockfile, few dependencies, no install-time scripts.

## Architecture
Dependencies point inward, and `ArchitectureTest` fails the build when one does not.
```
ui  ->  app  ->  storage, term  ->  core
platform, icons  ->  core
```
- `core`: pure rules (tabs, history, click-to-cursor, colours, safe keys) and the `Platform` interface.
- `platform`: the only Windows-specific package. Another OS means one more `Platform` implementation.
- `term`: the JediTerm and pty4j adapter. `app` sees it as `TabTerminal`, so tab logic is tested without shells.
- `app`: controllers and screen state. `ui`: Compose only.

## Status
Windows only for now. The core is OS-neutral; macOS and Linux come later. Details: [spec](docs/spec.md), [plan](docs/plan.md), [changelog](docs/CHANGELOG.md).

## Name
*Azoth* comes from the Arabic *al-zaibaq*, "the mercury". In alchemy it is the universal solvent and the animating life force. It was written with the first and last letter of the Latin, Greek and Hebrew alphabets (A and Z, alpha and omega, aleph and tav): the beginning and end of all matter, and the spiritual essence of the Great Work.
The alphabet reading is a later esoteric interpretation, not the etymology.

## License
MIT, see [LICENSE](LICENSE).
