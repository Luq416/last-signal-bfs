package de.tum.cit.fop.platformer;

import com.badlogic.gdx.utils.Align;
import java.util.List;
import static de.tum.cit.fop.platformer.Control.*;
import static de.tum.cit.fop.platformer.UiCanvas.*;

/** Keeps objectives, inventory and live bindings independent of world zoom. */
final class Hud {
    private final UiCanvas ui;
    private final GameSettings keys;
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

    /** Draws the upper instrument strip, item status and lower control strip. */
    void draw(GameWorld world) {
        ui.begin();
        float w = ui.width();
        float top = ui.height();
        float x = w / 2 - 480;
        float y = top - 26;
        ui.box(0, top - 52, w, 52, INK, 0.94f);
        ui.icon(Sprite.HEART, x + 17, y - 16, 32);
        ui.center(world.lives() + "/" + GameWorld.MAX_LIVES, x + 50, y, 52, 14, ICE);
        ui.icon(world.exitOpen() ? Sprite.FLAG : Sprite.LOCK, x + 119, y - 16, 32);
        ui.center(world.hasKey() ? "Key held" : world.exitOpen() ? "Open" : "Locked", x + 153, y, 98, 13, ICE);
        ui.icon(Sprite.FRAGMENT, x + 266, y - 17, 34);
        ui.center(world.fragments() + "/" + fragments, x + 297, y, 66, 14, ICE);
        ui.center(clock(world.seconds()), x + 371, y, 90, 15, ICE);
        ui.center("Score  " + world.score(), x + 471, y, 160, 14, GOLD);
        int cd = world.player().cooldown();
        String dash = world.owns(Reward.LONG_DASH) ? "Long dash" : "Dash ready";
        ui.center(cd == 0 ? dash : "Dash  " + countdown(cd), x + 648, y + 3, 134, 13, ICE);
        ui.box(x + 650, y - 13, 130, 4, ROW);
        ui.box(x + 650, y - 13, 130 * (1f - (float) cd / Player.DASH_COOLDOWN), 4, MINT);
        if (!world.circuit().powered()) {
            ui.center("Power  " + world.circuit().progress(), x + 800, y, 146, 14, GOLD);
        } else {
            arrow(world, x + 830, y);
            ui.center(world.exitOpen() ? "EXIT" : "KEY", x + 850, y, 86, 14, MINT);
        }
        if (world.speedSteps() > 0) {
            ui.box(14, top - 101, 154, 38, INK, 0.9f);
            ui.icon(Sprite.SPEED, 20, top - 98, 32);
            ui.center("Speed " + countdown(world.speedSteps()), 53, top - 82, 110, 12, ICE);
        }
        if (world.shielded()) {
            float left = world.speedSteps() > 0 ? 178 : 14;
            ui.box(left, top - 101, 140, 38, INK, 0.9f);
            ui.icon(Sprite.SHIELD, left + 6, top - 98, 32);
            ui.center("Shield x1", left + 36, top - 82, 98, 12, ICE);
        }
        if (world.needsKeyHint() && world.circuit().powered()) {
            ui.box(x + 377, top - 130, 206, 56, INK);
            ui.icon(Sprite.KEY, x + 388, top - 118, 32);
            ui.batch.setColor(GOLD);
            KeyPrompt.draw(ui.batch, ui.pixel, (int) x + 434, (int) top - 117);
            ui.batch.setColor(com.badlogic.gdx.graphics.Color.WHITE);
        }
        if (site != null) {
            String hint = site.hint(world.player().x(), world.hasKey(), keys.hint(JUMP), keys.hint(DROP), keys.hint(DASH));
            float left = w - 636;
            ui.box(left, top - 101, 622, 38, INK, 0.94f);
            ui.label(site.label(), left + 12, top - 82, 137, 11, MINT, Align.left);
            ui.label(hint, left + 152, top - 82, 459, 11, ICE, Align.left);
        }
        if (world.circuit().present()) drawCircuit(world, w, top);
        if (archive) {
            String gate = world.fragments() >= SignalGate.REQUIRED ? "Open" : world.fragments() + "/3";
            String finds = (world.owns(Reward.BADGE) ? "Badge" : "-----")
                    + "   " + (world.owns(Reward.TAPE) ? "Tape" : "----");
            ui.box(14, top - 136, 298, 30, INK, 0.94f);
            ui.center("Archive  " + gate + "    /    " + finds, 18, top - 121, 290, 12, GOLD);
        }
        if (!world.notice().isEmpty()) {
            ui.box(w / 2 - 200, 47, 400, 34, INK, 0.96f);
            ui.center(world.notice(), w / 2 - 194, 64, 388, 13, GOLD);
        }
        ui.box(0, 0, w, 37, INK, 0.92f);
        String hints = keys.hint(LEFT) + "/" + keys.hint(RIGHT) + " move     " + keys.hint(JUMP)
                + (world.owns(Reward.DOUBLE_JUMP) ? " jump x2     " : " jump     ")
                + keys.hint(DROP) + " drop     " + keys.hint(DASH) + " dash     "
                + (hasPanels ? keys.hint(STRIKE) + " break wall     " : "")
                + keys.hint(RETRY) + " retry     " + keys.hint(ZOOM_IN) + "/" + keys.hint(ZOOM_OUT)
                + " zoom     " + keys.hint(PAUSE) + " pause";
        ui.label(hints, 8, 19, w - 16, Math.min(12f, (w - 20) / hints.length()), MUTED, Align.center);
        ui.end();
    }

    /** Gives the ordering clue and identifies the console even when the player covers it. */
    private void drawCircuit(GameWorld world, float w, float top) {
        PowerCircuit circuit = world.circuit();
        PowerSwitch station = circuit.at(world.player());
        String action = "Stand at a switch";
        if (station != null) {
            action = station.id == LevelMap.RESET ? "Reset circuit"
                    : "Switch " + (station.id - LevelMap.SWITCH_ONE + 1);
        }
        String clue = circuit.powered() ? "Power online" : "II before I. Save III for last.";
        ui.box(w / 2 - 313, top - 102, 626, 38, INK, 0.96f);
        ui.center(clue, w / 2 - 308, top - 83, 355, 13, MINT);
        ui.center("[" + keys.hint(USE) + "]  " + action, w / 2 + 47, top - 83, 260, 13, GOLD);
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
