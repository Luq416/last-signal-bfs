package de.tum.cit.fop.platformer;

import com.badlogic.gdx.files.FileHandle;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Keeps player data independent of the installation and the process working directory. */
final class PlayerFiles {
    private final Path directory;

    /** Uses one profile per OS account, including when launched from a read-only folder. */
    PlayerFiles() {
        directory = Path.of(System.getProperty("user.home"), ".last-signal");
    }

    /** Copies a previous local profile only on first use, leaving the original untouched. */
    FileHandle profile(String name) {
        Path target = directory.resolve(name);
        Path legacy = Path.of(name);
        if (Files.notExists(target) && Files.isRegularFile(legacy)) {
            try {
                write(target, Files.readString(legacy));
            } catch (IOException | RuntimeException error) {
                System.getLogger("Last Signal").log(System.Logger.Level.WARNING, "Cannot migrate " + name, error);
            }
        }
        return new FileHandle(target.toFile());
    }

    /** Returns the writable location of newly generated maps. */
    FileHandle generated() {
        return new FileHandle(directory.resolve("generated-worlds").toFile());
    }

    /** Preserves unreadable or newer profiles before the first replacement, never overwriting a backup. */
    static void backUp(FileHandle file) throws IOException {
        Path path = file.file().toPath();
        if (Files.notExists(path)) return;
        if (!Files.isRegularFile(path)) throw new IOException("Not a profile file");
        Files.copy(path, path.resolveSibling(file.name() + "-" + java.util.UUID.randomUUID() + ".bak"));
    }

    /** Writes a complete UTF-8 file beside its destination before replacing the old version. */
    static void write(Path file, String text) throws IOException {
        Path target = file.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(target.getParent(), "signal-", ".tmp");
        try {
            Files.writeString(temp, text);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
