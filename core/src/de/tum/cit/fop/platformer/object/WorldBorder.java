package de.tum.cit.fop.platformer.object;

/** A wall with the course's boundary ID and its own sprite. */
final class WorldBorder extends Wall {
    /** Places a boundary block. */
    WorldBorder(int x, int y) {
        super(x, y, BORDER);
    }
}
