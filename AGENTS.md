# AGENTS.md — Isol's Cross

Guidance for AI coding agents working in this repository. The full product spec lives at `docs/SPEC.md` and is the source of truth for game rules. If this file and the spec disagree, follow the spec and flag the mismatch.

## Project Overview

Isol's Cross is a single-player roguelike dungeon crawler where combat is a crossword. Each solved word fires an action based on its type: **ATTACK** (damage), **RECOVER** (heal HP), or **MANA** (resource for skills). The MVP is **Infinite Mode**: endless floors of a branching map, each harder than the last, until the player dies.

The narrative Campaign, online leaderboards, meta-progression, daily challenges, a puzzle editor, and multiple bosses are **out of scope**. Do not build them unless asked.

## Tech Stack

| Part | Technology |
| :--- | :--- |
| JDK | 21 (used to build and run everything) |
| Game | Java + libGDX (desktop, LWJGL3 backend) |
| Developer tools | Java + Swing (slice viewer) |
| Puzzle pipeline | Python, run offline |
| Database | SQLite, embedded: `sqlite-jdbc` in Java, built-in `sqlite3` in Python |
| Build | Gradle (wrapper) |

## Repository Layout

> The layout below is the intended structure. Update this section if the actual repo differs.

```
core/        Game logic and rendering (libGDX, platform-independent)
lwjgl3/      Desktop launcher
tools/       Swing developer tools (slice viewer)
pipeline/    Python puzzle ingestion and slicing
assets/      Art, audio, fonts, and runtime data (balance, strings, generated content.db)
data/raw/    Raw source puzzles (git-ignored, never committed)
docs/        SPEC.md and other design docs
```

Suggested packages under `core/`: `puzzle`, `combat`, `map`, `inventory`, `shop`, `run`, `save`, `ui`.

## Commands

> Confirm these against the Gradle setup and fix them here if they differ.

```bash
./gradlew lwjgl3:run      # Run the game
./gradlew test            # Run all Java tests
./gradlew lwjgl3:jar      # Build a runnable desktop jar
./gradlew tools:run       # Launch the Swing slice viewer

cd pipeline
python -m pytest          # Run pipeline tests
```

Run the relevant tests before finishing any task.

## Core Modules

| Module | Responsibility |
| :--- | :--- |
| `PuzzleEngine` | Grid state, cursor, word submission and validation, intersections, auto-completion, action-type assignment |
| `CombatManager` | HP, Shield and decay, mana, enemy Action Counter, Brain Freeze events, grid exhaustion, boss phases |
| `MapGenerator` | Floor DAG generation within composition limits |
| `InventorySystem` | Equipment, relics, potions, skills; passive event hooks |
| `ShopSystem` | Shop inventory and pricing |
| `RunManager` | Floor progression and scaling, score, run summary, local best records |
| `SaveSystem` | Autosave after each node and at floor start; seeded combat resume |
| `ContentStore` | Read-only queries on `content.db` (grids, words, clue bank) |
| `RecordStore` | Reads and writes `player.db` (runs, solve log, best records) |

Passive effects plug in through event hooks (`onWordComplete`, `onWordFailed`, `onLetterTyped`, `onTurnStart`, `onEnemyAttack`). Add new item and relic behavior as hook handlers rather than special cases inside the combat code.

## Game Rules Agents Must Preserve

These are easy to break accidentally. Changing any of them is a design decision: ask first, and update `docs/SPEC.md` if the change is approved.

**Moves and the enemy counter**
- The combat screen has skill buttons and clickable top-bar potions, but no hint buttons (spec §3.2); the rules below for hints and idle assist stay in the engine but are inactive. Outside combat only the Healing Potion can be drunk.
- Each of these decrements the enemy Action Counter by 1: submitting a word (right **or** wrong), using a skill, drinking a potion.
- A word whose cells all become locked without being submitted (by solved crossing words, hints, or letter feedback) auto-completes. It is **not** a move and fires at 50% output.
- Using a hint is **not** a move and costs no mana. Hints escalate per word: easier clue, then the first letter, then one random letter per hint. Charges refresh each combat and each boss phase.
- Idle assist: after the difficulty's idle time with no word solved, the next hint is free, even at 0 charges. Solving a word or using the free hint resets it.
- All timers (idle assist, Swift) pause while the game is paused or a menu or tooltip is open.
- When the counter reaches 0, the enemy acts and the counter resets to that enemy's interval.

**Submitting words**
- A word is submitted when its last empty cell is filled and the player confirms (Enter).
- Correct: letters lock and the action fires. Wrong: letters in the right position lock (per-letter feedback), the rest clear, and Brain Freeze events roll from enemy traits, tiles, and gear (default: nothing happens).

**Output formula**, applied in this order:
```
output = (word length × base stat + flat bonuses)
         × (2 if the word crosses a Critical Tile, else 1)
         × (1 + 0.25 × solved crossing letters)
         × (1.25 if Swift, else 1)
         × (0.5 if auto-completed, else 1)
```
Swift applies only on the Pilgrim and Acolyte difficulty levels: the word was solved within 10 s of the previous solve or grid load, and received no hint.
Flat bonuses (e.g., Thesaurus Blade's +5) are added before any multiplier.

**Action types**
- RECOVER heals HP only. Shield comes only from relics and armor, and decays after each enemy attack.
- Types are assigned at encounter load, never stored in puzzle data. Every grid has at least one word of each type.

**Grids and combat flow**
- If all words are solved and the enemy lives, load a new grid of the same tier. HP, mana, Shield, and the counter carry over.
- No grid repeats within a run.
- The Floor Boss has 3 phases, each with its own HP and a fresh grid.
- Locked cells must always unlock on their own after a set number of moves. Never make a cell's unlock depend on completing a word that passes through it; that deadlocks the grid.
- Deadlock guard: if every unsolved word contains a Locked cell, all locks open at once (the player could otherwise have no legal move).

**Runs**
- Everything (HP, gold, potions, gear, relics, skills) carries over between floors. Mana resets each combat.
- Equipment can be swapped any time outside combat.
- Difficulty (five preset levels) is chosen at run start and locked for the run. Best records are kept per level.
- Three save slots, one run each, managed from the Descents screen. A slot's save is deleted when its run ends.

## Data & Configuration

- **Balance values live in data files** (e.g., `assets/data/balance.json`), never hard-coded. Starting values are in spec §9.
- **Code uses mechanical names; players see setting names.** Keep player-facing text in a strings file (libGDX `I18NBundle`). For example, code says `mana` and `Campfire`; players see "Faith" and "Shrine." The mapping is in spec §10.3.
- **Databases** (spec §5.6). `content.db` holds `puzzles`, `words`, and `clue_bank`; the pipeline generates it and the game opens it read-only. `player.db` holds `runs`, `solve_log`, and the `best_records` view; the game writes it in the per-user data folder. Puzzle rows never store action types.
- All SQL lives in `ContentStore` and `RecordStore`. Always use `PreparedStatement` with bound parameters; never build SQL by string concatenation.
- Schema changes bump `PRAGMA user_version` and ship a forward migration. Never drop or wipe player data in a migration.
- Tests use in-memory SQLite (`jdbc:sqlite::memory:`), never the real database files.

## Randomness & Saving

- Route **all** randomness through the run's seeded RNG. Never call `Math.random()` or create unseeded `Random` instances.
- Resuming an interrupted combat must reproduce the same grid and the same random outcomes, so players can't quit to reroll a fight. Add a test whenever new randomness is introduced.
- Read time through an injectable clock, never `System.currentTimeMillis()` or `System.nanoTime()` directly, so Swift and idle-assist timing can be tested.
- Every solved word is logged to `solve_log` in `player.db`: seconds, wrong guesses, hints used, and whether Swift applied (spec §3.8). This data stays local and is never sent anywhere.

## Puzzle Pipeline Rules

A slice is valid only if all of these hold, and each needs a test:
- Every word lies fully inside the bounding box.
- Every horizontal or vertical run of 2+ letters has a clue.
- No clue references another entry (e.g., "See 14-Across").
- No cell contains more than one letter.
- Clue numbers follow standard crossword numbering for the cropped grid.
- The slice is tagged with a difficulty tier (MVP: from the source puzzle's day of the week).

## Licensing — Hard Rules

The MVP prototypes with NYT crossword data, which is copyrighted.
- Never commit raw NYT data or generated NYT slices to a public repository. Keep them under `data/raw/` and other git-ignored paths, including `assets/data/content.db`.
- Never bundle NYT-derived content in a build intended for distribution.
- The release pipeline (spec §5.5) replaces this content with generated grids and WordNet or original clues. Keep the `content.db` schema identical so the game code doesn't change.

All art, sound, and UI are original. Don't add third-party assets, fonts, or libraries without checking that their license allows commercial use, and note the license in the PR.

## Accessibility

- Never communicate meaning by color alone. Every action type always shows both its icon and its cell pattern.
- Colorblind palettes (protanopia, deuteranopia, tritanopia) are color sets in code or data, switchable in settings.

## Working Conventions

- **Java only.** Write all game and tool code in Java 21; prefer modern features (records, pattern matching, `var`) where they make code clearer. Don't add Kotlin or other JVM languages unless explicitly asked.
- Keep changes small and focused on one task.
- Add or update tests for any rule change, especially the output formula, counter logic, slicer validity, and seeded resume.
- Don't implement out-of-scope features or "future-proof" for the Campaign beyond what a task asks for.
- When a task conflicts with the spec or would change a rule listed above, stop and ask instead of guessing.
