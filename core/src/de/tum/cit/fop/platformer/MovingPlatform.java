package de.tum.cit.fop.platformer;

/** A one-way deck that shuttles right or up from its marker, then returns. */
final class MovingPlatform extends GameObject {
    private static final int STEPS_PER_TILE = PlatformMotion.HZ / 2;
    private final boolean vertical;
    private final int end;
    private int phase;
    private double previous;
    private double offset;

    /** Reserves headroom along the rail, stopping short of walls and doors. */
    MovingPlatform(LevelMap level, LevelMap.Cell cell, boolean vertical) {
        super(cell, 1, 1);
        this.vertical = vertical;
        int range = 0;
        for (int i = 1; i <= 3; i++) {
            int x = cell.x() + (vertical ? 0 : i);
            int y = cell.y() + (vertical ? i : 0);
            if (x >= level.width() || level.isSolid(x, y) || level.isSolid(x, y + 1)
                    || level.idAt(x, y) == LevelMap.EXIT || level.idAt(x, y + 1) == LevelMap.EXIT) break;
            range = i;
        }
        end = range * STEPS_PER_TILE;
    }

    /** Computes both endpoints from integer ticks so round trips never accumulate drift. */
    void advance() {
        if (end == 0) return;
        previous = offset;
        phase = (phase + 1) % (2 * end);
        offset = Math.min(phase, 2 * end - phase) / (double) STEPS_PER_TILE;
    }

    /** Returns the deck's left edge at the given interpolation fraction. */
    double left(double alpha) {
        return spawn.x() + (vertical ? 0 : previous + (offset - previous) * alpha);
    }

    /** Returns the walkable surface at the same instant as the rider. */
    double top(double alpha) {
        return spawn.y() + 1 + (vertical ? previous + (offset - previous) * alpha : 0);
    }

    /** Tests horizontal foot contact, excluding a single touching edge. */
    boolean under(double x, double alpha) {
        return x + PlatformMotion.WIDTH > left(alpha) && x < left(alpha) + width;
    }

    /** Draws the directional lights at the interpolated position. */
    @Override
    void draw(Painter painter, double alpha) {
        painter.device(vertical ? LevelMap.LIFT : LevelMap.SHUTTLE, left(alpha), top(alpha) - 1, 0);
    }
}
