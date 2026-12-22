package de.tum.cit.fop.platformer;

/** Goal triggered at the base of the flagpole. */
final class Exit extends Trigger {
    /** Places the exit at the supplied map cell. */
    Exit(LevelMap.Cell cell) {
        super(cell, Sprite.POLE);
    }

    /** Adds the upper decoration without creating extra map objects. */
    @Override
    void draw(Painter painter, double alpha) {
        super.draw(painter, alpha);
        painter.tile(Sprite.FLAG, spawn.x(), spawn.y() + 1);
    }

    /** Lets the world decide whether the relay is online. */
    @Override
    void onPlayerContact(Contacts world) {
        world.tryExit(spawn);
    }
}
