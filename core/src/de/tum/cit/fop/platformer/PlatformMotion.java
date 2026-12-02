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

    PlatformMotion(double x, double y, boolean grounded) {
        this.x = x;
        this.y = y;
        this.grounded = grounded;
    }

    void step(LevelMap level, int direction, boolean jump, boolean drop) {
        if (jump && grounded) verticalSpeed = JUMP_SPEED;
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

    private boolean floorAt(LevelMap level, int row, boolean includePlatforms) {
        for (int column = cell(x + EPSILON); column <= cell(x + WIDTH - EPSILON); column++) {
            if (level.isSolid(column, row)
                    || (includePlatforms && level.idAt(column, row) == LevelMap.PLATFORM)) return true;
        }
        return false;
    }

    boolean touches(LevelMap.Cell tile) {
        return x < tile.x() + 1 && x + WIDTH > tile.x() && y < tile.y() + 1 && y + HEIGHT > tile.y();
    }

    private static int cell(double value) {
        return (int) Math.floor(value);
    }
}
