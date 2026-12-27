---
name: clean-code-architecture
description: Analyse or build any code project with clean architecture, small single-responsibility classes and reusable pieces. Use when starting a code project (app, game, library, tool), reviewing an existing one, adding a feature, when a class or file is getting big, or when writing or updating the short architecture docs that help agents find code.
---

Applies to every code project. Combine with `ponytail` (shortest working code) when the project has it. Ask the Superpowers/ponytail question from `Mimir/CLAUDE.md` first for big projects.

If the project has an `ARCHITECTURE.md`, read it first, then only the doc of the feature you are changing. Its rules
(class size, who decides a split) win over the ones here.

## A. Analyse (existing project, read-only first)
1. List files with line counts. List classes and functions over ~40 lines.
2. For each big unit write its jobs in one line each. More than one job = split candidate.
3. Map the layers (below). Mark every import that points outward (core importing UI, OS or a framework).
4. Find duplicated code (same logic in 2+ places) and OS-specific code outside the platform layer.
5. Report, ranked by impact: layer leaks, top 5 offenders with a split proposal, duplication, what is already good, refactor order with a time per step. Change nothing until the user says go.

## B. Build (new project or feature)
1. Layers, dependencies point inward only:
   - **domain/core**: rules and models. Plain code, no UI, OS, file, network or framework imports. Fully unit tested.
   - **use cases / controllers**: coordinate the domain. Depend on interfaces, not concrete stores.
   - **adapters**: files, network, OS, database, framework wrappers. Implement the interfaces.
   - **UI**: shows state, sends events. No business rules.
2. Put anything OS-specific behind one `Platform` interface (shell, data folder, window theme, keys).
3. Inject dependencies (constructor arguments) so tests can pass fakes: clock, file system, home folder.
4. One responsibility per class, one reason to change. Name by the job, not "Manager", "Helper" or "Utils".
5. Write the test with the code. Keep tests green after every step.

## C. Size rules (hard triggers)
- Class over ~200 lines, function over ~40, constructor with more than ~5 dependencies, or a class that needs "and" to describe it: split before adding more.
- UI file that also does file import, parsing or validation: move that logic to core.
- Same code in 2 places: extract it once, in the lowest layer that can own it.

## D. How to split a big class
1. List its jobs. Group the methods and state by job.
2. Extract the pure job first (no UI, no I/O). Give it a clear name and a test.
3. Make the extracted class reusable: no hidden globals, takes its inputs as arguments, no reference back to the old class.
4. The old class becomes a thin facade that composes the pieces, or disappears.
5. Run the tests after each extraction. One extraction per commit.

## E. Docs for agents
- Asked for architecture docs, or finishing a new project's first features: follow `references/architecture-docs.md`.
- A change that adds, renames, moves or removes a class updates its doc in the same change.

## F. Never
- Rewrite everything at once. Small steps, tests green each time.
- Add an interface with only one implementation and no test or port reason (see `ponytail`).
- Leave dead code, debug logging or copy-pasted blocks behind.
- Touch work projects' details outside this machine (see `Mimir/CLAUDE.md` confidentiality rule).
