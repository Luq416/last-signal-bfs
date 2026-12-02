package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import de.tum.cit.fop.platformer.level.LevelMap;
import de.tum.cit.fop.platformer.render.VisualAssets;
import de.tum.cit.fop.platformer.screen.GameScreen;
import de.tum.cit.fop.platformer.screen.MenuScreen;
import games.spooky.gdx.nativefilechooser.NativeFileChooser;

/** Owns shared resources and switches between the menu and gameplay. */
public final class PlatformerGame extends Game {
    private final NativeFileChooser fileChooser;
    private SpriteBatch batch;
    private Skin skin;

    /** Receives the native file chooser from the desktop launcher. */
    public PlatformerGame(NativeFileChooser fileChooser) {
        this.fileChooser = fileChooser;
    }

    /** Creates shared graphics resources and displays the menu. */
    @Override
    public void create() {
        batch = new SpriteBatch();
        skin = VisualAssets.createSkin();
        showMenu();
    }

    /** Builds a new menu so newly saved maps appear in its list. */
    private void showMenu() {
        replaceScreen(new MenuScreen(batch, skin, fileChooser, this::playLevel));
    }

    /** Starts playing a loaded map. */
    private void playLevel(LevelMap level, String name) {
        replaceScreen(new GameScreen(level, name, batch, skin.getFont("font"), this::showMenu));
    }

    /** Detaches and disposes the previous screen when it is replaced. */
    private void replaceScreen(Screen next) {
        Screen previous = getScreen();
        setScreen(next);
        if (previous != null) previous.dispose();
    }

    /** Disposes the active screen before releasing resources shared by screens. */
    @Override
    public void dispose() {
        replaceScreen(null);
        if (batch != null) batch.dispose();
        if (skin != null) {
            try {
                skin.dispose();
            } catch (RuntimeException exception) {
                Gdx.app.debug("Last Signal", "Could not dispose the shared skin", exception);
            }
        }
    }
}
