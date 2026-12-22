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
    enum Page { HOME, PAUSED, LEVELS, SETTINGS, CLEARED, VICTORY, LOST }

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
        if (next == Page.SETTINGS || next == Page.LEVELS) parent = page;
        page = next;
        message = "";
        settings.cancel();
        if (page == Page.LEVELS) {
            first = 0;
            maps = game.levels.list();
        }
        selected = 0;
        rebuild();
        if (game.getScreen() != this) game.setScreen(this);
    }

    /** Updates clickable labels after an edit or a page change. */
    void rebuild() {
        buttons.clear();
        switch (page) {
            case HOME -> {
                boolean resume = game.session != null && game.session.world.running();
                button("Continue", 84, 302, 307, 43, resume ? this::resumeGame : null);
                button("New game", 84, 252, 307, 43, () -> game.levels.open(LevelCatalog.story(0)));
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
            case LEVELS -> levelButtons();
            case SETTINGS -> settings.buttons();
            case CLEARED, VICTORY, LOST -> {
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

    /** Builds a bounded list so every file remains accessible on small windows. */
    private void levelButtons() {
        for (int i = first; i < Math.min(first + 5, maps.size()); i++) {
            LevelCatalog.Level level = maps.get(i);
            button(level.name(), 248, 395 - (i - first) * 46, 464, 39, () -> game.levels.open(level));
        }
        button("Previous", 248, 160, 146, 36, first == 0 ? null : () -> turn(-1));
        button("Back", 407, 160, 146, 36, this::back);
        button("More", 566, 160, 146, 36, first + 5 >= maps.size() ? null : () -> turn(1));
        button("Random level", 248, 110, 225, 40, game.levels::generateLevel);
        button("Open .properties", 487, 110, 225, 40, game.levels::chooseMap);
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
            case CLEARED, LOST, VICTORY -> open(Page.HOME);
            case HOME -> { }
        }
    }

    /** Shows a non-blocking file or controls warning. */
    void notice(String text) {
        message = text;
    }

    /** Uses one calm track across all menu pages. */
    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
        game.audio.select(false);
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
        boolean overlay = page != Page.HOME && (page != Page.LEVELS && page != Page.SETTINGS || parent == Page.PAUSED);
        if (overlay) game.session.draw(game.session.world.finished() ? delta : 0);
        else Skyline.draw(ui, 0, true);
        float left = ui.width() / 2 - 480;
        float bottom = ui.height() / 2 - 270;
        ui.begin();
        if (page == Page.HOME) {
            Skyline.hero(ui, left + 480, bottom);
            ui.box(0, 0, left + 455, ui.height(), INK, 0.66f);
            ui.label("B R O A D C A S T    /    0 1", left + 87, bottom + 470, 370, 11, MINT, Align.left);
            ui.label("LAST", left + 81, bottom + 426, 345, 47, ICE, Align.left);
            ui.label("SIGNAL", left + 81, bottom + 367, 345, 47, GOLD, Align.left);
            ui.label("Arrows to navigate    /    Enter to select", left + 84, bottom + 50, 355, 10, MUTED, Align.left);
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

    /** Draws the page title and supporting information behind the controls. */
    private void drawPage(float x, float y) {
        if (page == Page.SETTINGS) {
            settings.draw(x, y);
            return;
        }
        boolean list = page == Page.LEVELS;
        float edge = list ? 214 : 252;
        ui.box(x + edge, y + 52, 960 - edge * 2, 438, PANEL, 0.98f);
        ui.box(x + edge, y + 487, 960 - edge * 2, 3, page == Page.LOST ? RED : MINT);
        if (list) {
            ui.center("Select level", x, y + 448, 960, 27, ICE);
            ui.center("Page " + (first / 5 + 1) + " / " + ((maps.size() + 4) / 5), x, y + 76, 960, 11, MUTED);
            return;
        }
        GameScreen run = game.session;
        GameWorld world = run.world;
        boolean victory = page == Page.VICTORY;
        String title = switch (page) {
            case PAUSED -> "Paused";
            case LOST -> "Game over";
            case VICTORY -> "Victory!";
            default -> "Level complete";
        };
        ui.center(title, x, y + 439, 960, 31, page == Page.LOST ? RED : victory ? GOLD : ICE);
        ui.center(victory ? "City broadcast restored" : run.level.name(), x + 275, y + 396, 410, 13, MINT);
        if (page != Page.PAUSED) {
            ui.center("Time  " + Hud.clock(world.seconds()) + "       Score  " + world.score(), x, y + 342, 960, 17, ICE);
            ui.center("Keys  " + world.keysCollected() + "/" + run.map.count(LevelMap.KEY)
                    + "       Fragments  " + world.fragments() + "/" + run.map.count(LevelMap.FRAGMENT),
                    x, y + 303, 960, 14, GOLD);
            if (victory) {
                ui.batch.draw(ui.assets.technicianFrame(PlayerAnimator.Pose.REPAIR, 0), x + 439, y + 200, 82, 80);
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
            if (page != Page.LEVELS) return false;
            turn((int) Math.signum(vertical));
            return true;
        }
    }
}
