package de.tum.cit.fop.platformer;

/** A solid maintenance panel that breaks from a tool strike or foot pressure. */
final class FragileTile extends TileObject {
    private static final int DELAY = PlatformMotion.HZ * 3 / 4;
    private final boolean wall;
    private int age;

    /** Distinguishes reinforced access panels from unstable floor plates. */
    FragileTile(LevelMap.Cell cell, boolean wall) {
        super(cell, Sprite.WALL);
        this.wall = wall;
    }

    /** Arms a floor on first foot contact, even if the player immediately jumps away. */
    void advance(LevelMap level, Player player) {
        if (wall || age >= DELAY + 60) return;
        if (age == 0 && !(player.body.grounded && player.y() == y() + 1
                && player.x() < x() + 1 && player.x() + player.width > x())) return;
        if (++age == DELAY) level.removeObstacle(spawn);
    }

    /** Breaks one adjacent panel in the direction of the tool swing. */
    boolean strike(LevelMap level, Player player, int direction) {
        if (!wall || age != 0 || player.y() >= y() + 1 || player.y() + player.height <= y()) return false;
        double gap = direction > 0 ? x() - player.x() - player.width : player.x() - x() - 1;
        if (gap < -0.00001 || gap > 0.55) return false;
        level.removeObstacle(spawn);
        age = DELAY;
        return true;
    }

    /** Draws growing cracks followed by a short accelerated fall. */
    @Override
    void draw(Painter painter, double alpha) {
        if (wall && age != 0 || age >= DELAY + 60) return;
        double fall = Math.max(0, age - DELAY + alpha) / PlatformMotion.HZ;
        painter.device(wall ? LevelMap.WEAK_WALL : LevelMap.CRUMBLE, x(), y() - 13 * fall * fall, age / (float) DELAY);
    }
}
