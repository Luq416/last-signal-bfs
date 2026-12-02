package de.tum.cit.fop.platformer.object;

/** A stationary obstacle that damages on contact. */
final class Trap extends GameObject {
    /** Places a static trap. */
    Trap(int x, int y) {
        super(x, y, TRAP, Contact.DAMAGE);
    }
}
