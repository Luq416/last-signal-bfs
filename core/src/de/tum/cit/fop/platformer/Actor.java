package de.tum.cit.fop.platformer;

/** Shared movement, facing and interpolation for the player and enemies. */
abstract class Actor extends GameObject {
    private static final double FRAME_TIME = 0.12;
    private final Sprite idle;
    private final Sprite stride;
    final PlatformMotion body;
    private double previousX;
    private double previousY;
    private double walkTime;
    private boolean facingRight = true;

    /** Starts centered in the spawn cell with matching render and physics positions. */
    Actor(LevelMap level, LevelMap.Cell cell, Sprite idle, Sprite stride) {
        super(cell, PlatformMotion.WIDTH, PlatformMotion.HEIGHT);
        this.idle = idle;
        this.stride = stride;
        previousX = cell.x() + (1 - width) / 2;
        previousY = cell.y();
        boolean onFloor = level.isSolid(cell.x(), cell.y() - 1)
                || level.idAt(cell.x(), cell.y() - 1) == LevelMap.PLATFORM;
        body = new PlatformMotion(previousX, previousY, onFloor);
    }

    /** Returns the current horizontal physics position. */
    @Override
    double x() {
        return body.x;
    }

    /** Returns the current height of the feet. */
    @Override
    double y() {
        return body.y;
    }

    /** Saves the previous position and reports whether a horizontal move succeeded. */
    boolean move(LevelMap level, double run, boolean drop) {
        previousX = body.x;
        previousY = body.y;
        body.step(level, run, false, drop);
        return body.x != previousX;
    }

    /** Returns the last travel direction, including when standing still. */
    int facing() {
        return facingRight ? 1 : -1;
    }

    /** Advances the walk cycle and preserves the last facing direction at rest. */
    void animate(int direction) {
        if (direction != 0) facingRight = direction > 0;
        walkTime = direction != 0 && body.grounded ? walkTime + PlatformMotion.STEP : 0;
    }

    /** Interpolates the horizontal position for drawing and camera tracking. */
    double renderX(double alpha) {
        return previousX + (x() - previousX) * alpha;
    }

    /** Interpolates the vertical position for drawing and camera tracking. */
    double renderY(double alpha) {
        return previousY + (y() - previousY) * alpha;
    }

    /** Selects the walking or airborne frame and aligns it with the feet. */
    @Override
    void draw(Painter painter, double alpha) {
        boolean standing = body.grounded && (int) (walkTime / FRAME_TIME) % 2 == 0;
        painter.actor(standing ? idle : stride, facingRight, renderX(alpha) + width / 2, renderY(alpha));
    }
}
