---
name: release
description: Cut an Azoth release (new version, tag, publish). Use when the user says release, new version, tag or publish.
---

# Release

Every release is a git tag `vX.Y.Z`. Pushing the tag makes GitHub Actions (`.github/workflows/release.yml`) build the installer and portable zip and create the GitHub Release.

1. Confirm tests pass: `./gradlew build` (JAVA_HOME = JDK 25).
2. Pick the next semver: patch = fixes, minor = features, major = breaking.
3. Bump `version = "X.Y.Z"` in `build.gradle.kts` (the only place; packageVersion follows it).
4. Add a section to `docs/CHANGELOG.md` (Keep a Changelog, concise).
5. Commit: `git commit -am "Release X.Y.Z"`.
6. Check: `powershell -ExecutionPolicy Bypass -File scripts\check-version.ps1 vX.Y.Z` must print the version.
7. Ask the user before pushing the tag.
8. `git tag -a vX.Y.Z -m "Azoth X.Y.Z"`, then `git push origin main vX.Y.Z`.
9. Check the Actions run (ci + release) and that the Release has the .msi, the portable zip and SHA256SUMS.txt.

Never delete, move or reuse a published tag. If a release fails, fix forward with the next patch version.
