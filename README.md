# Isol's Cross

Isol's Cross is a single-player roguelike dungeon crawler where combat is a crossword. Each solved word fires an action based on its type: **ATTACK** deals damage, **RECOVER** heals HP, and **MANA** (shown in game as **Faith**) powers skills. The MVP is Infinite Mode: endless floors of a branching map, each harder than the last, until you die. Your result is the deepest floor reached plus your score.

Status: MVP complete (phases 1–4); open items are tracked in [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md). The prototype uses NYT crossword data for internal use only; see [Licensing and data](#licensing-and-data).

## Requirements

- JDK 21. The Gradle wrapper is included, so no Gradle install is needed.
- For puzzle data: git, Python ≥ 3.14 (see [`pipeline/pyproject.toml`](pipeline/pyproject.toml)), and [uv](https://docs.astral.sh/uv/).

## Quick start

Puzzle data is not in the repo. `assets/data/encounters/` and `assets/data/clue_bank.json` are git-ignored and must be generated before the game can start.

1. Fetch the raw puzzles into `data/raw/` (git-ignored; never commit them):

   ```bash
   git clone --depth 1 https://github.com/doshea/nyt_crosswords.git data/raw/nyt_crosswords
   ```

2. Generate encounters and the clue bank. This writes `assets/data/encounters/*.json` and `assets/data/clue_bank.json`:

   ```bash
   cd pipeline && uv run python -m isols_pipeline
   ```

   If you skip this step, the game exits at startup with `No encounters under assets/data/encounters/`.

3. Run the game from the repo root:

   ```bash
   ./gradlew lwjgl3:run
   ./gradlew lwjgl3:run --args=12345   # optional: fixed seed for the first fight (default is time-based)
   ```

## How to play

- Click a cell or use the arrow keys to move. Type letters; Backspace erases. Tab or Space toggles Across/Down. Enter submits a filled word.
- Every submit (right or wrong), skill use, and potion drink counts down the enemy's action counter; at 0 the enemy acts. A wrong answer keeps its letters that were in the right position and clears the rest.
- A new run starts by picking one of five difficulty levels (Pilgrim to Saint); it sets clue difficulty, hints per fight, idle assist, the Swift bonus, enemy speed, and a score multiplier. Best records are kept per level.
- The Hint button (candle) costs no move: an easier clue first, then the first letter, then one letter per hint. After a while without solving a word, the next hint is free.
- In menus, number keys `1`–`9`, `0`, and `-` pick rows. Esc opens the pause menu or closes overlays.
- The first fight is a skippable guided tutorial, replayable from the main menu. Settings include volume controls and colorblind palettes (protanopia, deuteranopia, tritanopia).

Full rules are in [`docs/SPEC.md`](docs/SPEC.md).

## Development

| Command | What it does |
|:---|:---|
| `./gradlew lwjgl3:run` | Run the game (working directory `assets/`). A development build: logs `SolveTime` lines (seconds, wrong guesses, hints per word) |
| `./gradlew test` | Run all Java tests |
| `./gradlew lwjgl3:jar` | Build a runnable jar into `lwjgl3/build/libs/` (`jarLinux`, `jarMac`, `jarWin` build platform-trimmed variants) |
| `./gradlew tools:run` | Swing slice viewer for reviewing generated encounters (optional `--args=<encounter dir>`) |
| `cd pipeline && uv run python -m pytest` | Run pipeline tests |
| `cd pipeline && uv run python -m isols_pipeline` | Regenerate encounters and the clue bank |

Pipeline options:

- `--standard-per-tier 200`: standard slices (5×5/6×6) per difficulty tier 1–4.
- `--elite-per-tier 50`: elite slices (7×7/8×8) per tier.
- `--per-puzzle 1`: slices per size class per source puzzle.
- `--seed 1`: slicing seed.
- `--workers <cpus>`: parallel workers.
- `--raw`, `--out`, `--bank`: input and output paths (defaults `../data/raw/nyt_crosswords`, `../assets/data/encounters`, `../assets/data/clue_bank.json`).

## Project layout

```
core/        Game logic and rendering (libGDX, platform-independent)
             com.isolscross.{puzzle, combat, items, map, run, save, ui, ui/art}
lwjgl3/      Desktop launcher and packaging
tools/       Swing slice viewer
pipeline/    Python puzzle ingestion and slicing
assets/      Art, fonts, i18n strings, and data/ (balance.json, enemies.json,
             items.json, run.json, palettes.json, ui.json)
data/raw/    Raw source puzzles (git-ignored)
docs/        Spec and design docs
```

Balance values and player-facing text live in data files (`assets/data/*.json`, `assets/i18n/`), not in code. Code uses mechanical names (`mana`, `Campfire`); players see setting names ("Faith", "Shrine").

## Documentation

- [`docs/SPEC.md`](docs/SPEC.md): game rules; the source of truth.
- [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md): open issues.
- [`docs/CONVENTIONS.md`](docs/CONVENTIONS.md): code conventions.
- [`AGENTS.md`](AGENTS.md): contributor and agent rules.

## Licensing and data

- NYT crossword data is copyrighted. `data/raw/`, `assets/data/encounters/`, `assets/data/clue_bank.json`, and `pipeline/output/` are git-ignored; never commit them.
- **Do not distribute local builds.** `lwjgl3:jar` and the Construo packages bundle everything under `assets/`, including generated NYT slices. Release builds will replace them with generated grids and WordNet or original clues, using the same encounter schema (spec §5.5).

### Third-party assets

- `assets/fonts/PressStart2P-Regular.ttf`: Press Start 2P by CodeMan38, from Google Fonts. SIL Open Font License 1.1 (`assets/fonts/OFL.txt`), which allows commercial use and bundling.

All other art is original. Any art or audio added must be original or licensed for commercial use, with the license noted here.

## Replacing art and audio

### Art

Pixel sprites live in `assets/art/*.sprite` (plain-text palette + pixel rows). To replace one, edit it or drop a PNG with the same name next to it (`assets/art/<name>.png` wins). Pixel art is drawn at whole-number scales with nearest filtering.

Shipped sprites (replace freely):

- Portraits, 32×32: `enemy_<id>` (plus `enemy_the_last_bishop_2`, `_3` for the boss Trials).
- Icons, 16×16: `node_*` (map), `item_*`, `skill_*`, `potion_*`, `icon_hp`, `icon_faith`, `icon_shield`, `icon_gold` (HUD). Tile marks, 12×12: `tile_burn`, `tile_lock`, `tile_critical`. `logo` (64×36) and `icon` (16×16, window and installer icons).
- Word types, drawn as **tint masks** (white/light-grey shapes, near-black outline allowed, transparent elsewhere; the game multiplies them by the active color palette so colorblind palettes keep working): `type_attack` / `type_recover` / `type_mana` (16×16 glyphs on `type_badge`, which is drawn untinted) and `pattern_attack` / `pattern_recover` / `pattern_mana` (8×8, must tile seamlessly; keep coverage around 25% so letters stay readable).

Optional slots (empty by default; the built-in flat look is used until a file exists):

- Backgrounds, stretched to 1280×720: `bg_mainmenu`, `bg_map`, `bg_combat`, `bg_shop`, `bg_campfire`, `bg_chest`, `bg_inventory`, `bg_skillchoice`, `bg_runend`.
- Nine-patch frames (border insets in `assets/data/ui.json`): `ui_panel` (menus, tooltips, prompts), `ui_button`, `ui_button_disabled`, `ui_button_active` (the selected clue), `ui_bar_frame` (drawn over the HP/Faith/enemy bars), `ui_grid_frame` (around the crossword).

Installer icons (`lwjgl3/icons/logo.icns`, `.ico`, `.png`) are rendered from `assets/art/icon.sprite`.

### Audio

No audio ships yet; every slot is silent until a file exists. Drop `.ogg`, `.mp3`, or `.wav` files named after the slot (lowercase), and they're picked up on the next launch. Volumes are in Settings (master, music, effects).

- `assets/audio/music/`: `menu`, `map`, `combat`, `elite`, `boss` (looped)
- `assets/audio/sfx/`: `type`, `correct`, `wrong`, `enemy_hit`, `player_hit`, `heal`, `faith`, `burn`, `lock`, `skill`, `potion`, `phase`, `victory`, `defeat`, `gold`, `select`
