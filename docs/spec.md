# Azoth v1 spec

Built mainly for Claude Code. Windows first, structure OS-neutral.

## Checklist
- [x] Default look: black background, white text.
- [x] Tabs, each with its own terminal.
- [x] Pin tabs: pinned tab has no close button, closing needs confirm, pinned tabs sit left.
- [x] Right-click tab menu: Pin/Unpin, Duplicate tab, Customize, Close.
- [x] Customize: New theme first, then the built-in themes (Azoth default, One Half Dark, Solarized Dark, Dracula) and the saved ones. New theme edits background, text, the 16 ANSI colours, tab colours and icon, per terminal; Save theme keeps them under a name (25 characters max) for any tab, and a saved theme can be deleted.
- [x] Design: sizes follow the Fibonacci sequence (spacing, tab height, padding, font steps), from KouraiKhryseai's golden-ratio idea. Colours are terminal palettes only (no Material colour roles). Chrome stays dark.
- [x] History button lists previous terminals. Click, then "open again?", then reopen in the same directory if it still exists (else say so), with the same colours.
- [x] Ctrl pressed repeatedly never closes the terminal or ends the shell. Ctrl+D is also blocked from ending it.
- [x] Normal cursor movement in long input: click to place, Home/End, Ctrl+arrows.
- [x] Normal copy/paste: Ctrl+C copies when text is selected, else interrupts. Ctrl+V pastes. Right-click pastes. No Ctrl+Shift needed.
- [x] Tab colours: each tab has its own tab background and tab text colour (inactive and hover shades derived from them; active keeps the green underline), edited in Customize, with live preview, Apply, Cancel and Reset.
- [x] Everything saved per tab: terminal colours, tab colours, icon and icon colour go into colors.json and history.json, and come back on reopen from History and on startup restore (older files load with defaults).
- [x] SVG icon: Customize has Choose SVG... (native dialog, .svg only, max 512 KB, checked, red message when invalid), Remove icon and an icon colour (#RRGGBB or #RRGGBBAA, default light green at 25%). The file is copied to %APPDATA%\Azoth\icons by hash; unused files are cleaned when history is cleared.
- [x] Tab icon: small (21 px) on the left of the tab name, in the icon colour, opaque.
- [x] Background watermark: the same icon, square, 60% of the smaller side of the terminal, centered, behind the text, in the icon colour with its alpha; does not affect selection, cursor, click-to-cursor or scrollback.
- [x] Drag a tab to reorder; pinned tabs stay grouped on the left.
- [x] Duplicate tab: a new default-look tab in the same folder.
- [x] Colour picker on every colour square of Customize.
- [x] Click to place the cursor also inside Claude Code's input box.
- [x] Shift+Enter adds a line in Claude Code; a dot pulses on a tab while it works; the wheel never sends arrow keys.
- [x] Shells run under ConPTY; everything OS-specific sits behind the `Platform` interface.
