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

All other art is original: pixel sprites in `assets/art/*.sprite` (plain-text palette + pixel rows). To replace one, edit it or drop a PNG with the same name next to it (`assets/art/<name>.png` wins).

## Audio slots

No audio ships yet; every slot is silent until a file exists. Drop `.ogg`, `.mp3`, or `.wav` files named after the slot (lowercase), and they're picked up on the next launch. Volumes are in Settings (master, music, effects).

- `assets/audio/music/`: `menu`, `map`, `combat`, `elite`, `boss` (looped)
- `assets/audio/sfx/`: `type`, `correct`, `wrong`, `enemy_hit`, `player_hit`, `heal`, `faith`, `burn`, `lock`, `skill`, `potion`, `phase`, `victory`, `defeat`, `gold`, `select`

Any audio added must be original or licensed for commercial use, with the license noted here.
