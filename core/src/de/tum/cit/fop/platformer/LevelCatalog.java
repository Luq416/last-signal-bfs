package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import games.spooky.gdx.nativefilechooser.NativeFileChooserCallback;
import games.spooky.gdx.nativefilechooser.NativeFileChooserConfiguration;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;

/** Keeps the ordered campaign separate from custom maps and generated runs. */
final class LevelCatalog {
    private static final List<Campaign> STORY = List.of(Campaign.values());
    private final PlatformerGame game;

    /** A file with an optional position in the campaign. */
    record Level(FileHandle file, int index) {
        /** Returns the title used for level selection and results. */
        String name() {
            return index < 0 ? file.nameWithoutExtension() : STORY.get(index).label();
        }

        /** Returns the next campaign level, or null after the final relay and on single maps. */
        Level next() {
            return index >= 0 && index + 1 < STORY.size() ? story(index + 1) : null;
        }
    }

    /** Sends validated maps to the application. */
    LevelCatalog(PlatformerGame game) {
        this.game = game;
    }

    /** Resolves packaged levels explicitly even when jar directories cannot be listed. */
    static Level story(int index) {
        return new Level(GameAssets.resolveAsset("worlds/" + STORY.get(index).file + ".properties"), index);
    }

    /** Refreshes saved runs and loose maps, falling back to the packaged course index in a jar. */
    List<Level> custom() {
        var levels = new TreeMap<String, Level>(
                Comparator.comparing((String path) -> path.startsWith("generated/")).thenComparing(path -> path));
        var index = Gdx.files.internal("worlds/index.txt");
        if (index.exists()) {
            for (String name : index.readString("UTF-8").lines().toList()) {
                FileHandle file = GameAssets.resolveAsset("worlds/" + name);
                if (customFile(file)) levels.put(name, new Level(file, -1));
            }
        }
        for (FileHandle folder : List.of(Gdx.files.local("worlds"), Gdx.files.local("assets/worlds"),
                Gdx.files.local("generated-worlds"), game.files.generated())) {
            for (FileHandle file : folder.list()) {
                if (!customFile(file)) continue;
                String prefix = folder.name().equals("generated-worlds") ? "generated/" : "";
                levels.put(prefix + file.name(), new Level(file, -1));
            }
        }
        return List.copyOf(levels.values());
    }

    /** Reserves campaign and internal fixture names in the game's own map folders. */
    private static boolean customFile(FileHandle file) {
        String name = file.nameWithoutExtension().toLowerCase(Locale.ROOT);
        return !file.isDirectory() && file.extension().equalsIgnoreCase("properties")
                && !name.equals("test-actors") && !name.equals("test-mechanics")
                && STORY.stream().noneMatch(site -> site.file.equals(name));
    }

    /** Keeps the suspended run intact when a map fails to load. */
    void open(Level entry) {
        if (entry.index() >= 0 && !game.progress.available(entry.index())) {
            game.menu.notice("Restore the previous relay first.");
            return;
        }
        try (var reader = entry.file().reader("UTF-8")) {
            game.start(entry, LevelMap.read(reader));
        } catch (IOException | RuntimeException exception) {
            showError(exception);
        }
    }

    /** Imports a file as an independent level. */
    private void openLevel(FileHandle file) {
        if (game.getScreen() != game.menu) return;
        if (!selectable(file)) {
            game.menu.notice("Use Select level for campaign maps.");
            return;
        }
        open(new Level(file, -1));
    }

    /** Allows arbitrary external course names without offering locked or test files in the chooser. */
    private static boolean selectable(FileHandle file) {
        if (!file.extension().equalsIgnoreCase("properties")) return false;
        for (String folder : List.of("worlds", "assets/worlds")) {
            if (file.file().toPath().toAbsolutePath().normalize().getParent()
                    .equals(Path.of(folder).toAbsolutePath().normalize())) return customFile(file);
        }
        return true;
    }

    /** Shows a concise error on the active menu. */
    private void showError(Exception exception) {
        Gdx.app.log("Last Signal", "Could not open level: " + exception.getMessage());
        String detail = exception instanceof IllegalArgumentException ? exception.getMessage()
                : "File missing or unreadable. Choose another map.";
        game.menu.notice("Map error   /   " + detail);
    }

    /** Saves a verified random level and opens the saved copy. */
    void generateLevel(BfsLevelGenerator.Difficulty difficulty) {
        long seed = ThreadLocalRandom.current().nextLong();
        try {
            BfsLevelGenerator.Result result = BfsLevelGenerator.generate(seed, difficulty);
            Path folder = game.files.generated().file().toPath();
            Files.createDirectories(folder);
            Path target = folder.resolve("bfs-" + difficulty.name().toLowerCase(Locale.ROOT) + "-"
                    + Long.toUnsignedString(seed) + ".properties");
            Path temporary = Files.createTempFile(folder, ".level-", ".tmp");
            try {
                try (var writer = Files.newBufferedWriter(temporary)) {
                    result.map().write(writer);
                }
                try {
                    Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException exception) {
                    Files.move(temporary, target);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
            openLevel(Gdx.files.absolute(target.toAbsolutePath().toString()));
        } catch (IOException | RuntimeException exception) {
            showError(exception);
        }
    }

    /** Opens the existing course file chooser for properties files. */
    void chooseMap() {
        NativeFileChooserConfiguration configuration = new NativeFileChooserConfiguration();
        configuration.title = "Open a platformer .properties map";
        configuration.directory = Gdx.files.absolute(courseFolder().file().getAbsolutePath());
        configuration.nameFilter = (directory, name) -> selectable(new FileHandle(new java.io.File(directory, name)));
        game.getFileChooser().chooseFile(configuration, new NativeFileChooserCallback() {
            /** Queues the chosen file for loading on the application thread. */
            @Override
            public void onFileChosen(FileHandle file) {
                Gdx.app.postRunnable(() -> openLevel(file));
            }

            /** Leaves the current menu unchanged when selection is cancelled. */
            @Override
            public void onCancellation() { }

            /** Passes chooser failures to the menu status label. */
            @Override
            public void onError(Exception exception) {
                Gdx.app.postRunnable(() -> showError(exception));
            }
        });
    }

    /** Finds the course directory for the current working directory. */
    private static FileHandle courseFolder() {
        for (String folder : List.of("assets/worlds", "worlds")) {
            FileHandle path = Gdx.files.local(folder);
            if (path.isDirectory()) return path;
        }
        return Gdx.files.local(".");
    }
}
