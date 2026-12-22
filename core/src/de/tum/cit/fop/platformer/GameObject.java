package de.tum.cit.fop.platformer;

/** A world object with a spawn cell and a rectangular collision area in tile units. */
abstract class GameObject {
    /** Drawing operations shared by objects without exposing any graphics resources. */
    interface Painter {
        /** Draws one terrain cell, including decorative pieces. */
        void tile(Sprite sprite, int x, int y);

        /** Draws a character frame centered over the feet. */
        void actor(Sprite sprite, boolean right, double centerX, double feetY);
    }

    /** Actions that a contact can request from the current world. */
    interface Contacts {
        /** Records the pickup of a previously untouched key. */
        void collectKey();

        /** Attempts to finish using the current key state. */
        void tryExit();

        /** Applies damage unless the player is protected. */
        void hit();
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

    /** Advances one physics step. Static objects need no update. */
    void update(LevelMap level, GameEvents events) { }

    /** Handles player contact. Passive scenery has no additional effect. */
    void onPlayerContact(Contacts world) { }

    /** Renders the object at a fraction of the last physics step. */
    abstract void draw(Painter painter, double alpha);
}
