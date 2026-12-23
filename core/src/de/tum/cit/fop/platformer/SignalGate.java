package de.tum.cit.fop.platformer;

/** A shutter whose three lamps count the current run's signal fragments. */
final class SignalGate extends TileObject {
    static final int REQUIRED = 3;
    private int lights;

    /** Places the gate across one cell of the maintenance tunnel. */
    SignalGate(LevelMap.Cell cell) {
        super(cell, Sprite.LOCK);
    }

    /** Opens the shutter once without spending any score items. */
    boolean update(LevelMap level, int fragments) {
        if (lights >= REQUIRED) return false;
        lights = fragments;
        if (lights < REQUIRED) return false;
        level.removeObstacle(spawn);
        return true;
    }

    /** Leaves only a green lintel after the gate retracts. */
    @Override
    void draw(Painter painter, double alpha) {
        painter.device(LevelMap.SIGNAL_GATE, x(), y(), lights);
    }
}
