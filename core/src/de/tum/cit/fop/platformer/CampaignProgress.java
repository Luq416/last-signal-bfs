package de.tum.cit.fop.platformer;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Owns the profile and one checkpoint, replaced together in a single transaction. */
final class CampaignProgress {
    private final FileHandle file;
    private boolean preserveOriginal;
    private final Json json = new Json(JsonWriter.OutputType.json);
    private String warning = "";
    final EnumSet<Reward> rewards = EnumSet.noneOf(Reward.class);
    final Set<String> unlocked = new LinkedHashSet<>();
    final EnumSet<Outfit> owned = EnumSet.of(Outfit.STANDARD);
    Data data = new Data();

    /** Versioned disk schema with concrete element types for libGDX. */
    static final class Data {
        int version = 1;
        long checksum;
        int completed, balance;
        Reward[] rewards;
        Outfit[] purchases;
        Outfit equipped = Outfit.STANDARD;
        String[] achievements;
        List<Leaderboard> boards = new ArrayList<>();
        RunSnapshot run;
    }

    /** Migrates integer and stage-five profiles and checks the new format before use. */
    CampaignProgress(FileHandle file) {
        this.file = file;
        json.setTypeName(null);
        json.setUsePrototypes(false);
        if (!file.exists()) return;
        try {
            String text = file.readString("UTF-8");
            var root = new JsonReader().parse(text);
            if (root.has("version")) {
                if (root.getInt("version") != 1) throw new IllegalArgumentException();
                data = json.readValue(Data.class, root);
                if (data.checksum != checksum() || data.balance < 0) throw new IllegalArgumentException();
                owned.addAll(List.of(data.purchases));
                unlocked.addAll(List.of(data.achievements));
                if (!owned.contains(data.equipped)) throw new IllegalArgumentException();
                for (Leaderboard board : data.boards) {
                    if (board.id == null || board.name == null || board.entries.size() > 10)
                        throw new IllegalArgumentException();
                    for (var entry : board.entries) {
                        if (entry.ticks < 0 || entry.score < 0) throw new IllegalArgumentException();
                    }
                }
                if (data.run != null) {
                    if (data.run.index < -1 || data.run.index >= Campaign.values().length
                            || data.run.filename == null) throw new IllegalArgumentException();
                    new GameWorld(map(), new GameEvents()).restore(data.run);
                }
                rewards.addAll(List.of(data.rewards));
            } else {
                var count = root.isObject() ? root.get("completed") : root;
                if (!count.isLong() || count.asLong() != count.asInt()) throw new IllegalArgumentException();
                data.completed = count.asInt();
                if (root.isObject()) {
                    if (root.size != 2 || !root.get("rewards").isArray()) throw new IllegalArgumentException();
                    for (var item : root.get("rewards")) rewards.add(Reward.valueOf(item.asString()));
                }
            }
            if (completed() < 0 || completed() > Campaign.values().length) throw new IllegalArgumentException();
        } catch (RuntimeException error) {
            preserveOriginal = true;
            data = new Data();
            rewards.clear();
            unlocked.clear();
            owned.clear();
            owned.add(Outfit.STANDARD);
            warning = "Save damaged or unsupported. Starting at the first relay.";
        }
    }

    /** Rebuilds even imported levels without reading an arbitrary path from the save. */
    LevelMap map() {
        try {
            return LevelMap.read(new StringReader(data.run.map));
        } catch (IOException error) {
            throw new IllegalArgumentException(error);
        }
    }

    /** Checks whether the preceding relay is online. */
    boolean available(int index) {
        return index >= 0 && index < Campaign.values().length && index <= completed();
    }

    /** Returns the number of online relays. */
    int completed() {
        return data.completed;
    }

    /** Advances only an accessible campaign level. */
    void finish(int index) {
        if (available(index)) data.completed = Math.max(completed(), index + 1);
        save();
    }

    /** Banks fragments and posts a score only on the original finish transition. */
    void checkpoint(GameScreen game) {
        RunSnapshot run = game.world.snapshot();
        run.filename = game.level.file().name();
        run.index = game.level.index();
        StringWriter text = new StringWriter();
        try {
            game.map.write(text);
        } catch (IOException error) {
            throw new IllegalStateException(error);
        }
        run.map = text.toString();
        data.run = run;
        if (game.world.finished() && !run.cheated) {
            data.balance += run.fragments;
            Leaderboard.record(data.boards, run, game.level.name());
            finish(run.index);
        } else save();
    }

    /** Buys once or switches to an already owned tint. */
    String equip(Outfit item) {
        if (!owned.contains(item)) {
            if (data.balance < item.cost) return "Not enough fragments. Finish a level to bank them.";
            data.balance -= item.cost;
            owned.add(item);
        }
        data.equipped = item;
        save();
        return warning.isEmpty() ? "Equipped   /   " + item.label : warning;
    }

    /** Replaces the file atomically, retaining the last good file on failure. */
    void save() {
        data.rewards = rewards.toArray(Reward[]::new);
        data.purchases = owned.toArray(Outfit[]::new);
        data.achievements = unlocked.toArray(String[]::new);
        try {
            data.checksum = checksum();
            if (preserveOriginal) {
                PlayerFiles.backUp(file);
                preserveOriginal = false;
            }
            PlayerFiles.write(file.file().toPath(), json.toJson(data));
            warning = "";
        } catch (IOException | RuntimeException error) {
            warning = "Save failed. Changes are only in memory.";
        }
    }

    /** Supplies a nonfatal load or write error to the menu. */
    String warning() {
        return warning;
    }

    /** Clears all gameplay data, leaving preferences in their separate file. */
    void reset() {
        data = new Data();
        rewards.clear();
        owned.clear();
        owned.add(Outfit.STANDARD);
        unlocked.clear();
        save();
    }

    /** Detects accidental changes to the JSON values, independently of whitespace. */
    private long checksum() {
        var crc = new java.util.zip.CRC32();
        long stored = data.checksum;
        data.checksum = 0;
        try {
            crc.update(json.toJson(data).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return crc.getValue();
        } finally {
            data.checksum = stored;
        }
    }
}
