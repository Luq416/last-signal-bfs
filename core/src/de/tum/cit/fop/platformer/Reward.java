package de.tum.cit.fop.platformer;

/** Stable save names for permanent finds, independent of the order of levels. */
enum Reward {
    DOUBLE_JUMP(LevelMap.JUMP_CHEST, "Double jump"),
    LONG_DASH(LevelMap.DASH_CHEST, "Long dash"),
    BADGE(LevelMap.BADGE, "Crew badge"),
    TAPE(LevelMap.TAPE, "Emergency tape");

    final int id;
    final String label;

    /** Associates a marker with its HUD name. */
    Reward(int id, String label) {
        this.id = id;
        this.label = label;
    }
}
