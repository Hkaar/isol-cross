# Isols Cross

A [libGDX](https://libgdx.com/) project generated with [gdx-liftoff](https://github.com/libgdx/gdx-liftoff).

This project was generated with a template including simple application launchers and an `ApplicationAdapter` extension that draws libGDX logo.

## Platforms

- `core`: Main module with the application logic shared by all platforms.
- `lwjgl3`: Primary desktop platform using LWJGL3; was called 'desktop' in older docs.

## Gradle

This project uses [Gradle](https://gradle.org/) to manage dependencies.
The Gradle wrapper was included, so you can run Gradle tasks using `gradlew.bat` or `./gradlew` commands.
Useful Gradle tasks and flags:

- `--continue`: when using this flag, errors will not stop the tasks from running.
- `--daemon`: thanks to this flag, Gradle daemon will be used to run chosen tasks.
- `--offline`: when using this flag, cached dependency archives will be used.
- `--refresh-dependencies`: this flag forces validation of all dependencies. Useful for snapshot versions.
- `build`: builds sources and archives of every project.
- `cleanEclipse`: removes Eclipse project data.
- `cleanIdea`: removes IntelliJ project data.
- `clean`: removes `build` folders, which store compiled classes and built archives.
- `eclipse`: generates Eclipse project data.
- `idea`: generates IntelliJ project data.
- `lwjgl3:jar`: builds application's runnable jar, which can be found at `lwjgl3/build/libs`.
- `lwjgl3:run`: starts the application.
- `test`: runs unit tests (if any).

Note that most tasks that are not specific to a single project can be run with `name:` prefix, where the `name` should be replaced with the ID of a specific project.
For example, `core:clean` removes `build` folder only from the `core` project.

## Third-party assets

- `assets/fonts/PressStart2P-Regular.ttf`: Press Start 2P by CodeMan38, from Google Fonts. SIL Open Font License 1.1 (`assets/fonts/OFL.txt`), which allows commercial use and bundling.

All other art is original: pixel sprites in `assets/art/*.sprite` (plain-text palette + pixel rows). To replace one, edit it or drop a PNG with the same name next to it (`assets/art/<name>.png` wins). Pixel art is drawn at whole-number scales with nearest filtering.

## Art slots

Shipped sprites (replace freely):

- Portraits, 32×32: `enemy_<id>` (plus `enemy_the_last_bishop_2`, `_3` for the boss Trials).
- Icons, 16×16: `node_*` (map), `item_*`, `skill_*`, `potion_*`, `icon_hp`, `icon_faith`, `icon_shield`, `icon_gold` (HUD). Tile marks, 12×12: `tile_burn`, `tile_lock`, `tile_critical`. `logo` (64×36) and `icon` (16×16, window and installer icons).
- Word types, drawn as **tint masks** (white/light-grey shapes, near-black outline allowed, transparent elsewhere; the game multiplies them by the active color palette so colorblind palettes keep working): `type_attack` / `type_recover` / `type_mana` (16×16 glyphs on `type_badge`, which is drawn untinted) and `pattern_attack` / `pattern_recover` / `pattern_mana` (8×8, must tile seamlessly; keep coverage around 25% so letters stay readable).

Optional slots (empty by default; the built-in flat look is used until a file exists):

- Backgrounds, stretched to 1280×720: `bg_mainmenu`, `bg_map`, `bg_combat`, `bg_shop`, `bg_campfire`, `bg_chest`, `bg_inventory`, `bg_skillchoice`, `bg_runend`.
- Nine-patch frames (border insets in `assets/data/ui.json`): `ui_panel` (menus, tooltips, prompts), `ui_button`, `ui_button_disabled`, `ui_button_active` (the selected clue), `ui_bar_frame` (drawn over the HP/Faith/enemy bars), `ui_grid_frame` (around the crossword).

Installer icons (`lwjgl3/icons/logo.icns`, `.ico`, `.png`) are rendered from `assets/art/icon.sprite`.

## Audio slots

No audio ships yet; every slot is silent until a file exists. Drop `.ogg`, `.mp3`, or `.wav` files named after the slot (lowercase), and they're picked up on the next launch. Volumes are in Settings (master, music, effects).

- `assets/audio/music/`: `menu`, `map`, `combat`, `elite`, `boss` (looped)
- `assets/audio/sfx/`: `type`, `correct`, `wrong`, `enemy_hit`, `player_hit`, `heal`, `faith`, `burn`, `lock`, `skill`, `potion`, `phase`, `victory`, `defeat`, `gold`, `select`

Any audio added must be original or licensed for commercial use, with the license noted here.
