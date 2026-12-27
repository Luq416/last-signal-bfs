package de.tum.cit.fop.platformer;

import com.badlogic.gdx.utils.Align;
import java.util.List;
import static de.tum.cit.fop.platformer.Control.*;
import static de.tum.cit.fop.platformer.UiCanvas.*;

/** Keeps objectives, inventory and live bindings independent of world zoom. */
final class Hud {
    private final UiCanvas ui;
    private final GameSettings keys;
    private final AchievementManager achievements;
    private final List<LevelMap.Tile> targets;
    private final int fragments;
    private final Campaign site;
    private final boolean hasPanels;
    private final boolean archive;

    /** Stores only markers that can become navigation targets. */
    Hud(PlatformerGame game, LevelMap map, Campaign site) {
        this.site = site;
        hasPanels = map.count(LevelMap.WEAK_WALL) > 0;
        archive = map.count(LevelMap.SIGNAL_GATE) > 0;
        ui = game.ui;
        keys = game.settings;
        achievements = game.achievements;
        targets = map.tiles().stream().filter(t -> t.id() == LevelMap.KEY || t.id() == LevelMap.EXIT).toList();
        fragments = map.count(LevelMap.FRAGMENT);
    }

    /** Displays the elapsed simulation time, excluding menus. */
    static String clock(int seconds) {
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    /** Rounds a positive countdown up to the next tenth. */
    private static String countdown(int steps) {
        int tenths = (steps * 10 + PlatformMotion.HZ - 1) / PlatformMotion.HZ;
        return tenths / 10 + "." + tenths % 10 + "s";
    }

    /** Reserves two header rows and a control strip so messages never stack over a jump. */
    void draw(GameWorld world, float delta) {
        ui.begin();
        float w = ui.width();
        float x = w / 2 - 480;
        float y = ui.height() - 26;
        boolean large = keys.profile().largeHud;
        float size = large ? 18 : 14;
        ui.box(0, y - 25, w, 51, INK, 0.98f);
        ui.box(0, y - 68, w, 43, PANEL, 0.95f);
        ui.box(0, y - 27, w, 2, ROW);
        ui.icon(Sprite.HEART, x + 12, y - 16, 32);
        ui.center(world.lives() + "/" + GameWorld.MAX_LIVES, x + 45, y, 56, size, ICE);
        ui.icon(world.hasKey() ? Sprite.KEY : world.exitOpen() ? Sprite.FLAG : Sprite.LOCK, x + 115, y - 16, 32);
        ui.center(world.hasKey() ? "Key held" : world.exitOpen() ? "Open" : "Locked", x + 148, y, 110, size, ICE);
        ui.icon(Sprite.FRAGMENT, x + 267, y - 16, 32);
        ui.center(world.fragments() + "/" + fragments, x + 299, y, 66, size, ICE);
        ui.center(clock(world.seconds()), x + 368, y, 88, size, ICE);
        if (world.cheated) {
            ui.center(world.god ? "God / Unranked" : "Unranked", x + 465, y + 11, 165, size - 3, RED);
            ui.center("Score  " + world.score(), x + 465, y - 10, 165, size - 2, GOLD);
        } else ui.center("Score  " + world.score(), x + 465, y, 165, size, GOLD);
        int cd = world.player().cooldown();
        String ready = world.owns(Reward.LONG_DASH) ? "Long dash" : "Dash ready";
        ui.center(cd == 0 ? ready : "Dash  " + countdown(cd), x + 639, y + 4, 150, size - 1, ICE);
        ui.box(x + 650, y - 14, 130, 4, ROW);
        ui.box(x + 650, y - 14, 130 * (1f - (float) cd / Player.DASH_COOLDOWN), 4, MINT);
        if (!world.circuit().powered()) {
            ui.center("Power  " + world.circuit().progress(), x + 800, y, 146, size, GOLD);
        } else {
            arrow(world, x + 830, y);
            ui.center(world.exitOpen() ? "EXIT" : "KEY", x + 850, y, 86, size, MINT);
        }
        status(world, x, y - 47, large ? 16 : 12, delta);
        controls(world, x, large ? 15 : 12);
        ui.end();
    }

    /** Gives damage and locked exits priority over optional radio messages. */
    private void status(GameWorld world, float x, float y, float size, float delta) {
        String tag = site == null ? "Custom level" : site.label();
        String hint = world.exitOpen() ? "Reach the flag." : "Find the key, then reach the flag.";
        double px = world.player().x();
        double py = world.player().y();
        if (site != null) {
            hint = site.hint(px, world.hasKey(), keys.hint(JUMP), keys.hint(DROP), keys.hint(DASH));
            if ((site == Campaign.SKYBRIDGE && px >= 16 && px < 23
                    || site == Campaign.BEACON && px >= 44 && px < 47) && world.player().cooldown() > 0) {
                hint = "Wait for Dash ready before the gap.";
            }
        }
        if (site == Campaign.SKYBRIDGE && px >= 9 && px < 15 && py < 3.9) {
            hint = "Use the two planks on the left to climb back up.";
        }
        if (hasPanels && !archive && site == null) {
            hint = "Stand by the X, face it and press " + keys.hint(STRIKE) + ".";
        }
        if (archive && py < 3) {
            hint = px < 10 ? "Face the X and press " + keys.hint(STRIKE) + ". Jump out under the planks."
                    : "Three fragments open the gate. Jump out under the planks.";
        }
        if (archive && (site == null || py < 3 || px >= 20 && px < 26)) {
            tag = (world.fragments() >= SignalGate.REQUIRED ? "Archive open" : "Archive " + world.fragments() + "/3")
                    + (world.owns(Reward.BADGE) ? "  Badge" : "") + (world.owns(Reward.TAPE) ? "  Tape" : "");
        }
        if (world.speedSteps() > 0 || world.shielded()) {
            tag = (world.shielded() ? "Shield x1   " : "")
                    + (world.speedSteps() > 0 ? "Speed " + countdown(world.speedSteps()) : "");
        } else {
            String toast = world.loss() == null ? achievements.toast(delta) : "";
            if (!toast.isEmpty()) tag = toast;
        }
        if (world.circuit().present()) {
            PowerSwitch station = world.circuit().at(world.player());
            String action = station == null ? "at switch" : station.id == LevelMap.RESET ? "reset"
                    : "switch " + (station.id - LevelMap.SWITCH_ONE + 1);
            hint = world.circuit().powered() ? "Power online. " + hint
                    : "II before I. III last.    " + keys.hint(USE) + " " + action;
        }
        if (!world.notice().isEmpty()) hint = world.notice();
        if (world.needsKeyHint()) hint = world.circuit().powered()
                ? "Locked. Follow the arrow to the key." : "Locked. Restore power at the switches.";
        DamageCause loss = world.loss();
        if (loss != null) {
            tag = (world.god ? "Reset" : "Life lost") + "   /   " + loss.label;
            hint = loss.tip;
        }
        ui.box(x + 12, y - 10, 4, 20, loss == null ? MINT : RED);
        ui.label(tag, x + 26, y, 279, size, loss == null ? MINT : RED, Align.left);
        ui.label(hint, x + 318, y, 630, size, ICE, Align.left);
    }

    /** Keeps essential bindings in stable slots even when large text is selected. */
    private void controls(GameWorld world, float x, float size) {
        ui.box(0, 0, ui.width(), 45, INK, 0.97f);
        String jump = world.owns(Reward.DOUBLE_JUMP) ? "jump x2" : "jump";
        String extra = hasPanels ? keys.hint(STRIKE) + " break" : world.circuit().present()
                ? keys.hint(USE) + " use" : keys.hint(ZOOM_IN) + "/" + keys.hint(ZOOM_OUT) + " zoom";
        String[] hints = {keys.hint(LEFT) + "/" + keys.hint(RIGHT) + " move", keys.hint(JUMP) + " " + jump,
                keys.hint(DROP) + " drop", keys.hint(DASH) + " dash", extra,
                keys.hint(RETRY) + " retry", keys.hint(PAUSE) + " pause"};
        for (int i = 0; i < hints.length; i++) {
            float left = x + 5 + i * 136;
            if (i > 0) ui.box(left, 13, 2, 19, ROW);
            ui.center(hints[i], left + 6, 23, 124, size, i < 2 ? MINT : ICE);
        }
    }

    /** Chooses the nearest eligible key or flag and rotates the pointer toward its center. */
    private void arrow(GameWorld world, float x, float y) {
        Player player = world.player();
        double distance = Double.POSITIVE_INFINITY;
        double angle = 0;
        for (LevelMap.Tile tile : targets) {
            if (tile.id() != (world.exitOpen() ? LevelMap.EXIT : LevelMap.KEY)) continue;
            double dx = tile.cell().x() + 0.5 - player.x() - player.width / 2;
            double dy = tile.cell().y() + 0.5 - player.y() - player.height / 2;
            if (dx * dx + dy * dy < distance) {
                distance = dx * dx + dy * dy;
                angle = Math.atan2(dy, dx);
            }
        }
        float dx = (float) Math.cos(angle);
        float dy = (float) Math.sin(angle);
        ui.line(x - dx * 13, y - dy * 13, x + dx * 12, y + dy * 12, 4, MINT);
        for (int sign = -1; sign <= 1; sign += 2) {
            ui.line(x + dx * 12, y + dy * 12, x + dx * 2 - sign * dy * 10,
                    y + dy * 2 + sign * dx * 10, 4, MINT);
        }
    }
}
