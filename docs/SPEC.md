# Isol's Cross — Product Specification

**Working title:** Isol's Cross (formerly "Crossword RPG") · **Status:** Draft v2.0 · **Genre:** Roguelike dungeon crawler / word-puzzle RPG · **Scope:** Single-player 2D MVP

---

## 1. Product Overview

### 1.1 Executive Summary

Isol's Cross is a single-player roguelike dungeon crawler in which combat is played on a crossword grid. Players move through a branching dungeon map and defeat enemies by solving intersecting words. Each word slot carries a combat action (attack, recover, or mana), and grid modifiers plus equipped gear determine how much each word is worth.

**Game modes.** The MVP is **Infinite Mode**: an endless descent through floors that grow harder each time, with no story. A run ends when the player dies and is measured by the deepest floor reached and a score (§4.4). A narrative **Campaign** of 10+ floors with multiple endings (§10.4) follows after the MVP and reuses the same combat, map, and progression systems. Both modes use the setting's names and art (§10.3).

### 1.2 Core Value Proposition

- **Tactical wordplay.** Every word slot has an immediate combat role, so players choose which word to solve next based on what they need to survive, not just which clue they know.
- **Replayability.** A procedurally generated branching map of combat, shop, campfire, and risk/reward nodes produces different build synergies and routing decisions on every run.
- **Data-driven content.** Encounters are generated rather than hand-authored, yielding thousands of grids. The MVP slices grids from an archive of published crosswords for internal prototyping (§5.1); release builds use original generated grids and licensable clues (§5.5).

### 1.3 Platform & Audience

- **Platform:** Java desktop. The game is built with **libGDX**; internal developer tools (e.g., the slice viewer, §5.4) are built with **Swing**.
- **Assets:** All art, sound, and UI assets are original, built in-house.
- **Data:** Two local, embedded SQLite databases: one for puzzle content, one for player history (§5.6).
- **Audience:** Fans of deckbuilding roguelikes (*Slay the Spire*) and word-combat games (*Bookworm Adventures*, *Letter Quest*).

### 1.4 MVP Success Criteria

1. A standard combat encounter averages 60–120 seconds at the default difficulty (Priest, §4.7).
2. Each floor (6–8 nodes ending in the Floor Boss) takes 15–20 minutes to clear.
3. The slicer produces zero unsolvable or soft-locked sub-grids. A valid sub-grid means: every word sits fully inside the bounding box, every run of 2+ letters has a clue, no clue references a word outside the slice, and no cell holds more than one letter.

---

## 2. Core Gameplay Loop

1. **Navigate.** Choose the next available node on the floor map.
2. **Resolve the encounter.**
   - *Combat:* Solve clues to deal damage, heal, and generate mana. Win by reducing enemy HP to 0; the run ends if player HP reaches 0.
   - *Non-combat:* Buy at a Shop, rest or re-forge at a Campfire, or take a risk at a Mystery/Chest node.
3. **Collect rewards.** Gold, potions, equipment (weapon, armor, accessory), passive relics, and active skills. Equipment can be swapped at any time outside combat.
4. **Descend.** Defeating the Floor Boss opens the next floor, which is harder (§4.3). The run continues until the player dies.

---

## 3. Combat & Puzzle Mechanics

### 3.1 Grid Scaling by Encounter Tier

| Tier | Grid | Words | Target duration | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| Standard enemy | 5×5 or 6×6 | 4–6 | 1–2 min | Fast tactical skirmish |
| Elite / Mimic | 7×7 or 8×8 | 6–10 | 3–5 min | Tests resource and hazard management |
| Floor Boss | 3 phases, each a fresh 6×6 or 7×7 grid | 5–8 per phase | 6–10 min | Multi-phase endurance fight that rewards a complete build |

**Grid exhaustion.** If every word on the grid is solved and the enemy is still alive, a new grid of the same tier loads and combat continues. Player HP, mana, Shield, and the enemy's counter carry over.

**Boss phases.** Each phase has its own HP pool. Depleting it ends the phase and loads the next phase's grid. Later phases may add hazard tiles.

### 3.2 Turns, Submissions & Pacing

- **Enemy Action Counter.** Combat is move-based, not real-time. Each enemy shows a countdown (e.g., "Attacks in 3 moves"). When it reaches 0, the enemy acts and the counter resets to that enemy's interval.
- **What counts as a move.** Each of the following decrements the counter by 1:
  - Submitting a word, whether right or wrong.
  - Using an active skill.
  - Drinking a potion.
- **Action row.** The combat screen has a bottom row of skill buttons. Potions are drunk by clicking them in the top bar, each counting as a move. There are no hint buttons, so hints cannot be used during combat; the engine rules for them (§3.8 idle assist, §4.7 hints) are kept but unreachable from the UI. Systems that now do nothing in a fight: hint charges and idle assist.
- **What doesn't count.** Using a hint (§4.7) and auto-completing a word are never moves.
- **Submitting a word.** A word is submitted when the player fills its last empty cell and confirms (Enter). Correct words lock their letters and fire their action. On an incorrect word, letters in the right position lock in place (per-letter feedback) and the rest clear, so every guess makes progress.
- **Brain Freeze (wrong guess).** Besides costing a move with no action, a wrong guess *may* trigger a random event. By default nothing happens; the chance and the event pool come from three sources:
  - **Enemy traits** (e.g., a Taunting enemy heals when you miss).
  - **The tiles the guess touched** (e.g., a wrong guess through a Cursed Tile triggers its curse).
  - **Equipped gear and relics** (e.g., a risk/reward relic that adds events in exchange for higher output).
- **Auto-completed words.** If every cell of a word becomes locked without the word being submitted (by solved crossing words, hints, or letter feedback), it completes automatically at reduced output (§9). This does not count as a move.

### 3.3 Word Actions

Every Across and Down slot is assigned one action type when the encounter loads. Types are not stored in the puzzle data (§5.2), so the same grid can be reused across runs and equipped gear can shift the distribution.

| Color | Type | Effect | Icon |
| :--- | :--- | :--- | :--- |
| Red | `ATTACK` | Damage = word length × Base Attack | Sword |
| Green | `RECOVER` | Heals HP = word length × Base Defense | Heart |
| Blue | `MANA` | Generates mana for active skills (§9) | Droplet |

**Shield.** Green words heal HP only. Shield comes from relics and armor. It absorbs incoming enemy damage and decays partially after each enemy attack. The base decay rate is in §9; armor can improve retention.

### 3.4 Grid Modifiers & Hazards

- **Critical Tile (2×).** Doubles the output of any word passing through the marked cell.
- **Intersection Combo.** +25% output per crossing letter already solved by another word.
- **Hazard / Curse Tiles.** Elites and Bosses can lock or curse tiles. Example: a *Burn Tile* deals damage to the player when filled, unless neutralized by a Green (`RECOVER`) word.

**Output formula** (multiplicative):

```
output = (word length × base stat + flat bonuses)
         × (2 if the word passes through a Critical Tile, else 1)
         × (1 + 0.25 × solved crossing letters)
         × (Swift multiplier, if applicable, §3.8)
         × (auto-complete multiplier, if applicable)
```

Flat bonuses from equipment and relics (e.g., Thesaurus Blade's +5) are added before any multipliers.

### 3.5 Combat UI & Controls

- **Input.** Mouse click-to-select and keyboard typing, with the cursor auto-advancing along the active word. Tab or Space toggles Across/Down; Enter submits.
- **Clue sync.** Selecting a cell highlights its word slot and scrolls to and highlights the matching clue in the Across/Down panel.
- **Action preview.** Hovering or selecting a slot shows its action icon and projected output, including modifiers.

### 3.6 Accessibility

- **Color is never the only signal.** Every word slot always shows its action icon, and its cells always carry a distinct pattern (proposed: diagonal hatching for Attack, dots for Recover, waves for Mana).
- **Colorblind palettes.** Settings offer alternative palettes for protanopia, deuteranopia, and tritanopia.

### 3.7 Onboarding

- **Guided first fight.** The first combat of a player's first run is scripted against a Bone Acolyte (§4.5) on a hand-picked tier-1 grid. Prompts walk through typing and navigation, word colors and actions, the enemy counter, and what a wrong guess costs. It can be skipped, and replayed from the menu.
- **Tooltips.** The first time the player meets any new element (a node type, hazard tile, relic, skill, or Blasphemy event), a short tooltip explains it. Tooltips can be turned off.

### 3.8 Flow & Anti-Stall

Crossword solving tends to stall: the counter only moves when the player acts, so a stuck player faces a frozen screen with nothing pushing them forward. These systems keep combat moving without adding a punishing timer.

- **Per-letter feedback.** A wrong guess locks the letters that were in the right position and clears the rest (§3.2), so every guess makes progress and trying is better than waiting.
- **Idle assist.** *(Inactive: no Hint button in combat, §3.2.)* If the player goes too long without solving a word, the Hint button glows and their next hint is free, even with no charges left. The wait depends on difficulty (§9). Solving a word or using the free hint resets the timer.
- **Swift bonus (Pilgrim and Acolyte only).** A word solved within 10 seconds of the previous solve (or of the grid loading) gets +25% output. Words that received a hint don't qualify. This rewards flow on the easier levels, where fast solving is realistic. Higher levels have no Swift bonus, so careful thinking is never penalized there and nothing in them depends on real time except idle assist.
- **Solve-time logging.** Every solved word is recorded in `player.db` (§5.6) with the seconds taken, wrong guesses, hints used, and whether Swift applied, so pacing is measured in playtests rather than guessed. The data stays on the player's machine.

All timers pause while the game is paused or a menu or tooltip is open.

---

## 4. Roguelike Map & Progression

### 4.1 Branching Dungeon Map

Each floor is a procedurally generated directed acyclic graph (DAG) with 3–4 parallel paths that converge on a single Floor Boss node.

**Floor composition.** Each path from the start to the boss has 6–8 nodes including the boss, generated at random within these limits: 2–4 Combat, 1–2 Elite, exactly 1 Shop, 1 Campfire, and 0–1 Mystery/Chest. The first node is always a Combat, and Elites never appear in the first two nodes.

| Node | Icon | Description |
| :--- | :--- | :--- |
| Combat | Skull | Standard fight. Awards gold and sometimes a potion. |
| Elite | Horned skull | Tougher enemy with grid hazards. Guarantees a relic or rare equipment drop. |
| Shop | Coin bag | Spend gold on potions, equipment, and relics (prices in §9). |
| Campfire | Flame | Choose one: **Rest** (restore a share of max HP), **Re-forge** (upgrade one equipped item, §4.2), or **Pray** (learn a random skill the player doesn't have; offered only while one remains). |
| Mystery / Chest | ? | Trapped Chest event (below). The only Mystery event in the MVP. |

**Trapped Chest outcomes**

| Chance | Outcome |
| :--- | :--- |
| 50% | Opens safely: high-tier loot or gold |
| 30% | Trap: lose 15% of max HP, or start the next combat with cursed tiles |
| 20% | Mimic: immediate Elite battle with bonus rewards |

### 4.2 Equipment, Relics, Skills & Potions

**Starting loadout.** Each run starts with empty equipment slots (base stats only), no relics, no potions, no gold, and one active skill chosen from the three.

**Equipment (3 slots).** Swappable at any time outside combat.

| Slot | Modifies | Example |
| :--- | :--- | :--- |
| Weapon | `ATTACK` scaling and damage effects | *Thesaurus Blade:* words of 6+ letters deal +5 bonus damage |
| Armor | `RECOVER` scaling and Shield retention | *Penitent's Mantle:* Shield decays 25% instead of 50% after each enemy attack; Green words of 5+ letters also grant +3 Shield |
| Accessory | `MANA` generation and intersection bonuses | *Rosary of Crossings:* Intersection Combo is +35% per crossing letter instead of +25%; Blue words grant +1 extra mana |

**Re-forge.** At a Campfire, the player picks one equipped item and chooses either **Strengthen** (its primary bonus becomes 50% stronger, rounded up) or **Inscribe** (it gains one random secondary effect from a small pool). Each item can be re-forged up to twice.

**Relics.** Passive global modifiers that alter puzzle rules, with no limit on how many a player can hold.

| Relic | Effect |
| :--- | :--- |
| *Vowel Stone* | Every completed word containing 3+ vowels grants +2 Shield |
| *Saint's Knucklebone* | The first wrong guess in each combat doesn't advance the enemy counter |
| *Cracked Censer* | Solving a word through a Critical Tile also heals 2 HP |

**MVP item pool.** Thesaurus Blade, Penitent's Mantle, Rosary of Crossings, and the three relics above make up the six MVP items.

**Active skills.** Each use counts as a move. The player chooses one at the start of a run and finds the others as Elite drops, Shop purchases, Campfire prayers, or Mystery/Chest loot. Once all three are owned, skills stop appearing as rewards.

| Skill | Cost | Effect |
| :--- | :--- | :--- |
| Reveal Letter | 1 mana | Reveals one random empty cell |
| Clue Reroll | 1 mana | Replaces the current clue with an alternate clue from the clue bank (§5.1, step 3) |
| Cross-Slash | 3 mana | Fills one intersecting letter and deals splash damage to the enemy |

**Potions.** One-use consumables, drunk by clicking them in the top bar. In combat each use counts as a move. Outside combat only the Healing Potion can be drunk, and not at full HP.

| Potion | Effect |
| :--- | :--- |
| Healing Potion | Restores HP |
| Mana Potion | Grants mana |
| Reveal Potion | Reveals random empty cells |

### 4.3 Floor Scaling (Infinite Mode)

Each new floor raises difficulty on three axes (values in §9):

- **Enemy stats.** Enemy HP and damage increase every floor.
- **Clue difficulty.** Every grid carries a difficulty tier (§5.2), and deeper floors draw from harder tiers.
- **Hazards.** Hazard tiles appear more often and on more enemy types.

Grid sizes stay fixed per encounter tier, and no grid repeats within a run. The MVP has one Floor Boss, reused on every floor and scaled by these rules; additional bosses are post-MVP.

### 4.4 Run End & Score

When the player dies, a run summary shows the difficulty level, the deepest floor reached, and the run's score with a breakdown. Every run is recorded in `player.db` (§5.6), and best depth and best score per difficulty level are read from it. There are no online leaderboards in the MVP. Scoring values are in §9.

### 4.5 Enemy Roster (MVP)

Stats below are floor-1 values and scale per §4.3. Enemy traits are the MVP's source of Brain Freeze (Blasphemy) events.

**Standard enemies**

| Enemy | HP | Damage | Counter | Trait |
| :--- | :--- | :--- | :--- | :--- |
| Bone Acolyte | 22 | 5 | 3 | None. Used in the guided first fight. |
| Hollow Pilgrim | 20 | 3 | 2 | Fast: attacks often for less damage. |
| Whispering Shade | 22 | 5 | 3 | On a wrong guess, 50% chance to place a Burn Tile on a random empty cell. |
| Taunting Gargoyle | 28 | 6 | 4 | Slow and sturdy. On a wrong guess, heals 4 HP. |

**Elites**

| Enemy | HP | Damage | Counter | Trait |
| :--- | :--- | :--- | :--- | :--- |
| Fallen Censor | 50 | 7 | 3 | Starts with 2 Burn Tiles; each wrong guess adds another (max 4). |
| Heretic Scribe | 45 | 7 | 3 | Locks 2 empty cells at the start, and another after every third attack. Locked cells can't be typed and unlock on their own after 3 moves. |

**Mimic.** Uses the Mimic stats in §9 and one of the two Elite traits, chosen at random.

**Floor Boss: The Last Bishop** (name proposed). Each phase has 35 HP on a fresh 6×6 or 7×7 grid and changes the attack pattern.

| Phase | Pattern | Damage | Counter |
| :--- | :--- | :--- | :--- |
| 1 — Sermon | Steady attacks | 8 | 3 |
| 2 — Litany | Rapid, lighter attacks | 5 | 2 |
| 3 — Anathema | Slow, heavy attacks; each attack also places a Burn Tile on a random empty cell | 14 | 4 |

### 4.6 Between Floors & Saving

- **Carry-over.** HP, gold, potions, equipment, relics, and skills all carry over between floors. Mana resets at the start of every combat as usual. Descending does not heal.
- **Autosave.** The run autosaves after every resolved node and when a new floor begins. Quitting mid-combat resumes at the start of that combat with the same grid and the same random outcomes, so quitting can't be used to reroll a fight. There are three save slots, one run each; a slot is chosen from the Descents screen when continuing or beginning a run, and can be deleted there. A slot is also deleted automatically when its run ends. A save from the earlier single-slot version becomes slot 1.

### 4.7 Difficulty Levels

Crossword solving, not combat, is the main pacing risk: if players stall on clues, nothing else in the game gets a chance to work. Difficulty therefore controls how hard *solving* is. The player picks one of five preset levels when starting a run, and it stays locked for that run. Values are in §9.

- **Clue difficulty.** Shifts which difficulty tiers each floor draws its grids from.
- **Hints.** Sets how many hint charges the player gets per combat.
- **Idle assist.** Sets how long a player can go without solving a word before their next hint becomes free (§3.8).
- **Swift bonus.** Enabled on Pilgrim and Acolyte only (§3.8).
- **Enemy speed.** Adjusts every enemy's counter interval.
- **Score.** Multiplies the run's final score, so easier runs still count but score less.

**Hints.** *(Inactive: the combat screen has no Hint button, §3.2.)* A Hint button in the combat HUD spends one charge on the selected word. Hints cost no mana and are not moves. Each word's hints escalate:

1. **First hint:** shows an alternate, easier clue for the word, drawn from the clue bank (§5.1).
2. **Second hint:** reveals the word's first letter.
3. **Third and later:** each reveals one random empty letter.

Revealed letters lock like solved letters. Charges refresh at the start of every combat and every boss phase. Hints are a limited safety net; the Clue Reroll and Reveal Letter skills remain the build-based way to get the same help without a per-combat limit.

---

## 5. Technical Architecture & Data Pipeline

### 5.1 Puzzle Ingestion Pipeline (MVP only)

> **Internal use only.** This pipeline uses copyrighted NYT puzzle content. It exists to prototype and playtest the MVP, and no build containing its output may be distributed publicly. It is replaced by the release pipeline in §5.5.

Raw 15×15 puzzles from the [NYT Crosswords JSON repository](https://github.com/doshea/nyt_crosswords.git) are processed offline by a Python pipeline into `content.db`, an SQLite database (§5.6).

1. **Content filtering**
   - Reject slices containing cross-referenced clues (e.g., "See 14-Across"). Filtering per slice rather than per puzzle keeps far more of the dataset usable.
   - Exclude proper-noun-heavy clues, heavy US-centric trivia, and obscure multi-word abbreviations.
   - Exclude cells containing more than one letter (rebus squares).
2. **Sub-grid slicing**
   1. Parse the full solution grid into an adjacency graph of intersecting words.
   2. Extract connected subgraphs of 4–6 words (5×5/6×6) or 6–10 words (7×7/8×8) that fit entirely within the target bounding box.
   3. Black out every cell not belonging to a selected word, then reject any slice where this leaves an unclued run of 2+ letters.
   4. Renumber clues relative to the cropped grid using standard crossword numbering.
   5. Tag each slice with a difficulty tier from its source puzzle's day of the week, since NYT puzzles get harder from Monday to Saturday: Monday–Tuesday = 1, Wednesday = 2, Thursday and Sunday = 3, Friday–Saturday = 4.
3. **Clue bank.** Store every clue in the archive in the `clue_bank` table, indexed by answer. Clue Reroll draws an alternate clue for the same answer from another puzzle, preferring shorter or more frequently used clues.

Boss phases reuse 6×6 and 7×7 slices, so no larger slicing is required.

### 5.2 Encounter Schema

This is the logical shape of one encounter, shown as JSON for readability. In practice it is stored in the `puzzles` and `words` tables of `content.db` (§5.6).

`#` marks a black cell. `grid_size` is `[rows, cols]`; `row` and `col` are zero-indexed. `difficulty` is the clue difficulty tier, from 1 (easiest) to 4. Action types are assigned at runtime (§3.3) and are not stored here.

```json
{
  "puzzle_id": "nyt_1998_04_12_sub01",
  "grid_size": [5, 5],
  "difficulty": 1,
  "layout": [
    ["C", "A", "T", "#", "#"],
    ["A", "#", "R", "U", "N"],
    ["R", "#", "E", "#", "O"],
    ["#", "#", "E", "A", "T"],
    ["#", "#", "#", "#", "#"]
  ],
  "clues": {
    "across": [
      { "number": 1, "row": 0, "col": 0, "answer": "CAT",  "clue": "Feline pet" },
      { "number": 3, "row": 1, "col": 2, "answer": "RUN",  "clue": "Sprint" },
      { "number": 5, "row": 3, "col": 2, "answer": "EAT",  "clue": "Have dinner" }
    ],
    "down": [
      { "number": 1, "row": 0, "col": 0, "answer": "CAR",  "clue": "Automobile" },
      { "number": 2, "row": 0, "col": 2, "answer": "TREE", "clue": "Oak or pine" },
      { "number": 4, "row": 1, "col": 4, "answer": "NOT",  "clue": "In no way" }
    ]
  }
}
```

### 5.3 Core Software Modules (libGDX game)

| Module | Responsibility |
| :--- | :--- |
| `PuzzleEngine` | Grid state, cursor navigation, word submission and validation, intersection detection, auto-completion, action-type assignment and resolution |
| `CombatManager` | Player and enemy HP, Shield and decay, mana, status effects, enemy Action Counter, Brain Freeze events, grid and boss-phase transitions |
| `MapGenerator` | Procedural DAG floor layouts, node probabilities (including Shop placement), encounter pools |
| `InventorySystem` | Equipment, relics, and potions; evaluates passive event hooks (`onWordComplete`, `onWordFailed`, `onLetterTyped`, `onTurnStart`, `onEnemyAttack`) |
| `ShopSystem` | Shop inventory generation and pricing |
| `RunManager` | Floor progression and scaling, score tracking, death summary, local best records |
| `SaveSystem` | Autosave after each node and at floor start; seeded resume of interrupted combats |
| `ContentStore` | Read-only queries on `content.db`: picking grids by tier and size, loading words, alternate clues |
| `RecordStore` | Writes and reads `player.db`: runs, solve log, best records |

### 5.4 Developer Tools (Swing)

- **Slice viewer.** Loads slices from `content.db`, renders the grid and clues, and flags validation failures (unclued runs, bad numbering, out-of-bounds words) for manual review.

### 5.5 Release Content Pipeline (Post-MVP)

Replaces §5.1 before any public release, so that all puzzle content is original or licensed for commercial use. It writes a `content.db` with the same tables (§5.6), so the game code does not change.

1. **Grid generator.** Fills 5×5 to 8×8 grids from an original curated word list, applying the same validity rules as the slicer (§1.4, criterion 3). Common words are not owned by anyone, so generated grids are fully original.
2. **Baseline clues from WordNet.** Clues default to definitions from Princeton WordNet, which permits commercial use provided its copyright notice and disclaimer ship with the game. These read as plain, easy clues and also give Clue Reroll its source of simpler definitions. The license must be reviewed by an attorney before release, as Princeton recommends.
3. **Hand-written clue layer.** Original clues written in-house (or commissioned from constructors) override WordNet clues, starting with the most frequently used answers. This adds wit over time without blocking release.
4. **Clue bank.** Rebuilt from WordNet and hand-written clues only, keyed by answer as in §5.1.
5. **Difficulty tiers.** Without day-of-week tags, tiers come from answer frequency (rarer words are harder) and clue source (WordNet definitions default to easier tiers; hand-written clues are tagged by their author).
6. **Dev tooling.** The Swing slice viewer (§5.4) doubles as a review tool for generated grids and clue edits.

### 5.6 Data Storage (SQLite)

The game uses two embedded SQLite databases. Each is a single local file; there is no server. Java accesses them through the `sqlite-jdbc` driver, and the Python pipeline through its built-in `sqlite3` module.

| Database | Contents | Written by | Read by | Location |
| :--- | :--- | :--- | :--- | :--- |
| `content.db` | Puzzle library and clue bank | Python pipeline (offline) | Game (read-only), slice viewer | `assets/data/`; generated, never committed |
| `player.db` | Run history and solve-time logs | Game | Game (records), playtest analysis | Per-user data folder, created on first launch |

Keeping them separate means rebuilding content never touches player history, and player data never ends up in the repository. The autosave (§4.6) stays a separate file.

**content.db**

| Table | Columns | Notes |
| :--- | :--- | :--- |
| `puzzles` | `id` (PK), `source`, `rows`, `cols`, `difficulty` (1–4), `layout` | `layout` holds the grid rows as text, with `#` for black cells |
| `words` | `puzzle_id` (FK → `puzzles`), `direction` (`across` / `down`), `number`, `row`, `col`, `answer`, `clue` | Primary key: (`puzzle_id`, `direction`, `number`) |
| `clue_bank` | `id` (PK), `answer`, `clue`, `source`, `uses` | Feeds Clue Reroll and the first hint level |

Indexes: `puzzles(difficulty, rows, cols)` for picking grids by tier and size, and `clue_bank(answer)` for alternate-clue lookups.

**player.db**

| Table | Columns | Notes |
| :--- | :--- | :--- |
| `runs` | `id` (PK), `slot` (1–3), `started_at`, `ended_at`, `difficulty`, `seed`, `deepest_floor`, `score`, `cause_of_death` | Row created at run start and completed when the run ends (death or abandon) |
| `solve_log` | `id` (PK), `run_id` (FK → `runs`), `floor`, `puzzle_id`, `direction`, `number`, `seconds`, `wrong_guesses`, `hints_used`, `swift` | One row per solved word |
| `best_records` (view) | `difficulty`, `best_depth`, `best_score` | Maximums over completed `runs`, grouped by difficulty |

`solve_log.puzzle_id` refers to a puzzle in `content.db`, so it can't be a foreign key. Analysis queries `ATTACH` content.db to join in answers and clues, for example to find which clues take players longest.

**Rules**

- Each database stores its schema version in `PRAGMA user_version`. The game migrates `player.db` forward on startup and never deletes player data.
- All SQL goes through two classes, `ContentStore` and `RecordStore`, and every query is parameterized.
- Completing a run (updating `runs` and writing its final log rows) happens in a single transaction.

---

## 6. MVP Scope & Roadmap

### 6.1 Out of Scope for MVP

- Persistent meta-progression between runs
- Multiplayer leaderboards and daily seeded challenges
- User-authored crossword editor
- Mystery events other than the Trapped Chest
- Public distribution of any build (the MVP contains NYT content)
- The release content pipeline (§5.5)
- Campaign mode and story (§10)
- Additional Floor Bosses

### 6.2 Phased Roadmap

| Phase | Name | Deliverable |
| :--- | :--- | :--- |
| 1 | Data parser | Python pipeline that filters and slices 50 playable 5×5/6×6 puzzles into `content.db`; clue bank table; Swing slice viewer reading from `content.db` |
| 2 | Combat sandbox | libGDX crossword UI, color-coded word actions with icons and patterns, one enemy with an Action Counter, HP and mana bars, Brain Freeze, grid exhaustion, hints, per-letter feedback, idle assist, Swift bonus, and the solve-time log in `player.db` |
| 3 | Map & events | Floor DAG map with Combat, Elite, Shop, Campfire, and Trapped Chest nodes; Mimic battles; hazard tiles; potions; slicing at all grid sizes with difficulty tiers, and a library of ~200 slices per difficulty tier |
| 4 | Progression, boss & Infinite Mode | 3 active skills and the starting choice, 6 equipment/relic items with Re-forge, the full enemy roster and 3-phase Floor Boss, the endless floor loop with scaling, the five difficulty levels, the run summary with depth and score, run history and records in `player.db`, autosave, the tutorial and tooltips, colorblind palettes, and the setting's names and art; completes the MVP |

---

## 7. Risks & Mitigations

| Risk | Mitigation |
| :--- | :--- |
| **Dataset licensing.** NYT puzzles and clues are copyrighted, and rights to ship them in a product are unconfirmed. This applies only to puzzle content; art, sound, and UI are original. | NYT content is limited to the internal MVP (§5.1) and never distributed; the generated `content.db` is git-ignored. Before any public release, it is fully replaced by original generated grids, WordNet clues, and hand-written clues (§5.5), with an attorney review of the WordNet license. |
| **Cultural / trivia obscurity in clues.** | Filter proper-noun-heavy clues during ingestion; Clue Reroll acts as an in-combat escape valve. |
| **Soft-lock on the final unsolved word.** | Wrong guesses advance the enemy counter, so a stuck player still takes hits and gains passive mana from them. Reveal Letter stays cheap. |
| **Pacing drag on boss fights.** | Bosses use a sequence of small grids instead of one large one; intersection multipliers accelerate damage as words chain. |

---

## 8. Open Questions

- **Floor length.** A typical floor (4 standard fights, 1 elite, a shop, a campfire, the boss) is roughly 13–24 minutes of combat before map and shop time. Validate the 15–20 minute per-floor target in playtesting.
- **Brain Freeze event pool.** The MVP enemies define a starting set (§4.5). Expand it with tile- and relic-based events as content grows.
- **Balance.** All values in §9 are starting points for playtesting.
- **Difficulty wall.** Enemies grow every floor, but the player grows only through drops and purchases. Where a strong build hits its limit is deliberately left to playtesting; tune the §9 scaling values to place it.
- **Solving pace.** The target is roughly 15–25 seconds per word at Priest. If playtests miss it, the next levers to add are pre-filled letters at grid start and foothold words, a slicer guarantee of at least two short, common answers per grid (both considered and deferred).

---

## 9. Starting Balance Values (Proposed)

These are first-pass numbers to tune in playtesting. They aim for a standard fight that one grid usually finishes, and a run where the player arrives at the boss with roughly half HP.

**Player**

| Stat | Value |
| :--- | :--- |
| Max HP | 60 |
| Base Attack | 2 (a 4-letter Red word deals 8 before modifiers) |
| Base Defense | 1 (a 4-letter Green word heals 4) |
| Mana per Blue word | 1 per 2 letters, rounded down (a 4-letter word gives 2) |
| Starting mana each combat | 1 |
| Mana cap | 10 |
| Passive mana regeneration | +1 mana each time the player takes an enemy hit |
| Potion carry limit | 3 |

**Combat rules**

| Rule | Value |
| :--- | :--- |
| Action-type distribution per grid | ~50% `ATTACK`, ~25% `RECOVER`, ~25% `MANA`; at least one of each |
| Shield decay | Lose 50% of remaining Shield (rounded down) after each enemy attack |
| Auto-completed word output | 50% |
| Swift bonus | Pilgrim and Acolyte only: +25% output for a word solved within 10 s of the previous solve or grid load; hinted words don't qualify |
| Brain Freeze event chance | 0% by default; set by enemy traits, tiles, and gear |
| Burn Tile damage | 3 when filled |
| Locked cell duration | 3 moves |

**Enemies**

| Tier | HP | Damage per attack | Counter interval | Hazards |
| :--- | :--- | :--- | :--- | :--- |
| Standard | 20–28 | 5 | 3 | None |
| Elite | 45–55 | 7 | 3 | 1–2 hazard tiles |
| Mimic | 50–60 | 8 | 3 | 1–2 hazard tiles |
| Floor Boss | 35 per phase (105 total) | 5–14, by phase (§4.5) | 2–4, by phase | Phase 3 places Burn Tiles |

**Recovery & potions**

| Item | Value |
| :--- | :--- |
| Campfire Rest | Restore 40% of max HP |
| Healing Potion | Restore 15 HP |
| Mana Potion | +3 mana |
| Reveal Potion | Reveal 2 random empty cells |

**Economy**

| Source / item | Gold |
| :--- | :--- |
| Standard combat reward | 15–25 |
| Elite / Mimic reward | 40–60 |
| Trapped Chest (safe outcome) | 50–80 |
| Potion (Shop) | 20 |
| Equipment (Shop) | 60–90 |
| Relic (Shop) | 100–140 |
| Skill (Shop) | 80 |

**Floor scaling (Infinite Mode)**

| Axis | Rule |
| :--- | :--- |
| Enemy HP | +15% of the floor-1 value per floor (floor 5 = +60%) |
| Enemy damage | +10% of the floor-1 value per floor, rounded |
| Clue difficulty | Floor 1: tier 1 · Floor 2: tiers 1–2 · Floor 3: tiers 2–3 · Floor 4+: tiers 3–4 |
| Hazards | Floor 1: Elites and Boss only · Floor 2+: standard enemies gain 1 hazard tile · Elites gain +1 hazard tile every 2 floors (max 4) |
| Gold rewards | +10% per floor, so Shop purchases keep pace |

**Score**

| Event | Points |
| :--- | :--- |
| Word solved | 1 per letter |
| Standard enemy defeated | 25 |
| Elite or Mimic defeated | 75 |
| Floor Boss defeated | 500 |
| Depth multiplier | Points earned on floor N are multiplied by N |
| Difficulty multiplier | The run's final score is multiplied by its level's multiplier (below) |

**Difficulty levels**

| Level | Clue tiers | Hints per combat | Idle assist after | Swift bonus | Enemy counter | Score multiplier |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 · Pilgrim | Tier 1 only, every floor | 5 | 10 s | On | +1 | ×0.5 |
| 2 · Acolyte | Tiers 1–2, every floor | 3 | 15 s | On | +1 | ×0.75 |
| 3 · Priest (default) | Normal floor scaling | 2 | 25 s | Off | Normal | ×1 |
| 4 · Inquisitor | Floor scaling shifted one floor ahead | 1 | 40 s | Off | Normal | ×1.25 |
| 5 · Saint | Floor scaling shifted two floors ahead | 0 | Off | Off | −1 (minimum 2) | ×1.5 |

**Items, skills & grid modifiers** (filled in during Phase 4 where §4.2 left values open; revise freely)

| Rule | Value |
| :--- | :--- |
| Strengthen | The item's primary bonus × 1.5, rounded up (Thesaurus Blade +5 → +8 → +12) |
| Primary bonus | Thesaurus Blade: the +5 damage · Penitent's Mantle: the +3 Shield · Rosary of Crossings: the +1 extra mana |
| Inscribe pool | Keen Edge: Attack words +1 damage · Warding: Recover words +1 Shield · Devotion: Mana words +1 mana · Binding: Intersection Combo +5% per crossing letter · Litany: completing a 6+ letter word heals 1 HP |
| Critical Tiles | 1 per grid, on a random letter cell |
| Cross-Slash | Fills one empty cell shared by two words; deals 6 splash damage |
| Clue Reroll | Picks the bank's best-ranked alternate (most used, then shortest) that differs from the current clue and isn't a cross-reference |
| Elite drop | One item not yet owned: a relic or equipment, 50/50 when both remain |
| Lock deadlock guard | If every unsolved word contains a Locked cell, all locks open at once |

---

## 10. Setting & Lore

The setting's names and art apply to both modes. The story (§10.4) belongs only to the Campaign, which is built after the MVP; Infinite Mode has no narrative.

### 10.1 Premise

In a world whose faith holds that words carry divine power, Saint Isol sealed an old god, one older than the faith itself, beneath a great cathedral by speaking a single holy word. The place where the seal holds is marked by Isol's Cross. Isol was a true saint, and the faith's account of the sealing is genuine.

Generations later, several of the faith's saints departed, and the church split in a schism. It has since collapsed entirely; only its ruins remain. With no one left to tend it, the seal is failing. The player is a lone pilgrim who descends through the buried cathedral and its catacombs toward it.

### 10.2 The Faith

- **Fictional by design.** The religion is original and not modeled on any real faith, so the game can explore zealotry, heresy, relics, and schism without reading as commentary on a real religion.
- **Core belief.** Language is sacred. Words have power, and speaking the wrong word is blasphemy.
- **Isol's Cross.** The faith's symbol is two words intersecting at a single shared letter, which is literally a crossword intersection. It serves as the game's logo, a central lore object, and a visual link to the core mechanic, and it is deliberately distinct from Christian cross imagery.

### 10.3 Terminology (All Modes)

Player-facing names follow the setting in both Infinite Mode and the Campaign. This spec keeps the mechanical names.

| Mechanical name (this spec) | Player-facing name |
| :--- | :--- |
| Mana | Faith |
| Campfire | Shrine |
| Shop | Pilgrim Merchant |
| Mystery / Trapped Chest | Sealed Reliquary |
| Brain Freeze (wrong guess) | Blasphemy |
| Relics | Relics: saints' relics, blessed or cursed |
| Hazard / curse tiles | Curse tiles |
| Dungeon floors | The Catacombs, descending beneath the cathedral |
| Boss phases | Trials |

### 10.4 Campaign (Post-MVP)

- **Length.** 10+ floors with multiple endings. Uses the same floor scaling as Infinite Mode (§4.3), with authored bosses and story beats on each floor.
- **Story delivery.** A mix of short cutscenes between floors, shrines and NPCs met in the dungeon, and lore written into relic and item descriptions.
- **NPCs.** Ghosts of the departed saints, surviving pilgrims and scavengers, and remnants of the schism's factions.
- **The old god and words.** The old god feeds on blasphemy: every wrong guess strengthens it. It also speaks through the dungeon, with enemies voicing its taunts and some clues carrying its whispers. Whispered clues can be restyled or framed as its voice, but must still point accurately to the answer so the puzzle stays fair.
- **The Seal meter.** A campaign-long meter that blasphemies wear down and that other actions (such as shrine offerings) can restore.
- **Endings.** Which ending the player reaches depends on four factors together: the state of the Seal meter, choices made at key story moments, relics found or carried, and hidden words solved.
- **Hidden words (proposed mechanism).** Some grids contain marked cells. Their letters, collected across a floor, spell a hidden word, such as a departed saint's word, which the player can solve at a shrine. Each one solved adds to the ending factors.

### 10.5 Open Lore Questions

- What is the old god's name?
- What was the holy word Isol spoke?
- Why did the saints depart, and what caused the schism?
- What are the endings, and how much does each factor weigh in reaching them?
- Confirm or revise the hidden-word mechanism.

---

## Appendix — References

- MVP puzzle data (internal only): [NYT Crosswords JSON repository](https://github.com/doshea/nyt_crosswords.git)
- Release clue source: [Princeton WordNet license](https://wordnet.princeton.edu/license-and-commercial-use)
- Project inspiration: [CodeCrafters programming project ideas](https://codecrafters.io/blog/programming-project-ideas)
