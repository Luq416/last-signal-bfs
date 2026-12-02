package de.tum.cit.fop.platformer.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import de.tum.cit.fop.platformer.gameplay.LevelSession;
import de.tum.cit.fop.platformer.gameplay.PatrolEnemy;
import de.tum.cit.fop.platformer.gameplay.PlatformMotion;
import de.tum.cit.fop.platformer.level.LevelMap;
import de.tum.cit.fop.platformer.object.Enemy;
import de.tum.cit.fop.platformer.object.GameObject;
import java.util.Map;

/** Turns the level and current gameplay state into sprites and HUD text. */
public final class LevelRenderer implements Disposable {
    private static final int TILE_PIXELS = 18;
    private static final int PLATFORM_STRIP_PIXELS = 5;

    private final SpriteBatch batch;
    private final BitmapFont font;
    private final BitmapFont titleFont;
    private final Texture white;
    private final GlyphLayout message = new GlyphLayout();
    private final String name;
    private final FitViewport worldView = new FitViewport(16, 9);
    private final FitViewport hudView = new FitViewport(640, 360);
    private final Texture terrain = new Texture(VisualAssets.find("platformer/tilemap_packed.png"));
    private final Texture characters = new Texture(VisualAssets.find("platformer/tilemap-characters_packed.png"));
    private final TextureRegion courier = region(characters, 24, 0, 0);
    private final Map<Integer, TextureRegion> sprites = Map.of(
            GameObject.WALL, region(terrain, TILE_PIXELS, 0, 6),
            GameObject.BORDER, region(terrain, TILE_PIXELS, 9, 6),
            GameObject.ENTRY, region(terrain, TILE_PIXELS, 16, 3),
            GameObject.EXIT, region(terrain, TILE_PIXELS, 11, 5),
            GameObject.TRAP, region(terrain, TILE_PIXELS, 8, 3),
            GameObject.ENEMY, region(characters, 24, 2, 1),
            GameObject.KEY, region(terrain, TILE_PIXELS, 7, 1),
            // The catwalk artwork occupies the bottom five pixels of column 10, row 5.
            GameObject.PLATFORM, new TextureRegion(terrain, 10 * TILE_PIXELS,
                    6 * TILE_PIXELS - PLATFORM_STRIP_PIXELS, TILE_PIXELS, PLATFORM_STRIP_PIXELS));

    /** Loads the sprites for one game screen using its shared batch and font. */
    public LevelRenderer(SpriteBatch batch, Skin skin, String name) {
        this.batch = batch;
        font = skin.getFont("font");
        titleFont = skin.getFont("title-font");
        white = skin.get("white", Texture.class);
        this.name = name;
    }

    /** Draws the world and then the HUD in their respective coordinate systems. */
    public void draw(LevelSession session, long seconds, String headline, String status) {
        drawWorld(session);
        drawHud(session, seconds, headline, status);
    }

    /** Draws visible tiles and actors with a camera that follows the player. */
    private void drawWorld(LevelSession session) {
        LevelMap level = session.level();
        float cameraX = follow(session.playerX() + 0.35, worldView.getWorldWidth(), level.width());
        float cameraY = follow(session.playerY() + 0.45, worldView.getWorldHeight(), level.height() + 3);
        worldView.getCamera().position.set(cameraX, cameraY, 0);
        worldView.apply();
        ScreenUtils.clear(0.10f, 0.16f, 0.25f, 1);
        batch.setProjectionMatrix(worldView.getCamera().combined);
        batch.begin();
        float left = cameraX - worldView.getWorldWidth() / 2 - 1;
        float right = cameraX + worldView.getWorldWidth() / 2;
        for (GameObject object : level.objects()) {
            if (object.x() < left || object.x() > right || object instanceof Enemy || session.isCollected(object)) {
                continue;
            }
            TextureRegion sprite = sprites.get(object.tileId());
            if (sprite != null) {
                // Align the top of the art with y + 1, where actors land.
                float height = sprite.getRegionHeight() / (float) TILE_PIXELS;
                batch.draw(sprite, object.x(), object.y() + 1 - height, 1, height);
            }
        }
        for (PatrolEnemy enemy : session.enemies()) drawActor(sprites.get(GameObject.ENEMY), enemy.x(), enemy.y());
        drawActor(courier, session.playerX(), session.playerY());
        batch.end();
    }

    /** Draws lives, relay status, and controls using screen coordinates. */
    private void drawHud(LevelSession session, long seconds, String headline, String status) {
        hudView.apply();
        batch.setProjectionMatrix(hudView.getCamera().combined);
        batch.begin();
        font.draw(batch, name + "    Lives " + session.lives() + "    Key " + (session.hasKey() ? "yes" : "-")
                + "    " + seconds + "s", 12, 349);
        if (headline == null) {
            message.setText(font, status, font.getColor(), hudView.getWorldWidth() - 24, Align.left, true);
            font.draw(batch, message, 12, 322);
        } else drawOutcome(headline, status);
        batch.end();
    }

    /** Centers the pause or result message over the frozen level. */
    private void drawOutcome(String headline, String status) {
        batch.setColor(0.05f, 0.07f, 0.13f, 0.88f);
        batch.draw(white, 0, 0, hudView.getWorldWidth(), hudView.getWorldHeight());
        batch.setColor(Color.WHITE);
        message.setText(titleFont, headline, titleFont.getColor(), 560, Align.center, true);
        titleFont.draw(batch, message, 40, 220);
        message.setText(font, status, font.getColor(), 560, Align.center, true);
        font.draw(batch, message, 40, 150);
    }

    /** Extracts one square sprite from a tile sheet. */
    private static TextureRegion region(Texture texture, int size, int column, int row) {
        return new TextureRegion(texture, column * size, row * size, size, size);
    }

    /** Positions the camera without scrolling past the map boundary. */
    private static float follow(double position, float viewport, int extent) {
        float half = viewport / 2;
        return (float) Math.max(half, Math.min(Math.max(half, extent - half), position));
    }

    /** Draws an actor with dimensions matching its collision body. */
    private void drawActor(TextureRegion sprite, double x, double y) {
        batch.draw(sprite, (float) x, (float) y, (float) PlatformMotion.WIDTH, (float) PlatformMotion.HEIGHT);
    }

    /** Fits both viewports to the current window size. */
    public void resize(int width, int height) {
        worldView.update(width, height);
        hudView.update(width, height, true);
    }

    /** Disposes the tile sheets owned by this renderer. */
    @Override
    public void dispose() {
        terrain.dispose();
        characters.dispose();
    }
}
