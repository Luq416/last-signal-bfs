package de.tum.cit.fop.platformer;

/** Stationary tile that participates in the world's ordered player contact checks. */
abstract class Trigger extends TileObject {
    /** Creates a full-cell trigger. */
    Trigger(LevelMap.Cell cell, Sprite sprite) {
        super(cell, sprite);
    }

    /** Creates a trigger with a smaller contact area. */
    Trigger(LevelMap.Cell cell, Sprite sprite, double width, double height) {
        super(cell, sprite, width, height);
    }

    /** Applies the rule for this particular tile. */
    @Override
    abstract void onPlayerContact(Contacts world);
}
