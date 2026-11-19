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

| Element | Grid (Row, Col) | Tile ID | Description |
| :--- | :--- | :--- | :--- |
| **Grass Top** | Row 0, Col 1 | `tile_0001` | Flat grass top ground surface |
| **Grass Slope Left** | Row 0, Col 0 | `tile_0000` | Left diagonal grassy slope |
| **Grass Slope Right**| Row 0, Col 2 | `tile_0002` | Right diagonal grassy slope |
| **Floating Grass** | Row 1, Col 0..2 | `tile_0020..0022` | Floating grass platform (left, center, right) |
| **Dirt Filler** | Row 1, Col 1 | `tile_0021` | Underground dirt block |
| **Wall Block (`0`)** | Row 6, Col 0 | `tile_0120` | Solid stone brick wall block |
| **World Border (`1`)**| Row 6, Col 9 | `tile_0129` | Reinforced steel bedrock border block |
| **Hazard Border (`1`)**| Row 6, Col 10 | `tile_0130` | Industrial hazard border block |
| **Platform** | Row 5, Col 10 | `tile_0110` | **Semi-solid one-way platform** (jump up through, press Down to drop down) |
| **Entry Door (`2`)** | Row 2 & 3, Col 16 | `tile_0056 & 0076`| Two-tile tall arched entrance door (top + bottom) |
| **Exit Flag (`3`)** | Row 5, Col 11 | `tile_0111` | Level exit goal flag |
| **Spikes Trap (`4`)**| Row 3, Col 8 | `tile_0068` | Static floor spikes hazard |
| **Golden Key (`6`)** | Row 1, Col 7 | `tile_0027` | Collectible key to unlock the exit |
| **Lock Block** | Row 1, Col 8 | `tile_0028` | Locked obstacle block requiring a key |
| **Coin** | Row 7, Col 11–12 | `tile_0151..0152` | Score collectible coin |
| **Heart / Life** | Row 8, Col 6 | `tile_0166` | Collectable life (heart) |
| **Power-up** | Row 8, Col 10 | `tile_0170` | Power-up icon (speed boots) |

---

## 3. Characters & Enemies (`tilemap-characters_packed.png`)

- **Cell Size:** `24 × 24` pixels
- **Grid Layout:** 9 columns × 3 rows

| Category | Grid (Row, Col) | Description |
| :--- | :--- | :--- |
| **Player (Green Hero)** | Row 0, Col 0 | Idle standing pose |
| **Player (Green Hero)** | Row 0, Col 1 | Walking stride pose |
| **Blue Hero Skin** | Row 0, Col 2–3 | Alternate character skin (idle, walk) |
| **Pink Hero Skin** | Row 0, Col 4–5 | Alternate character skin (idle, walk) |
| **Yellow Hero Skin** | Row 0, Col 6–7 | Alternate character skin (idle, walk) |
| **Patrol Enemy (`5`)** | Row 1, Col 2–3 | Walking Beetle / Bug (Patrol behavior: moves left/right) |
| **Small Critter (`5`)** | Row 1, Col 4–5 | Secondary walking critter |
| **Jump Enemy (`5`)** | Row 2, Col 0–2 | Slime / Frog (Jump behavior: jumps at regular intervals) |
| **Attack Enemy (`5`)** | Row 2, Col 3–5 | Flying Bat (Attack behavior: flaps wings and charges/dives) |
| **Spiky Monster (`5`)** | Row 2, Col 6–8 | Armored spiky snail obstacle |
