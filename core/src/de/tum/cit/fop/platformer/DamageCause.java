package de.tum.cit.fop.platformer;

/** Explains a hit after the player and enemies have already returned to their spawns. */
enum DamageCause {
    SPIKES("Spikes", "Jump before the first spike."),
    WIRE("Live wire", "Cross on the flat line. Avoid the zigzag."),
    PATROL("Patrol bot", "Jump as the bot turns away."),
    SENTRY("Chasing sentry", "Use the planks above its patrol."),
    JUMPER("Jumping guard", "Wait for it to land, then jump."),
    FALL("Fell off the roof", "Jump at the edge. Dash across long gaps.");

    final String label;
    final String tip;

    /** Keeps the retry instruction alongside its cause. */
    DamageCause(String label, String tip) {
        this.label = label;
        this.tip = tip;
    }
}
