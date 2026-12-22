package de.tum.cit.fop.platformer;

/** One-way plank whose landing and drop rules are handled by PlatformMotion. */
final class Platform extends TileObject {
    /** Places the platform at the supplied map cell. */
    Platform(LevelMap.Cell cell) {
        super(cell, Sprite.PLANK);
    }
}
