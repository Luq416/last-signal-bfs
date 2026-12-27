package de.tum.cit.fop.platformer;

/** Map ID 5 walks at half speed and turns at ledges, walls and borders. */
final class PatrolEnemy extends Enemy {
    int direction = 1;

    /** Starts a blue patrol facing right. */
    PatrolEnemy(LevelMap level, LevelMap.Cell cell) {
        super(level, cell, Sprite.ENEMY_IDLE, Sprite.ENEMY_STRIDE, DamageCause.PATROL);
    }

    /** Stops on a single-tile perch instead of flipping direction every tick. */
    @Override
    void update(LevelMap level, Player player) {
        int heading = 0;
        if (body.grounded) {
            if (!blockedAhead(level, direction)) heading = direction;
            else if (!blockedAhead(level, -direction)) {
                direction = -direction;
                heading = direction;
            }
        }
        state = heading == 0 ? State.IDLE : State.PATROLLING;
        move(level, heading * 0.5, false);
        animate(heading);
    }
}
