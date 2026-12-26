# Azoth

Native terminal for Claude Code (tabs, colours, history). Planning stage. Spec: `docs/spec.md`. Plan: `docs/plan.md`.
- Kotlin only (Compose Multiplatform Desktop + JediTerm + pty4j).
- Keep the core OS-neutral; Windows-specific code stays in one small platform layer.
- No Node, npm or web stack: local native only.
- Ask before installing anything or adding any dependency (pin exact versions).
- Superpowers and ponytail are in use: skills in `.claude/skills/`.
- Every release is a git tag vX.Y.Z (semver). The tag, the version in build.gradle.kts (single source: the `version` / app packageVersion) and the app's shown version must match; CI fails otherwise. Never reuse or move a tag. Use the `release` skill.
