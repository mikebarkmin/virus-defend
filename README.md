# Virus Defend

A pixel-art tower-defense game on a motherboard, built with **Scratch for Java**. Viruses follow copper traces toward the CPU. Build automated defenses in fixed sockets, break up the waves, and do not let the CPU's shield and integrity reach zero.

The first release contains one five-wave CPU level for **desktop Java and Codebude**. Storage, RAM, and graphics cards are designed as future components, not playable content in this vertical slice.

![Title screen](docs/desktop/title.png)
![Wave gameplay](docs/desktop/wave.png)

See [GAME_DESIGN.md](GAME_DESIGN.md) for rules, balance, controls, and architecture, and [docs/VERIFICATION.md](docs/VERIFICATION.md) for the measured test and playthrough results.

## Build and run

Needs Java 21+, Maven, and the local Scratch for Java checkout at `~/Sources/openpatch/scratch-for-java`.

```sh
tools/use-local-scratch.sh   # once, and after changing Scratch for Java
mvn -q test
mvn -q exec:java             # play
```

`SCRATCH4J_DIR` overrides the library location. The setup script installs the library fat jar only as `local.scratch4j:scratch-all:dev`; it does not overwrite the real `org.openpatch` artifacts.

A standalone jar is produced with `mvn -q package`:

```sh
java -jar target/virus-defend.jar
```

Optional entry points:

```sh
mvn -q exec:java -Dexec.args="--game"   # skip the title
mvn -q exec:java -Dexec.args="--help"   # rules screen
mvn -q exec:java -Dexec.args="--debug"  # 1000 starting credits for UI/balance tests
```

## Read the commented code

The code uses **one flat package, `virusdefend`**. Every game source file is directly in `src/virusdefend/`; there are no `core`, `game`, `ui`, or `lang` subpackages. The entry point is `virusdefend.Main`.

The comments in the game itself are the code tour. A useful reading order is:

1. **`Main.java`** — the Scratch for Java equivalent of the green flag: pixel-art mode, window creation, and the first stage.
2. **`GameStage.java`** — input callbacks, the 60 Hz `run()` loop, pause/end handling, and translation of game events into sound and effects.
3. **`View.java` and `Level.java`** — board coordinates versus Scratch coordinates, trace routes, sockets, and wave content.
4. **`Game.java`** — the plain-Java rules. Read `build()`, `startWave()`, and `tick()` first, then follow the private update methods in tick order.
5. **`GameSnapshot.java` and the entity snapshots** — immutable copies passed to the renderer so drawing cannot mutate the simulation.
6. **`BoardViews.java`, `Hud.java`, and the `*View.java` classes** — direct Scratch sprites and text that display those snapshots.
7. **Tests in `test/virusdefend/`** — executable examples of the rules and useful small scenarios.

The model classes have no Scratch imports, so rule changes can be tested without opening a window. Frontend classes only display state and handle input. Comments at the non-obvious points explain why the tick order, coordinate conversion, fixed tower bases, animation intervals, and snapshot copies matter.

## Controls

- **1 / 2 / 3:** select Pulse turret, Firewall, or EMP capacitor.
- **Left click:** build in an empty socket or select an occupied socket.
- **U:** upgrade the selected defense.
- **Right click / Escape:** cancel selection; Escape opens pause when appropriate.
- **Space:** start the next wave in the build phase.
- **F11:** fullscreen.

All essential actions also have clickable UI buttons. Shield and integrity repairs are available between waves.

## Rules in one minute

Each virus that reaches the CPU deals one hit and disappears. The CPU starts with **3 shield** and **3 integrity**. Shield absorbs damage first; once it is broken, integrity damage accumulates. Zero integrity means infection and immediate defeat. Kills award credits, waves award a clear bonus, and defenses can be built or upgraded during build and wave phases.

## Codebude

```sh
tools/release.sh
node tools/verify-codebude.mjs
```

The release script verifies assets, runs all tests, and packs the flat `src/virusdefend/` source tree, `assets/`, and `GAME_DESIGN.md` into `dist/virus-defend-codebude-0.1.0.zip`. Import that zip into [Codebude](https://codebude.openpatch.org/) as a Java project, open `virusdefend/Main.java`, and press Run. The entry point is `virusdefend.Main`.

With the local Codebude build available, the verification script imports the actual zip into headless Chromium, clicks Start, builds two Pulse towers, starts a wave with Space, saves screenshots under `dist/`, and fails on compile errors, runtime exceptions, or compatibility warnings.

## Art and sound

Pixellab MCP generated the source pixel art. Prompts, seeds, asset/job IDs, and the shared 20-colour palette are recorded in `art/pixellab/`. The original sound effects are synthesized by `tools/build_sfx.py`.

The downloaded Pixellab sources are included, so regenerating runtime assets does not require further generation calls:

```sh
python3 -m pip install -r tools/requirements.txt  # Pillow, needed by build_assets.py and verify_assets.py
python3 tools/build_assets.py all
python3 tools/build_sfx.py
python3 tools/verify_assets.py
```

`tools/build_assets.py` normalizes sprite sizes/palette/alpha and composes the board from `art/board-layout.json`, whose coordinates mirror `src/virusdefend/Level.java`.

Pulse turrets have a fixed base and an independently rotating head; EMP and Firewall bases never rotate. Both virus types have eight-frame walking animations, which slow with Firewall effects and freeze on pause. Run `python3 tools/build_assets.py animation-contact` to rebuild the frame and rotation inspection sheets.

## Desktop input playtest

With the standalone jar built, `tools/xplay.sh` runs the real game on a virtual 640×360 X display:

```sh
tools/xplay.sh start --game
tools/xplay.sh click 64 116
tools/xplay.sh key space
tools/xplay.sh shot /tmp/virus-defend.png
tools/xplay.sh stop
```

## Project layout

- `src/virusdefend/` — **all game Java sources in one flat, commented package**. `Main` and the `*Stage` classes are Scratch entry points/screens; `Game`, `Level`, `Component`, entities, waves, and events are plain-Java rules; `Hud`, `BoardViews`, and `*View` classes are Scratch rendering.
- `src/virusdefend/messages.properties` — UI text bundle (`virusdefend.messages`).
- `test/virusdefend/` — JUnit rules, simulation, content, and text-formatting tests in the same flat package.
- `assets/` — runtime images and sound.
- `art/` — Pixellab sources, prompts, palette, and shared board geometry.
- `tools/` — asset, release, desktop-play, and browser-verification scripts.
- `docs/` — verification report and desktop/Codebude screenshots.
