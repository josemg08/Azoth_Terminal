# History and restore
Closed terminals can be reopened; open ones come back at startup.
- `HistoryLog`, `HistoryEntry` (`core/History.kt`): saved data and the 200-entry cap.
- `Reopen`, `RestorePlan` (`core/Reopen.kt`): start folder, and which tabs to restore.
- `TimeAgo`: the "5 min ago" text.
- `HistoryController`: records tabs, reopen and clear.
- `HistoryStore`, `JsonFile` (`storage/`): `history.json`.
- `HistoryPanel` (`ui/history/`): the list. Its questions are in `AppDialogs`.

New saved field: add it with a default to `HistoryEntry` (old files must load), fill it in `HistoryController.record`, restore it in `TabSession` or `LookController.begin`.
Tests: `HistoryTest`, `HistoryControllerTest`.
