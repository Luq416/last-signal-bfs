package de.tum.cit.fop.platformer;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;

/** Launches production classes exclusively from the distribution, under a fresh account. */
public final class PackagedCheck extends ApplicationAdapter {
    private final PlatformerGame game = new PlatformerGame((config, callback) -> {
        throw new AssertionError("Unexpected file chooser");
    });

    /** Creates the listener only after checking that the profile is isolated. */
    private PackagedCheck() { }

    /** Refuses to run against a developer's real account or loose game classes. */
    public static void main(String[] args) throws Exception {
        Path launch = Path.of("").toAbsolutePath();
        Path account = launch.resolveSibling("account");
        Path source = Path.of(PlatformerGame.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        if (!launch.endsWith("launch") || !launch.getParent().getFileName().toString().startsWith("last-signal-")
                || !Files.isSameFile(launch.resolve("last-signal.jar"), source)
                || !account.equals(Path.of(System.getProperty("user.home"))) || Files.exists(account)) {
            throw new AssertionError("Run :desktop:packagedCheck with a clean sandbox");
        }
        var config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.disableAudio(true);
        config.setWindowedMode(640, 360);
        new Lwjgl3Application(new PackagedCheck(), config);
    }

    /** Tests indexed discovery, custom loading, campaign progression and writes outside the jar folder. */
    @Override
    public void create() {
        game.create();
        game.menu.render(0);
        var maps = game.levels.custom();
        Set<String> names = maps.stream().map(LevelCatalog.Level::name).collect(Collectors.toSet());
        if (!names.containsAll(Set.of("archives", "fault-line", "lift-yard", "power-room", "rooftop", "workshop"))) {
            throw new AssertionError("Missing packaged maps " + names);
        }
        for (var map : maps) {
            game.levels.open(map);
            if (game.session == null || !game.session.level.equals(map)) throw new AssertionError(map);
            game.session.render(0);
        }
        for (Campaign site : Campaign.values()) {
            var entry = LevelCatalog.story(site.ordinal());
            game.levels.open(entry);
            if (!game.session.level.equals(entry)) throw new AssertionError(site);
            CampaignCheck.play(site, game.session.world);
            game.session.render(0);
            game.menu.render(1);
        }
        game.levels.generateLevel(BfsLevelGenerator.Difficulty.EASY);
        if (game.getScreen() != game.session || game.session.level.index() != -1
                || !game.session.level.file().name().startsWith("bfs-easy-")
                || !game.session.level.file().file().toPath().getParent().equals(game.files.generated().file().toPath())
                || game.levels.custom().size() != maps.size() + 1 || Files.exists(Path.of("generated-worlds"))) {
            throw new AssertionError("Generated map not saved and discovered in user data");
        }
        for (String file : new String[]{"progress.json", "settings.json"}) {
            if (Files.exists(Path.of(file)) || !Files.isRegularFile(
                    Path.of(System.getProperty("user.home"), ".last-signal", file))) throw new AssertionError(file);
        }
        var saved = new CampaignProgress(game.files.profile("progress.json"));
        if (saved.completed() != Campaign.values().length) throw new AssertionError("Packaged progress");
        System.out.println("Passed: distribution only, " + names + ", five relays, generated map and separate user files");
        Gdx.app.exit();
    }

    /** Releases all production assets on the graphics thread. */
    @Override
    public void dispose() {
        game.dispose();
    }
}
