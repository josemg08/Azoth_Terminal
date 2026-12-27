# Azoth

Native terminal for Claude Code (tabs, colours, history). Released (see `docs/CHANGELOG.md`). Spec: `docs/spec.md`. Plan: `docs/plan.md`.
- Kotlin only (Compose Multiplatform Desktop + JediTerm + pty4j).
- Keep the core OS-neutral; Windows-specific code stays in one small platform layer.
- No Node, npm or web stack: local native only.
- Ask before installing anything or adding any dependency (pin exact versions).
- Superpowers and ponytail are in use: skills in `.claude/skills/`.
- Every release is a git tag vX.Y.Z (semver). The tag, the version in build.gradle.kts (single source: the `version` / app packageVersion) and the app's shown version must match; CI fails otherwise. Never reuse or move a tag. Use the `release` skill.

Finding code: read `docs/ARCHITECTURE.md` first, then only that feature's doc; update it when a class is added, renamed, moved or removed.

## Layers (packages under `src/main/kotlin/azoth`)
| Package | Holds | May use |
|---|---|---|
| `core` | rules, models, the `Platform` interface | nothing in azoth |
| `storage` | JSON and icon files | core |
| `icons` | SVG rasterising, bundled icons | core |
| `platform` | everything Windows-specific | core |
| `term` | JediTerm + pty4j, `TabTerminal` | core, icons |
| `app` | controllers and screen state, no UI | core, storage, term |
| `ui` | Compose windows and widgets | core, app, term, icons |
| root | `Main.kt`, `Wiring.kt` (builds the real objects) | everything |

## Code rules (checked by `ArchitectureTest` where it can be)
- Hard limit: no .kt file over 200 lines. Split at about 150; functions about 40 lines.
- Every logic class (no UI) gets a test in the same commit. Test with fakes (`FakeTerminals`, `FakePlatform`) and temp folders.
- `core` imports nothing from awt, swing, compose, jediterm, pty4j, file access or other azoth packages.
- Inject what a class needs; add an interface only for a second implementation, a test fake or a port.

## Commands (JAVA_HOME = JDK 25)
- Run: `.\gradlew.bat run` (uses the real `%APPDATA%\Azoth`; set `APPDATA` to a temp folder when experimenting).
- Build and test: `.\gradlew.bat build` (tests open real terminal windows and shells).
- Release: the `release` skill. On-screen checks before one: `docs/manual-checks.md`.
