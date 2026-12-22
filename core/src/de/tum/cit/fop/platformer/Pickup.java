package de.tum.cit.fop.platformer;

/** A single-use item that remains visible if its effect cannot be applied yet. */
final class Pickup extends Trigger {
    /** Each collectible has a distinct atlas icon. */
    enum Kind {
        HEART(Sprite.HEART), SPEED(Sprite.SPEED), SHIELD(Sprite.SHIELD), FRAGMENT(Sprite.FRAGMENT);

        final Sprite sprite;

        /** Associates the gameplay effect with its icon. */
        Kind(Sprite sprite) {
            this.sprite = sprite;
        }
    }

    private final Kind kind;
    private boolean collected;

    /** Places the item in one map cell. */
    Pickup(LevelMap.Cell cell, Kind kind) {
        super(cell, kind.sprite);
        this.kind = kind;
    }

    /** Defers capacity and duration rules to the current session. */
    @Override
    void onPlayerContact(Contacts world) {
        if (!collected) collected = world.collect(kind);
    }

    /** Hides consumed items until the map is restarted. */
    @Override
    void draw(Painter painter, double alpha) {
        if (!collected) super.draw(painter, alpha);
    }
}
