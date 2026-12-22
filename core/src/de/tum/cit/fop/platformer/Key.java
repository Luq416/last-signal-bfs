package de.tum.cit.fop.platformer;

/** Relay key that can be picked up once per playthrough. */
final class Key extends Trigger {
    private boolean collected;

    /** Places the key at the supplied map cell. */
    Key(LevelMap.Cell cell) {
        super(cell, Sprite.KEY);
    }

    /** Hides this key until a full restart. */
    @Override
    void onPlayerContact(Contacts world) {
        if (collected) return;
        collected = true;
        world.collectKey();
    }

    /** Draws only uncollected keys. */
    @Override
    void draw(Painter painter, double alpha) {
        if (!collected) super.draw(painter, alpha);
    }
}
