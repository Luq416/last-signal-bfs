package de.tum.cit.fop.platformer;

/** Conceals a one-cell-high archive between its entrance and the back wall. */
record HiddenRoom(int left, int right, int row, int door) {
    /** Looks along the tunnel for the matching door, stopping at solid walls. */
    static HiddenRoom find(LevelMap map, LevelMap.Cell item, Reward reward) {
        if (reward != Reward.BADGE && reward != Reward.TAPE) return null;
        int doorId = reward == Reward.BADGE ? LevelMap.WEAK_WALL : LevelMap.SIGNAL_GATE;
        int row = item.y();
        int left = item.x();
        int right = left;
        while (map.idAt(left - 1, row) == LevelMap.EMPTY && enclosed(map, left - 1, row)) left--;
        while (map.idAt(right + 1, row) == LevelMap.EMPTY && enclosed(map, right + 1, row)) right++;
        if (!enclosed(map, item.x(), row) || !map.isSolid(left - 1, row) || !map.isSolid(right + 1, row)) {
            return null;
        }
        if (map.idAt(left - 1, row) == doorId) return new HiddenRoom(left, right, row, left - 1);
        if (map.idAt(right + 1, row) == doorId) return new HiddenRoom(left, right, row, right + 1);
        return null;
    }

    /** Keeps ordinary rooms and open corridors on imported maps visible. */
    private static boolean enclosed(LevelMap map, int x, int row) {
        return map.idAt(x, row - 1) == LevelMap.WALL && map.idAt(x, row + 1) == LevelMap.WALL;
    }

    /** Covers the room with the surrounding roof until the entrance opens. */
    void draw(GameObject.Painter painter, LevelMap map) {
        if (!map.isSolid(door, row)) return;
        for (int x = left; x <= right; x++) painter.tile(Sprite.WALL, x, row);
    }
}
