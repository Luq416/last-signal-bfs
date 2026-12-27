package de.tum.cit.fop.platformer;

/** A floor cable with safe, warning and damaging intervals on the simulation clock. */
final class Wire extends Trigger {
    /** The same phase drives both rendering and damage. */
    enum Phase { SAFE, WARNING, LIVE }
    private static final int SAFE_END = 2 * PlatformMotion.HZ;
    private static final int WARNING_END = SAFE_END + PlatformMotion.HZ;
    private static final int PERIOD = WARNING_END + PlatformMotion.HZ * 3 / 2;
    int tick;

    /** Limits the damage area to the exposed cable above the floor. */
    Wire(LevelMap.Cell cell) {
        super(cell, Sprite.CABLE, 1, 0.45);
    }

    /** Advances the cycle once per fixed update, including while off screen. */
    void advance() {
        tick = (tick + 1) % PERIOD;
    }

    /** Returns the current contact and rendering state. */
    Phase phase() {
        if (tick < SAFE_END) return Phase.SAFE;
        return tick < WARNING_END ? Phase.WARNING : Phase.LIVE;
    }

    /** Returns the remaining fraction for the current phase's countdown strip. */
    float remaining() {
        return switch (phase()) {
            case SAFE -> 1f - (float) tick / SAFE_END;
            case WARNING -> (float) (WARNING_END - tick) / (WARNING_END - SAFE_END);
            case LIVE -> (float) (PERIOD - tick) / (PERIOD - WARNING_END);
        };
    }

    /** Only the energized cable requests damage. */
    @Override
    void onPlayerContact(Contacts world) {
        if (phase() == Phase.LIVE) world.hit(DamageCause.WIRE);
    }
}
