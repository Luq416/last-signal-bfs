package de.tum.cit.fop.platformer.level;

import com.badlogic.gdx.files.FileHandle;
import java.util.List;

/** Defines the order and names of the hand-built story levels. */
public final class Campaign {
    private static final List<String> LEVELS = List.of(
            "01-roof-access", "02-transmitter-deck", "03-service-shaft", "04-solar-array",
            "05-ventilation-works", "06-freight-terminal", "07-storm-drain", "08-relay-maze",
            "09-antenna-spine", "10-last-broadcast");

    private Campaign() { }

    /** Returns the number of story levels. */
    public static int size() {
        return LEVELS.size();
    }

    /** Returns the file name of a story level, indexed from zero. */
    public static String fileName(int index) {
        return LEVELS.get(index) + ".properties";
    }

    /** Returns a display title for a story level. */
    public static String title(int index) {
        String[] parts = LEVELS.get(index).split("-");
        StringBuilder title = new StringBuilder(parts[0]).append("   ");
        for (int i = 1; i < parts.length; i++) {
            if (i > 1) title.append(' ');
            title.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
        }
        return title.toString();
    }

    /** Finds the campaign entry for a bundled file selected in the native chooser. */
    public static int indexOf(FileHandle file, LevelFiles files) {
        for (int index = 0; index < size(); index++) {
            FileHandle bundled = files.courseMap(fileName(index));
            if (bundled.file().toPath().toAbsolutePath().normalize()
                    .equals(file.file().toPath().toAbsolutePath().normalize())) return index;
        }
        return -1;
    }
}
