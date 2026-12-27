package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Input.Keys;

/** A gameplay action and its default keyboard alternatives. */
enum Control {
    LEFT("Move left", Keys.A, Keys.LEFT),
    RIGHT("Move right", Keys.D, Keys.RIGHT),
    JUMP("Jump", Keys.SPACE, Keys.W, Keys.UP),
    DROP("Drop through", Keys.S, Keys.DOWN),
    DASH("Dash", Keys.SHIFT_LEFT, Keys.SHIFT_RIGHT),
    RETRY("Restart", Keys.R),
    PAUSE("Pause", Keys.ESCAPE),
    ZOOM_IN("Zoom in", Keys.EQUALS),
    ZOOM_OUT("Zoom out", Keys.MINUS),
    STRIKE("Break wall", Keys.F),
    USE("Use switch", Keys.E),
    CONSOLE("Console", Keys.F1);

    final String label;
    private final int[] defaults;

    /** Stores the names shown in the controls editor. */
    Control(String label, int... keys) {
        this.label = label;
        defaults = keys;
    }

    /** Returns fresh bindings so editing one profile never changes the defaults. */
    int[] defaults() {
        return defaults.clone();
    }

    /** Uses compact names for the HUD and key caps. */
    static String name(int key) {
        return switch (key) {
            case Keys.ESCAPE -> "Esc";
            case Keys.SHIFT_LEFT -> "L-Shift";
            case Keys.SHIFT_RIGHT -> "R-Shift";
            default -> Keys.toString(key);
        };
    }
}
