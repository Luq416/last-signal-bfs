package de.tum.cit.fop.platformer.object;

/** The collectible that unlocks the exit. */
final class Key extends GameObject {
    /** Places a key pickup. */
    Key(int x, int y) {
        super(x, y, KEY, Contact.COLLECT_KEY);
    }
}
