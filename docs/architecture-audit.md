# Architecture audit, 2026-12-27
After the cleanup in `.claude/plans/architecture-cleanup.md` (start: 3b1a346, release 1.0.9).

| Check | Result |
|---|---|
| Files over 200 lines | none (`ArchitectureTest`) |
| Files over 150 lines | one test file, `TabListTest` (158) |
| Functions over 40 lines | none in `src/main` |
| `core` uses UI, OS, files or other layers | none (`ArchitectureTest`) |
| Layer cycles | none |
| Controllers testable without shells | yes (`TabTerminal`, fake in tests) |

## Still without a unit test
- Compose UI (`ui/`): see `docs/manual-checks.md`.
- Glue around JediTerm and Swing (`KeyRouter`, `SelectionOps`, `CursorGlyphPainter`, `JediTermInternals`, `TabHost`): partly exercised by the real-widget tests.
- `JsonFile`: through `HistoryStore` and `ColorStore` tests.
- `WindowTheme`: needs a real window handle.

## Seen, not changed (behaviour was to stay the same)
- Escape does not close Customize until something inside it has focus (a field, for example): the window asks for no focus. The 1.0.9 code has the same key handler.
- `colors.json` is emptied at every start and rewritten while running; `history.json` already holds the same colours. `ColorStore` could be memory only.
- Storage writes of `colors.json` throw if the disk refuses; `history.json` writes are guarded.
