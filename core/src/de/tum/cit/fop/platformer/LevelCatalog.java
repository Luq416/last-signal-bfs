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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Keeps the ordered campaign separate from custom maps and generated runs. */
final class LevelCatalog {
    private static final List<String> STORY = List.of("rooftop", "test-actors", "test-mechanics");
    private static final List<String> TITLES = List.of("01   Rooftop crossing", "02   Night patrol", "03   Relay station");
    private final PlatformerGame game;

    /** A file with an optional position in the campaign. */
    record Level(FileHandle file, int index) {
        /** Returns the title used for level selection and results. */
        String name() {
            return index < 0 ? file.nameWithoutExtension() : TITLES.get(index);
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
        return new Level(GameAssets.resolveAsset("worlds/" + STORY.get(index) + ".properties"), index);
    }

    /** Refreshes extra map files only when opening level selection. */
    List<Level> list() {
        List<Level> levels = new ArrayList<>();
        for (int i = 0; i < STORY.size(); i++) levels.add(story(i));
        for (FileHandle folder : List.of(courseFolder(), Gdx.files.local("generated-worlds"))) {
            FileHandle[] files = folder.list(".properties");
            Arrays.sort(files, Comparator.comparing(FileHandle::name));
            for (FileHandle file : files) {
                if (!STORY.contains(file.nameWithoutExtension())) levels.add(new Level(file, -1));
            }
        }
        return levels;
    }

    /** Keeps the suspended run intact when a map fails to load. */
    void open(Level entry) {
        try (var reader = entry.file().reader("UTF-8")) {
            game.start(entry, LevelMap.read(reader));
        } catch (IOException | RuntimeException exception) {
            showError(exception);
        }
    }

    /** Imports a file as an independent level. */
    private void openLevel(FileHandle file) {
        if (game.getScreen() == game.menu) open(new Level(file, -1));
    }

    /** Shows a concise error on the active menu. */
    private void showError(Exception exception) {
        Gdx.app.error("Last Signal", "Could not open level", exception);
        game.menu.notice("Map error - " + exception.getMessage());
    }

    /** Saves a verified random level and opens the saved copy. */
    void generateLevel() {
        long seed = ThreadLocalRandom.current().nextLong();
        try {
            BfsLevelGenerator.Result result = BfsLevelGenerator.generate(seed);
            Path folder = Gdx.files.local("generated-worlds").file().toPath();
            Files.createDirectories(folder);
            Path target = folder.resolve("bfs-" + Long.toUnsignedString(seed) + ".properties");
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
        configuration.nameFilter = (directory, name) -> name.endsWith(".properties");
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
        FileHandle folder = Gdx.files.internal("assets/worlds");
        return folder.isDirectory() ? folder : Gdx.files.internal("worlds");
    }
}
