package de.tum.cit.fop.platformer.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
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
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final String name;
    private final FitViewport worldView = new FitViewport(16, 9);
    private final FitViewport hudView = new FitViewport(640, 360);
    private final Texture terrain = new Texture(VisualAssets.find("platformer/tilemap_packed.png"));
    private final Texture characters = new Texture(VisualAssets.find("platformer/tilemap-characters_packed.png"));
    private final TextureRegion courier = region(characters, 24, 0, 0);
    private final Map<Integer, TextureRegion> sprites = Map.of(
            GameObject.WALL, region(terrain, 18, 0, 6),
            GameObject.BORDER, region(terrain, 18, 9, 6),
            GameObject.ENTRY, region(terrain, 18, 16, 3),
            GameObject.EXIT, region(terrain, 18, 11, 5),
            GameObject.TRAP, region(terrain, 18, 8, 3),
            GameObject.ENEMY, region(characters, 24, 2, 1),
            GameObject.KEY, region(terrain, 18, 7, 1),
            GameObject.PLATFORM, region(terrain, 18, 10, 5));

    /** Loads the sprites for one game screen using its shared batch and font. */
    public LevelRenderer(SpriteBatch batch, BitmapFont font, String name) {
        this.batch = batch;
        this.font = font;
        this.name = name;
    }

    /** Draws the world and then the HUD in their respective coordinate systems. */
    public void draw(LevelSession session) {
        drawWorld(session);
        drawHud(session);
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
            if (sprite != null) batch.draw(sprite, object.x(), object.y(), 1, 1);
        }
        for (PatrolEnemy enemy : session.enemies()) drawActor(sprites.get(GameObject.ENEMY), enemy.x(), enemy.y());
        drawActor(courier, session.playerX(), session.playerY());
        batch.end();
    }

    /** Draws lives, relay status, and controls using screen coordinates. */
    private void drawHud(LevelSession session) {
        hudView.apply();
        batch.setProjectionMatrix(hudView.getCamera().combined);
        batch.begin();
        font.draw(batch, "Lives " + session.lives() + "    Relay " + (session.hasKey() ? "online" : "off")
                + "    " + name, 12, 349);
        String instruction = session.lives() == 0 ? "Signal lost   |   R: retry" :
                session.finished() ? "Signal restored!   |   R: replay" :
                session.hasKey() ? "Head to the exit   |   R: retry" : "Pick up the relay key   |   Space: jump";
        font.draw(batch, instruction + "   |   Esc: menu", 12, 322);
        batch.end();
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
