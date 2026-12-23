package de.tum.cit.fop.platformer;

import java.util.List;

/** One physics step, shared by the player and the map generator's jump checks. */
final class PlatformMotion {
    static final int HZ = 120;
    static final double STEP = 1.0 / HZ;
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
    boolean blocked;
    private int dropSteps;
    private int extraSolid = LevelMap.EMPTY;
    boolean touchedExtraSolid;
    List<MovingPlatform> decks = List.of();

    /** Sets the bottom-left position and initial floor contact. */
    PlatformMotion(double x, double y, boolean grounded) {
        this.x = x;
        this.y = y;
        this.grounded = grounded;
    }

    /** Copies motion state for a speculative move without affecting the original body. */
    PlatformMotion(PlatformMotion source) {
        this(source.x, source.y, source.grounded);
        verticalSpeed = source.verticalSpeed;
        dropSteps = source.dropSteps;
        extraSolid = source.extraSolid;
        decks = source.decks;
    }

    /** Applies the shared impulse after the caller authorizes a jump. */
    void startJump() {
        verticalSpeed = JUMP_SPEED;
    }

    /** Adds one session-specific obstacle type to this body only. EMPTY restores ordinary terrain. */
    void setExtraSolid(int id) {
        extraSolid = id;
    }

    /** Uses signed multiples of running speed, resolving horizontal movement before gravity. */
    void step(LevelMap level, double run, boolean jump, boolean drop) {
        touchedExtraSolid = false;
        if (jump && grounded) startJump();
        if (drop && grounded && !floorAt(level, cell(y - EPSILON), false)) dropSteps = 24;
        MovingPlatform ride = null;
        if (grounded && verticalSpeed <= 0 && dropSteps == 0 && !decks.isEmpty()) {
            for (MovingPlatform deck : decks) {
                if (Math.abs(y - deck.top(0)) < EPSILON && deck.under(x, 0)) {
                    ride = deck;
                    moveSideways(level, deck.left(1) - deck.left(0));
                    break;
                }
            }
        }
        moveSideways(level, run * RUN_SPEED * STEP);
        verticalSpeed = Math.max(-MAX_FALL_SPEED, verticalSpeed - GRAVITY * STEP);
        double nextY = y + verticalSpeed * STEP;
        if (ride != null && ride.under(x, 1)) nextY = Math.min(nextY, ride.top(1));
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
        if (dropSteps == 0 && !decks.isEmpty()) {
            for (MovingPlatform deck : decks) {
                double top = deck.top(1);
                if (y + EPSILON < deck.top(0) || nextY > top || !deck.under(x, 1)) continue;
                // An overhanging rider may meet a neighboring ceiling. Let the lift pass through.
                if (top > y && (floorAt(level, cell(top + EPSILON), false)
                        || floorAt(level, cell(top + HEIGHT - EPSILON), false))) continue;
                nextY = top;
                verticalSpeed = 0;
                grounded = true;
            }
        }
        y = nextY;
        if (dropSteps > 0) dropSteps--;
    }

    /** Clips movement at solid cells and the invisible left and right limits. */
    private void moveSideways(LevelMap level, double distance) {
        blocked = false;
        if (distance == 0) return;
        double nextX = x + distance;
        int column = distance > 0 ? cell(nextX + WIDTH - EPSILON) : cell(nextX + EPSILON);
        for (int row = cell(y + EPSILON); row <= cell(y + HEIGHT - EPSILON); row++) {
            if (solid(level, column, row)) {
                nextX = distance > 0 ? column - WIDTH : column + 1;
                break;
            }
        }
        double clipped = Math.max(0, Math.min(level.width() - WIDTH, nextX));
        blocked = clipped != x + distance;
        x = clipped;
    }

    /** Checks the cells under the body, optionally including one-way platforms. */
    private boolean floorAt(LevelMap level, int row, boolean includePlatforms) {
        for (int column = cell(x + EPSILON); column <= cell(x + WIDTH - EPSILON); column++) {
            if (solid(level, column, row)
                    || (includePlatforms && level.idAt(column, row) == LevelMap.PLATFORM)) return true;
        }
        return false;
    }

    /** Records contact even when clipping leaves the two hitboxes exactly edge to edge. */
    private boolean solid(LevelMap level, int column, int row) {
        if (extraSolid != LevelMap.EMPTY && level.idAt(column, row) == extraSolid) {
            touchedExtraSolid = true;
            return true;
        }
        return level.isSolid(column, row);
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
