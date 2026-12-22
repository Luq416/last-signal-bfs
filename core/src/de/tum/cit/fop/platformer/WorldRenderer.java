package de.tum.cit.fop.platformer;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;

/** Draws scenery, enemies and the player in that order using the shared batch. */
final class WorldRenderer implements GameObject.Painter {
    private static final float ACTOR_SIZE = 0.9f;
    private final SpriteBatch batch;
    private final GameAssets assets;
    private final CameraController camera;

    /** Borrows screen textures and application rendering resources. */
    WorldRenderer(SpriteBatch batch, GameAssets assets, LevelMap level) {
        this.batch = batch;
        this.assets = assets;
        camera = new CameraController(level);
    }

    /** Updates the world viewport. */
    void resize(int width, int height) {
        camera.resize(width, height);
    }

    /** Draws the interpolated world without advancing the simulation. */
    void draw(GameWorld world, double alpha) {
        camera.apply(batch, world.player(), alpha);
        ScreenUtils.clear(0.10f, 0.16f, 0.25f, 1);
        batch.begin();
        for (TileObject tile : world.tiles()) {
            if (camera.visible(tile.spawn.x())) tile.draw(this, alpha);
        }
        for (Enemy enemy : world.enemies()) enemy.draw(this, alpha);
        if (world.playerVisible()) world.player().draw(this, alpha);
        batch.end();
    }

    /** Draws one full terrain cell. */
    @Override
    public void tile(Sprite sprite, int x, int y) {
        batch.draw(assets.frame(sprite, false), x, y, 1, 1);
    }

    /** Keeps the square sprite centered on the actor's feet. */
    @Override
    public void actor(Sprite sprite, boolean right, double centerX, double feetY) {
        float left = (float) (centerX - ACTOR_SIZE / 2);
        batch.draw(assets.frame(sprite, right), left, (float) feetY, ACTOR_SIZE, ACTOR_SIZE);
    }
}
