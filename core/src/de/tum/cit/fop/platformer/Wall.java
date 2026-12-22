package de.tum.cit.fop.platformer;

/** Solid rooftop block used by the shared level collision grid. */
final class Wall extends TileObject {
    /** Places the wall at the supplied map cell. */
    Wall(LevelMap.Cell cell) {
        super(cell, Sprite.WALL);
    }
}
