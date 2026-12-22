package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;

/** Routes play shortcuts immediately and queues single presses for the next physics step. */
final class InputController extends InputAdapter implements GameWorld.Controls {
    private final GameScreen screen;
    private final GameSettings settings;
    private boolean jumpPending;
    private boolean dropPending;
    private boolean dashPending;
    private int direction;

    /** Uses the live profile even after rebinding in the pause menu. */
    InputController(GameScreen screen, GameSettings settings) {
        this.screen = screen;
        this.settings = settings;
    }

    /** Handles a single press, including the permanent Escape shortcut. */
    @Override
    public boolean keyDown(int key) {
        Control action = key == Keys.ESCAPE ? Control.PAUSE : settings.action(key);
        if (action == null) return false;
        switch (action) {
            case PAUSE -> screen.pause();
            case RETRY -> screen.restart();
            case ZOOM_IN -> screen.zoom(-1);
            case ZOOM_OUT -> screen.zoom(1);
            case JUMP -> jumpPending = true;
            case DROP -> dropPending = true;
            case DASH -> dashPending = true;
            default -> { }
        }
        return true;
    }

    /** Uses the same zoom steps for keyboard and wheel input. */
    @Override
    public boolean scrolled(float horizontal, float vertical) {
        screen.zoom(vertical);
        return true;
    }

    /** Discards unconsumed key edges when leaving play. */
    void clear() {
        direction = 0;
        jumpPending = dropPending = dashPending = false;
    }

    /** Samples held directions once for every rendered frame. */
    void poll() {
        direction = (held(Control.RIGHT) ? 1 : 0) - (held(Control.LEFT) ? 1 : 0);
    }

    /** Checks all of an action's key bindings. */
    private boolean held(Control control) {
        for (int key : settings.keys(control)) if (Gdx.input.isKeyPressed(key)) return true;
        return false;
    }

    /** Keeps the direction stable across all steps in the frame. */
    @Override
    public int direction() {
        return direction;
    }

    /** Consumes a jump press once. */
    @Override
    public boolean takeJump() {
        boolean pressed = jumpPending;
        jumpPending = false;
        return pressed;
    }

    /** Consumes a drop press once. */
    @Override
    public boolean takeDrop() {
        boolean pressed = dropPending;
        dropPending = false;
        return pressed;
    }

    /** Consumes a dash press once. */
    @Override
    public boolean takeDash() {
        boolean pressed = dashPending;
        dashPending = false;
        return pressed;
    }
}
