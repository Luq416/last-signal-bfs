package de.tum.cit.fop.platformer.gameplay;

import de.tum.cit.fop.platformer.level.LevelMap;
import de.tum.cit.fop.platformer.object.GameObject;

/** One physics step, shared by the player and the map generator's jump checks. */
public final class PlatformMotion {
    public static final double STEP = 1.0 / 120;
    public static final double WIDTH = 0.7;
    public static final double HEIGHT = 0.9;
    private static final double EPSILON = 0.00001;
    private static final double RUN_SPEED = 5.25;
    private static final double JUMP_SPEED = 10.5;
    private static final double GRAVITY = 26.25;
    private static final double MAX_FALL_SPEED = 18;

    private double x;
    private double y;
    private double verticalSpeed;
    private boolean grounded;
    private int dropSteps;

    /** Places a moving actor at its initial position. */
    public PlatformMotion(double x, double y, boolean grounded) {
        this.x = x;
        this.y = y;
        this.grounded = grounded;
    }

    /** Advances the actor by one fixed step and resolves terrain collisions. */
    public void step(LevelMap level, int direction, boolean jump, boolean drop) {
        step(level, direction, jump, drop, false);
    }

    /** Also treats an unpowered exit as solid for the player. */
    public void step(LevelMap level, int direction, boolean jump, boolean drop, boolean lockedExit) {
        if (jump && grounded) verticalSpeed = JUMP_SPEED;
        if (drop && grounded && !floorAt(level, cell(y - EPSILON), false, lockedExit)) dropSteps = 24;
        moveSideways(level, direction * RUN_SPEED * STEP, lockedExit);
        verticalSpeed = Math.max(-MAX_FALL_SPEED, verticalSpeed - GRAVITY * STEP);
        double nextY = y + verticalSpeed * STEP;
        grounded = false;
        if (verticalSpeed < 0) {
            int row = cell(nextY - EPSILON);
            if (y + EPSILON >= row + 1 && floorAt(level, row, dropSteps == 0, lockedExit)) {
                nextY = row + 1;
                verticalSpeed = 0;
                grounded = true;
            }
        } else {
            int row = cell(nextY + HEIGHT - EPSILON);
            if (y + HEIGHT <= row + EPSILON && floorAt(level, row, false, lockedExit)) {
                nextY = row - HEIGHT;
                verticalSpeed = 0;
            }
        }
        y = nextY;
        if (dropSteps > 0) dropSteps--;
    }

    /** Applies horizontal movement up to the nearest wall or map edge. */
    private void moveSideways(LevelMap level, double distance, boolean lockedExit) {
        if (distance == 0) return;
        double nextX = x + distance;
        int column = distance > 0 ? cell(nextX + WIDTH - EPSILON) : cell(nextX + EPSILON);
        for (int row = cell(y + EPSILON); row <= cell(y + HEIGHT - EPSILON); row++) {
            if (level.isSolid(column, row, lockedExit)) {
                nextX = distance > 0 ? column - WIDTH : column + 1;
                break;
            }
        }
        x = Math.max(0, Math.min(level.width() - WIDTH, nextX));
    }

    /** Checks the tiles covered by the actor's current horizontal bounds. */
    private boolean floorAt(LevelMap level, int row, boolean includePlatforms, boolean lockedExit) {
        for (int column = cell(x + EPSILON); column <= cell(x + WIDTH - EPSILON); column++) {
            boolean floor = includePlatforms ? level.supportsLanding(column, row, lockedExit)
                    : level.isSolid(column, row, lockedExit);
            if (floor) return true;
        }
        return false;
    }

    /** Checks overlap with a stationary map object. */
    boolean touches(GameObject object) {
        return x < object.x() + 1 && x + WIDTH > object.x() && y < object.y() + 1 && y + HEIGHT > object.y();
    }

    /** Checks whether the actor overlaps a static trap. */
    public boolean touchesTrap(LevelMap level) {
        int right = (int) Math.ceil(x + WIDTH) - 1;
        int top = (int) Math.ceil(y + HEIGHT) - 1;
        for (int row = cell(y); row <= top; row++) {
            for (int column = cell(x); column <= right; column++) {
                if (level.isTrap(column, row)) return true;
            }
        }
        return false;
    }

    /** Checks overlap between two actors with the same bounds. */
    boolean touches(PlatformMotion other) {
        return Math.abs(x - other.x) < WIDTH && Math.abs(y - other.y) < HEIGHT;
    }

    /** Returns the actor's left edge in world units. */
    public double x() {
        return x;
    }

    /** Returns the actor's feet position in world units. */
    public double y() {
        return y;
    }

    /** Reports whether the most recent step ended on a floor. */
    public boolean grounded() {
        return grounded;
    }

    /** Finds the grid cell that contains a world coordinate. */
    private static int cell(double value) {
        return (int) Math.floor(value);
    }
}
