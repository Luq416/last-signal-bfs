package de.tum.cit.fop.platformer.object;

/** Solid terrain that blocks actors on all sides. */
class Wall extends GameObject {
    /** Places an ordinary wall block. */
    Wall(int x, int y) {
        this(x, y, WALL);
    }

    /** Places a wall or a boundary block at a grid coordinate. */
    Wall(int x, int y, int tileId) {
        super(x, y, tileId);
    }

    /** Blocks movement on all sides. */
    @Override
    public boolean isSolid() {
        return true;
    }
}
