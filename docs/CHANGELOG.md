# Changelog
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versions: [SemVer](https://semver.org/).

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
