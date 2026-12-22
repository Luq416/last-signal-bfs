package de.tum.cit.fop.platformer;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import java.lang.reflect.Proxy;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/** Opt-in desktop smoke test with real frame buffers and a silent, instrumented mixer. */
public final class FlowCheck extends ApplicationAdapter {
    private final PlatformerGame game = new PlatformerGame(null);
    private final Set<Music> playing = new HashSet<>();
    private int streams;
    private int released;
    private int phase;
    private int frames;
    private boolean drawing;

    /** Opens the initial small window without requiring audio hardware. */
    public static void main(String[] args) {
        require(Path.of("").toAbsolutePath().endsWith(Path.of("build", "flow-check", "run")),
                "Use the :desktop:flowCheck task to isolate test settings");
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Last Signal | Layout check");
        config.setInitialVisible(false);
        config.setWindowedMode(640, 360);
        config.disableAudio(true);
        config.useVsync(false);
        new Lwjgl3Application(new FlowCheck(), config);
    }

    /** Throws even without JVM assertions enabled. */
    private static void require(boolean ok, String detail) {
        if (!ok) throw new AssertionError(detail);
    }

    /** Records play, pause and disposal calls while delegating to the silent backend. */
    private Music track(Music music) {
        streams++;
        return (Music) Proxy.newProxyInstance(Music.class.getClassLoader(), new Class<?>[]{Music.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "play" -> require(playing.add(music) && playing.size() == 1, "Overlapping streams");
                        case "pause", "stop" -> playing.remove(music);
                        case "dispose" -> {
                            playing.remove(music);
                            released++;
                        }
                        default -> { }
                    }
                    return method.invoke(music, args);
                });
    }

    /** Runs with a dedicated working directory and exercises corrupt profile recovery. */
    @Override
    public void create() {
        Audio backend = Gdx.audio;
        Gdx.audio = (Audio) Proxy.newProxyInstance(Audio.class.getClassLoader(), new Class<?>[]{Audio.class},
                (proxy, method, args) -> {
                    Object value = method.invoke(backend, args);
                    return value instanceof Music music ? track(music) : value;
                });
        Gdx.files.local("settings.json").writeString("{bad", false);
        game.create();
        require(!game.settings.notice().isEmpty(), "Missing load warning");
        capture("corrupt-settings");
        game.settings.save();
        game.menu.notice("");
    }

    /** Applies the actual back-buffer dimensions to the production viewports. */
    @Override
    public void resize(int width, int height) {
        game.resize(width, height);
    }

    /** Runs a test once after the backend has settled into each requested mode. */
    @Override
    public void render() {
        if (drawing || ++frames < 3) return;
        drawing = true;
        frames = 0;
        try {
            switch (phase++) {
                case 0 -> {
                    small();
                    Gdx.graphics.setWindowedMode(1680, 540);
                }
                case 1 -> {
                    wide();
                    for (int seed : new int[]{7, 42, 999}) generated(seed);
                    game.settings.profile().fullscreen = true;
                    game.display();
                }
                case 2 -> {
                    require(Gdx.graphics.isFullscreen(), "Fullscreen unavailable");
                    game.menu.open(MenuScreen.Page.HOME);
                    capture("fullscreen-home");
                    game.levels.open(LevelCatalog.story(1));
                    capture("fullscreen-game");
                    key(Keys.ESCAPE);
                    capture("fullscreen-pause");
                    game.settings.profile().fullscreen = false;
                    game.display();
                }
                case 3 -> {
                    require(!Gdx.graphics.isFullscreen(), "Window not restored");
                    Gdx.graphics.setWindowedMode(1152, 648);
                }
                case 4 -> {
                    transitions();
                    Gdx.app.exit();
                }
                default -> { }
            }
        } finally {
            drawing = false;
        }
    }

    /** Sends shortcuts through the active input processor. */
    private static void key(int key) {
        Gdx.input.getInputProcessor().keyDown(key);
        Gdx.input.getInputProcessor().keyUp(key);
    }

    /** Clicks a menu position in the centered layout. */
    private void click(int x, int y) {
        int px = Math.round(((x - 480) / game.ui.width() + 0.5f) * Gdx.graphics.getWidth());
        int py = Math.round(((270 - y) / game.ui.height() + 0.5f) * Gdx.graphics.getHeight());
        require(Gdx.input.getInputProcessor().touchDown(px, py, 0, 0), "Missed button " + x + " " + y);
    }

    /** Captures the exact pixels of the rendered game, without the desktop. */
    private void capture(String name) {
        game.getScreen().render(0);
        Pixmap buffer = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(),
                Gdx.graphics.getBackBufferHeight());
        try {
            PixmapIO.writePNG(Gdx.files.local(name + ".png"), buffer, 6, true);
            System.out.println(name + " " + buffer.getWidth() + "x" + buffer.getHeight());
        } finally {
            buffer.dispose();
        }
    }

    /** Covers key conflicts, JSON persistence and actual control hints. */
    private void small() {
        capture("small-home");
        click(150, 152);
        capture("small-settings");
        click(310, 319);
        key(Keys.A);
        require(game.settings.action(Keys.SPACE) == Control.JUMP, "Conflict replaced jump");
        capture("conflict");
        click(310, 319);
        key(Keys.J);
        click(800, 358);
        click(622, 270);
        GameSettings saved = new GameSettings(Gdx.files.local("settings.json"));
        require(saved.action(Keys.J) == Control.JUMP && saved.profile().music == 30
                && saved.profile().effects == 45 && saved.notice().isEmpty(), "JSON round trip");
        key(Keys.ESCAPE);
        key(Keys.ENTER);
        capture("small-game");
        key(Keys.J);
        game.session.render(1f / 60);
        require(game.session.world.player().body.verticalSpeed > 0, "Rebound jump");
        key(Keys.ESCAPE);
        click(480, 212);
        click(720, 153);
        require(game.settings.action(Keys.SPACE) == Control.JUMP, "Defaults");
        key(Keys.ESCAPE);
        click(480, 261);
        capture("small-levels");
        click(480, 303);
    }

    /** Freezes real timers, moving enemies, the wire and the dash cooldown across menu navigation. */
    private void wide() {
        GameWorld world = game.session.world;
        for (int i = 0; i < 145; i++) world.step(1, i == 26, false, i == 0);
        world.step(1, false, false, true);
        capture("wide-game");
        var enemy = world.enemies().iterator().next();
        Wire cable = null;
        for (var tile : world.tiles()) if (tile instanceof Wire wire) cable = wire;
        require(cable != null && world.speedSteps() > 0 && world.player().cooldown() > 0, "Missing timers");
        double x = world.player().x();
        double ex = enemy.x();
        int speed = world.speedSteps();
        int cd = world.player().cooldown();
        int seconds = world.seconds();
        float wire = cable.remaining();
        game.pause();
        require(game.getScreen() == game.menu, "Focus loss did not pause");
        capture("wide-pause");
        click(480, 212);
        for (int i = 0; i < 30; i++) game.getScreen().render(0.1f);
        key(Keys.ESCAPE);
        click(480, 163);
        click(180, 302);
        game.getScreen().render(10f);
        require(game.session.world == world && world.speedSteps() == speed && world.player().x() == x
                && enemy.x() == ex && world.seconds() == seconds && world.player().cooldown() == cd
                && wire == cable.remaining(), "Pause drift");
        key(Keys.EQUALS);
        Gdx.input.getInputProcessor().scrolled(0, 3);
        capture("wide-zoom");
        game.levels.open(LevelCatalog.story(0));
        for (int i = 0; i < 260; i++) game.session.world.step(1, i == 80, false);
        require(game.session.world.hasKey(), "Arrow did not change target");
        capture("wide-exit");
        for (float size : new float[]{5, 9, 16, 40, 100}) {
            for (float p : new float[]{-2, 0, 1, 7, 24, 50}) {
                float center = CameraController.follow(p, size, 24, 0.05f);
                require(Math.abs(center - p) + 0.5f <= size * 0.4f + 0.001f, "Unsafe camera");
            }
        }
        key(Keys.ESCAPE);
    }

    /** Opens the serialized course and follows the verified route to a wide overview. */
    private void generated(int seed) {
        var result = BfsLevelGenerator.generate(seed);
        var file = Gdx.files.local("seed-" + seed + ".properties");
        try (var writer = file.writer(false, "UTF-8")) {
            result.map().write(writer);
        } catch (IOException error) {
            throw new IllegalStateException(error);
        }
        game.levels.open(new LevelCatalog.Level(file, -1));
        var world = game.session.world;
        for (var move : result.route()) {
            for (int tick = 0; tick < move.steps(); tick++) {
                world.step(move.directionAt(tick), tick == 0 && move.jump(), tick == 0 && move.drop());
            }
            if (world.player().x() >= result.map().width() * 0.34f) break;
        }
        game.session.zoom(7);
        capture("seed-" + seed);
        key(Keys.ESCAPE);
    }

    /** Exercises each result through normal fixed-step play and repeats screen changes. */
    private void transitions() {
        int textures = Texture.getNumManagedTextures();
        for (int i = 0; i < 50; i++) {
            game.levels.open(LevelCatalog.story(0));
            key(Keys.ESCAPE);
            click(480, 212);
            key(Keys.ESCAPE);
            key(Keys.ESCAPE);
            require(game.getScreen() == game.session && playing.size() == 1, "Resume");
        }
        require(textures == Texture.getNumManagedTextures() && streams == 2, "Native resource growth");
        for (int i = 0; i < 470; i++) game.session.world.step(1, i == 80 || i == 310, false);
        game.session.render(0);
        require(game.session.world.finished(), "Rooftop replay");
        capture("complete");
        click(480, 218);
        require(game.session.level.index() == 1, "Next level");
        for (int i = 0; i < 950; i++) game.session.world.step(1, false, false);
        game.session.render(0);
        require(game.session.world.lives() == 0, "Game over");
        capture("game-over");
        key(Keys.R);
        require(game.session.world.lives() == 3, "Replay");
        game.levels.open(LevelCatalog.story(2));
        for (int i = 0; i < 900; i++) {
            boolean jump = i == 26 || i == 285 || i == 355 || i == 470 || i == 565 || i == 750;
            game.session.world.step(i >= 735 && i < 810 ? -1 : 1, jump, false, i == 0);
        }
        game.session.render(0);
        require(game.session.world.finished() && game.session.world.score() == 5530, "Final relay");
        capture("victory");
        click(480, 120);
        System.out.println("Passed: freeze, menus, bindings, camera, results and 50 cycles with " + textures + " textures");
    }

    /** Verifies that both borrowed streams were disposed on shutdown. */
    @Override
    public void dispose() {
        game.dispose();
        require(released == 2 && playing.isEmpty(), "Music leaked");
        System.out.println("Passed: two streams released, no simultaneous playback");
    }
}
