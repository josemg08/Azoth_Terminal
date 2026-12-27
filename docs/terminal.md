# Terminal and shell (`term/`, `platform/`)
A pty4j (ConPTY) shell inside a JediTerm widget.
- `TabTerminal`: what the app needs; `TerminalTab` is the real one, with restart after exit.
- `TerminalSession`, `FilteredConnector`: the shell and its filtered output.
- `CwdOscFilter`, `EscapeRewriter` (core): folder, title and progress reports; colour escape fixes.
- `TabActivity` (core): busy from titles or progress.
- `hasChildCommand` (`ChildProcesses.kt`): is a command running.
- `ShellLauncher` (platform): picks the shell, adds the folder hook.
- `AzothWidget`, `AzothPanel`, `CursorGlyphPainter`: the widget and painting.
- `JediTermInternals`: the only reflection into JediTerm; check it on upgrades.

New shell: `ShellLauncher.candidates` and `withCwdHook`.
Tests: `TerminalSessionTest`, `CwdOscFilterTest`, `ShellLauncherTest`.
