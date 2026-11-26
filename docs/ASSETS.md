# Isol's Cross — Asset List

Sound and art still to make. Every slot is already wired in code: dropping a file at the given path is enough. Verify by running `./gradlew lwjgl3:run` and checking the slot.

Totals: 21 audio files, 44 sprite replacements, 15 optional UI images.

## Sound

`assets/audio/` does not exist yet. Format: `.ogg` preferred (`.mp3`/`.wav` also load). Filename = lowercase enum name from `core/src/main/java/com/isolscross/ui/Audio.java`. A slot with no file stays silent.

### Sound effects → `assets/audio/sfx/<name>.ogg` (16)

|File|Plays on|
|:---|:---|
|type|letter typed|
|correct|word solved|
|wrong|wrong submit|
|enemy_hit|ATTACK word damages the enemy|
|player_hit|enemy attacks|
|heal|RECOVER word|
|faith|MANA word (Faith)|
|burn|Burn Tile placed or triggered|
|lock|cell locked|
|skill|skill used|
|potion|potion drunk|
|phase|boss phase change|
|victory|combat won|
|defeat|player dies|
|gold|gold gained or spent|
|select|UI click|

### Music, looping → `assets/audio/music/<name>.ogg` (5)

`menu`, `map`, `combat`, `elite`, `boss`

## Art

### Placeholder replacements (44)

Each slot currently has a hand-authored `assets/art/<name>.sprite`. A same-named `assets/art/<name>.png` overrides it (`ui/art/Sprites.java`).

- **Enemies (10):** `enemy_` + bone_acolyte, hollow_pilgrim, whispering_shade, taunting_gargoyle, fallen_censor, heretic_scribe, mimic, the_last_bishop, the_last_bishop_2, the_last_bishop_3 (boss phases 1–3)
- **Items (6):** `item_` + thesaurus_blade, penitents_mantle, rosary_of_crossings, vowel_stone, saints_knucklebone, cracked_censer
- **Skills (3):** `skill_` + reveal_letter, clue_reroll, cross_slash
- **Potions (3):** `potion_` + healing, mana, reveal
- **Map nodes (6):** `node_` + combat, elite, shop, campfire (Shrine), chest, boss
- **HUD icons (4):** icon_hp, icon_faith, icon_gold, icon_shield
- **Action types (4):** type_attack, type_recover, type_mana, type_badge
- **Cell patterns (3):** pattern_attack, pattern_recover, pattern_mana — tiled with repeat wrap, so they must tile seamlessly and stay distinguishable without color (accessibility rule)
- **Tiles (3):** tile_critical, tile_burn, tile_lock
- **Branding (2):** logo, icon (app icon)

### Optional UI images (15)

No file exists yet; without one the game keeps its flat drawing (`ui/UiSkin.java`). PNG in `assets/art/`.

- **Nine-patch frames (6):** ui_panel (menus, tooltips, prompts), ui_button, ui_button_disabled, ui_button_active (highlighted clue), ui_bar_frame (over HP/Faith bars), ui_grid_frame (around the crossword). Insets in `assets/data/ui.json`, default 4.
- **Backgrounds (9):** `bg_<screen>.png`, stretched to 1280×720: mainmenu, map, combat, campfire, chest, shop, inventory, skillchoice, runend. The name is the screen class minus `Screen`, lowercased.

## Already present

Font (Press Start 2P, OFL) and `uiskin`.

## Licensing

All art and sound must be original, or licensed for commercial use with the license noted in the PR (see `AGENTS.md`).
