package de.tum.cit.fop.platformer.level;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Finds bundled maps and persists generated maps in the local project. */
public final class LevelFiles {
    private final FileHandle courseFolder = findCourseFolder();
    private final FileHandle generatedFolder = Gdx.files.local("generated-worlds");

    /** Returns the bundled rooftop demo. */
    public FileHandle demo() {
        return courseMap("rooftop.properties");
    }

    /** Gets a named bundled map, including when loaded from a packaged game. */
    public FileHandle courseMap(String name) {
        return courseFolder.child(name);
    }

    /** Lists the maps included in the course directory. */
    public FileHandle[] courseMaps() {
        return courseFolder.list(".properties");
    }

    /** Lists the maps already generated on this computer. */
    public FileHandle[] generatedMaps() {
        return generatedFolder.list(".properties");
    }

    /** Gives the native file chooser a starting directory. */
    public FileHandle chooserFolder() {
        return Gdx.files.absolute(courseFolder.file().getAbsolutePath());
    }

    /** Opens any supported map file through the same parser. */
    public LevelMap load(FileHandle file) throws IOException {
        try (var reader = file.reader("UTF-8")) {
            return LevelMap.read(reader);
        }
    }

    /** Writes a complete generated file and returns its location for reopening. */
    public FileHandle saveGenerated(LevelMap map, long seed) throws IOException {
        return saveMap(map, generatedFolder, "bfs-" + Long.toUnsignedString(seed));
    }

    /** Keeps generated endless rounds available for replay without crowding the menu. */
    public FileHandle saveEndless(LevelMap map, long round, long seed) throws IOException {
        return saveMap(map, generatedFolder.child("endless"), "round-" + round + "-" + Long.toUnsignedString(seed));
    }

    /** Writes a complete map before exposing its new filename. */
    private static FileHandle saveMap(LevelMap map, FileHandle directory, String name) throws IOException {
        Path folder = directory.file().toPath();
        Files.createDirectories(folder);
        Path target = folder.resolve(name + ".properties");
        Path temporary = Files.createTempFile(folder, ".level-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                map.write(writer);
            }
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        return Gdx.files.absolute(target.toAbsolutePath().toString());
    }

    /** Resolves the map directory from the project root, module directory, or JAR. */
    private static FileHandle findCourseFolder() {
        for (String path : new String[]{"assets/worlds", "worlds", "../assets/worlds"}) {
            FileHandle folder = Gdx.files.internal(path);
            if (folder.isDirectory()) return folder;
        }
        return Gdx.files.internal("worlds");
    }
}
