# Tabs (`core/`, `app/`, `ui/tabs/`)
One terminal per tab; pinned tabs stay on the left.
- `TabList`, `TabTitle` (core): order, pinning, closing rules; the tab's name.
- `DragReorder` (core): drag distance to target slot, and how neighbours shift.
- `TabSession`: live terminals for the list; open, duplicate, close.
- `BusyTracker`: which tabs are working.
- `TabsController`: facade, including the confirm for pinned tabs.
- `TabBar`, `TabCell`, `TabMenus.kt`, `TabDrag.kt`, `PulseDot`: drawing and pointer handling.
- `TabHost`: keeps every terminal view alive, shows the active one.

New menu action: add it in `TabMenus.kt`, then `TabsController`, `TabSession`, and the rule in `TabList`.
Tests: `TabListTest`, `TabMoveTest`, `DragShiftTest`, `TabSessionTest`.
