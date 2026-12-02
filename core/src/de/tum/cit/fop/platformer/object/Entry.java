package de.tum.cit.fop.platformer.object;

/** Marks the player's spawn and respawn position. */
final class Entry extends GameObject {
    /** Places an entrance marker. */
    Entry(int x, int y) {
        super(x, y, ENTRY);
    }
}
