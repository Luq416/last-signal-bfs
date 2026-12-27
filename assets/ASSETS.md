# 2D Platformer Asset Documentation

This directory contains the graphical and audio assets for the FoP Project. The starter documentation credits the original CC0 game art to Kenney (https://kenney.nl) and OpenGameArt. The radio technician is a separate, AI-generated character for Last Signal.

---

## 1. Directory Structure

```
assets/
├── Music/
│   ├── background.mp3           # Gameplay background music (retro 8-bit adventure)
│   ├── menu.mp3                 # Main menu and results (ambient melody by mrpoly)
│   └── standby.wav              # Pause and pause submenus (original 16-second loop)
├── sounds/
│   ├── jump.ogg                 # Player jump sound effect
│   ├── hurt.ogg                 # Player damage / life lost sound
│   ├── coin.ogg                 # Coin / collectible pickup sound
│   ├── key.ogg                  # Key collected / lock sound
│   ├── powerup.ogg              # Power-up pickup sound
│   ├── win.ogg                  # Victory / level completion fanfare
│   ├── gameover.ogg             # Game over sound
│   ├── click.ogg                # UI button click sound
│   └── door.ogg                 # Door open / transition sound
├── fonts/
│   ├── DejaVuSans.ttf           # Crisp open TrueType font (FreeType HiDPI rendering)
│   └── DejaVuSans-Bold.ttf      # Bold variant for UI buttons, titles, and HUD
├── platformer/
│   ├── technician/              # Active player atlas and its transparent PNG
│   ├── tilemap_packed.png       # Unified tilemap sheet (360 × 162 px, 20 × 9 grid of 18 × 18 tiles)
│   ├── tilemap-characters_packed.png # Characters & enemies sheet (216 × 72 px, 9 × 3 grid of 24 × 24 tiles)
│   ├── tilemap-backgrounds_packed.png# Backgrounds sheet (192 × 72 px, 24 × 24 tiles)
│   ├── characters/              # Individual character & enemy frames (tile_0000.png - tile_0026.png)
│   ├── backgrounds/             # Individual background tiles (tile_0000.png - tile_0023.png)
│   └── tiles/
│       ├── Blocks/              # Individual terrain, wall, trap, and item tiles (tile_0000.png - tile_0179.png)
│       ├── Characters/          # Individual character & enemy tiles (tile_0000.png - tile_0026.png)
│       └── Backgrounds/         # Individual background tiles (tile_0000.png - tile_0023.png)
└── ASSETS.md                    # This documentation file
```

---

## Background and music

The visible clouds come from columns 0–3 of row 1 in [the existing background sheet](platformer/tilemap-backgrounds_packed.png). Each cell is 24 × 24. After visual inspection, the game samples the pale sky color and makes it transparent in an RGBA strip. The white clouds and darker hill silhouettes receive separate night colors. Skyline moves this strip by 2 UI units per horizontal camera tile. The buildings move by 4, 9 and 16 units. The tower uses the existing libGDX line and rectangle drawing helpers. Restoring relay five lights the lattice, windows and expanding radio pulses.

AudioManager loads three independent looping streams. The two starter MP3 files cover gameplay and the menu. [Standby](Music/standby.wav) was composed locally for this project using synthesized keys, soft chords and a short echo. It is an eight-bar loop at 120 BPM with wrapped note tails, 22,050 Hz mono signed 16-bit PCM. No external samples were added. Pause switches to Standby, including the pause submenus. Resume preserves the gameplay position. The win and loss sounds are one-shot effects over the menu track.

## 2. Tilemap Coordinates (`tilemap_packed.png`)

- **Tile Size:** `18 × 18` pixels
- **Grid Layout:** 20 columns × 9 rows

Both sheets use zero-based `(column, row)` coordinates from the top left. Level coordinates start at the bottom left. Numbers in parentheses after object names are map IDs.

| Element | Grid (column, row) | Tile file | Description |
| :--- | :--- | :--- | :--- |
| **Grass Top** | (0–3, 0) | `tile_0000..0003` | Grass-topped ground variants |
| **Grass Blocks** | (0–3, 1) | `tile_0020..0023` | Grass-topped dirt blocks |
| **Dirt Filler** | (4, 1) | `tile_0024` | Underground dirt block |
| **Wall (`0`)** | (0–3, 2/3/6/7) | `tile_0040..0043`, `0060..0063`, `0120..0123`, `0140..0143` | Orange terrain with neighbor-selected edges |
| **World Border (`1`)** | (6, 1) | `tile_0026` | Reserved exclusively for solid side barriers, tinted with a cyan marker |
| **Entry Door (`2`)** | (10, 7), (10, 6), (10, 5) | `tile_0150`, `tile_0130`, `tile_0110` | Base at spawn, middle one cell above, top two cells above |
| **Exit Flag (`3`)** | (11, 6), (11, 5) | `tile_0131`, `tile_0111` | Pole at exit, flag one cell above |
| **Spikes Trap (`4`)** | (8, 3) | `tile_0068` | Floor spikes in the lower half of the tile |
| **Golden Key (`6`)** | (7, 1) | `tile_0027` | Collectible key to unlock the exit |
| **Platform (`7`)** | (6, 7) | `tile_0146` | One-way wooden plank |
| **Lock Block** | (8, 1) | `tile_0028` | Covers the flag base until all key and power conditions are met |
| **Live wire (`10`)** | (11, 4) | `tile_0091` | Horizontal cable with a phase strip, warning sparks and electric arc drawn by libGDX |
| **Heart (`11`)** | (4, 2) | `tile_0044` | Full heart |
| **Speed (`12`)** | (8, 4) | `tile_0088` | Right-pointing arrow |
| **Shield (`13`)** | (7, 3) | `tile_0067` | Blue gem with a cyan shield outline |
| **Signal fragment (`14`)** | (11, 7) | `tile_0151` | Gold coin |
| **Digits** | (0–19, 8) | `tile_0160..0179` | Two sets of digits from 0 to 9 |

The enlarged sheet shows a complete orange cap and lower outline on row 2, the open-bottom surface on row 3, continuous fill on row 6 and the underside on row 7. WallTiles chooses columns 0, 1, 2 and 3 for isolated, left, middle and right cells. Only other ID 0 cells connect. This has no effect on collision, border crates or one-way planks.

The extra door and flag pieces draw behind actors. Only the base cells define the spawn and exit.

### Interactive equipment (IDs 15–27)

[DeviceRenderer](../core/src/de/tum/cit/fop/platformer/DeviceRenderer.java) uses the existing skin pixel in a 16-unit grid. Cyan rails carry paired direction marks. Gold warning plates turn orange and split along a growing crack. Magenta panels carry a white X. Chest chevrons point up for an air jump or forward for a longer dash. The archive shutter has three lamps. A ribbon badge and a cassette occupy separate stands. Numbered switch cabinets use Roman numerals and amber or green lights. The reset cabinet has a red R. Hidden rooms reuse the normal wall art until opened.

The stage 7 interface reuses `sounds/click.ogg` for both keyboard and mouse confirmation. `AudioManager.confirm` plays it at a higher pitch than the gameplay cue and respects the effects volume. `PlayerEffects` draws dust and pickup rings with the shared white pixel before the hazards. `WorldRenderer.drawWire` uses a line, an exclamation mark and a zigzag for the three electrical phases.

The door effect also plays for access panels and archive shutters. Chests and archive finds reuse the power-up effect. No new external textures or sound files are required.

---

## 3. Characters & Enemies (`tilemap-characters_packed.png`)

- **Cell Size:** `24 × 24` pixels
- **Grid Layout:** 9 columns × 3 rows

| Category | Grid (column, row) | Description |
| :--- | :--- | :--- |
| **Original Green Hero** | (0, 0), (1, 0) | Starter player artwork retained in the packed sheet |
| **Blue Hero Skin** | (2–3, 0) | Alternate character skin (idle, walk) |
| **Pink Hero Skin** | (4–5, 0) | Alternate character skin (idle, walk) |
| **Yellow Hero Skin** | (6–7, 0) | Alternate character skin (idle, walk) |
| **Patrol Enemy (`5`)** | (0, 2), (1, 2) | Small blue monster with both frames aligned to the floor |
| **Attack Enemy (`8`)** | (6–7, 1) | Red helmet with a gray spike. An amber exclamation mark appears during pursuit and while blocked. |
| **Jump Enemy (`9`)** | (8, 2), (7, 2) | Orange creature with folded wings at rest and extended wings in the air. |

The original green hero and patrol face left. The enemy renderer mirrors the packed frames for rightward travel.

## 4. Radio technician animation

The [source PNG](platformer/technician/technician.png) was generated with the built-in OpenAI image generation tool using the [character prompt](../docs/technician-prompt.txt). The [libGDX atlas](platformer/technician/technician.atlas) defines 16 independently positioned regions in the original transparent 1254 × 1254 PNG. All levels use this technician for the player.

| Sheet row | Regions from left to right | Playback |
| --- | --- | --- |
| 1 | `idle` 0, `idle` 1, `hurt`, `repair` | Hold the open-eye idle pose, blink briefly, recoil on life loss and kneel when restoring the relay. |
| 2 | `run` 0–3 | First half of the running cycle. |
| 3 | `run` 4–7 | Second half of the cycle. All eight loop at 80 ms per frame at normal speed and 1.5 times faster during a speed boost. |
| 4 | `rise`, `fall`, `dash`, `land` | Use vertical velocity for the air poses, the dash timer for the burst and a short grounded transition for landing. |

`GameAssets` loads and validates the named sequences once at startup and disposes the atlas on shutdown. Each untrimmed region is 288 × 280 pixels with the foot anchor at (144, 4) measured from its lower left. `WorldRenderer` draws every pose at `0.9f / 270f` tiles per pixel. The source faces right. A negative drawing width mirrors it around the foot anchor when facing left, leaving the shared regions untouched.

The [animation preview](../docs/technician.gif) and [level replay](../docs/technician-level.gif) were rendered using a temporary libGDX preview. The level replay shows the earlier mechanics test map and the HUD from the animation integration stage. The landing at the exit is a visual transition after the score freezes.
