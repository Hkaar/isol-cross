# Isol's Cross — Asset List

Every slot is wired in code: dropping a file at the given path is enough. Sound and most art is original; the UI frames and combat effects come from third-party packs (see `docs/ASSET_LICENSES.md`).

## Generated assets

`./gradlew tools:generateAssets` (source: `tools/src/main/java/com/isolscross/tools/assetgen/`) writes, deterministically, and the output is committed:

- `assets/art/ui_grid_frame.png`, `ui_slot.png` — the 2 generated nine-patch frames (`UiFrames`)
- `assets/art/bg_*.png` — the 9 screen backgrounds (`Backgrounds`)
- `assets/audio/sfx/*.wav` — 16 sound effects, `assets/audio/music/*.wav` — 5 looping tracks (`Synth`)

Re-running must leave `git status` unchanged. Any of these can be replaced by hand-made art or sound of the same name; `.ogg` is preferred over `.wav` when both exist.

## Imported assets

`./gradlew tools:importPacks` converts the git-ignored raw packs in `incoming/` (UI pack, VFX pack) into committed PNGs: `ui_panel`, `ui_button*`, `ui_banner`, `ui_bar_frame`, `ui_frame_{empty,weapon,armor,accessory}`, `ui_arrow_down` and the nine `vfx_*` sheets (frame layout in `Vfx.java`). UI art, generated frames and backgrounds, and every `.sprite` palette except the `type_*`/`pattern_*` tint masks are snapped to `HolyPalette` (the VFX pack's cream/peach/rose plus plum darks and muted gameplay accents); `Palette.java` uses the same tones.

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

- **Nine-patch frames (8):** all but ui_grid_frame and ui_slot are imported from the UI pack by `tools:importPacks`. ui_panel (menus, tooltips, prompts), ui_button, ui_button_disabled, ui_button_active (highlighted clue), ui_bar_frame (drawn over the enemy HP bar, so its center is transparent), ui_grid_frame (under the crossword; its center is the opaque black-cell color `292430`), ui_banner (title ribbon), ui_slot (top-bar slots). Insets in image pixels in `assets/data/ui.json`, as one int or `[left, right, top, bottom]`.
- **Backgrounds (9):** `bg_<screen>.png`, stretched to 1280×720: mainmenu, map, combat, campfire, chest, shop, inventory, skillchoice, runend. The name is the screen class minus `Screen`, lowercased.

## Already present

Font (Press Start 2P, OFL) and `uiskin`.

## Licensing

All art and sound must be original, or licensed for commercial use with the license noted in the PR (see `AGENTS.md`).
