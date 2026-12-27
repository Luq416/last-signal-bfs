package de.tum.cit.fop.platformer;

/** Floor spikes with an inset damage area at the bottom of the cell. */
final class Trap extends Trigger {
    /** Places the trap at the supplied map cell. */
    Trap(LevelMap.Cell cell) {
        super(cell, Sprite.SPIKES, 0.8, 0.4);
    }

    /** Leaves a tenth of a cell safe on each side. */
    @Override
    double x() {
        return spawn.x() + 0.1;
    }

    /** Requests one hit while the player overlaps the spikes. */
    @Override
    void onPlayerContact(Contacts world) {
        world.hit(DamageCause.SPIKES);
    }
}
