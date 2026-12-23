package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Align;
import static de.tum.cit.fop.platformer.UiCanvas.*;

/** Edits every key slot, audio channel and the current display mode. */
final class SettingsPanel {
    private final PlatformerGame game;
    private final MenuScreen menu;
    private final GameSettings options;
    private Control pending;
    private int slot;

    /** Uses the live profile shared with the HUD and gameplay input. */
    SettingsPanel(PlatformerGame game, MenuScreen menu) {
        this.game = game;
        this.menu = menu;
        options = game.settings;
    }

    /** Creates key caps and separate adjustments for music and short effects. */
    void buttons() {
        for (Control action : Control.values()) {
            int[] keys = options.keys(action);
            for (int i = 0; i < keys.length; i++) {
                int index = i;
                String label = pending == action && slot == i ? "..." : Control.name(keys[i]);
                menu.button(label, 274 + i * 95, 393 - action.ordinal() * 32, 89, 29, () -> {
                    pending = action;
                    slot = index;
                    menu.notice("Press a key for " + action.label + " or click outside to cancel.");
                    menu.rebuild();
                });
            }
        }
        for (int i = 0; i < 2; i++) {
            boolean music = i == 0;
            menu.button("-", 605, 358 - i * 88, 42, 34, () -> adjust(music, -5));
            menu.button("+", 780, 358 - i * 88, 42, 34, () -> adjust(music, 5));
        }
        menu.button(options.profile().fullscreen ? "Fullscreen   ON" : "Fullscreen   OFF", 605, 205, 217, 38, () -> {
            options.profile().fullscreen = !options.profile().fullscreen;
            save(true);
        });
        menu.button("Restore defaults", 605, 153, 217, 38, () -> {
            options.reset();
            save(true);
        });
        menu.button("Back", 605, 101, 217, 38, menu::back);
    }

    /** Clamps volume and previews changes to the effects channel. */
    private void adjust(boolean music, int delta) {
        GameSettings.Profile data = options.profile();
        if (music) data.music = MathUtils.clamp(data.music + delta, 0, 100);
        else data.effects = MathUtils.clamp(data.effects + delta, 0, 100);
        save(false);
        if (!music) game.audio.playEffect(GameEvent.FRAGMENT_COLLECTED);
    }

    /** Applies a change immediately and reports any persistence or display error. */
    private void save(boolean display) {
        menu.notice("");
        if (display) game.display();
        game.audio.volume();
        options.save();
        if (!options.notice().isEmpty()) menu.notice(options.notice());
        menu.rebuild();
    }

    /** Releases a pending key slot, reporting whether capture was active. */
    boolean cancel() {
        boolean active = pending != null;
        pending = null;
        return active;
    }

    /** Preserves the previous binding if a key is already taken. */
    boolean capture(int key) {
        if (pending == null) return false;
        String error = key == Keys.ESCAPE && pending != Control.PAUSE ? ""
                : options.bind(pending, slot, key);
        pending = null;
        menu.notice(error.isEmpty() ? options.notice() : error);
        menu.rebuild();
        return true;
    }

    /** Labels the two-column controls and sound panel. */
    void draw(float x, float y) {
        UiCanvas ui = game.ui;
        ui.box(x + 97, y + 48, 766, 444, PANEL, 0.99f);
        ui.box(x + 97, y + 489, 766, 3, MINT);
        ui.label("Settings", x + 129, y + 449, 385, 27, ICE, Align.left);
        ui.label("Select a key to edit", x + 337, y + 446, 220, 11, MINT, Align.right);
        ui.box(x + 579, y + 83, 2, 380, ROW);
        for (Control action : Control.values()) {
            ui.label(action.label, x + 130, y + 393 - action.ordinal() * 32, 142, 12, ICE, Align.left);
        }
        for (int i = 0; i < 2; i++) {
            int volume = i == 0 ? options.profile().music : options.profile().effects;
            float top = y + 403 - 88 * i;
            ui.label(i == 0 ? "Music" : "Sound effects", x + 605, top, 216, 13, ICE, Align.left);
            ui.center(volume + "%", x + 648, top - 41, 130, 12, ICE);
            ui.box(x + 660, top - 59, 106, 4, ROW);
            ui.box(x + 660, top - 59, volume * 1.06f, 4, MINT);
        }
    }
}
