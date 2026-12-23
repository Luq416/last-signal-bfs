package de.tum.cit.fop.platformer;

/** One numbered relay or a red reset station, activated only by an explicit press. */
final class PowerSwitch extends TileObject {
    final int id;
    boolean live;

    /** Places the switch where the technician can stand in front of it. */
    PowerSwitch(LevelMap.Cell cell, int id) {
        super(cell, Sprite.CABLE);
        this.id = id;
    }

    /** Renders the cabinet and its current status lamp. */
    @Override
    void draw(Painter painter, double alpha) {
        painter.device(id, x(), y(), live ? 1 : 0);
    }
}
