package de.tum.cit.fop.platformer;

/** A sentry that follows a nearby technician only across supported floor. */
final class AttackEnemy extends Enemy {
    private static final double RANGE = 5;

    /** Starts a stationary red sentry. */
    AttackEnemy(LevelMap level, LevelMap.Cell cell) {
        super(level, cell, Sprite.ATTACK_IDLE, Sprite.ATTACK_STRIDE, DamageCause.SENTRY);
    }

    /** Keeps the alert visible while tracking a target, even at a blocked ledge. */
    boolean alerted() {
        return state == State.CHASING || state == State.BLOCKED;
    }

    /** Stops at floor hazards as well as solid terrain, even during a cable's safe phase. */
    @Override
    boolean obstacle(LevelMap level, int column, int row) {
        int tile = level.idAt(column, row);
        return super.obstacle(level, column, row) || tile == LevelMap.TRAP || tile == LevelMap.WIRE;
    }

    /** Takes direction exclusively from the target and never reverses at an obstacle. */
    @Override
    void update(LevelMap level, Player player) {
        double dx = player.x() - x();
        double dy = player.y() - y();
        int heading = 0;
        if (dx * dx + dy * dy > RANGE * RANGE) {
            state = State.IDLE;
        } else {
            int target = Math.abs(dx) < 0.04 ? 0 : dx > 0 ? 1 : -1;
            if (!body.grounded || (target != 0 && blockedAhead(level, target))) {
                state = State.BLOCKED;
            } else {
                state = State.CHASING;
                heading = target;
            }
        }
        move(level, heading * 0.75, false);
        animate(heading);
    }
}
