# Changelog
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versions: [SemVer](https://semver.org/).

## [Unreleased]

## [1.1.0] - 2026-12-29
### Added
- Save your own themes: Customize, New theme, name it (up to 25 characters), Save theme. It keeps the terminal colours, tab colours and icon, and any tab can pick it from the list. The ✕ next to a saved theme deletes it.
### Changed
- The tab menu says "Customize"; "New theme" is first in its list.
- Built-in themes are now Azoth default, One Half Dark, Solarized Dark and Dracula. Tabs using a removed one keep their colours.
- Internal restructure into layers (core, storage, icons, platform, term, app, ui), with tests that enforce them.

## [1.0.9] - 2026-12-28
### Fixed
- Mouse wheel: it scrolls Azoth's scrollback on the normal screen, and Claude Code's own conversation through mouse wheel reports. It never sends arrow keys, so Claude's input box no longer reacts to scrolling.
### Added
- Dark scrollbar: black track, gray thumb, per tab. On a program's full-screen view (such as Claude Code) the track is empty because the program scrolls itself.

## [1.0.8] - 2026-12-28
### Added
- Shift+Enter inserts a new line in Claude Code prompts without sending them (Enter still sends).
- Tabs show a pulsing dot, in the tab text colour and before the close button, while Claude Code or another program reports it is busy. It works on background tabs and costs nothing when idle.

## [1.0.7] - 2026-12-27
### Added
- Duplicate tab in the tab right-click menu: opens a new tab right after it, in the same folder, with the default look and a fresh shell. A pinned tab's duplicate is not pinned.

## [1.0.6] - 2026-12-27
### Added
- Colour picker: click any colour square in Customize to open a popup with a saturation/brightness square, hue slider, hex field (and an alpha slider for the icon colour), old/new preview, OK and Cancel.
### Fixed
- Mouse text selection works while Claude Code (or any program) has mouse tracking on.
- Click-to-cursor works inside Claude Code's input box and on every line of a multi-line input, in Claude Code and in PowerShell.

## [1.0.5] - 2026-12-27
### Added
- Drag a tab to reorder the tabs. Pinned tabs stay grouped on the left and a drag stays inside its group. The order is saved and restored; a plain click still selects the tab, Escape cancels a drag.

## [1.0.4] - 2026-12-27
### Fixed
- Colours that programs ask for are kept as requested (Claude Code truecolor and 256-colour, bold, dim, italic): shells now run on ConPTY and get COLORTERM=truecolor.
- The Azoth default palette uses standard ANSI colours, so a program's yellow stays yellow.
- The first prompt and all default text follow the chosen palette (no more black on white at start, no yellow PowerShell text); a palette change recolours the text already on screen.
- PowerShell command highlighting starts in the default text colour.
- A pinned tab keeps its full width and name, and the pin takes the tab icon's colour when the tab has an icon.

## [1.0.3] - 2026-12-27
### Added
- Customize > Icon: the Azoth symbol ships with the app and is offered as a ready choice (with preview), below Choose SVG..., which still opens any SVG from the PC.

## [1.0.2] - 2026-12-26
### Fixed
- The installer now creates a Start menu entry (Azoth) and a desktop shortcut, so Windows search finds the app. It upgrades 1.0.0 and 1.0.1 in place.

## [1.0.1] - 2026-12-26
### Changed
- Internal refactor, no behaviour change: Platform interface for per-OS code, key rules independent of AWT, widget, tab controller, icon code and Customize screen split into small classes, shared settings folder, JSON file and overlay window helpers.
### Removed
- Mouse debug logger.
### Fixed
- Flaky shell test made deterministic.

## [1.0.0] - 2026-12-26
### Added
- Tabs with pinning and right-click menu.
- Colour palettes and per-tab colours, tab SVG icon and background watermark.
- History panel: reopen in the same folder with the same colours; startup restore.
- Windows installer (.msi) and portable zip built by GitHub Actions.
