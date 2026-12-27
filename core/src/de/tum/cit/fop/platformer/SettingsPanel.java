package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Align;
import static de.tum.cit.fop.platformer.UiCanvas.*;

/** Edits key slots, audio, display and accessibility on one keyboard-navigable page. */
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
                menu.button(label, 274 + i * 95, 393 - action.ordinal() * 26, 89, 25, () -> {
                    pending = action;
                    slot = index;
                    menu.notice("Press a key for " + action.label + " or click outside to cancel.");
                    menu.rebuild();
                });
            }
        }
        for (int i = 0; i < 2; i++) {
            boolean music = i == 0;
            menu.button("-", 605, 433 - i * 53, 42, 34, () -> adjust(music, -5));
            menu.button("+", 780, 433 - i * 53, 42, 34, () -> adjust(music, 5));
        }
        GameSettings.Profile profile = options.profile();
        toggle("Fullscreen", 326, profile.fullscreen, () -> profile.fullscreen = !profile.fullscreen);
        toggle("Screen shake", 284, profile.screenShake, () -> profile.screenShake = !profile.screenShake);
        toggle("Reduce flashes", 242, profile.reduceFlashes, () -> profile.reduceFlashes = !profile.reduceFlashes);
        toggle("Large HUD", 200, profile.largeHud, () -> profile.largeHud = !profile.largeHud);
        menu.button("Restore defaults", 605, 153, 217, 38, () -> {
            options.reset();
            save(true);
        });
        menu.button("Clear save", 130, 74, 222, 32, () -> menu.open(MenuScreen.Page.RESET));
        menu.button("Back", 605, 101, 217, 38, menu::back);
    }

    /** Shows a literal ON or OFF so a color change is never the only feedback. */
    private void toggle(String title, int y, boolean enabled, Runnable change) {
        menu.button(title + (enabled ? "   ON" : "   OFF"), 605, y, 217, 35, () -> {
            change.run();
            save(true);
        });
    }

    /** Clamps either audio channel to a percentage. */
    private void adjust(boolean music, int delta) {
        GameSettings.Profile data = options.profile();
        if (music) data.music = MathUtils.clamp(data.music + delta, 0, 100);
        else data.effects = MathUtils.clamp(data.effects + delta, 0, 100);
        save(false);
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
        ui.panel(x + 97, y + 48, 766, 444, MINT);
        ui.label("Settings", x + 129, y + 449, 385, 27, ICE, Align.left);
        ui.label("Select a key to edit", x + 337, y + 446, 220, 11, MINT, Align.right);
        ui.box(x + 579, y + 83, 2, 380, ROW);
        for (Control action : Control.values()) {
            ui.label(action.label, x + 130, y + 393 - action.ordinal() * 26, 142, 12, ICE, Align.left);
        }
        for (int i = 0; i < 2; i++) {
            int volume = i == 0 ? options.profile().music : options.profile().effects;
            float center = y + 433 - 53 * i;
            ui.center((i == 0 ? "Music  " : "Effects  ") + volume + "%", x + 648, center + 4, 130, 12, ICE);
            ui.box(x + 660, center - 13, 106, 4, ROW);
            ui.box(x + 660, center - 13, volume * 1.06f, 4, MINT);
        }
    }
}
