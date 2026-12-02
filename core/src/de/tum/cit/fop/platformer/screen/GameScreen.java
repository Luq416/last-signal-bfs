package de.tum.cit.fop.platformer.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import de.tum.cit.fop.platformer.gameplay.LevelSession;
import de.tum.cit.fop.platformer.gameplay.PlatformMotion;
import de.tum.cit.fop.platformer.level.LevelMap;
import de.tum.cit.fop.platformer.render.LevelRenderer;
import java.util.function.IntConsumer;

/** Connects LibGDX input and rendering to a running level. */
public final class GameScreen extends ScreenAdapter {
    /** Supplies the outcome text and the actions available in a particular mode. */
    public record Progression(String victory, String defeat, Runnable onClear, IntConsumer advance, Runnable retry) { }

    private final LevelSession session;
    private final LevelRenderer renderer;
    private final Runnable backToMenu;
    private final Progression progression;
    private double elapsed;
    private double playTime;
    private boolean jumpPending;
    private boolean dropPending;
    private boolean paused;
    private String errorMessage;

    /** Starts a level screen using the shared drawing resources. */
    public GameScreen(LevelMap level, String name, int lives, SpriteBatch batch, Skin skin,
                      Runnable backToMenu, Progression progression) {
        session = new LevelSession(level, lives);
        renderer = new LevelRenderer(batch, skin, name);
        this.backToMenu = backToMenu;
        this.progression = progression;
    }

    /** Reads input, runs fixed simulation steps, and draws the latest state. */
    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            if (session.finished() || session.lives() == 0) {
                backToMenu.run();
                return;
            }
            paused = !paused;
        }
        if (paused && (Gdx.input.isKeyJustPressed(Keys.ENTER) || Gdx.input.isKeyJustPressed(Keys.M))) {
            backToMenu.run();
            return;
        }
        if (session.finished() && progression.advance() != null && Gdx.input.isKeyJustPressed(Keys.ENTER)) {
            progression.advance().accept(session.lives());
            return;
        }
        if (Gdx.input.isKeyJustPressed(Keys.R)) {
            if (progression.retry() != null) {
                progression.retry().run();
                return;
            }
            session.restart();
            elapsed = 0;
            playTime = 0;
            jumpPending = false;
            dropPending = false;
            paused = false;
            errorMessage = null;
        }
        if (!paused && !session.finished() && session.lives() > 0) updateSession(delta);
        renderer.draw(session, (long) playTime, headline(), statusText());
    }

    /** Runs gameplay only while the level is active. */
    private void updateSession(float delta) {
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
            playTime += PlatformMotion.STEP;
        }
        if (session.finished() && progression.onClear() != null) progression.onClear().run();
    }

    /** Reports a loading failure while keeping the current result on screen. */
    public void showLoadingError() {
        errorMessage = "Could not load the level. Try again or return to the menu.";
    }

    /** Returns the title of the pause or result screen, or null during gameplay. */
    private String headline() {
        if (paused) return "Paused";
        if (session.lives() == 0) return progression.defeat();
        if (session.finished()) return progression.victory();
        return null;
    }

    /** Describes the current objective and the controls available for this state. */
    private String statusText() {
        if (errorMessage != null) return errorMessage;
        if (paused) return "Esc: resume   |   Enter: menu";
        if (session.lives() == 0) return "R: retry   |   Esc: menu";
        if (session.finished()) {
            String next = progression.advance() == null ? "R: replay" : "Enter: next level";
            return next + "   |   Esc: menu";
        }
        String objective = session.exitLocked() ? "Find the relay key" : "Head to the exit";
        return objective + "   |   Space: jump   |   Down: drop   |   Esc: pause";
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
