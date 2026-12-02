package de.tum.cit.fop.platformer.object;

/** A surface that actors can land on and jump through from below. */
final class OneWayPlatform extends GameObject {
    /** Places a one-way platform tile. */
    OneWayPlatform(int x, int y) {
        super(x, y, PLATFORM);
    }

    /** Supports actors falling onto its top. */
    @Override
    public boolean supportsLanding() {
        return true;
    }
}
