# Verification report

This report records checks on the flat-`virusdefend`-package, commented-code refactor. It distinguishes simulated rules tests from real desktop and browser input. The refactor preserves the accepted game rules, routes, assets, controls, fixed tower bases, and virus walk cycles; explanations now live in the game source comments.

## Automated checks

### Java and rules

Command:

```sh
mvn -q clean test
```

Result: **42 tests, 0 failures, 0 errors, 0 skipped**. The release command also runs the tests during `clean package`.

| Suite | Tests | Coverage |
|---|---:|---|
| `CombatTest` | 9 | Pulse hits, EMP area damage, firewall slow, targeting |
| `ComponentTest` | 6 | Shield-first damage, overflow, infection, repairs |
| `ContentTest` | 3 | Enemy/defense stats and costs |
| `GameRulesTest` | 9 | Building, upgrades, economy, events, snapshots |
| `PointRouteTest` | 5 | Geometry and waypoint following |
| `WaveDefinitionTest` | 4 | Counts, schedules, routes |
| `WaveSimulationTest` | 5 | Real-wave win/loss, rewards, fixed-step equivalence |
| `LangTest` | 1 | Numbered UI placeholders cannot leak into the HUD |

The deterministic real-wave strategy reaches `WON` after all five waves with 114 kills. A no-defense run reaches `LOST` on the sixth CPU contact. Repeated fixed ticks and accumulated fixed-step advancement produce identical snapshots.

The source layout was also checked directly: all 39 game sources and 9 test files declare `package virusdefend;`; there are no `core`, `game`, `ui`, `view`, `stages`, or `lang` subpackages. `pom.xml` uses `virusdefend.Main`, and the resource bundle is `virusdefend.messages`. Class and method comments document the model/view boundary, fixed tick order, coordinate conversion, snapshots, input, animation, and rotation decisions; the comment-only edits were compiled by the clean test and package runs.

### Asset geometry and format

Command:

```sh
python3 tools/verify_assets.py
```

Result:

```text
OK: 10 sprites, 16 animation frames, 2 backgrounds, 12 sounds
OK: 12 unique sockets, all at least 22 px from trace centerlines
OK: all sprite colours belong to the 20-colour palette; alpha is hard 0/255
OK: both virus walk cycles contain changing frames
```

Every route terminates at the CPU's left edge. The composed board, title background, and sprite contact sheets were visually inspected. The Pulse head has transparent padding rather than an opaque rotating disc.

## Rotation, walking, and pause

The Pulse base always uses `RotationStyle.DONT`; only the separate head uses `RotationStyle.ALL_AROUND`, around pixel-inspected origin `(18,16)` aligned to the base joint `(16,16)`. EMP and Firewall do not rotate. Both viruses have eight-frame Pixellab walk cycles; runtime uses source indices 0–7 and excludes the duplicate closing frame. Every consecutive pair and the loop boundary changes. Firewall slows movement and the walk interval by the same factor.

Two final desktop title captures taken 450 ms apart changed **86 pixels around the bit-bug** and **133 around the worm**, while their positions stayed fixed. In a mixed-defense wave, two paused captures 450 ms apart had **zero changed pixels in the board/virus area** `(0,44)–(500,300)`; only the CPU's ambient shield ring changed (468 pixels in its separate region). Resume restarted movement and animation. The Codebude verification independently rejects identical title frames.

Inspection images remain in `art/` and `docs/desktop/` (`tower-rotation.png`, `bit-bug-walk.png`, and `worm-walk.png`).

## Real desktop playthroughs

The standalone jar was run on a 640×360 Xvfb display and driven with `xdotool`; screenshots were captured from the actual window with ImageMagick.

Verified interactions on the refactored frontend:

1. Title **Start** opens a fresh build phase with 120 credits; **Help** opens the rules screen and **Back** returns to the title.
2. Clicking a socket builds a Pulse. Clicking the occupied socket shows its range and selection information; `U` buys level 2, updates the pips/range, and charges 40 credits.
3. Escape clears selection, a second Escape opens pause, and the Resume button returns to the game. The clickable Start Wave button and Space both start waves.
4. A mixed Firewall/EMP/Pulse run rendered all three defense types, slowed enemies, fired projectiles/EMP effects, and awarded kills without game errors.
5. With no defenses, six leaks produce **CPU INFECTED**, `WAVES 0/5`, `KILLS 0`, and `LEAKS 6`.
6. Retry on the loss screen starts a fresh normal run with **120 credits** and no built defenses.
7. A debug-credit run built twelve Pulse turrets and upgraded eight to level 2. All five real waves completed: **CPU SECURED**, `WAVES 5/5`, `KILLS 114`, `LEAKS 0`.
8. A separate damaged-build run reached shield 0/integrity 2. Clicking **SHD 20** changed shield to 1 and charged 20 credits; clicking **INT 35** changed integrity to 3 and charged 35 credits. The final balance was 978 credits, as expected.

After the comment-only cleanup, the rebuilt jar was run through title, Help/Back, two Pulse builds, Space, and pause/resume again; the screens were visually inspected and matched the accepted game. No game logic changed in that pass.

The desktop log contains only the known non-fatal JDK/LWJGL `MemoryBackendFFM` fallback and `sun.misc.Unsafe` warnings on this runtime. Checks for game exceptions, `NoSuchElementException`, and null-pointer failures were empty.

## Codebude browser playthrough

Commands:

```sh
tools/release.sh
node tools/verify-codebude.mjs
```

The final release has **102 zip entries: 96 files and 6 directory entries**. Those 96 files comprise **39 Java sources, 54 assets, `messages.properties`, `README.md`, and `GAME_DESIGN.md`**. The importer reported `files: 42` (the 39 Java sources plus the three non-asset project files) and `assets: 54`. The packed sources were byte-compared with the working tree and matched exactly.

The archive places `virusdefend/Main.java` first, and the verifier asserts that Codebude's initial file is `virusdefend/Main.java`. The browser imported the exact final zip, then reported:

- `errors: 0`
- `running: true`
- `frames: "60 frames per second"`
- empty runtime console and no run error

The script captured two title frames 450 ms apart, clicked Start, built two Pulse towers, pressed Space, and captured build/wave screens. It fails if the title frames are identical, if screenshots do not change, or if the IDE console contains an exception. The wave image shows live viruses, a projectile, fixed tower bases, and kill rewards.

This test previously caught a browser-only `NoSuchElementException` caused by removing entries through map iterators during entity synchronization. `BoardViews` now removes stale views over a copied key list. The verification script also rejects exceptions printed to the IDE console; the final rerun passed with an empty console.

## Balance note

The first slice is forgiving for a strong or preplanned defense: the deterministic strategy and the debug full-grid playthrough both won without leaks. Doing nothing loses in wave 1. These are vertical-slice values, not a claim of final difficulty tuning; later components and levels should be balanced with additional human playtests.

## Reproduce desktop input

```sh
tools/xplay.sh start --game
tools/xplay.sh click 64 116
tools/xplay.sh click 176 145
tools/xplay.sh key space
tools/xplay.sh shot /tmp/virus-defend-wave.png
tools/xplay.sh stop
```

`--debug` starts with 1000 credits for layout/balance inspection; it does not make the CPU invulnerable.
