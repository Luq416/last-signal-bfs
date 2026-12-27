package de.tum.cit.fop.platformer;

/** A winged hazard that launches vertically at a fixed interval. */
final class JumpEnemy extends Enemy {
    private static final int PERIOD = 2 * PlatformMotion.HZ;
    int untilJump = PERIOD;

    /** Begins at the original column with one full period before takeoff. */
    JumpEnemy(LevelMap level, LevelMap.Cell cell) {
        super(level, cell, Sprite.JUMPER_IDLE, Sprite.JUMPER_AIR, DamageCause.JUMPER);
    }

    /** Reuses the same impulse each cycle, allowing a low ceiling to limit the arc. */
    @Override
    void update(LevelMap level, Player player) {
        if (untilJump > 0) untilJump--;
        if (untilJump == 0 && body.grounded) {
            body.startJump();
            untilJump = PERIOD;
        }
        move(level, 0, false);
        state = body.grounded ? State.IDLE : State.JUMPING;
    }
}
