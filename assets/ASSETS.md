# 2D Platformer Asset Documentation

This directory contains all the 2D platformer graphical and audio assets for the FoP Project. All assets are licensed under **CC0 (Creative Commons Zero / Public Domain)** created by Kenney (https://kenney.nl) and OpenGameArt.

---

## 1. Directory Structure

```
assets/
├── Music/
│   ├── background.mp3           # Gameplay background music (retro 8-bit adventure)
│   └── menu.mp3                 # Menu and pause screen music (ambient melody by mrpoly)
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

## 2. Tilemap Coordinates (`tilemap_packed.png`)

- **Tile Size:** `18 × 18` pixels
- **Grid Layout:** 20 columns × 9 rows

Both sheets use zero-based `(column, row)` coordinates from the top left. Level coordinates start at the bottom left. Numbers in parentheses after object names are map IDs.

| Element | Grid (column, row) | Tile file | Description |
| :--- | :--- | :--- | :--- |
| **Grass Top** | (0–3, 0) | `tile_0000..0003` | Grass-topped ground variants |
| **Grass Blocks** | (0–3, 1) | `tile_0020..0023` | Grass-topped dirt blocks |
| **Dirt Filler** | (4, 1) | `tile_0024` | Underground dirt block |
| **Wall Block (`0`)** | (0, 6) | `tile_0120` | Solid wall |
| **World Border (`1`)** | (6, 1) | `tile_0026` | Solid wooden crate |
| **Hazard Border (`1`)** | — | — | Industrial hazard border block. 素材表中未找到 |
| **Entry Door (`2`)** | (10, 7), (10, 6), (10, 5) | `tile_0150`, `tile_0130`, `tile_0110` | Base at spawn, middle one cell above, top two cells above |
| **Exit Flag (`3`)** | (11, 6), (11, 5) | `tile_0131`, `tile_0111` | Pole at exit, flag one cell above |
| **Spikes Trap (`4`)** | (8, 3) | `tile_0068` | Floor spikes in the lower half of the tile |
| **Golden Key (`6`)** | (7, 1) | `tile_0027` | Collectible key to unlock the exit |
| **Platform (`7`)** | (6, 7) | `tile_0146` | One-way wooden plank |
| **Lock Block** | (8, 1) | `tile_0028` | Keyhole block |
| **Coin** | (11–12, 7) | `tile_0151..0152` | Coin frames |
| **Heart** | (4–6, 2) | `tile_0044..0046` | Full, half and empty hearts |
| **Power-up** | — | — | Speed boots power-up icon. 素材表中未找到 |
| **Digits** | (0–19, 8) | `tile_0160..0179` | Two sets of digits from 0 to 9 |

The extra door and flag pieces draw behind actors. Only the base cells define the spawn and exit.

---

## 3. Characters & Enemies (`tilemap-characters_packed.png`)

- **Cell Size:** `24 × 24` pixels
- **Grid Layout:** 9 columns × 3 rows

| Category | Grid (column, row) | Description |
| :--- | :--- | :--- |
| **Player (Green Hero)** | (0, 0), (1, 0) | First frame at rest, both while walking, second while airborne |
| **Blue Hero Skin** | (2–3, 0) | Alternate character skin (idle, walk) |
| **Pink Hero Skin** | (4–5, 0) | Alternate character skin (idle, walk) |
| **Yellow Hero Skin** | (6–7, 0) | Alternate character skin (idle, walk) |
| **Patrol Enemy (`5`)** | (0, 2), (1, 2) | Small blue monster with both frames aligned to the floor |
| **Small Critter (`5`)** | (4–5, 1) | Small yellow fish-like creature with a forked tail. Intended as a secondary walking critter. |
| **Jump Enemy (`5`)** | (0–2, 2) small, (3–5, 2) large | Blue monsters with gray feet and a flattened pose in each set. Intended to jump at regular intervals. |
| **Attack Enemy (`5`)** | (6–8, 2) | Orange flying creature with gray wings. Intended to flap its wings and charge or dive. |
| **Spiky Monster (`5`)** | (6–8, 1) | Armored obstacle with a red shell and a single gray spike on top. |

The player and patrol frames face left. The game mirrors them for rightward travel and keeps the last facing direction at rest.
