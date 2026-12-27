# Keys, mouse and selection
Ctrl never exits; a click places the cursor.
- `KeyPolicy`, `InterruptGuard` (core): what each key does; when Ctrl+C is sent.
- `KeyRouter`, `AwtKeys.kt` (term): Swing keys to that policy.
- `ClickArrows`, `ClickCursor`, `ClaudeClick` (core): click to arrow keys, at a prompt and in Claude Code's box.
- `ClickCursorHandler` (term): filters mouse events, reads the screen.
- `SelectionClamp` (core), `SelectionOps` (term): select and copy real text only.
- `WheelReport` (core), `WheelReporter` (term): wheel reports for full-screen programs.
- `TerminalCells.kt`: reads screen rows.

New shortcut: `Key` and `KeyAction` in `KeyPolicy`, map it in `AwtKeys.kt`, handle it in `KeyRouter`. If Claude Code changes its input box: `ClaudeClick`.
Tests: `KeyPolicyTest`, `CtrlCWidgetTest`, `ClickArrowsTest`, `ClaudeClickTest`, `MouseWheelTest`.
