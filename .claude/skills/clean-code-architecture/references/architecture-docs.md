# Architecture docs for agents

Goal: an agent finds the classes for any feature, bug or variant after reading two short files.

## Steps (one project at a time)
1. Look for an existing main doc (`ARCHITECTURE.md`). If there is one, extend it. Never make a second.
2. Place: the docs folder of the git repo that holds the code (check with `git rev-parse --show-toplevel` and
   `git check-ignore`). No repo: beside the project's `CLAUDE.md`. Existing docs outside the repo: say so, do not
   move them unasked.
3. Write from the code, not from plans or memory.
4. Check that every class and path named exists (search for each). Check length with `wc -l -w`.
5. Add one line to the project's `CLAUDE.md` pointing to the main doc.
6. Open the main doc. Report the feature docs made and what you could not verify.

Do not delete files, commit or push unless asked. Leave old plan notes; if one is stale, say so in the main doc.

## Main doc: ARCHITECTURE.md (at most 40 lines, 350 words)
```
# <Project>: architecture (start here)
Layers and which depends on which (code depends inward). Root folder for the paths below.

## Where each feature lives
| Feature | Main classes | Doc |

## How it connects
3 or 4 bullets.

## Rules for every change
- Class size limit, where rules and tests go, what is data and not code.
- A change that adds, renames, moves or removes a class updates its doc in the same change.

## Not built
```

## Feature doc: docs/<feature>.md (at most 20 lines, 180 words)
```
# <Feature> (<folder>)
What it does, one or two lines.
- `Class`: its one job. (one line per class, bullets or a table)
Change or add a variant: which class or data file, and the steps.
Not built: ...   Tests: ...        (only if there is something to say)
```

## Keep it small
- A feature that one row in the main table explains gets no doc. A small project may need only the main doc.
- Main doc links to feature docs. Feature docs link to each other only for a real dependency.
- No history, theory or repeated text.
- Public repo: no local absolute paths or private details.
