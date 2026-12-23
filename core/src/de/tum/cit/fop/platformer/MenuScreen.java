package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import java.util.ArrayList;
import java.util.List;
import static de.tum.cit.fop.platformer.UiCanvas.*;

/** A reusable front end with one input owner for all non-playing states. */
final class MenuScreen extends ScreenAdapter {
    /** Each page decides which world, if any, is visible behind its controls. */
    enum Page { HOME, INTRO, PAUSED, LEVELS, CUSTOM, SETTINGS, CLEARED, VICTORY, LOST }

    /** Coordinates are relative to the centered 960 by 540 design area. */
    private record Button(String caption, float x, float y, float width, float height, Runnable action) { }

    private final PlatformerGame game;
    private final UiCanvas ui;
    private final MenuInput input = new MenuInput();
    private final List<Button> buttons = new ArrayList<>();
    private final SettingsPanel settings;
    private List<LevelCatalog.Level> maps = List.of();
    private Page page;
    private Page parent;
    private Page introOrigin;
    private float broadcastTime;
    private int first;
    private int selected;
    private String message = "";

    /** Creates no independent audio or graphics resources. */
    MenuScreen(PlatformerGame game) {
        this.game = game;
        ui = game.ui;
        settings = new SettingsPanel(game, this);
    }

    /** Switches pages while preserving the previous menu as the back destination. */
    void open(Page next) {
        if (next == Page.INTRO) introOrigin = page;
        if (next == Page.SETTINGS || next == Page.LEVELS && page != Page.CUSTOM && page != Page.INTRO) {
            parent = page;
        }
        broadcastTime = 0;
        page = next;
        message = "";
        settings.cancel();
        if (page == Page.CUSTOM) {
            first = 0;
            maps = game.levels.custom();
        }
        game.audio.select(paused() ? AudioManager.Scene.PAUSE : AudioManager.Scene.MENU);
        selected = 0;
        rebuild();
        if (game.getScreen() != this) game.setScreen(this);
    }

    /** Keeps pause music and the frozen world through the pause submenus. */
    private boolean paused() {
        return page == Page.PAUSED || parent == Page.PAUSED
                && (page == Page.LEVELS || page == Page.CUSTOM || page == Page.SETTINGS);
    }

    /** Updates clickable labels after an edit or a page change. */
    void rebuild() {
        buttons.clear();
        switch (page) {
            case HOME -> {
                boolean resume = game.session != null && game.session.world.running();
                button("Continue", 84, 302, 307, 43, resume ? this::resumeGame : null);
                button("New game", 84, 252, 307, 43, () -> open(Page.INTRO));
                button("Select level", 84, 202, 307, 43, () -> open(Page.LEVELS));
                button("Settings", 84, 152, 307, 43, () -> open(Page.SETTINGS));
                button("Exit", 84, 102, 307, 43, Gdx.app::exit);
            }
            case PAUSED -> {
                row("Continue", 359, this::resumeGame);
                row("Restart", 310, game.session::restart);
                row("Select level", 261, () -> open(Page.LEVELS));
                row("Settings", 212, () -> open(Page.SETTINGS));
                row("Main menu", 163, () -> open(Page.HOME));
                row("Exit", 114, Gdx.app::exit);
            }
            case LEVELS -> campaignButtons();
            case CUSTOM -> customButtons();
            case SETTINGS -> settings.buttons();
            case INTRO -> {
                button("Begin   /   First light", 100, 158, 350, 42, () -> game.levels.open(LevelCatalog.story(0)));
                button("Back", 100, 105, 350, 42, this::back);
            }
            case VICTORY -> {
                button("Main menu", 100, 158, 350, 42, () -> open(Page.HOME));
                button("Replay finale", 100, 105, 350, 42, game.session::restart);
            }
            case CLEARED, LOST -> {
                LevelCatalog.Level next = game.session.level.next();
                if (page == Page.CLEARED && next != null) {
                    row("Next   /   " + next.name(), 218, () -> game.levels.open(next));
                }
                row("Replay", 169, game.session::restart);
                row("Main menu", 120, () -> open(Page.HOME));
            }
        }
        if (selected >= buttons.size()) selected = 0;
        if (buttons.get(selected).action == null) move(1);
    }

    /** Disables locked sites for both mouse and keyboard navigation. */
    private void campaignButtons() {
        for (Campaign site : Campaign.values()) {
            int index = site.ordinal();
            boolean available = game.progress.available(index);
            String state = !available ? "Locked" : index < game.progress.completed() ? "Online" : "Ready";
            button(site.label() + "     /     " + state, 248, 395 - index * 46, 464, 39,
                    !available ? null : () -> {
                        if (index == 0) open(Page.INTRO);
                        else game.levels.open(LevelCatalog.story(index));
                    });
        }
        button("Custom levels", 248, 153, 298, 44, () -> open(Page.CUSTOM));
        button("Back", 558, 153, 154, 44, this::back);
    }

    /** Builds a bounded list so every file remains accessible on small windows. */
    private void customButtons() {
        for (int i = first; i < Math.min(first + 5, maps.size()); i++) {
            LevelCatalog.Level level = maps.get(i);
            button(level.name(), 248, 395 - (i - first) * 46, 464, 39, () -> game.levels.open(level));
        }
        button("Previous", 248, 160, 146, 36, first == 0 ? null : () -> turn(-1));
        button("Back", 407, 160, 146, 36, this::back);
        button("More", 566, 160, 146, 36, first + 5 >= maps.size() ? null : () -> turn(1));
        for (var tier : BfsLevelGenerator.Difficulty.values()) {
            button("New " + tier.name(), 248 + 159 * tier.ordinal(), 116, 146, 36,
                    () -> game.levels.generateLevel(tier));
        }
        button("Open .properties", 248, 75, 464, 32, game.levels::chooseMap);
    }

    /** Moves by five entries with either the wheel or page controls. */
    private void turn(int direction) {
        int start = first + 5 * direction;
        if (start < 0 || start >= maps.size()) return;
        first = start;
        selected = 0;
        rebuild();
    }

    /** Adds a centered action in a pause or result panel. */
    private void row(String label, int y, Runnable action) {
        button(label, 302, y, 356, 41, action);
    }

    /** Adds a button with a null callback representing a disabled choice. */
    void button(String text, float x, float y, float width, float height, Runnable action) {
        buttons.add(new Button(text, x, y, width, height, action));
    }

    /** Returns to the frozen world without creating a new session. */
    private void resumeGame() {
        game.setScreen(game.session);
    }

    /** Cancels key capture, returns to the previous menu or resumes play. */
    void back() {
        if (settings.cancel()) {
            message = "";
            rebuild();
            return;
        }
        switch (page) {
            case PAUSED -> resumeGame();
            case LEVELS, SETTINGS -> open(parent);
            case CUSTOM -> open(Page.LEVELS);
            case INTRO -> open(introOrigin);
            case CLEARED, LOST, VICTORY -> open(Page.HOME);
            case HOME -> { }
        }
    }

    /** Shows a non-blocking file or controls warning. */
    void notice(String text) {
        message = text;
    }

    /** Claims input when returning from gameplay. */
    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
    }

    /** Disconnects callbacks before handing input to a level. */
    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }

    /** Keeps the layout centered when the backend resizes the window. */
    @Override
    public void resize(int width, int height) {
        ui.resize(width, height);
    }

    /** Draws a title scene or the last game frame, then the active page. */
    @Override
    public void render(float delta) {
        broadcastTime += delta;
        boolean restored = page == Page.VICTORY
                || page != Page.INTRO && game.progress.completed() == Campaign.values().length;
        if (paused() || page == Page.CLEARED || page == Page.LOST) {
            game.session.draw(game.session.world.finished() ? delta : 0);
        } else {
            Skyline.title(ui, restored, broadcastTime);
        }
        float left = ui.width() / 2 - 480;
        float bottom = ui.height() / 2 - 270;
        ui.begin();
        if (page == Page.HOME) {
            Skyline.hero(ui, left + 480, bottom);
            ui.box(0, 0, left + 455, ui.height(), INK, 0.66f);
            ui.label(restored ? "B R O A D C A S T    /    O N   A I R" : "B R O A D C A S T    /    O F F L I N E",
                    left + 87, bottom + 470, 370, 11, MINT, Align.left);
            ui.label("LAST", left + 81, bottom + 426, 345, 47, ICE, Align.left);
            ui.label("SIGNAL", left + 81, bottom + 367, 345, 47, GOLD, Align.left);
            ui.label("Arrows to navigate    /    Enter to select", left + 84, bottom + 50, 355, 10, MUTED, Align.left);
        } else if (page == Page.INTRO || page == Page.VICTORY) {
            drawBroadcast(left, bottom);
        } else {
            ui.box(0, 0, ui.width(), ui.height(), INK, 0.56f);
            drawPage(left, bottom);
        }
        for (int i = 0; i < buttons.size(); i++) drawButton(buttons.get(i), i == selected, left, bottom);
        if (!message.isEmpty()) {
            ui.box(left + 64, bottom + 4, 832, 32, INK);
            ui.center(message, left + 70, bottom + 20, 820, 12, GOLD);
        }
        ui.end();
    }

    /** Pairs the first distress call and final transmission with the same rooftop view. */
    private void drawBroadcast(float x, float y) {
        boolean live = page == Page.VICTORY;
        Skyline.hero(ui, x + 480, y);
        ui.box(0, 0, x + 500, ui.height(), INK, 0.86f);
        ui.box(x + 100, y + 459, 40, 4, live ? MINT : RED);
        ui.label(live ? "ON AIR    /    5 OF 5 RELAYS" : "23:07    /    EMERGENCY CHANNEL",
                x + 151, y + 461, 320, 11, MINT, Align.left);
        ui.label(live ? "Tower restored" : "Dead air", x + 98, y + 410, 390, 32, GOLD, Align.left);
        if (live) {
            radioLine(Campaign.BEACON.firstLine, x, y + 343);
            radioLine(Campaign.BEACON.reply, x, y + 307);
            GameWorld world = game.session.world;
            radioLine("Finale   /   " + Hud.clock(world.seconds()) + "       Score   " + world.score(), x, y + 249);
            radioLine("Keys   " + world.keysCollected() + "       Fragments   " + world.fragments()
                    + " / " + game.session.map.count(LevelMap.FRAGMENT), x, y + 221);
        } else {
            radioLine("A blackout silenced the city tower.", x, y + 350);
            radioLine("Five shelters need evacuation directions.", x, y + 322);
            radioLine("Jo   /   Kit, are you still on the roof?", x, y + 274);
            radioLine("Kit   /   I'm here. I'll restart all five relays.", x, y + 247);
            ui.label("Find each relay key, then reach the flag.", x + 100, y + 206, 390, 11, MINT, Align.left);
        }
    }

    /** Aligns dispatch dialogue and results to the same radio column. */
    private void radioLine(String text, float x, float y) {
        ui.label(text, x + 100, y, 390, 12, ICE, Align.left);
    }

    /** Draws the page title and supporting information behind the controls. */
    private void drawPage(float x, float y) {
        if (page == Page.SETTINGS) {
            settings.draw(x, y);
            return;
        }
        boolean list = page == Page.LEVELS || page == Page.CUSTOM;
        float edge = list ? 214 : page == Page.CLEARED ? 175 : 252;
        ui.box(x + edge, y + 52, 960 - edge * 2, 438, PANEL, 0.98f);
        ui.box(x + edge, y + 487, 960 - edge * 2, 3, page == Page.LOST ? RED : MINT);
        if (list) {
            if (page == Page.LEVELS) {
                ui.center("Select level", x, y + 448, 960, 27, ICE);
                ui.center(game.progress.completed() + " / 5 relays online", x, y + 88, 960, 12, MINT);
            } else {
                ui.center("Custom levels", x, y + 453, 960, 23, ICE);
                ui.center("Page " + (first / 5 + 1) + " / " + Math.max(1, (maps.size() + 4) / 5),
                        x, y + 427, 960, 10, MUTED);
                if (maps.isEmpty()) ui.center("Open a map or generate one below.", x, y + 300, 960, 13, ICE);
            }
            return;
        }
        GameScreen run = game.session;
        GameWorld world = run.world;
        String title = switch (page) {
            case PAUSED -> "Paused";
            case LOST -> "Game over";
            default -> "Level complete";
        };
        ui.center(title, x, y + 439, 960, 31, page == Page.LOST ? RED : ICE);
        ui.center(run.level.name(), x + 275, y + 396, 410, 13, MINT);
        if (page != Page.PAUSED) {
            ui.center("Time  " + Hud.clock(world.seconds()) + "       Score  " + world.score(), x, y + 354, 960, 17, ICE);
            ui.center("Keys  " + world.keysCollected() + "/" + run.map.count(LevelMap.KEY)
                    + "       Fragments  " + world.fragments() + "/" + run.map.count(LevelMap.FRAGMENT),
                    x, y + 321, 960, 14, GOLD);
            if (page == Page.CLEARED && run.level.index() >= 0) {
                Campaign site = Campaign.values()[run.level.index()];
                ui.center(site.firstLine, x + 190, y + 282, 580, 12, ICE);
                ui.center(site.reply, x + 190, y + 258, 580, 12, MINT);
            }
        }
        ui.center(game.settings.hint(Control.RETRY) + "  Restart       Esc  "
                + (page == Page.PAUSED ? "Continue" : "Main menu"), x, y + 76, 960, 11, MUTED);
    }

    /** Uses one highlight for keyboard focus and pointer hover. */
    private void drawButton(Button b, boolean active, float left, float bottom) {
        float x = left + b.x;
        float y = bottom + b.y;
        ui.box(x, y - b.height / 2, b.width, b.height, active ? MINT : ROW, b.action == null ? 0.55f : 1);
        boolean home = page == Page.HOME;
        float size = b.height < 32 ? 10.5f : b.height < 40 ? 12 : 14;
        ui.label(b.caption, x + (home ? 24 : 5), y, b.width - (home ? 64 : 10), size,
                b.action == null ? MUTED : active ? INK : ICE, home ? Align.left : Align.center);
        if (home && active) ui.center(">", x + b.width - 43, y, 32, 16, INK);
    }

    /** Skips disabled controls and wraps at the ends. */
    private void move(int step) {
        do {
            selected = Math.floorMod(selected + step, buttons.size());
        } while (buttons.get(selected).action == null);
    }

    /** Finds the first enabled button under the pointer. */
    private boolean hover(int x, int y) {
        Vector2 p = ui.pointer(x, y).sub(ui.width() / 2 - 480, ui.height() / 2 - 270);
        for (int i = 0; i < buttons.size(); i++) {
            Button b = buttons.get(i);
            if (b.action != null && p.x >= b.x && p.x < b.x + b.width && Math.abs(p.y - b.y) <= b.height / 2) {
                selected = i;
                return true;
            }
        }
        return false;
    }

    /** Handles menu gestures separately from the player's input queue. */
    private final class MenuInput extends InputAdapter {
        /** Routes capture before all shortcuts so menu keys can also be rebound. */
        @Override
        public boolean keyDown(int key) {
            if (settings.capture(key)) return true;
            boolean result = page == Page.CLEARED || page == Page.VICTORY || page == Page.LOST;
            Control action = game.settings.action(key);
            if (key == Keys.ESCAPE || page == Page.PAUSED && action == Control.PAUSE) back();
            else if ((result || page == Page.PAUSED) && action == Control.RETRY) game.session.restart();
            else if (key == Keys.UP || key == Keys.LEFT) move(-1);
            else if (key == Keys.DOWN || key == Keys.RIGHT || key == Keys.TAB) move(1);
            else if (key == Keys.ENTER || key == Keys.SPACE) buttons.get(selected).action.run();
            else return false;
            return true;
        }

        /** Synchronizes pointer and keyboard focus. */
        @Override
        public boolean mouseMoved(int x, int y) {
            return hover(x, y);
        }

        /** Activates a clicked control or cancels an outstanding capture. */
        @Override
        public boolean touchDown(int x, int y, int pointer, int button) {
            if (button != Input.Buttons.LEFT) return false;
            if (settings.cancel()) {
                message = "";
                rebuild();
            }
            if (!hover(x, y)) return false;
            buttons.get(selected).action.run();
            return true;
        }

        /** Pages through saved maps without moving the suspended camera. */
        @Override
        public boolean scrolled(float horizontal, float vertical) {
            if (page != Page.CUSTOM) return false;
            turn((int) Math.signum(vertical));
            return true;
        }
    }
}
