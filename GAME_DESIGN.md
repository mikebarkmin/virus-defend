# Virus Defend — game design

## 1. Agreed first release

A complete, small tower-defense vertical slice for **desktop Java and Codebude**.

- One classic green Printed Circuit Board (PCB), shown top-down at **640 × 360** with nearest-neighbour pixel art.
- Five waves, three defense types, two virus types, upgrades, repairs, win/loss/retry, and a title/help screen.
- Viruses enter at board-edge ports and follow fixed copper-trace routes toward the CPU.
- Defenses occupy fixed sockets beside the traces; they never block or reroute a lane.
- A virus that reaches the CPU deals one hit and is removed. The CPU starts with **3 shield** and **3 integrity**. Shield absorbs damage first; integrity damage after the shield is broken infects the CPU. At zero integrity the game is lost immediately.
- Later levels can add storage, RAM, and graphics cards as additional protected components. They are not playable in this first release.

Initial numerical values below are a starting point for playtesting, not final balance.

## 2. Core loop

1. **Build phase:** spend credits on defenses in empty sockets, select built defenses to upgrade them, and repair CPU damage.
2. **Wave phase:** press Start wave. Viruses spawn according to the wave table and follow their assigned trace.
3. Defenses automatically acquire targets. Kills award credits; a virus reaching the CPU damages it and disappears.
4. When every virus has spawned and all remaining viruses are destroyed or have hit the CPU, the wave ends.
5. After waves 1–4, return to the build phase. After wave 5, win the level. CPU infection at any point loses the run immediately.

Building and upgrading are allowed during both build and wave phases. Starting a wave and repairs are build-phase actions only. There is no automatic shield regeneration.

## 3. Board and controls

The playfield occupies the middle of the screen. The top HUD shows credits, wave progress, CPU shield, and CPU integrity. The bottom bar contains three defense cards, contextual selection/upgrade information, repair buttons, and Start wave.

Three routes run from edge connectors on the left to the CPU on the right. Their exact waypoints and the fixed socket positions live in `src/virusdefend/Level.java`; the background generator uses the same coordinates so the visible traces and simulation cannot drift apart.

Controls:

- **1 / 2 / 3:** select Pulse turret, Firewall, or EMP capacitor.
- **Left click empty socket:** build the selected defense if affordable.
- **Left click occupied socket:** select that defense and show its range and Upgrade button.
- **U:** upgrade the selected defense.
- **Right click / Escape:** cancel the current selection; Escape opens pause when nothing is selected.
- **Space:** start the next wave during the build phase.
- **F11:** fullscreen.
- Title and end screens also provide clickable buttons; no keyboard input is required to begin.

## 4. Defenses

| Defense | Cost | Role | Level 1 behavior |
|---|---:|---|---|
| Pulse turret | 50 | Reliable single-target damage | Range 92, 1 damage every 0.55 s, homing pulse projectile |
| Firewall | 70 | Support and crowd control | Range 78, slows viruses inside its field to 55% speed; no direct damage |
| EMP capacitor | 90 | Area damage | Range 76, 2 damage every 2.2 s to viruses within 42 px of the target |

Each defense has three levels. Upgrades improve damage or slow strength, range, and reload time. Upgrade costs rise by level. Targeting prefers the virus furthest along its route, reducing accidental leaks.

## 5. Viruses and waves

| Virus | Health | Speed | Reward | CPU damage | Introduced |
|---|---:|---:|---:|---:|---|
| Bit-bug | 3 | 34 px/s | 12 | 1 | Wave 1 |
| Worm | 2 | 58 px/s | 14 | 1 | Wave 2 |

| Wave | Bit-bugs | Worms | Spawn interval | Route pattern |
|---|---:|---:|---:|---|
| 1 | 8 | 0 | 1.10 s | Alternate upper/middle |
| 2 | 10 | 4 | 0.90 s | Rotate through all three |
| 3 | 14 | 8 | 0.75 s | Rotate, worms use the middle lane |
| 4 | 18 | 12 | 0.62 s | Mixed pressure on all lanes |
| 5 | 24 | 16 | 0.50 s | Final mixed assault |

A wave-clear bonus supplements kill rewards. The starting credit balance is 120.

## 6. CPU damage and repairs

`Component` is independent of rendering and can later be instantiated for storage or a GPU.

- Shield and integrity have maximum values of 3 each in level 1.
- Incoming damage consumes shield first. Only damage remaining after shield reaches zero reduces integrity.
- Integrity zero means infected and immediate defeat; there is no single global “lives” pool.
- During build phase, **Repair shield** restores one shield for 20 credits and **Patch integrity** restores one integrity for 35 credits. Neither can exceed its maximum.
- The HUD always shows both values numerically and as pixel meter segments.

## 7. Presentation and audio

The visual style is classic PCB pixel art: dark green solder mask, copper/gold traces, black chips with silver pins, cyan shield effects, and magenta/lime viruses. Pixellab MCP generates the source sprites and textured board material. A deterministic local asset script composes the background from the exact gameplay route coordinates and normalizes generated PNGs to the shared palette and logical sizes. This keeps art generation separate from lane alignment.

The Scratch front end displays the plain-Java model state. It adds sprite movement interpolation where useful, range indicators, hit flashes, projectiles, EMP rings, floating credit text, and simple synthesized sound effects. No desktop-only API is needed by the game rules.

## 8. Technical architecture

There is deliberately **one flat package**, `virusdefend`, rather than a package hierarchy. This keeps the file browser short for a beginner while still separating responsibilities by class name and by reading order.

```text
src/virusdefend/       All commented game Java sources; package virusdefend
  Main.java             Window creation and initial stage
  TitleStage.java       Title, HelpStage.java, EndStage.java
  GameStage.java        Input, fixed ticking, pause/end state, coordination
  Hud.java              Direct Scratch Text/Sprite HUD and menus
  BoardViews.java       Socket/CPU views and entity-view synchronization
  Game.java             Plain-Java simulation facade and tick order
  Level.java            Routes, sockets, CPU position, and wave content
  *View.java            Scratch sprite views, such as CpuView and EnemyView
  messages.properties   UI text bundle
test/virusdefend/       JUnit tests in the same flat package
assets/                 Runtime PNG and OGG files
art/pixellab/           Prompts, seeds, generator IDs, and source downloads
tools/                  Local Scratch setup, asset build, release, verification
docs/                   Verification report and screenshots
```

Important classes:

- `Point`, `Route`: geometry and waypoint following.
- `Level`: routes, sockets, CPU position, and wave definitions.
- `Component`: shield/integrity/infection rules.
- `Enemy`, `Defense`, `Projectile`: mutable simulation entities.
- `Game`: phase transitions, spawning, targeting, damage, economy, repairs, and tick ordering.
- `GameEvent`: facts emitted by the simulation for the front end to animate or sonify.
- `GameSnapshot` and the entity snapshot records: immutable photos passed from the model to the renderer.
- `GameStage`: owns a `Game`, advances it at a fixed 1/60 s tick, and coordinates `Hud` and `BoardViews` rather than constructing every widget itself.

The model returns events rather than drawing them. Tests can run thousands of ticks without a window. Class and method comments explain the non-obvious rules and Scratch for Java calls; `README.md` gives a short reading order through those comments. The same flat source and asset tree is packed into a Codebude-importable zip.

## 9. Delivery milestones and acceptance checks

1. Design, Maven skeleton, local Scratch dependency, asset brief.
2. Pixellab source art, palette/size normalization, composed motherboard background.
3. Core simulation and unit tests: route completion, one-hit removal, shield-before-integrity, immediate loss, targeting, area damage, slow, economy, repairs, and all five wave transitions.
4. Scratch title/help/game/end screens, mouse/keyboard controls, HUD, animation, and sound.
5. Desktop build and visual playtest; automated full-wave simulation; Codebude zip import and browser smoke test with screenshots.

The release is done only when tests pass, all five waves can be played to a win, CPU infection produces a loss, and both desktop and Codebude render and accept input without compatibility errors.
