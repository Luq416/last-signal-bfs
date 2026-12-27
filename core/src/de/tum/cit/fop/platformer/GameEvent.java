package de.tum.cit.fop.platformer;

/** One notification per completed gameplay action. */
enum GameEvent {
    PANEL_OPENED,
    JUMPED, LANDED, DASHED, KEY_COLLECTED, DOOR_OPENED, POWER_UP, FRAGMENT_COLLECTED, SHIELD_BROKEN,
    LEVEL_COMPLETED, LIFE_LOST, GAME_OVER, RESPAWNED, RESTARTED
}
