package de.tum.cit.fop.platformer;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;

/** Stores the length of the completed prefix separately from key and display preferences. */
final class CampaignProgress {
    private final FileHandle file;
    private int completed;
    private String warning = "";

    /** Reads one JSON integer. An invalid file never grants access to later sites. */
    CampaignProgress(FileHandle file) {
        this.file = file;
        if (!file.exists()) return;
        try {
            var value = new JsonReader().parse(file.readString("UTF-8"));
            if (!value.isLong() || value.asLong() < 0 || value.asLong() > Campaign.values().length) {
                throw new IllegalArgumentException();
            }
            completed = value.asInt();
        } catch (RuntimeException error) {
            warning = "Progress unreadable. Starting with the first relay.";
        }
    }

    /** Allows replay of completed sites and entry into the next one only. */
    boolean available(int index) {
        return index >= 0 && index < Campaign.values().length && index <= completed;
    }

    /** Returns the number of relays restored, including the final tower. */
    int completed() {
        return completed;
    }

    /** Ignores custom maps and keeps progress monotone across replays. */
    void finish(int index) {
        if (!available(index)) return;
        completed = Math.max(completed, index + 1);
        try {
            file.writeString(new Json().toJson(completed, Integer.class), false, "UTF-8");
            warning = "";
        } catch (RuntimeException error) {
            warning = "Progress could not be saved. Relays stay open this session.";
        }
    }

    /** Returns the current load or save warning for the menu. */
    String warning() {
        return warning;
    }
}
