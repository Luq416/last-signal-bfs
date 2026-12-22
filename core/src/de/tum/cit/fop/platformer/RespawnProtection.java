package de.tum.cit.fop.platformer;

/** Drives both temporary immunity and the existing blink effect from one physics timer. */
final class RespawnProtection {
    private static final int DURATION = (int) Math.round(1.5 / PlatformMotion.STEP);
    private static final int BLINK_STEPS = 12;
    private int remaining;

    /** Starts on a respawn and clears on a full restart. */
    void onEvent(GameEvent event) {
        if (event == GameEvent.RESPAWNED) remaining = DURATION;
        if (event == GameEvent.RESTARTED) remaining = 0;
    }

    /** Reports whether obstacle and enemy hits are harmless this step. */
    boolean active() {
        return remaining > 0;
    }

    /** Counts down after the current step's contact checks. */
    void advance() {
        if (remaining > 0) remaining--;
    }

    /** Alternates bright and dim intervals while protected. */
    boolean visible() {
        return remaining / BLINK_STEPS % 2 == 0;
    }
}
