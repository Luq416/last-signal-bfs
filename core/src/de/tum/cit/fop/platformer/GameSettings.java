package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.IOException;
import java.util.Arrays;

/** Validates the complete profile before applying any saved option. */
final class GameSettings {
    private final FileHandle file;
    private boolean preserveOriginal;
    private final Json json = new Json();
    private Profile data;
    private String notice = "";

    /** Plain data written by libGDX, with one key array per action. */
    static final class Profile {
        public int music = 25;
        public int effects = 50;
        public boolean fullscreen;
        public boolean screenShake = true;
        public boolean reduceFlashes;
        public boolean largeHud;
        public int[][] keys = Arrays.stream(Control.values()).map(Control::defaults).toArray(int[][]::new);
    }

    /** Loads strict field types and falls back as a unit if the profile is incomplete. */
    GameSettings(FileHandle file) {
        this.file = file;
        json.setTypeName(null);
        json.setUsePrototypes(false);
        json.setOutputType(JsonWriter.OutputType.json);
        data = new Profile();
        if (!file.exists()) {
            save();
            return;
        }
        try {
            JsonValue root = new JsonReader().parse(file.readString("UTF-8"));
            validate(root);
            data = json.readValue(Profile.class, root);
        } catch (RuntimeException error) {
            preserveOriginal = true;
            notice = "Settings file damaged. Defaults restored.";
        }
    }

    /** Rejects out-of-range values, missing slots and ambiguous bindings. */
    private void validate(JsonValue root) {
        if (!root.isObject() || !root.get("fullscreen").isBoolean()) throw new IllegalArgumentException();
        for (String field : new String[]{"music", "effects"}) {
            JsonValue volume = root.get(field);
            if (!volume.isLong() || volume.asLong() < 0 || volume.asLong() > 100) throw new IllegalArgumentException();
        }
        for (String option : new String[]{"screenShake", "reduceFlashes", "largeHud"}) {
            if (root.has(option) && !root.get(option).isBoolean()) throw new IllegalArgumentException();
        }
        JsonValue rows = root.get("keys");
        if (!rows.isArray() || rows.size < Control.STRIKE.ordinal() || rows.size > data.keys.length) {
            throw new IllegalArgumentException();
        }
        boolean[] taken = new boolean[Keys.MAX_KEYCODE + 1];
        for (Control action : Control.values()) {
            // Append new actions without overwriting existing bindings.
            if (action.ordinal() == rows.size) {
                int key = action.defaults()[0];
                if (taken[key]) {
                    key = Keys.A;
                    while (taken[key]) key++;
                }
                JsonValue extra = new JsonValue(JsonValue.ValueType.array);
                extra.addChild(new JsonValue((long) key));
                rows.addChild(extra);
            }
            JsonValue row = rows.get(action.ordinal());
            if (!row.isArray() || row.size != keys(action).length) throw new IllegalArgumentException();
            for (JsonValue slot : row) {
                if (!slot.isLong() || slot.asLong() < 1 || slot.asLong() > Keys.MAX_KEYCODE) {
                    throw new IllegalArgumentException();
                }
                int key = slot.asInt();
                if (!allowed(action, key) || taken[key]) throw new IllegalArgumentException();
                taken[key] = true;
            }
        }
    }

    /** Keeps Escape usable as a pause and menu safety key after rebinding. */
    private static boolean allowed(Control action, int key) {
        return key > Keys.UNKNOWN && key <= Keys.MAX_KEYCODE && Keys.toString(key) != null
                && (key != Keys.ESCAPE || action == Control.PAUSE);
    }

    /** Persists the active settings and exposes any write failure to the menu. */
    void save() {
        try {
            if (preserveOriginal) {
                PlayerFiles.backUp(file);
                preserveOriginal = false;
            }
            PlayerFiles.write(file.file().toPath(), json.prettyPrint(data));
            notice = "";
        } catch (IOException | RuntimeException error) {
            notice = "Could not save settings. Changes apply for this session.";
        }
    }

    /** Returns the current load or save warning. */
    String notice() {
        return notice;
    }

    /** Returns live options so the mixer and window can immediately follow edits. */
    Profile profile() {
        return data;
    }

    /** Restores keys, audio, accessibility defaults and windowed mode. */
    void reset() {
        data = new Profile();
    }

    /** Returns the ordered key slots for one action. */
    int[] keys(Control action) {
        return data.keys[action.ordinal()];
    }

    /** Displays the first usable key in short prompts. */
    String hint(Control action) {
        return Control.name(keys(action)[0]);
    }

    /** Resolves a key through every primary and alternative binding. */
    Control action(int key) {
        for (Control action : Control.values()) {
            for (int binding : keys(action)) if (key == binding) return action;
        }
        return null;
    }

    /** Returns a conflict message without changing either binding, or saves on success. */
    String bind(Control action, int index, int key) {
        if (!allowed(action, key)) return key == Keys.ESCAPE ? "Esc is reserved for pause." : "Unsupported key.";
        Control owner = action(key);
        if (owner != null && keys(action)[index] != key) {
            return Control.name(key) + " is already assigned to " + owner.label + ".";
        }
        keys(action)[index] = key;
        save();
        return "";
    }
}
