package de.tum.cit.fop.platformer;

/** Solid crate marking a visible map boundary. */
final class Border extends TileObject {
    /** Places the border at the supplied map cell. */
    Border(LevelMap.Cell cell) {
        super(cell, Sprite.CRATE);
    }
}
