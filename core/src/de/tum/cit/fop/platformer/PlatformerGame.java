package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import games.spooky.gdx.nativefilechooser.NativeFileChooser;

/** Owns shared resources, a reusable menu and at most one suspended game. */
public class PlatformerGame extends Game {
    final PlayerFiles files = new PlayerFiles();
    final GameAssets shared = new GameAssets();
    final LevelCatalog levels = new LevelCatalog(this);
    private final NativeFileChooser fileChooser;
    private SpriteBatch spriteBatch;
    private Skin skin;
    private int windowWidth;
    private int windowHeight;
    GameSettings settings;
    CampaignProgress progress;
    AchievementManager achievements;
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
        settings = new GameSettings(files.profile("settings.json"));
        progress = new CampaignProgress(files.profile("progress.json"));
        achievements = new AchievementManager(progress);
        spriteBatch = shared.batch();
        skin = shared.createDefaultSkin();
        shared.loadSprites();
        audio = new AudioManager(shared, settings);
        ui = new UiCanvas(this);
        menu = new MenuScreen(this);
        var run = progress.data.run;
        if (run != null) {
            var level = run.index >= 0 ? LevelCatalog.story(run.index)
                    : new LevelCatalog.Level(new FileHandle(run.filename), -1);
            session = new GameScreen(this, progress.map(), level);
            session.restore(run);
        }
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        menu.open(MenuScreen.Page.HOME);
        menu.notice((settings.notice() + " " + progress.warning() + " " + achievements.warning).trim());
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
        if (session != null && session.world.running()) progress.checkpoint(session);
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

    /** Commits an empty profile before discarding the active session and its listeners. */
    void clearSave() {
        var empty = new CampaignProgress(files.profile("progress.json"));
        empty.reset();
        if (!empty.warning().isEmpty()) {
            menu.notice(empty.warning());
            return;
        }
        if (session != null) session.dispose();
        session = null;
        progress = empty;
        achievements = new AchievementManager(progress);
        menu.open(MenuScreen.Page.HOME);
        menu.notice("Save cleared. Settings kept.");
    }
}
