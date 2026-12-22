package de.tum.cit.fop.platformer;

/** Spawn marker with two decorative door pieces. */
final class Entry extends TileObject {
    /** Places the entry at the supplied map cell. */
    Entry(LevelMap.Cell cell) {
        super(cell, Sprite.DOOR_BASE);
    }

    /** Adds the upper decoration without creating extra map objects. */
    @Override
    void draw(Painter painter, double alpha) {
        super.draw(painter, alpha);
        painter.tile(Sprite.DOOR_MIDDLE, spawn.x(), spawn.y() + 1);
        painter.tile(Sprite.DOOR_TOP, spawn.x(), spawn.y() + 2);
    }
}
