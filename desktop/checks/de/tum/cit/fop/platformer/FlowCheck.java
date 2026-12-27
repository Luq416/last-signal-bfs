package de.tum.cit.fop.platformer;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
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
    private final PlatformerGame game = new PlatformerGame((config, callback) -> {
        require(config.directory.isDirectory(), "Missing chooser entry folder");
        callback.onFileChosen(Gdx.files.local("generated-worlds/training-copy.properties"));
    });
    private final Set<Music> playing = new HashSet<>();
    private final Set<String> heard = new HashSet<>();
    private String trackName;
    private int clicks;
    private int streams;
    private int released;
    private int phase;
    private int frames;
    private boolean drawing;

    /** Verifies byte-for-byte recovery of a broken text fixture before discarding the test copy. */
    private static void checkBackup(FileHandle original, String expected) {
        for (FileHandle candidate : original.parent().list(".bak")) {
            if (candidate.name().startsWith(original.name() + "-") && candidate.readString().equals(expected)) {
                candidate.delete();
                return;
            }
        }
        throw new AssertionError("Missing recovery copy of " + original);
    }

    /** Exercises missing files, legacy migration and strict option types in the test account. */
    private void fileChecks() {
        FileHandle absent = game.files.profile("unused.json");
        absent.delete();
        require(new CampaignProgress(absent).warning().isEmpty() && !absent.exists(), "Missing save");
        var defaults = new GameSettings(absent);
        require(defaults.notice().isEmpty() && absent.exists() && defaults.profile().screenShake
                && !defaults.profile().reduceFlashes && !defaults.profile().largeHud, "Missing settings");
        absent.writeString(absent.readString().replace("false", "12"), false);
        String damaged = absent.readString();
        GameSettings recovered = new GameSettings(absent);
        require(!recovered.notice().isEmpty(), "Damaged settings type");
        recovered.save();
        checkBackup(absent, damaged);
        absent.writeString("{bad", false);
        CampaignProgress recoveredSave = new CampaignProgress(absent);
        require(!recoveredSave.warning().isEmpty(), "Damaged progress");
        recoveredSave.save();
        checkBackup(absent, "{bad");
        require(new CampaignProgress(absent).warning().isEmpty(), "Fresh save unreadable");
        absent.delete();
        FileHandle old = Gdx.files.local("migration-test.json");
        old.writeString("2", false);
        FileHandle target = game.files.profile(old.name());
        target.delete();
        target = game.files.profile(old.name());
        require(new CampaignProgress(target).completed() == 2, "Migration failed");
        old.writeString("3", false);
        require(new CampaignProgress(game.files.profile(old.name())).completed() == 2
                && old.readString().equals("3"), "Existing profile overwritten");
        old.delete();
        target.delete();
    }

    /** Opens the initial small window without requiring audio hardware. */
    public static void main(String[] args) {
        require(Path.of("").toAbsolutePath().endsWith(Path.of("build", "flow-check", "run")),
                "Use the :desktop:flowCheck task to isolate test settings");
        require(Path.of(System.getProperty("user.home")).equals(Path.of("account").toAbsolutePath()),
                "Use the isolated account configured by Gradle");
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
    private Music track(Music music, String name) {
        streams++;
        return (Music) Proxy.newProxyInstance(Music.class.getClassLoader(), new Class<?>[]{Music.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "play" -> {
                            require(playing.add(music) && playing.size() == 1, "Overlapping streams");
                            trackName = name;
                        }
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

    /** Records calls to play each effect without turning on the system audio device. */
    private Sound effect(Sound sound, String name) {
        return (Sound) Proxy.newProxyInstance(Sound.class.getClassLoader(), new Class<?>[]{Sound.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("play")) {
                    heard.add(name);
                    if (name.equals("click.ogg") && args.length == 3) clicks++;
                }
                    return method.invoke(sound, args);
                });
    }

    /** Runs with a dedicated working directory and exercises corrupt profile recovery. */
    @Override
    public void create() {
        Audio backend = Gdx.audio;
        Gdx.audio = (Audio) Proxy.newProxyInstance(Audio.class.getClassLoader(), new Class<?>[]{Audio.class},
                (proxy, method, args) -> {
                    Object value = method.invoke(backend, args);
                    if (value instanceof Sound sound) return effect(sound, ((FileHandle) args[0]).name());
                    return value instanceof Music music ? track(music, ((FileHandle) args[0]).name()) : value;
                });
        fileChecks();
        game.files.profile("settings.json").writeString("{bad", false);
        var progress = game.files.profile("progress.json");
        progress.writeString("999", false);
        require(!new CampaignProgress(progress).available(1), "Damaged progress unlocked the city");
        progress.writeString("3", false);
        var legacy = new CampaignProgress(progress);
        require(legacy.completed() == 3 && legacy.rewards.isEmpty(), "Legacy save");
        progress.writeString("{\"completed\":2,\"rewards\":[\"TAPE\"]}", false);
        var previous = new CampaignProgress(progress);
        require(previous.completed() == 2 && previous.rewards.contains(Reward.TAPE), "Stage 5 migration");
        var oldKeys = Gdx.files.local("legacy.json");
        oldKeys.writeString("{music:30,effects:45,fullscreen:false,keys:[[29,21],[32,22],[34,51,19],"
                + "[47,20],[59,60],[46],[111],[70],[69]]}", false);
        var migrated = new GameSettings(oldKeys);
        require(migrated.notice().isEmpty() && migrated.action(Keys.F) == Control.JUMP
                && migrated.keys(Control.STRIKE)[0] != Keys.F && migrated.action(Keys.E) == Control.USE,
                "Preserve legacy key bindings");
        progress.writeString("0", false);
        var example = Gdx.files.local("generated-worlds/training-copy.properties");
        example.writeString("0,0=0\n1,0=0\n2,0=0\n0,1=2\n1,1=6\n2,1=3\n", false);
        game.create();
        require(trackName.equals("menu.mp3") && game.progress.completed() == 0, "Fresh run");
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
                    require(game.getScreen() == game.session && game.session.level.name().equals("training-copy")
                            && game.session.level.index() < 0, "Chooser callback failed to import");
                    var fixture = Gdx.files.local("../../../core/checks/worlds/test-mechanics.properties");
                    game.levels.open(new LevelCatalog.Level(fixture, -1));
                    wide();
                    for (int seed : new int[]{7, 42, 999}) generated(seed);
                    game.settings.profile().fullscreen = true;
                    game.display();
                }
                case 2 -> {
                    require(Gdx.graphics.isFullscreen(), "Fullscreen unavailable");
                    game.menu.open(MenuScreen.Page.HOME);
                    capture("fullscreen-home");
                    game.levels.open(LevelCatalog.story(0));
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
                    profileChecks();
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

    /** Rejects bad imports without replacing a paused session or changing the menu. */
    private void invalidMaps() {
        GameScreen old = game.session;
        FileHandle bad = Gdx.files.local("invalid-test.properties");
        bad.delete();
        for (String text : new String[]{null, "", "2,1=2", "0,0=3", "oops=1", "2147483647,0=2\n0,0=3"}) {
            if (text != null) bad.writeString(text, false);
            game.levels.open(new LevelCatalog.Level(bad, -1));
            require(game.getScreen() == game.menu && game.session == old, "Invalid map replaced a run");
        }
        capture("map-error");
        bad.delete();
        System.out.println("Passed: missing, empty, incomplete, malformed and overflowing maps");
    }

    /** Covers key conflicts, JSON persistence and actual control hints. */
    private void small() {
        capture("small-home");
        require(clicks == 0, "Unexpected button sound");
        click(150, 152);
        capture("small-settings");
        click(310, 341);
        key(Keys.A);
        require(game.settings.action(Keys.SPACE) == Control.JUMP, "Conflict replaced jump");
        capture("conflict");
        click(310, 341);
        key(Keys.J);
        click(800, 433);
        click(622, 380);
        click(714, 284);
        click(714, 242);
        click(714, 200);
        capture("accessibility");
        GameSettings saved = new GameSettings(game.files.profile("settings.json"));
        require(saved.action(Keys.J) == Control.JUMP && saved.profile().music == 30
                && saved.profile().effects == 45 && saved.notice().isEmpty()
                && !saved.profile().screenShake && saved.profile().reduceFlashes && saved.profile().largeHud, "JSON round trip");
        key(Keys.ESCAPE);
        key(Keys.ENTER);
        capture("intro");
        key(Keys.ENTER);
        require(trackName.equals("background.mp3"), "No gameplay track");
        capture("large-hud");
        var events = new GameEvents();
        var effects = new PlayerEffects(game.getSpriteBatch(), game.getSkin().get("white", Texture.class),
                events, game.session.world, game.settings);
        events.emit(GameEvent.LIFE_LOST);
        require(effects.shake(143) == 0, "Disabled camera shake");
        require(clicks > 0, "Mouse button sound");
        int before = clicks;
        key(Keys.ESCAPE);
        key(Keys.ENTER);
        require(clicks == before + 1, "Keyboard button sound");
        game.session.render(0);
        key(Keys.J);
        game.session.render(1f / 60);
        require(game.session.world.player().body.verticalSpeed > 0, "Rebound jump");
        key(Keys.ESCAPE);
        click(480, 212);
        click(720, 153);
        require(game.settings.action(Keys.SPACE) == Control.JUMP && game.settings.profile().screenShake
                && !game.settings.profile().largeHud && !game.settings.profile().reduceFlashes, "Defaults");
        require(effects.shake(143) > 0, "Default camera shake");
        key(Keys.ESCAPE);
        key(Keys.ESCAPE);
        game.session.restart();
        game.session.draw(2.1f);
        capture("small-game");
        for (int tick = 0; tick < 34; tick++) game.session.world.step(1, false, false);
        for (int tick = 0; tick < 100; tick++) game.session.world.step(0, tick == 0, false);
        game.session.draw(0.1f);
        capture("landing");
        game.session.restart();
        for (int tick = 0; tick < 60; tick++) game.session.world.step(1, false, false);
        require(game.session.world.fragments() == 1, "First pickup");
        game.session.draw(0.15f);
        capture("pickup");
        game.session.restart();
        key(Keys.ESCAPE);
        click(480, 261);
        capture("small-levels");
        game.levels.open(LevelCatalog.story(4));
        require(game.getScreen() == game.menu && game.session.level.index() == 0, "Skipped a locked site");
        click(370, 153);
        var custom = game.levels.custom();
        require(custom.stream().anyMatch(level -> level.name().equals("rooftop"))
                && custom.stream().noneMatch(level -> level.name().startsWith("test-")
                || level.name().equals("beacon") || level.index() >= 0), "Custom list leaked campaign or fixtures");
        capture("custom");
        invalidMaps();
        key(Keys.ESCAPE);
        key(Keys.ESCAPE);
        require(trackName.equals("standby.wav"), "Back did not return to pause");
        click(480, 261);
        click(370, 153);
        click(480, 75);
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
        require(game.getScreen() == game.menu && trackName.equals("standby.wav"), "Focus loss did not pause");
        capture("wide-pause");
        compareSave(world);
        click(480, 212);
        require(trackName.equals("standby.wav"), "Settings interrupted pause music");
        var json = new com.badlogic.gdx.utils.Json();
        String paused = json.toJson(world.snapshot());
        for (int i = 0; i < 60; i++) game.getScreen().render(60f);
        require(paused.equals(json.toJson(world.snapshot())), "World advanced during one simulated hour");
        System.out.println("Passed: simulated hour paused, unchanged snapshot");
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
        game.levels.open(new LevelCatalog.Level(GameAssets.resolveAsset("worlds/rooftop.properties"), -1));
        for (int i = 0; i < 260; i++) game.session.world.step(1, i == 80, false);
        require(game.session.world.hasKey(), "Arrow did not change target");
        capture("wide-exit");
        for (int i = 260; i < 470; i++) game.session.world.step(1, i == 310, false);
        game.session.render(0);
        require(game.session.world.finished() && game.progress.completed() == 0, "Custom map advanced campaign");
        key(Keys.ESCAPE);
        click(150, 202);
        click(370, 153);
        click(475, 116);
        require(game.getScreen() == game.session && game.session.level.index() < 0
                && game.session.level.name().startsWith("bfs-normal-"), "Random level did not open");
        require(game.levels.custom().stream().anyMatch(l -> l.name().equals(game.session.level.name())),
                "Generated level not listed");
        String saved = game.session.level.name();
        key(Keys.ESCAPE);
        click(480, 261);
        click(370, 153);
        int row = game.levels.custom().stream().map(LevelCatalog.Level::name).toList().indexOf(saved);
        for (int i = 0; i < row / 5; i++) click(631, 160);
        click(420, 395 - row % 5 * 46);
        require(game.getScreen() == game.session && game.session.level.name().equals(saved), "Saved run did not reopen");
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
        var tier = switch (seed) {
            case 7 -> BfsLevelGenerator.Difficulty.EASY;
            case 42 -> BfsLevelGenerator.Difficulty.NORMAL;
            default -> BfsLevelGenerator.Difficulty.HARD;
        };
        var result = BfsLevelGenerator.generate(seed, tier);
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
                move.replay(world, tick);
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
        require(textures == Texture.getNumManagedTextures() && streams == 3, "Native resource growth");
        for (Campaign site : Campaign.values()) {
            require(game.session.level.index() == site.ordinal(), "Unexpected relay " + site);
            if (site == Campaign.SWITCHYARD) {
                for (int i = 0; i < 900 && game.session.world.loss() == null; i++) {
                    game.session.world.step(1, false, false);
                }
                require(game.session.world.loss() == DamageCause.SPIKES, "Missing respawn explanation");
                capture("life-lost");
                for (int i = 0; i < 2000; i++) game.session.world.step(1, false, false);
                game.session.render(0);
                require(game.session.world.lives() == 0 && game.progress.completed() == 1, "Game over");
                capture("game-over");
                key(Keys.R);
                require(game.session.world.lives() == 3, "Replay");
            }
            capture("start-" + site.file);
            if (site == Campaign.SUBSTATION) {
                game.session.world.teleport(16, 4);
                for (int i = 0; i <= 360; i++) {
                    if (i == 0) capture("wire-safe");
                    if (i == 240) capture("wire-warning");
                    if (i == 360) capture("wire-live");
                    game.session.world.step(0, false, false);
                }
                game.session.restart();
            }
            if (site == Campaign.SKYBRIDGE) {
                for (int i = 0; i < 448; i++) game.session.world.step(1, false, false);
                capture("dash-lesson");
                game.session.restart();
            }
            CampaignCheck.play(site, game.session.world);
            game.session.render(0);
            var saved = new CampaignProgress(game.files.profile("progress.json"));
            require(saved.completed() == site.ordinal() + 1 && !saved.available(site.ordinal() + 2),
                    "Progress was not saved sequentially");
            if (site == Campaign.BEACON) break;
            game.menu.render(0.32f);
            if (site == Campaign.FIRST_LIGHT) capture("relay-link");
            game.menu.render(0.5f);
            capture(site == Campaign.FIRST_LIGHT ? "complete" : "after-" + site.file);
            click(480, 218);
        }
        game.menu.render(0.8f);
        capture("victory");
        click(200, 158);
        capture("restored");
        int bank = game.progress.data.balance;
        click(180, 302);
        key(Keys.ESCAPE);
        require(game.progress.data.balance == bank && game.progress.data.boards.get(5).entries.size() == 1,
                "Repeated result payment");
        click(150, 202);
        capture("all-online");
        click(480, 211);
        require(game.session.level.index() == 4 && game.getScreen() == game.session, "Locked after completion");
        game.progress.finish(0);
        require(game.progress.completed() == 5, "Replay took away progress");
        game.levels.open(LevelCatalog.story(0));
        for (int i = 0; i < 20; i++) game.session.world.step(-1, false, false);
        game.levels.open(LevelCatalog.story(1));
        for (int i = 0; i < 20; i++) game.session.world.step(-1, false, false);
        var profile = new CampaignProgress(game.files.profile("progress.json"));
        require(profile.completed() == 5 && profile.rewards.contains(Reward.DOUBLE_JUMP)
                && profile.rewards.contains(Reward.LONG_DASH), "Chest save across relays");
        extensions();
        require(heard.equals(Set.of("jump.ogg", "hurt.ogg", "coin.ogg", "key.ogg", "door.ogg", "powerup.ogg",
                "click.ogg", "win.ogg", "gameover.ogg")), "Effect coverage " + heard);
        System.out.println("Passed: calls to all nine sound effects");
        System.out.println("Passed: freeze, menus, bindings, camera, results and 50 cycles with " + textures + " textures");
    }

    /** Loads the packaged examples through the player-facing list. */
    private GameWorld example(String name) {
        var entry = game.levels.custom().stream().filter(level -> level.name().equals(name)).findFirst().orElseThrow();
        game.levels.open(entry);
        capture(name);
        return game.session.world;
    }

    /** Exercises both new key bindings and verifies collectible persistence on a custom run. */
    private void extensions() {
        GameWorld world = example("lift-yard");
        for (int i = 0; i < 140; i++) world.step(i < 96 ? 1 : 0, i == 0, false);
        capture("riding");
        game.progress.checkpoint(game.session);
        compareSave(world);
        example("workshop");
        world = example("fault-line");
        ExtensionCheck.walk(world, 5);
        for (int i = 0; i < 45; i++) world.step(0, false, false);
        capture("cracking");
        game.progress.checkpoint(game.session);
        compareSave(world);
        key(Keys.R);
        for (int i = 0; i < 220; i++) world.step(1, false, false);
        key(Keys.F);
        game.session.render(1f / 60);
        ExtensionCheck.walk(world, 12);
        world = example("archives");
        ExtensionCheck.walk(world, 5);
        for (int i = 0; i < 100; i++) world.step(0, false, i == 0);
        world.step(-1, false, false);
        key(Keys.F);
        game.session.render(1f / 60);
        capture("badge");
        game.progress.checkpoint(game.session);
        compareSave(world);
        ExtensionCheck.walk(world, 2);
        ExtensionCheck.walk(world, 5);
        for (int i = 0; i < 100; i++) world.step(0, i == 0, false);
        ExtensionCheck.walk(world, 15);
        for (int i = 0; i < 100; i++) world.step(0, false, i == 0);
        capture("tape");
        game.progress.checkpoint(game.session);
        compareSave(world);
        ExtensionCheck.walk(world, 20);
        var now = new CampaignProgress(game.files.profile("progress.json"));
        require(now.completed() == 5 && now.rewards.size() == 4, "Persistent collection");
        world = example("power-room");
        for (int column : new int[]{11, 4, 8}) {
            if (column == 8) {
                for (int i = 0; i < 100; i++) world.step(1, i == 0, false);
            } else {
                ExtensionCheck.walk(world, column);
            }
            key(Keys.E);
            game.session.render(1f / 60);
        }
        require(world.exitOpen(), "Use key did not restore power");
        capture("powered");
        game.progress.checkpoint(game.session);
        compareSave(world);
        System.out.println("Passed: legacy saves, extended controls, all four finds and power room");
    }

    /** Verifies that all borrowed streams were disposed on shutdown. */
    @Override
    public void dispose() {
        game.dispose();
        require(released == 3 && playing.isEmpty(), "Music leaked");
        System.out.println("Passed: three scene tracks released, no simultaneous playback");
    }

    /** Compares every saved field before and after identical input on an independent reload. */
    private void compareSave(GameWorld source) {
        var profile = new CampaignProgress(game.files.profile("progress.json"));
        require(profile.warning().isEmpty() && profile.data.run != null, "Unreadable checkpoint");
        var copy = new GameWorld(profile.map(), new GameEvents(), profile.rewards, () -> { });
        copy.restore(profile.data.run);
        var original = new GameWorld(game.session.map, new GameEvents(), game.progress.rewards.clone(), () -> { });
        original.restore(source.snapshot());
        var json = new com.badlogic.gdx.utils.Json();
        json.setUsePrototypes(false);
        for (int step = 0; step <= 240; step++) {
            if (step % 30 == 0) require(json.toJson(original.snapshot()).equals(json.toJson(copy.snapshot())),
                    "Checkpoint drift at " + step + " in " + game.session.level.name());
            original.step(0, step == 120, false);
            copy.step(0, step == 120, false);
        }
    }

    /** Types a line through the actual modal input processor. */
    private static void command(String text) {
        for (char c : text.toCharArray()) Gdx.input.getInputProcessor().keyTyped(c);
        key(Keys.ENTER);
    }

    /** Covers the profile screens, console, ranks, corruption and both reset decisions. */
    private void profileChecks() {
        var file = game.files.profile("progress.json");
        var profile = game.progress;
        require(profile.unlocked.size() == 10 && profile.data.boards.size() == 6, "Goals and boards");
        key(Keys.ESCAPE);
        click(480, 163);
        click(677, 73);
        capture("achievements");
        key(Keys.ESCAPE);
        click(850, 73);
        click(630, 96);
        capture("leaderboard");
        key(Keys.ESCAPE);
        click(530, 73);
        int balance = profile.data.balance;
        click(480, 257);
        click(480, 257);
        capture("shop");
        var loaded = new CampaignProgress(file);
        require(loaded.data.balance == balance - 2 && loaded.data.equipped == Outfit.ARCTIC
                && loaded.owned.contains(Outfit.ARCTIC), "Persistent single purchase");
        key(Keys.ESCAPE);
        click(180, 302);
        var world = game.session.world;
        var before = world.snapshot();
        require(game.settings.bind(Control.CONSOLE, 0, Keys.K).isEmpty(), "Console binding");
        Gdx.input.getInputProcessor().keyDown(Keys.K);
        Gdx.input.getInputProcessor().keyTyped('k');
        Gdx.input.getInputProcessor().keyUp(Keys.K);
        require(game.session.console.active, "Rebound console shortcut");
        require(game.settings.bind(Control.CONSOLE, 0, Keys.F1).isEmpty(), "Restore console binding");
        command("help");
        capture("console");
        game.session.render(1);
        command("set lives -1");
        command("teleport 0 0");
        command("bad");
        require(!world.cheated && world.snapshot().ticks == before.ticks && world.lives() == before.lives,
                "Invalid command or console advanced world");
        command("god");
        command("set lives 5");
        command("give shield");
        require(world.cheated && world.god && world.shielded() && world.lives() == 5, "Commands");
        command("level 1");
        require(game.session.level.index() == 0 && game.session.world.cheated, "Practice relay");
        key(Keys.R);
        key(Keys.F1);
        command("give key");
        var exit = game.session.map.first(LevelMap.EXIT);
        command("teleport " + exit.x() + " " + exit.y());
        key(Keys.ESCAPE);
        game.session.render(0);
        game.session.render(0.02f);
        loaded = new CampaignProgress(file);
        require(loaded.data.run.cheated && loaded.data.run.exitX == exit.x()
                && loaded.data.boards.get(1).entries.size() == 1, "Cheat ranked");
        var sample = loaded.data.run;
        sample.cheated = false;
        for (int i = 12; i >= 0; i--) {
            sample.score = 9000;
            sample.ticks = i;
            Leaderboard.record(loaded.data.boards, sample, "sample");
        }
        var entries = loaded.data.boards.get(1).entries;
        require(entries.size() == 10 && entries.get(9).ticks == 9, "Top ten tie ordering");
        file.writeString(file.readString().replace("\"completed\":5", "\"completed\":2"), false);
        require(!new CampaignProgress(file).warning().isEmpty(), "Damaged value accepted");
        file.writeString("{bad", false);
        require(!new CampaignProgress(file).warning().isEmpty(), "Broken JSON accepted");
        profile.save();
        key(Keys.ESCAPE);
        click(150, 152);
        click(200, 74);
        capture("clear-save");
        key(Keys.ENTER);
        require(game.progress.completed() == 5, "Default action erased save");
        click(200, 74);
        click(480, 182);
        loaded = new CampaignProgress(file);
        require(game.session == null && loaded.warning().isEmpty() && loaded.data.run == null
                && loaded.completed() == 0 && loaded.rewards.isEmpty() && loaded.unlocked.isEmpty()
                && loaded.data.boards.isEmpty() && loaded.owned.size() == 1, "Incomplete reset");
        var last = example("lift-yard");
        for (int i = 0; i < 140; i++) last.step(i < 96 ? 1 : 0, i == 0, false);
        key(Keys.F1);
        command("god");
        key(Keys.ESCAPE);
        key(Keys.ESCAPE);
        click(480, 163);
        System.out.println("Passed: goals, shop, console, top ten, corruption, reset, pause save");
    }
}
