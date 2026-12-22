package de.tum.cit.fop.platformer;

/** One physics step, shared by the player and the map generator's jump checks. */
final class PlatformMotion {
    static final double STEP = 1.0 / 120;
    static final double WIDTH = 0.7;
    static final double HEIGHT = 0.9;
    private static final double EPSILON = 0.00001;
    private static final double RUN_SPEED = 5.25;
    private static final double JUMP_SPEED = 10.5;
    private static final double GRAVITY = 26.25;
    private static final double MAX_FALL_SPEED = 18;

    double x;
    double y;
    double verticalSpeed;
    boolean grounded;
    private int dropSteps;

    /** Sets the bottom-left position and initial floor contact. */
    PlatformMotion(double x, double y, boolean grounded) {
        this.x = x;
        this.y = y;
        this.grounded = grounded;
    }

    /** Applies the shared impulse after the caller authorizes a jump. */
    void startJump() {
        verticalSpeed = JUMP_SPEED;
    }

    /** Advances one fixed step, resolving horizontal movement before gravity. */
    void step(LevelMap level, int direction, boolean jump, boolean drop) {
        if (jump && grounded) startJump();
        if (drop && grounded && !floorAt(level, cell(y - EPSILON), false)) dropSteps = 24;
        moveSideways(level, direction * RUN_SPEED * STEP);
        verticalSpeed = Math.max(-MAX_FALL_SPEED, verticalSpeed - GRAVITY * STEP);
        double nextY = y + verticalSpeed * STEP;
        grounded = false;
        if (verticalSpeed < 0) {
            int row = cell(nextY - EPSILON);
            if (y + EPSILON >= row + 1 && floorAt(level, row, dropSteps == 0)) {
                nextY = row + 1;
                verticalSpeed = 0;
                grounded = true;
            }
        } else {
            int row = cell(nextY + HEIGHT - EPSILON);
            if (y + HEIGHT <= row + EPSILON && floorAt(level, row, false)) {
                nextY = row - HEIGHT;
                verticalSpeed = 0;
            }
        }
        y = nextY;
        if (dropSteps > 0) dropSteps--;
    }

    /** Clips movement at solid cells and the invisible left and right limits. */
    private void moveSideways(LevelMap level, double distance) {
        if (distance == 0) return;
        double nextX = x + distance;
        int column = distance > 0 ? cell(nextX + WIDTH - EPSILON) : cell(nextX + EPSILON);
        for (int row = cell(y + EPSILON); row <= cell(y + HEIGHT - EPSILON); row++) {
            if (level.isSolid(column, row)) {
                nextX = distance > 0 ? column - WIDTH : column + 1;
                break;
            }
        }
        x = Math.max(0, Math.min(level.width() - WIDTH, nextX));
    }

    /** Checks the cells under the body, optionally including one-way platforms. */
    private boolean floorAt(LevelMap level, int row, boolean includePlatforms) {
        for (int column = cell(x + EPSILON); column <= cell(x + WIDTH - EPSILON); column++) {
            if (level.isSolid(column, row)
                    || (includePlatforms && level.idAt(column, row) == LevelMap.PLATFORM)) return true;
        }
        return false;
    }

    /** Tests overlap with an entire map cell. */
    boolean touches(LevelMap.Cell tile) {
        return overlaps(tile.x(), tile.y(), 1, 1);
    }

    /** Checks strict rectangle overlap so touching edges alone do not count. */
    boolean overlaps(double left, double bottom, double width, double height) {
        return x < left + width && x + WIDTH > left && y < bottom + height && y + HEIGHT > bottom;
    }

    /** Converts a world coordinate to its containing cell, including below zero. */
    private static int cell(double value) {
        return (int) Math.floor(value);
    }
}
