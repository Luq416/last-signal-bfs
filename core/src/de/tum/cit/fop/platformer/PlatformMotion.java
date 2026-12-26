package de.tum.cit.fop.platformer;

import java.util.List;

/** One physics step, shared by the player and the map generator's jump checks. */
final class PlatformMotion {
    static final int HZ = 120;
    static final double STEP = 1.0 / HZ;
    static final double WIDTH = 0.7;
    static final double HEIGHT = 0.9;
    private static final double STEP_TOLERANCE = HEIGHT * 0.2;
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
    private MovingPlatform standingOn;
    private MovingPlatform boardingLift;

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
        standingOn = source.standingOn;
        boardingLift = source.boardingLift;
    }

    /** Applies the shared impulse after the caller authorizes a jump. */
    void startJump() {
        standingOn = null;
        boardingLift = null;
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
        double previousX = x;
        double previousY = y;
        // A rising lift can overtake airborne feet near the apex, but never grab a takeoff.
        boolean canRide = dropSteps == 0 && !(grounded && verticalSpeed > 0);
        boolean wasGrounded = grounded;
        if (canRide && grounded && !decks.isEmpty()) carry(level);
        standingOn = null;
        moveSideways(level, run * RUN_SPEED * STEP);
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
        if (canRide && !decks.isEmpty()) {
            landOnDeck(level, previousX, previousY, wasGrounded);
        } else {
            boardingLift = null;
        }
        if (dropSteps > 0) dropSteps--;
    }

    /** Follows the previous support before applying the player's horizontal input. */
    private void carry(LevelMap level) {
        if (standingOn == null) {
            // A spawn directly on a deck has no preceding landing.
            for (MovingPlatform deck : decks) {
                if (deck.under(x, 0) && Math.abs(y - deck.top(0)) <= EPSILON) {
                    standingOn = deck;
                    break;
                }
            }
        }
        if (standingOn == null) return;
        if (standingOn.vertical) {
            double top = standingOn.top(1);
            int row = cell(top - EPSILON);
            if (top < y && y + EPSILON >= row + 1 && floorAt(level, row, true)) return;
            if (fitsAt(level, top)) y = top;
        } else {
            moveSideways(level, standingOn.left(1) - standingOn.left(0));
        }
    }

    /** Resolves swept landings and small steps from a roof onto a lift in either direction. */
    private void landOnDeck(LevelMap level, double previousX, double previousY, boolean wasGrounded) {
        MovingPlatform pending = boardingLift;
        boardingLift = null;
        for (MovingPlatform deck : decks) {
            if (!deck.under(x, 1)) continue;
            double top = deck.top(1);
            boolean crossed = previousY + EPSILON >= deck.top(0) && y <= top + EPSILON;
            boolean walking = wasGrounded && deck.vertical && x != previousX;
            boolean stepping = walking && (Math.abs(previousY - top) <= STEP_TOLERANCE + EPSILON
                    || pending == deck);
            if (!crossed && !stepping) continue;

            // Keep the trailing foot on the roof until the full body clears its edge.
            if (grounded && y > top + EPSILON) {
                double center = deck.left(1) + (deck.width - WIDTH) / 2;
                if (stepping && standingOn == null && Math.abs(x - center) < Math.abs(previousX - center)) {
                    boardingLift = deck;
                }
                continue;
            }
            if (!fitsAt(level, top)) continue;
            y = top;
            verticalSpeed = 0;
            grounded = true;
            standingOn = deck;
            boardingLift = null;
        }
    }

    /** Prevents a lift from pushing an overhanging player through a roof or ceiling. */
    private boolean fitsAt(LevelMap level, double top) {
        return !floorAt(level, cell(top + EPSILON), false)
                && !floorAt(level, cell(top + HEIGHT - EPSILON), false);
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
