package de.tum.cit.fop.platformer;

/** Shares contact damage and terrain probes between the three enemy behaviours. */
abstract class Enemy extends Actor {
    private static final double FRAME_TIME = 0.12;
    private final DamageCause cause;
    private final Sprite idle;
    private final Sprite stride;
    double walkTime;

    /** The current action, also used to draw the detection marker. */
    enum State { IDLE, PATROLLING, CHASING, BLOCKED, JUMPING }
    State state = State.IDLE;

    /** Assigns the two animation frames for the concrete enemy type. */
    Enemy(LevelMap level, LevelMap.Cell cell, Sprite idle, Sprite stride, DamageCause cause) {
        super(level, cell);
        this.cause = cause;
        this.idle = idle;
        this.stride = stride;
    }

    /** Advances the original two-frame enemy walk cycle. */
    void animate(int direction) {
        face(direction);
        walkTime = direction != 0 && body.grounded ? walkTime + PlatformMotion.STEP : 0;
    }

    /** Selects the walking or airborne frame from the packed enemy sheet. */
    @Override
    void draw(Painter painter, double alpha) {
        boolean standing = body.grounded && (int) (walkTime / FRAME_TIME) % 2 == 0;
        painter.actor(standing ? idle : stride, facing() > 0, renderX(alpha) + width / 2, renderY(alpha));
    }

    /** Chooses and performs one action using the player's current physics position. */
    abstract void update(LevelMap level, Player player);

    /** Requests damage on body contact. */
    @Override
    void onPlayerContact(Contacts world) {
        world.hit(cause);
    }

    /** Tests the wall and support just beyond the next edge. */
    final boolean blockedAhead(LevelMap level, int heading) {
        // Probe just beyond either edge of a single tile when standing at its center.
        double center = body.x + PlatformMotion.WIDTH / 2;
        int column = (int) Math.floor(center + heading * 0.51);
        int row = (int) Math.floor(body.y);
        return column < 0 || column >= level.width() || obstacle(level, column, row)
                || (!level.isSolid(column, row - 1)
                && level.idAt(column, row - 1) != LevelMap.PLATFORM);
    }

    /** Treats walls and visible borders as impassable terrain. */
    boolean obstacle(LevelMap level, int column, int row) {
        return level.isSolid(column, row);
    }
}
