package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;

/** Samples the keyboard once per frame and queues presses until a physics step. */
final class InputController implements GameWorld.Controls {
    private int direction;
    private boolean jumpPending;
    private boolean dropPending;
    private boolean dashPending;

    /** Reads the menu shortcut before handling any gameplay commands. */
    boolean menuRequested() {
        return Gdx.input.isKeyJustPressed(Keys.ESCAPE);
    }

    /** Discards queued actions from the old attempt when restarting. */
    boolean restartRequested() {
        if (!Gdx.input.isKeyJustPressed(Keys.R)) return false;
        jumpPending = false;
        dropPending = false;
        dashPending = false;
        return true;
    }

    /** Samples held movement and records newly pressed actions. */
    void poll() {
        direction = 0;
        if (Gdx.input.isKeyPressed(Keys.LEFT) || Gdx.input.isKeyPressed(Keys.A)) direction--;
        if (Gdx.input.isKeyPressed(Keys.RIGHT) || Gdx.input.isKeyPressed(Keys.D)) direction++;
        jumpPending |= Gdx.input.isKeyJustPressed(Keys.UP) || Gdx.input.isKeyJustPressed(Keys.W)
                || Gdx.input.isKeyJustPressed(Keys.SPACE);
        dropPending |= Gdx.input.isKeyJustPressed(Keys.DOWN) || Gdx.input.isKeyJustPressed(Keys.S);
        dashPending |= Gdx.input.isKeyJustPressed(Keys.SHIFT_LEFT) || Gdx.input.isKeyJustPressed(Keys.SHIFT_RIGHT);
    }

    /** Returns the direction held across all physics steps of this frame. */
    @Override
    public int direction() {
        return direction;
    }

    /** Consumes a jump press exactly once. */
    @Override
    public boolean takeJump() {
        boolean jump = jumpPending;
        jumpPending = false;
        return jump;
    }

    /** Consumes a drop press exactly once. */
    @Override
    public boolean takeDrop() {
        boolean drop = dropPending;
        dropPending = false;
        return drop;
    }

    /** Consumes either Shift key once, even on a frame containing several steps. */
    @Override
    public boolean takeDash() {
        boolean dash = dashPending;
        dashPending = false;
        return dash;
    }
}
