package de.tum.cit.fop.platformer;

/** Maps four neighboring wall bits to the orange terrain family on the packed sheet. */
final class WallTiles {
    /** Zero-based atlas coordinates measured from the upper left. */
    record Frame(int column, int row) { }

    /** Prevents construction of this rendering-only helper. */
    private WallTiles() { }

    /** Leaves crates and wooden platforms visually separate even when they support the player. */
    static Frame at(LevelMap level, int x, int y) {
        boolean left = level.idAt(x - 1, y) == LevelMap.WALL;
        boolean right = level.idAt(x + 1, y) == LevelMap.WALL;
        boolean up = level.idAt(x, y + 1) == LevelMap.WALL;
        boolean down = level.idAt(x, y - 1) == LevelMap.WALL;
        int column = left ? (right ? 2 : 3) : (right ? 1 : 0);
        int row = up ? (down ? 6 : 7) : (down ? 3 : 2);
        return new Frame(column, row);
    }
}
