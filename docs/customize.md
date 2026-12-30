# Colours and icons
Each tab has terminal colours, tab colours and an SVG icon, also drawn as a watermark.
- `TermColors`, `TabLook`, `Palettes`, `SvgCheck` (core): data and validation.
- `LookController`: applies and saves a tab's look (`ColorStore`) and the saved themes.
- `Theme`, `ThemeName` (core), `ThemeStore` (storage): user themes in `themes.json`.
- `ThemeNameRow`: name field and Save theme.
- `CustomizeState`, `PickerState` (app): editing rules of the two windows.
- `CustomizeScreen`, `ColorPickerDialog`, `ColorPickerHost`, `*Section` (`ui/customize/`): the windows.
- `IconImport`, `IconStore` (storage): check and copy an SVG.
- `IconRaster`, `BundledIcons` (icons): draw it; icons shipped with the app.
- `WatermarkPainter`, `WatermarkGraphics`, `AzothSettings` (term): paint in the terminal.

New palette: add it in `core/Palettes.kt` and to `all`. New bundled icon: SVG in `resources/icons/`, entry in `BundledIcons`.
Tests: `CustomizeStateTest`, `LookControllerTest`, `ColorsTest`.
