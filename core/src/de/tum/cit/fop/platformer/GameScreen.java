package de.tum.cit.fop.platformer;

import com.badlogic.gdx.ScreenAdapter;

/** Coordinates input, fixed-step simulation, drawing and screen transitions. */
public final class GameScreen extends ScreenAdapter {
    private final PlatformerGame game;
    private final GameAssets assets = new GameAssets();
    private final AudioManager audio;
    private final InputController input = new InputController();
    private final GameWorld world;
    private final WorldRenderer renderer;
    private final Hud hud;

    /** Creates a level session with its own event listeners and resources. */
    GameScreen(PlatformerGame game, LevelMap level, String name) {
        this.game = game;
        GameEvents events = new GameEvents();
        audio = new AudioManager(assets, events);
        assets.loadSprites();
        world = new GameWorld(level, events);
        renderer = new WorldRenderer(game, assets, level, events);
        hud = new Hud(game, assets, name);
    }

    /** Starts gameplay music. */
    @Override
    public void show() {
        audio.play();
    }

    /** Stops gameplay music before the menu is shown. */
    @Override
    public void hide() {
        audio.stop();
    }

    /** Samples input once per frame and renders between completed physics steps. */
    @Override
    public void render(float delta) {
        if (input.menuRequested()) {
            game.setScreen(new MenuScreen(game));
            dispose();
            return;
        }
        if (input.restartRequested()) world.restart();
        input.poll();
        double alpha = world.advance(delta, input);
        renderer.draw(world, alpha, delta);
        hud.draw(world);
    }

    /** Updates both independent viewports. */
    @Override
    public void resize(int width, int height) {
        renderer.resize(width, height);
        hud.resize(width, height);
    }

    /** Disposes only resources owned by this level. */
    @Override
    public void dispose() {
        assets.dispose();
    }
}
