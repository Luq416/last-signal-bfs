package de.tum.cit.fop.platformer;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.EnumSet;

/** Persists relay progress and permanent equipment separately from settings. */
final class CampaignProgress {
    private final FileHandle file;
    private int completed;
    private String warning = "";

    final EnumSet<Reward> rewards = EnumSet.noneOf(Reward.class);

    /** Stores readable reward names instead of ordinal positions. */
    private record Save(int completed, Reward[] rewards) { }

    /** Accepts both the original integer save and the expanded profile. */
    CampaignProgress(FileHandle file) {
        this.file = file;
        if (!file.exists()) return;
        try {
            var value = new JsonReader().parse(file.readString("UTF-8"));
            var count = value.isObject() ? value.get("completed") : value;
            if (!count.isLong() || count.asLong() < 0 || count.asLong() > Campaign.values().length) {
                throw new IllegalArgumentException();
            }
            if (value.isObject()) {
                var names = value.get("rewards");
                if (!names.isArray()) throw new IllegalArgumentException();
                for (var name : names) rewards.add(Reward.valueOf(name.asString()));
            }
            completed = count.asInt();
        } catch (RuntimeException error) {
            rewards.clear();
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
        save();
    }

    /** Writes both kinds of progress whenever either changes. */
    void save() {
        try {
            Json json = new Json(JsonWriter.OutputType.json);
            json.setUsePrototypes(false);
            file.writeString(json.toJson(new Save(completed, rewards.toArray(Reward[]::new))), false, "UTF-8");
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
