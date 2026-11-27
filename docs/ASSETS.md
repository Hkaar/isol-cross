# Isol's Cross — Asset List

Every slot is wired in code: dropping a file at the given path is enough. All shipped art and audio is original.

## Generated assets

`./gradlew tools:generateAssets` (source: `tools/src/main/java/com/isolscross/tools/assetgen/`) writes, deterministically, and the output is committed:

- `assets/art/ui_*.png` — the 8 nine-patch frames (`UiFrames`)
- `assets/art/bg_*.png` — the 9 screen backgrounds (`Backgrounds`)
- `assets/audio/sfx/*.wav` — 16 sound effects, `assets/audio/music/*.wav` — 5 looping tracks (`Synth`)

Re-running must leave `git status` unchanged. Any of these can be replaced by hand-made art or sound of the same name; `.ogg` is preferred over `.wav` when both exist.

## Sound

Format: 16-bit mono 22.05 kHz `.wav` (the JDK cannot encode Ogg; `.ogg`/`.mp3` also load). Filename = lowercase enum name from `core/src/main/java/com/isolscross/ui/Audio.java`. A slot with no file stays silent.

### Sound effects → `assets/audio/sfx/<name>.wav` (16)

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

### Music, looping → `assets/audio/music/<name>.wav` (5)

`menu`, `map`, `combat`, `elite`, `boss`. Each is 8 bars and loops seamlessly.

## Art

Sprites are hand-authored `assets/art/<name>.sprite` files (at most 16 colors each). A same-named `assets/art/<name>.png` overrides one (`ui/art/Sprites.java`).

- **Enemies (10, 32×32):** `enemy_` + bone_acolyte, hollow_pilgrim, whispering_shade, taunting_gargoyle, fallen_censor, heretic_scribe, mimic, the_last_bishop, the_last_bishop_2, the_last_bishop_3 (boss phases 1–3). Each has a second idle frame `<name>_f2` that the combat screen alternates with the first every 0.5 s (frozen while paused).
- **Items (6):** `item_` + thesaurus_blade, penitents_mantle, rosary_of_crossings, vowel_stone, saints_knucklebone, cracked_censer
- **Skills (3):** `skill_` + reveal_letter, clue_reroll, cross_slash
- **Potions (3):** `potion_` + healing, mana, reveal
- **Map nodes (6):** `node_` + combat, elite, shop, campfire (Shrine), chest, boss
- **HUD icons (5):** icon_hp, icon_faith, icon_gold, icon_shield, icon_hint
- **Action types (4):** type_attack, type_recover, type_mana, type_badge — tint masks; colors are pinned by tests
- **Cell patterns (3):** pattern_attack, pattern_recover, pattern_mana — tiled with repeat wrap, so they must tile seamlessly and stay distinguishable without color (accessibility rule)
- **Tiles (3):** tile_critical, tile_burn, tile_lock
- **Branding (2):** logo, icon (app icon; installer icons in `lwjgl3/icons/` are rendered from it)

### UI images

PNG in `assets/art/`; without one the game keeps its flat drawing (`ui/UiSkin.java`).

- **Nine-patch frames (8):** ui_panel (menus, tooltips, prompts), ui_button, ui_button_disabled, ui_button_active (highlighted clue), ui_bar_frame (drawn over the enemy HP bar, so its center is transparent), ui_grid_frame (under the crossword; its center is the opaque black-cell color `292430`), ui_banner (title ribbon), ui_slot (top-bar slots). Insets in image pixels in `assets/data/ui.json`.
- **Backgrounds (9):** `bg_<screen>.png`, stretched to 1280×720: mainmenu, map, combat, campfire, chest, shop, inventory, skillchoice, runend. The name is the screen class minus `Screen`, lowercased.

## Already present

Fonts (Pixelify Sans for text, Press Start 2P for headings; both OFL) and `uiskin`.

## Licensing

All art and sound must be original, or licensed for commercial use with the license noted in the PR (see `AGENTS.md`).
