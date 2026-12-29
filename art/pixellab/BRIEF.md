# Pixellab source-art brief

All source art is generated with **Pixellab MCP `create_image_pixen`**, then inspected visually and normalized by `tools/build_assets.py`. Seeds make the generation requests reproducible; generator job/asset IDs and download URLs are recorded in `jobs.json` after generation.

Shared style: classic PCB, high top-down view, crisp square pixels, single dark outline, flat clustered shading with light from upper left, no anti-aliasing, no soft gradients, no text, no watermark. Sprites have transparent backgrounds and one centered object facing east where directional. Runtime sprites use the palette in `palette.hex`; the local build snaps RGB colours to that palette and thresholds alpha rather than introducing blended edge colours.

| Source file | Canvas | Seed | Prompt |
|---|---:|---:|---|
| `board.png` | 640×360 | 4101 | „Top-down classic printed circuit board solder-mask material, dark green fiberglass with very subtle pixel grain and a few tiny plated vias, calm empty surface for a tower-defense board, no large components, no prominent copper routes, no text, crisp retro pixel art, flat clustered shading.“ |
| `cpu.png` | 64×64 | 4102 | „One centered top-down computer CPU chip for a classic green motherboard, square black ceramic package, silver pins on all four sides, small gold corner marker, subtle cyan glowing core, crisp 64px pixel-art game sprite, single dark outline, transparent background, no text.“ |
| `bit_bug.png` | 32×32 | 4103 | „One centered top-down pixel-art computer virus shaped like a small magenta beetle with lime circuit traces and six legs, facing east, cute but menacing game enemy, crisp 32px sprite, single dark outline, transparent background, no text.“ |
| `worm.png` | 32×32 | 4104 | „One centered top-down pixel-art computer worm virus, short segmented lime-green serpent with a magenta core and tiny circuit-brick scales, facing east, crisp 32px game sprite, single dark outline, transparent background, no text.“ |
| `pulse.png` | 32×32 | 4105 | „One centered top-down pixel-art pulse defense turret for a classic PCB, small copper and dark-metal base with a cyan antenna barrel facing east, crisp 32px game sprite, single dark outline, transparent background, no text.“ |
| `firewall.png` | 32×32 | 4106 | „One centered top-down pixel-art firewall defense for a classic PCB, small dark router with copper pins and a glowing cyan shield emblem, no words or letters, crisp 32px game sprite, single dark outline, transparent background, no text.“ |
| `emp.png` | 32×32 | 4107 | „One centered top-down pixel-art EMP capacitor defense for a classic PCB, copper coil around a dark metal capacitor with small cyan electric arcs, crisp 32px game sprite, single dark outline, transparent background, no text.“ |
| `socket_v1.png` | 32×32 | 4108 | „One centered top-down empty defense socket on a green PCB, square dark solder-mask pad with four gold mounting holes and a thin copper dashed outline, crisp 32px game sprite, transparent background, no text.“ Rejected: too similar to a small CPU. |
| `socket.png` | 32×32 | 4110 | „One centered top-down empty circular defense socket ring for a classic green PCB, transparent empty center, thick copper-gold ring with four small square solder pads at north east south west, no chip, no pins, no text, crisp 32px pixel-art game sprite, single dark outline, transparent background.“ Accepted replacement. |
| `pulse_shot.png` | 16×16 | 4109 | „One tiny centered cyan and pale-yellow energy pulse projectile for a pixel-art tower-defense game, facing east, crisp 16px sprite, single dark outline, transparent background, no text.“ |

Pixellab returned the CPU at 64×64 and the bit-bug at 32×32; their initial job/gallery order was corrected by visual inspection and is recorded in `jobs.json`. The generated board is deliberately darkened during composition so its decorative traces stay subordinate to the gameplay lanes. `tools/build_assets.py` reads `art/board-layout.json`, whose coordinates mirror `src/virusdefend/Level.java`, and draws the actual gameplay traces, edge connectors, decorative silicon, and CPU footprint so the visible lanes exactly match virus movement.

## Inspection and integration

1. Poll each job with `get_image`; save the returned source PNG and URL in `jobs.json`.
2. Open every downloaded image and the composed background with the file/image reader; regenerate or clean any sprite with confusing silhouette, text, background fringe, or off-palette noise.
3. Use Pixellab `pixelart_workbench` inspection/lint where useful, and record any manual cleanup in `jobs.json`.
4. Build runtime PNGs at their logical sizes. The game uses `Window.usePixelArt()` for nearest-neighbour sampling and integer stage scaling.
5. Keep Pixellab source files under `art/pixellab/`; only normalized runtime files go under `assets/`.

## Rotation and walking update

- `pulse_base.png` (job `8f2e5ccc-5f28-4094-991e-b977451bc828`, seed 4203) is the fixed mounting plate. Its joint center is `(16,16)`.
- `pulse_head.png` (edit job `a81b8497-a0cd-4943-aa9d-84ef79a484d4`, seed 4205) replaces a rejected large-disc version. The edit removed the disc and preserved a small transparent joint/emitter. `DefenseView` keeps the base at `RotationStyle.DONT` and rotates only this head around costume origin `(18,16)`, aligned to the base joint. `art/pulse-rotation-contact.png` checks eight angles with the same pivot math.
- `bit_bug_walk` (animation job `18baad05-8d3c-4b1c-8d52-a2a3227758ed`, seed 4201) is an eight-pose alternating tripod walk. `worm_walk` (job `56ab0a59-1709-4ea3-9ae0-8060fa1f01bb`, seed 4202) is an eight-pose slither. Both requests pinned the last pose to the first.
- Each animation job returned nine images: input index 0, generated indices 1–7, and closing index 8. Runtime frames 1–8 use indices 0–7; closing index 8 is excluded because it duplicates index 0 and would pause the loop. Every consecutive pair and the 8→1 boundary was pixel-compared and changes.
- Inspection sheets are `art/bit_bug_walk-contact.png` and `art/worm_walk-contact.png`. `tools/verify_assets.py` rejects missing frames, identical consecutive frames, a duplicated loop endpoint, off-palette pixels, and an oversized/edge-touching Pulse head.
