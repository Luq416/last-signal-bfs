package de.tum.cit.fop.platformer;

/** Default patrol for map ID 5, walking at half the courier speed. */
final class Enemy extends Actor {
    private int direction = 1;
    private boolean walkingTick;

    /** Starts the patrol at the original map position. */
    Enemy(LevelMap level, LevelMap.Cell cell) {
        super(level, cell, Sprite.ENEMY_IDLE, Sprite.ENEMY_STRIDE);
    }

    /** Requests damage on body contact. */
    @Override
    void onPlayerContact(Contacts world) {
        world.hit();
    }

    /** Reverses only if there is a safe tile in the other direction. */
    @Override
    void update(LevelMap level, GameEvents events) {
        boolean blocked = blockedAhead(level, direction);
        if (blocked && body.grounded && !blockedAhead(level, -direction)) {
            direction = -direction;
            blocked = false;
        }
        int heading = blocked ? 0 : direction;
        walkingTick = !walkingTick;
        move(level, walkingTick ? heading : 0, false);
        animate(heading);
    }

    /** Tests the wall and support just beyond the next edge. */
    private boolean blockedAhead(LevelMap level, int heading) {
        // Probe just beyond either edge of a single tile when standing at its center.
        double center = body.x + PlatformMotion.WIDTH / 2;
        int column = (int) Math.floor(center + heading * 0.51);
        int row = (int) Math.floor(body.y);
        return level.isSolid(column, row) || (!level.isSolid(column, row - 1)
                && level.idAt(column, row - 1) != LevelMap.PLATFORM);
    }
}
