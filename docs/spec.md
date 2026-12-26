# Azoth v1 spec

Built mainly for Claude Code. Windows first, structure OS-neutral.

## Checklist
- [ ] Default look: black background, white text.
- [x] Tabs, each with its own terminal.
- [x] Pin tabs: pinned tab has no close button, closing needs confirm, pinned tabs sit left.
- [x] Right-click tab menu (Change colors disabled until Task 5): Pin/Unpin, Change colors, Close.
- [ ] Change colors: built-in terminal palettes (the well-known ones: Campbell, One Half Dark, Tango Dark, Solarized Dark, Gruvbox Dark, Dracula, Nord, Monokai, Vintage, plus the default Azoth black/white), plus Customize screen (background, text, full 16-colour ANSI palette), per terminal, saved.
- [ ] Design: sizes follow the Fibonacci sequence (spacing, tab height, padding, font steps), from KouraiKhryseai's golden-ratio idea. Colours are terminal palettes only (no Material colour roles). Chrome stays dark.
- [x] History button lists previous terminals. Click, then "open again?", then reopen in the same directory if it still exists (else say so), with the same colours.
- [ ] Ctrl pressed repeatedly never closes the terminal or ends the shell. Ctrl+D is also blocked from ending it.
- [ ] Normal cursor movement in long input: click to place, Home/End, Ctrl+arrows.
- [ ] Normal copy/paste: Ctrl+C copies when text is selected, else interrupts. Ctrl+V pastes. Right-click pastes. No Ctrl+Shift needed.
