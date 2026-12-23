package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;

/** Advances a single attempt only while this screen owns play input. */
final class GameScreen extends ScreenAdapter {
    private final PlatformerGame game;
    private final InputController input;
    private final WorldRenderer renderer;
    private final Hud hud;
    final GameWorld world;
    final LevelCatalog.Level level;
    final LevelMap map;
    private double alpha;
    private boolean firstFrame;

    /** Allocates only ordinary Java objects and borrows all native resources. */
    GameScreen(PlatformerGame game, LevelMap map, LevelCatalog.Level level) {
        this.game = game;
        this.level = level;
        this.map = map;
        GameEvents events = new GameEvents();
        events.listen(game.audio::playEffect);
        input = new InputController(this, game.settings);
        world = new GameWorld(map, events, game.progress.rewards, game.progress::save);
        renderer = new WorldRenderer(game, game.shared, map, events);
        hud = new Hud(game, map, level.index() < 0 ? null : Campaign.values()[level.index()]);
    }

    /** Avoids counting the frame preceding a resume as game time. */
    @Override
    public void show() {
        firstFrame = true;
        Gdx.input.setInputProcessor(input);
        game.audio.select(AudioManager.Scene.PLAY);
    }

    /** Clears pending presses without touching any simulation timer. */
    @Override
    public void hide() {
        input.clear();
        Gdx.input.setInputProcessor(null);
    }

    /** Handles both explicit pause and desktop focus loss. */
    @Override
    public void pause() {
        if (world.running() && game.getScreen() == this) game.menu.open(MenuScreen.Page.PAUSED);
    }

    /** Resets the current world, including consumables and event-driven effects. */
    void restart() {
        input.clear();
        world.restart();
        alpha = 0;
        if (game.getScreen() != this) game.setScreen(this);
    }

    /** Applies a wheel or keyboard increment. */
    void zoom(float amount) {
        renderer.zoom(amount);
    }

    /** Switches to a result screen as soon as the world stops. */
    @Override
    public void render(float delta) {
        input.poll();
        if (firstFrame) delta = 0;
        firstFrame = false;
        alpha = world.advance(delta, input);
        draw(delta);
        if (!world.running()) {
            MenuScreen.Page result = MenuScreen.Page.LOST;
            if (world.finished()) {
                game.progress.finish(level.index());
                result = level.next() != null || level.index() < 0
                        ? MenuScreen.Page.CLEARED : MenuScreen.Page.VICTORY;
            }
            game.menu.open(result);
            if (world.finished() && level.index() >= 0) game.menu.notice(game.progress.warning());
        }
    }

    /** Draws the last world state behind menus without executing physics. */
    void draw(float delta) {
        renderer.draw(world, alpha, delta);
        if (world.running()) hud.draw(world);
    }

    /** Corrects the projection even when a menu covers this level. */
    @Override
    public void resize(int width, int height) {
        renderer.resize(width, height);
    }
}
