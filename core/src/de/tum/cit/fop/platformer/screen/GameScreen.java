package de.tum.cit.fop.platformer.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import de.tum.cit.fop.platformer.gameplay.LevelSession;
import de.tum.cit.fop.platformer.gameplay.PlatformMotion;
import de.tum.cit.fop.platformer.level.LevelMap;
import de.tum.cit.fop.platformer.render.LevelRenderer;

/** Connects LibGDX input and rendering to a running level. */
public final class GameScreen extends ScreenAdapter {
    private final LevelSession session;
    private final LevelRenderer renderer;
    private final Runnable backToMenu;
    private double elapsed;
    private boolean jumpPending;
    private boolean dropPending;

    /** Starts a level screen using the shared drawing resources. */
    public GameScreen(LevelMap level, String name, SpriteBatch batch, BitmapFont font, Runnable backToMenu) {
        session = new LevelSession(level);
        renderer = new LevelRenderer(batch, font, name);
        this.backToMenu = backToMenu;
    }

    /** Reads input, runs fixed simulation steps, and draws the latest state. */
    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            backToMenu.run();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Keys.R)) {
            session.restart();
            elapsed = 0;
            jumpPending = false;
            dropPending = false;
        }

        int direction = 0;
        if (Gdx.input.isKeyPressed(Keys.LEFT) || Gdx.input.isKeyPressed(Keys.A)) direction--;
        if (Gdx.input.isKeyPressed(Keys.RIGHT) || Gdx.input.isKeyPressed(Keys.D)) direction++;
        jumpPending |= Gdx.input.isKeyJustPressed(Keys.UP) || Gdx.input.isKeyJustPressed(Keys.W)
                || Gdx.input.isKeyJustPressed(Keys.SPACE);
        dropPending |= Gdx.input.isKeyJustPressed(Keys.DOWN);
        elapsed += Math.min(delta, 0.1);
        while (elapsed >= PlatformMotion.STEP && session.lives() > 0 && !session.finished()) {
            session.step(direction, jumpPending, dropPending);
            jumpPending = false;
            dropPending = false;
            elapsed -= PlatformMotion.STEP;
        }
        renderer.draw(session);
    }

    /** Relays window size changes to the renderer. */
    @Override
    public void resize(int width, int height) {
        renderer.resize(width, height);
    }

    /** Releases the resources owned by this level screen. */
    @Override
    public void dispose() {
        renderer.dispose();
    }
}
