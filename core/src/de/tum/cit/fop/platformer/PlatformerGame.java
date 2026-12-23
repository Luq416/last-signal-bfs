package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import games.spooky.gdx.nativefilechooser.NativeFileChooser;

/** Owns shared resources, a reusable menu and at most one suspended game. */
public class PlatformerGame extends Game {
    final GameAssets shared = new GameAssets();
    final LevelCatalog levels = new LevelCatalog(this);
    private final NativeFileChooser fileChooser;
    private SpriteBatch spriteBatch;
    private Skin skin;
    private int windowWidth;
    private int windowHeight;
    GameSettings settings;
    CampaignProgress progress;
    AudioManager audio;
    UiCanvas ui;
    MenuScreen menu;
    GameScreen session;

    /** Receives the native file chooser without coupling core to LWJGL. */
    public PlatformerGame(NativeFileChooser fileChooser) {
        this.fileChooser = fileChooser;
    }

    /** Creates all native resources before the first menu is shown. */
    @Override
    public void create() {
        settings = new GameSettings(Gdx.files.local("settings.json"));
        progress = new CampaignProgress(Gdx.files.local("progress.json"));
        spriteBatch = shared.batch();
        skin = shared.createDefaultSkin();
        shared.loadSprites();
        audio = new AudioManager(shared, settings);
        ui = new UiCanvas(this);
        menu = new MenuScreen(this);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        menu.open(MenuScreen.Page.HOME);
        menu.notice((settings.notice() + " " + progress.warning()).trim());
        display();
    }

    /** Replaces the old session only after the new map has loaded. */
    void start(LevelCatalog.Level level, LevelMap map) {
        if (session != null) session.dispose();
        session = new GameScreen(this, map, level);
        setScreen(session);
    }

    /** Restores the last window size and reports unsupported mode switches. */
    void display() {
        boolean desired = settings.profile().fullscreen;
        if (Gdx.graphics.isFullscreen() == desired) return;
        if (desired) {
            windowWidth = Gdx.graphics.getWidth();
            windowHeight = Gdx.graphics.getHeight();
            Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        } else {
            Gdx.graphics.setWindowedMode(windowWidth, windowHeight);
        }
        settings.profile().fullscreen = Gdx.graphics.isFullscreen();
        if (desired != settings.profile().fullscreen) menu.notice("Display mode unavailable.");
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    /** Updates the backdrop and suspended game together on any window change. */
    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0 || ui == null) return;
        ui.resize(width, height);
        if (session != null) session.resize(width, height);
    }

    /** Releases all shared textures, fonts and sounds once, at application shutdown. */
    @Override
    public void dispose() {
        Gdx.input.setInputProcessor(null);
        if (session != null) session.dispose();
        if (menu != null) menu.dispose();
        shared.dispose();
    }

    /** Returns the batch borrowed by both screens. */
    public SpriteBatch getSpriteBatch() {
        return spriteBatch;
    }

    /** Returns the shared fonts and white pixel. */
    public Skin getSkin() {
        return skin;
    }

    /** Returns the chooser used to open external course maps. */
    public NativeFileChooser getFileChooser() {
        return fileChooser;
    }

    /** Resolves assets for platform launchers. */
    public static FileHandle resolveAsset(String path) {
        return GameAssets.resolveAsset(path);
    }
}
