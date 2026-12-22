package de.tum.cit.fop.platformer;

/** Named frames in the packed terrain and character sheets, indexed from the top left. */
enum Sprite {
    WALL(0, 6), CRATE(6, 1), PLANK(6, 7), SPIKES(8, 3), KEY(7, 1),
    DOOR_BASE(10, 7), DOOR_MIDDLE(10, 6), DOOR_TOP(10, 5), POLE(11, 6), FLAG(11, 5),
    PLAYER_IDLE(0, 0, true), PLAYER_STRIDE(1, 0, true),
    ENEMY_IDLE(0, 2, true), ENEMY_STRIDE(1, 2, true);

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
