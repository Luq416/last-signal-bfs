package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import games.spooky.gdx.nativefilechooser.NativeFileChooser;

/** Coordinates screens and keeps their shared rendering resources alive. */
public class PlatformerGame extends Game {
    private final GameAssets shared = new GameAssets();
    private final NativeFileChooser fileChooser;
    private SpriteBatch spriteBatch;
    private Skin skin;

    /** Receives the desktop file chooser without coupling core to LWJGL. */
    public PlatformerGame(NativeFileChooser fileChooser) {
        this.fileChooser = fileChooser;
    }

    /** Opens the menu after creating the shared batch and styles. */
    @Override
    public void create() {
        spriteBatch = shared.batch();
        skin = shared.createDefaultSkin();
        setScreen(new MenuScreen(this));
    }

    /** Releases the active screen before its shared resources. */
    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().hide();
            getScreen().dispose();
        }
        shared.dispose();
    }

    /** Returns the batch borrowed by both screens. */
    public SpriteBatch getSpriteBatch() {
        return spriteBatch;
    }

    /** Returns the shared widget styles and fonts. */
    public Skin getSkin() {
        return skin;
    }

    /** Returns the chooser used to open external course maps. */
    public NativeFileChooser getFileChooser() {
        return fileChooser;
    }

    /** Keeps the existing asset lookup available to platform launchers. */
    public static FileHandle resolveAsset(String path) {
        return GameAssets.resolveAsset(path);
    }
}
