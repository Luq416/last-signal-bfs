package de.tum.cit.fop.platformer;

/** A world object with a spawn cell and a rectangular collision area in tile units. */
abstract class GameObject {
    /** Drawing operations shared by objects without exposing any graphics resources. */
    interface Painter {
        /** Draws one terrain cell, including decorative pieces. */
        void tile(Sprite sprite, int x, int y);

        /** Draws interactive equipment with its current animation state. */
        default void device(int id, double x, double y, float state) { }

        /** Draws a character frame centered over the feet. */
        void actor(Sprite sprite, boolean right, double centerX, double feetY);

        /** Draws an indexed technician pose with a shared foot anchor. */
        void technician(PlayerAnimator.Pose pose, int index, boolean right, double centerX, double feetY);
    }

    /** Actions that a contact can request from the current world. */
    interface Contacts {
        /** Records the pickup of a previously untouched key. */
        void collectKey();

        /** Applies one collectible and reports whether it was consumed. */
        boolean collect(Pickup.Kind kind);

        /** Adds a permanent find once. */
        void unlock(Reward reward);

        /** Attempts to finish at the touched flag using the current key state. */
        void tryExit(LevelMap.Cell exit);

        /** Reports the source of a potentially harmful contact. */
        void hit(DamageCause cause);
    }

    final LevelMap.Cell spawn;
    final double width;
    final double height;

    /** Stores the original cell and the dimensions of the hitbox. */
    GameObject(LevelMap.Cell spawn, double width, double height) {
        this.spawn = spawn;
        this.width = width;
        this.height = height;
    }

    /** Returns the left edge of the current hitbox. */
    double x() {
        return spawn.x();
    }

    /** Returns the bottom edge of the current hitbox. */
    double y() {
        return spawn.y();
    }

    /** Dispatches contact only for overlapping physics hitboxes, never interpolated sprites. */
    final void checkContact(Player player, Contacts world) {
        if (player.body.overlaps(x(), y(), width, height)) {
            onPlayerContact(world);
        }
    }

    /** Handles player contact. Passive scenery has no additional effect. */
    void onPlayerContact(Contacts world) { }

    /** Renders the object at a fraction of the last physics step. */
    abstract void draw(Painter painter, double alpha);
}
