# Azoth: architecture (start here)
Paths are under `src/main/kotlin/azoth/`; tests in `src/test/kotlin/azoth/`. Layers depend inward:
`ui` -> `app`, `term`, `icons`, `core`; `app` -> `storage`, `term`, `core`; `term` -> `icons`, `core`; `storage`, `icons`, `platform` -> `core`. `Main.kt` and `Wiring.kt` build the real objects.

## Where each feature lives
| Feature | Main classes | Doc |
|---|---|---|
| Tabs: open, close, pin, drag, duplicate | `TabList`, `TabSession`, `TabBar` | [tabs](tabs.md) |
| History and restore | `HistoryLog`, `HistoryController`, `HistoryPanel` | [history](history.md) |
| Colours, palettes, saved themes, icon, watermark | `LookController`, `CustomizeState`, `CustomizeScreen` | [customize](customize.md) |
| Shell, folder tracking, busy dot | `TerminalTab`, `TerminalSession`, `CwdOscFilter` | [terminal](terminal.md) |
| Keys, clicks, selection, wheel | `KeyPolicy`, `ClickArrows`, `AzothWidget` | [input](input.md) |
| Another operating system | `Platform`, `WindowsPlatform` | |
| Shared windows, buttons, theme | `OverlayWindow`, `ConfirmDialog`, `Chrome`, `Fib` (all `ui/`) | |

## How it connects
- `TabsController` is the facade the UI talks to; it wires `TabSession`, `LookController`, `HistoryController` and `DialogState`.
- `app` sees a terminal only as `TabTerminal`, made by a `TerminalFactory`; tests use `FakeTerminals`.
- `AppRoot` draws `TabBar` over `TabHostView`; `AppDialogs` opens whatever `DialogState` asks for.
- Saved files live in `Platform.appDir()`, opened through `Stores`.

## Rules for every change
- No file over 200 lines (split at about 150), functions about 40. `ArchitectureTest` checks files and layers.
- Every logic class gets a test. Palettes are data: `core/Palettes.kt`.
- A change that adds, renames, moves or removes a class updates its doc in the same change.

## Not built
macOS and Linux (`TerminalSession` still sets a ConPTY flag outside `platform/`), signing. Task file paths in [plan](plan.md) are the original ones and are stale. On-screen checks: [manual-checks](manual-checks.md).
