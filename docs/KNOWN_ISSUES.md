# Known Issues & Open Decisions

Tracked after Phase 4 (MVP complete). Remove entries as they are resolved.

## Issues

### Not manually verified
- Real mouse and keyboard play. Screens were exercised by driving the game's own input processor from a throwaway harness (menu, skill choice, map, guided fight, Clue Reroll, victory, inventory, shop, Re-forge, boss trials, run summary, palette switch, mid-combat resume), not by a person at the keyboard.
- The floor transition after a real boss-node victory (`IsolsCross.finishFloor`). Its parts (`completeNode`, `advanceFloor`, scoring at the boss's floor) are unit-tested; the full click-through isn't.
- Balance across floors 2+: scaling follows spec §9 but hasn't been playtested.

### Flagged clues still reach slices
The proper-noun / abbreviation heuristic allows one flagged clue per slice (for example "Kazakhstan, once: Abbr."). Tightening it (`MAX_FLAGGED_PER_SLICE = 0`, or a stricter `is_flagged`) shrinks the library, so it's a content call; review in the slice viewer.

## Decisions made without spec guidance (confirm or change)

Values that fill gaps in spec §4.2 are recorded in spec §9 ("Items, skills & grid modifiers"). Others:

| Topic | Current behavior | Where |
| :--- | :--- | :--- |
| Output rounding | Final output is rounded down. | `OutputCalculator` |
| Action-type split | RECOVER and MANA each get `max(1, floor(n × 0.25))` slots; ATTACK gets the rest. | `PuzzleEngine.assignTypes` |
| Typing over fixed letters | A letter that matches a solved/revealed cell steps past it; any other letter fills the next writable cell. Locked cells are skipped. | `PuzzleEngine.type` |
| Shared cells | Top half shows the Across word's type, bottom half the Down word's. | `CombatScreen.drawGrid` |
| Burn trigger | A Burn tile fires when a word is submitted through it, right or wrong; a correct RECOVER word douses it instead. | `PuzzleEngine.submit` |
| Hazards on new grids | Starting hazards (and floor-scaling hazards) are re-placed on every new grid and boss trial. | `CombatManager` |
| Grid load draw order | Action types, then Critical Tiles, then starting hazards (seeded). | `CombatManager.loadGrid` |
| Rosary / Devotion mana | Added as flat bonuses before multipliers (spec §3.4 order). | `PassiveEffects` |
| Saint's Knucklebone | The spared wrong guess still ticks locks and still rolls Blasphemy; only the counter is spared. | `CombatManager` |
| Cross-Slash splash | 6 damage, not affected by multipliers. | `items.json` |
| Boss trial change | The killing move doesn't advance the next trial's counter; the counter starts at that trial's interval. | `CombatManager` |
| Drops when all items owned | Elite/Mimic/chest drops fall back to an unowned skill, then nothing. | `RunState` |
| New equipment | Auto-equips into an empty slot. | `RunState.grant` |
| Shop | 3 potions, 1 equipment, 1 relic, 1 skill (only unowned items). Prices don't scale with floor. | `run.json` |
| Scaling rounding | Half-up (floor 5: HP ×1.6). The 4-hazard cap includes the standard enemies' floor-2+ Burn. | `FloorScaling` |
| Autosave | Saved at run start (after the skill choice), on node entry (node-entry snapshot: resuming re-enters the node with the same RNG, so fights, shop stock, and chests can't be rerolled), after each node, at each floor start, on Save and quit, and when the window is minimized or closed. Death deletes the save the moment it happens. Stored in libGDX Preferences (`isols-cross-saves`). | `IsolsCross`, `RunSave` |
| Clue panel fit | Five attempts, first that fits wins: full text; solved clues compact ("N. ANSWER (solved)"); other clues cut to one line; tighter rows; the active clue cut to two lines. All 16 px. | `CombatScreen.layoutClues` |
| Guided fight | Forced on the first combat of the first run until finished or skipped (Esc → Skip the guide); replayable from the menu as a practice fight with no rewards or save, and re-armed for the next run from Settings. Uses Bone Acolyte on `nyt_1983_08_08_sub01` (`assets/data/tutorial.json`); if that grid is missing from a regenerated library, a random grid is drawn. | `CombatScreen.Tutorial` |
| Tooltips | Shown once per topic (node types, hazards, relics, equipment, skills, Blasphemy, Mimic, boss trials). Toggle or reset them in Settings. | `Settings`, `BaseScreen.tip` |
| Settings panel | Opened from the main menu or the Esc pause menu, so a fight in progress is never left. Colors, tooltips (on/off, show again), fullscreen, vsync, guided fight on next run, and clear best records (select twice). Stored in libGDX Preferences (`isols-cross-settings`). | `BaseScreen`, `Settings` |
| Colorblind palettes | Okabe-Ito based sets for protanopia, deuteranopia, tritanopia in `assets/data/palettes.json`; patterns and icons are unchanged. | `Palette`, `Settings` |
| Lock deadlock guard | If every unsolved word contains a Locked cell, all locks open at once. | `PuzzleEngine.releaseLocksIfStuck` |
| Hint escalation fallbacks | With no bank alternate, the first hint reveals the first letter. If the first letter is already fixed or Locked, the hint reveals a random letter instead. Random hint letters prefer empty cells and never land on Locked cells. A charge is spent only when a hint changes something. The idle-assist free hint is used before a charge. | `CombatManager.useHint` |
| Swift scope | Only the word the player submits can be Swift. Words it auto-completes, and words auto-completed by hints, reveals or letter feedback, are never Swift. | `CombatManager.fireCompletions` |
| Idle timer | Resets at combat start, on a correct submit, and when the free hint is used. Auto-completions, grid exhaustion and boss trials don't reset it. The timer advances only while combat is on screen with no pause menu or tooltip. | `CombatManager`, `CombatScreen.update` |
| Burn under feedback | A Burn tile on a letter locked by per-letter feedback or a hint stays until its word is solved. | `PuzzleEngine` |
| Old saves and records | Save version 2 adds the difficulty. A version-1 save can't be resumed and is deleted on Continue. The old shared `records` preference is no longer read; records start fresh under one key per level. | `RunSave`, `IsolsCross` |
| Practice fight difficulty | The guided fight replayed from the menu always uses Priest. | `IsolsCross.replayTutorial` |
