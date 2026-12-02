package de.tum.cit.fop.platformer.object;

/** A surface that actors can land on and jump through from below. */
final class OneWayPlatform extends GameObject {
    /** Places a one-way platform tile. */
    OneWayPlatform(int x, int y) {
        super(x, y, PLATFORM);
    }

    /** Supports landings while the inherited isSolid() allows passage from below and the sides. */
    @Override
    public boolean supportsLanding() {
        return true;
    }
}
