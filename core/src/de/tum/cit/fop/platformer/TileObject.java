package de.tum.cit.fop.platformer;

/** A stationary map object drawn at the full size of its original cell. */
abstract class TileObject extends GameObject {
    private final Sprite sprite;

    /** Uses a full cell for both drawing and contact. */
    TileObject(LevelMap.Cell cell, Sprite sprite) {
        this(cell, sprite, 1, 1);
    }

    /** Allows the contact area to be smaller than the sprite. */
    TileObject(LevelMap.Cell cell, Sprite sprite, double width, double height) {
        super(cell, width, height);
        this.sprite = sprite;
    }

    /** Draws the base tile independently of its collision area. */
    @Override
    void draw(Painter painter, double alpha) {
        painter.tile(sprite, spawn.x(), spawn.y());
    }
}
