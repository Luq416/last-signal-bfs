package de.tum.cit.fop.platformer.object;

/** Requests level completion when the player reaches the exit. */
final class Exit extends GameObject {
    /** Places an exit marker. */
    Exit(int x, int y) {
        super(x, y, EXIT, Contact.REACH_EXIT);
    }
}
