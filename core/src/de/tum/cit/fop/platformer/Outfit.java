package de.tum.cit.fop.platformer;

/** Permanent suit tints paid for with banked fragments. */
enum Outfit {
    STANDARD("Original", 0, 1, 1, 1),
    ARCTIC("Arctic blue", 2, 0.42f, 0.96f, 1),
    EMBER("Ember red", 3, 1, 0.48f, 0.42f);

    final String label;
    final int cost;
    final float red, green, blue;

    /** Defines the price and RGB multiplier without changing sprite opacity. */
    Outfit(String label, int cost, float red, float green, float blue) {
        this.label = label;
        this.cost = cost;
        this.red = red;
        this.green = green;
        this.blue = blue;
    }
}
