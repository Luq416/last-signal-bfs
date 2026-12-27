package de.tum.cit.fop.platformer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Draws scenery, enemies and the player in that order using the shared batch. */
final class WorldRenderer implements GameObject.Painter {
    private static final float ACTOR_SIZE = 0.9f;
    private static final float TECHNICIAN_SCALE = (float) PlatformMotion.HEIGHT / 270;
    private static final int BOOT_PADDING = 4;
    private final PlatformerGame game;
    private final SpriteBatch batch;
    private final GameAssets assets;
    private final CameraController camera;
    private final UiCanvas ui;
    private final LevelMap level;
    private final Texture pixel;
    private final PlayerEffects effects;
    private final DeviceRenderer devices;

    /** Borrows screen textures and application rendering resources. */
    WorldRenderer(PlatformerGame game, LevelMap level, GameEvents events, GameWorld world) {
        this.game = game;
        batch = game.getSpriteBatch();
        assets = game.shared;
        this.level = level;
        camera = new CameraController(level);
        ui = game.ui;
        pixel = game.getSkin().get("white", Texture.class);
        effects = new PlayerEffects(batch, pixel, events, world, game.settings);
        devices = new DeviceRenderer(batch, pixel);
    }

    /** Applies player-requested changes to the world scale. */
    void zoom(float amount) {
        camera.zoom(amount);
    }

    /** Updates the world viewport. */
    void resize(int width, int height) {
        camera.resize(width, height);
    }

    /** Draws the interpolated world without advancing the simulation. */
    void draw(GameWorld world, double alpha, float delta) {
        float center = camera.track(world.player(), alpha, effects.shake(143), effects.shake(101));
        Skyline.play(ui, center);
        camera.apply(batch);
        batch.begin();
        effects.backdrop(this, world, alpha, delta);
        for (TileObject tile : world.tiles()) {
            if (!camera.visible(tile.spawn.x())) continue;
            tile.draw(this, alpha);
            if (tile instanceof Exit && !world.exitOpen()) tile(Sprite.LOCK, tile.spawn.x(), tile.spawn.y());
            if (tile instanceof Wire wire) drawWire(wire);
        }
        for (MovingPlatform deck : world.decks()) deck.draw(this, alpha);
        world.drawCovers(this);
        for (Enemy enemy : world.enemies()) {
            enemy.draw(this, alpha);
            if (enemy instanceof AttackEnemy sentry && sentry.alerted()) {
                drawAlert((float) (enemy.renderX(alpha) + enemy.width / 2), (float) enemy.renderY(alpha) + 1);
            }
        }
        effects.draw(this, world, alpha, delta);
        batch.end();
    }

    /** Renders the field equipment using the shared white texture. */
    @Override
    public void device(int id, double x, double y, float state) {
        devices.draw(id, (float) x, (float) y, state);
    }

    /** Marks a detected player even if the sentry cannot cross the gap. */
    private void drawAlert(float x, float y) {
        batch.setColor(1, 0.78f, 0.19f, 1);
        batch.draw(pixel, x - 0.07f, y + 0.2f, 0.14f, 0.33f);
        batch.draw(pixel, x - 0.07f, y, 0.14f, 0.13f);
        batch.setColor(Color.WHITE);
    }

    /** Marks each phase with a flat line, exclamation mark or zigzag, even in reduced mode. */
    private void drawWire(Wire wire) {
        int x = wire.spawn.x();
        int y = wire.spawn.y();
        float remaining = wire.remaining();
        boolean steady = game.settings.profile().reduceFlashes;
        batch.setColor(0.04f, 0.09f, 0.17f, 0.92f);
        batch.draw(pixel, x, y + 0.01f, 1, 0.44f);
        switch (wire.phase()) {
            case SAFE -> {
                batch.setColor(0.28f, 1, 0.66f, 1);
                batch.draw(pixel, x + 0.12f, y + 0.23f, 0.76f, 0.07f);
            }
            case WARNING -> {
                batch.setColor(1, 0.74f, 0.14f, 1);
                drawAlert(x + 0.5f, y + 0.18f);
                batch.setColor(1, 0.74f, 0.14f, 1);
                if (!steady) {
                    for (int i = 0; i < 2; i++) {
                        float rise = (1 - remaining + i * 0.13f) * 2 % 1;
                        batch.draw(pixel, x + 0.18f + i * 0.56f, y + 0.3f + rise * 0.32f, 0.07f, 0.12f);
                    }
                }
            }
            case LIVE -> {
                batch.setColor(1, 0.20f, 0.12f, 0.45f);
                batch.draw(pixel, x, y, 1, (float) wire.height);
                batch.setColor(1, 0.95f, 0.63f, 1);
                for (int i = 0; i < 20; i++) {
                    int wave = (i + (steady ? 0 : (int) (remaining * 24))) % 8;
                    float rise = Math.abs(wave - 4) * 0.07f;
                    batch.draw(pixel, x + i * 0.05f, y + 0.08f + rise, 0.06f, 0.11f);
                }
                batch.setColor(1, 0.27f, 0.2f, 1);
            }
        }
        batch.draw(pixel, x, y + 0.02f, remaining, 0.06f);
        batch.draw(pixel, x, y + 0.12f, 0.12f, 0.22f);
        batch.draw(pixel, x + 0.88f, y + 0.12f, 0.12f, 0.22f);
        batch.setColor(Color.WHITE);
    }

    /** Aligns the cable with its low hitbox and adds a cyan rim to shield pickups. */
    @Override
    public void tile(Sprite sprite, int x, int y) {
        float bottom = sprite == Sprite.CABLE ? y - 0.27f : y;
        var frame = sprite == Sprite.WALL ? assets.wall(WallTiles.at(level, x, y)) : assets.frame(sprite, false);
        if (sprite == Sprite.CRATE) batch.setColor(0.55f, 0.87f, 1, 1);
        if (sprite == Sprite.SPIKES) {
            batch.setColor(1, 0.17f, 0.13f, 0.42f);
            batch.draw(pixel, x, y, 1, 0.44f);
            batch.setColor(1, 0.64f, 0.56f, 1);
        }
        if (sprite == Sprite.KEY || sprite == Sprite.FRAGMENT || sprite == Sprite.HEART
                || sprite == Sprite.SHIELD || sprite == Sprite.SPEED) {
            batch.setColor(0.04f, 0.07f, 0.18f, 0.48f);
            batch.draw(pixel, x + 0.12f, y + 0.07f, 0.76f, 0.86f);
            batch.draw(pixel, x + 0.04f, y + 0.17f, 0.92f, 0.66f);
            batch.setColor(Color.WHITE);
        }
        batch.draw(frame, x, bottom, 1, 1);
        if (sprite == Sprite.CRATE || sprite == Sprite.SPIKES) {
            if (sprite == Sprite.CRATE) {
                batch.setColor(0.38f, 0.96f, 0.9f, 1);
                batch.draw(pixel, x + 0.43f, y + 0.45f, 0.14f, 0.1f);
            } else {
                batch.setColor(1, 0.25f, 0.22f, 1);
                batch.draw(pixel, x, y, 1, 0.06f);
            }
            batch.setColor(Color.WHITE);
        }
        if (sprite == Sprite.SHIELD) {
            batch.setColor(0.32f, 0.92f, 1, 1);
            batch.draw(pixel, x + 0.1f, y + 0.86f, 0.8f, 0.05f);
            for (int side = -1; side <= 1; side += 2) {
                batch.draw(pixel, x + 0.47f + side * 0.37f, y + 0.44f, 0.06f, 0.43f);
                for (int i = 0; i < 6; i++) {
                    batch.draw(pixel, x + 0.47f + side * i * 0.064f, y + 0.09f + i * 0.06f, 0.07f, 0.08f);
                }
            }
            batch.setColor(Color.WHITE);
        }
    }

    /** Keeps the original square enemy sprite centered on its feet. */
    @Override
    public void actor(Sprite sprite, boolean right, double centerX, double feetY) {
        float left = (float) (centerX - ACTOR_SIZE / 2);
        batch.draw(assets.frame(sprite, right), left, (float) feetY, ACTOR_SIZE, ACTOR_SIZE);
    }

    /** Mirrors the right-facing atlas around the feet without mutating its shared regions. */
    @Override
    public void technician(PlayerAnimator.Pose pose, int index, boolean right, double centerX, double feetY) {
        var frame = assets.technicianFrame(pose, index);
        float width = frame.getRegionWidth() * TECHNICIAN_SCALE * (right ? 1 : -1);
        float bottom = (float) feetY - BOOT_PADDING * TECHNICIAN_SCALE;
        Outfit tint = game.progress.data.equipped;
        float color = batch.getPackedColor();
        var base = batch.getColor();
        batch.setColor(tint.red * base.r, tint.green * base.g, tint.blue * base.b, base.a);
        batch.draw(frame, (float) centerX - width / 2, bottom, width, frame.getRegionHeight() * TECHNICIAN_SCALE);
        batch.setPackedColor(color);
    }
}
