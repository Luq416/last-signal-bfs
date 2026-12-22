package de.tum.cit.fop.platformer;

/** Named frames in the packed terrain and character sheets, indexed from the top left. */
enum Sprite {
    WALL(0, 6), CRATE(6, 1), PLANK(6, 7), SPIKES(8, 3), KEY(7, 1),
    DOOR_BASE(10, 7), DOOR_MIDDLE(10, 6), DOOR_TOP(10, 5), POLE(11, 6), FLAG(11, 5),
    LOCK(8, 1), CABLE(11, 4), HEART(4, 2), SPEED(8, 4), SHIELD(7, 3), FRAGMENT(11, 7),
    PLAYER_IDLE(0, 0, true), PLAYER_STRIDE(1, 0, true),
    ENEMY_IDLE(0, 2, true), ENEMY_STRIDE(1, 2, true),
    ATTACK_IDLE(6, 1, true), ATTACK_STRIDE(7, 1, true),
    JUMPER_IDLE(8, 2, true), JUMPER_AIR(7, 2, true);

    final int column;
    final int row;
    final boolean character;

    /** Selects a terrain tile. */
    Sprite(int column, int row) {
        this(column, row, false);
    }

    /** Selects a cell and its source sheet. */
    Sprite(int column, int row, boolean character) {
        this.column = column;
        this.row = row;
        this.character = character;
    }
}
