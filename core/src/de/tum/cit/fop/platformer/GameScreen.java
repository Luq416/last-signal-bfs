package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Plays any loaded coordinate map using the template's Kenney tiles. */
public final class GameScreen extends ScreenAdapter {
    private final PlatformerGame game;
    private final LevelMap level;
    private final String name;
    private final FitViewport worldView = new FitViewport(16, 9);
    private final FitViewport hudView = new FitViewport(640, 360);
    private final Texture terrain = new Texture(PlatformerGame.resolveAsset("platformer/tilemap_packed.png"));
    private final Texture characters =
            new Texture(PlatformerGame.resolveAsset("platformer/tilemap-characters_packed.png"));
    private final TextureRegion courier = region(characters, 24, 0, 0);
    private final Map<Integer, TextureRegion> sprites = Map.of(
            LevelMap.WALL, region(terrain, 18, 0, 6),
            LevelMap.BORDER, region(terrain, 18, 9, 6),
            LevelMap.ENTRY, region(terrain, 18, 16, 3),
            LevelMap.EXIT, region(terrain, 18, 11, 5),
            LevelMap.TRAP, region(terrain, 18, 8, 3),
            LevelMap.ENEMY, region(characters, 24, 2, 1),
            LevelMap.KEY, region(terrain, 18, 7, 1),
            LevelMap.PLATFORM, region(terrain, 18, 10, 5));
    private final List<LevelMap.Tile> interactiveTiles;
    private final Set<LevelMap.Cell> collected = new HashSet<>();
    private final List<Patrol> enemies = new ArrayList<>();
    private PlatformMotion player;
    private double elapsed;
    private boolean jumpPending;
    private boolean dropPending;
    private boolean hasKey;
    private boolean finished;
    private int lives;

    GameScreen(PlatformerGame game, LevelMap level, String name) {
        this.game = game;
        this.level = level;
        this.name = name;
        interactiveTiles = level.tiles().stream()
                .filter(tile -> tile.id() == LevelMap.KEY || tile.id() == LevelMap.EXIT || tile.id() == LevelMap.TRAP)
                .toList();
        restart();
    }

    private static TextureRegion region(Texture texture, int size, int column, int row) {
        return new TextureRegion(texture, column * size, row * size, size, size);
    }

    private void restart() {
        lives = 3;
        hasKey = false;
        finished = false;
        elapsed = 0;
        jumpPending = false;
        dropPending = false;
        collected.clear();
        enemies.clear();
        for (LevelMap.Tile tile : level.tiles()) {
            if (tile.id() == LevelMap.ENEMY) enemies.add(new Patrol(tile.cell()));
        }
        placeAtEntrance();
    }

    private void placeAtEntrance() {
        LevelMap.Cell entry = level.first(LevelMap.ENTRY);
        boolean onFloor = level.isSolid(entry.x(), entry.y() - 1)
                || level.idAt(entry.x(), entry.y() - 1) == LevelMap.PLATFORM;
        player = new PlatformMotion(entry.x() + 0.15, entry.y(), onFloor);
    }

    private void simulate(int direction) {
        player.step(level, direction, jumpPending, dropPending);
        jumpPending = false;
        dropPending = false;
        if (player.y < -2) {
            loseLife();
            return;
        }
        for (LevelMap.Tile tile : interactiveTiles) {
            if (!player.touches(tile.cell())) continue;
            switch (tile.id()) {
                case LevelMap.KEY -> {
                    if (collected.add(tile.cell())) hasKey = true;
                }
                case LevelMap.EXIT -> finished = hasKey;
                case LevelMap.TRAP -> {
                    loseLife();
                    return;
                }
                default -> { }
            }
        }
        for (Patrol enemy : enemies) {
            enemy.step();
            if (Math.abs(player.x - enemy.body.x) < PlatformMotion.WIDTH
                    && Math.abs(player.y - enemy.body.y) < PlatformMotion.HEIGHT) {
                loseLife();
                return;
            }
        }
    }

    private void loseLife() {
        lives--;
        if (lives > 0) placeAtEntrance();
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            game.setScreen(new MenuScreen(game));
            dispose();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Keys.R)) restart();

        int direction = 0;
        if (Gdx.input.isKeyPressed(Keys.LEFT) || Gdx.input.isKeyPressed(Keys.A)) direction--;
        if (Gdx.input.isKeyPressed(Keys.RIGHT) || Gdx.input.isKeyPressed(Keys.D)) direction++;
        jumpPending |= Gdx.input.isKeyJustPressed(Keys.UP) || Gdx.input.isKeyJustPressed(Keys.W)
                || Gdx.input.isKeyJustPressed(Keys.SPACE);
        dropPending |= Gdx.input.isKeyJustPressed(Keys.DOWN);
        elapsed += Math.min(delta, 0.1);
        while (elapsed >= PlatformMotion.STEP && lives > 0 && !finished) {
            simulate(direction);
            elapsed -= PlatformMotion.STEP;
        }
        drawLevel();
    }

    private void drawLevel() {
        float cameraX = follow(player.x + 0.35, worldView.getWorldWidth(), level.width());
        float cameraY = follow(player.y + 0.45, worldView.getWorldHeight(), level.height() + 3);
        worldView.getCamera().position.set(cameraX, cameraY, 0);
        worldView.apply();
        ScreenUtils.clear(0.10f, 0.16f, 0.25f, 1);
        SpriteBatch batch = game.getSpriteBatch();
        batch.setProjectionMatrix(worldView.getCamera().combined);
        batch.begin();
        float left = cameraX - worldView.getWorldWidth() / 2 - 1;
        float right = cameraX + worldView.getWorldWidth() / 2;
        for (LevelMap.Tile tile : level.tiles()) {
            LevelMap.Cell cell = tile.cell();
            if (cell.x() < left || cell.x() > right || tile.id() == LevelMap.ENEMY || collected.contains(cell)) continue;
            TextureRegion sprite = sprites.get(tile.id());
            if (sprite != null) batch.draw(sprite, cell.x(), cell.y(), 1, 1);
        }
        for (Patrol enemy : enemies) drawActor(batch, sprites.get(LevelMap.ENEMY), enemy.body);
        drawActor(batch, courier, player);
        batch.end();

        hudView.apply();
        batch.setProjectionMatrix(hudView.getCamera().combined);
        batch.begin();
        var font = game.getSkin().getFont("font");
        font.draw(batch, "Lives " + lives + "    Relay " + (hasKey ? "online" : "off") + "    " + name, 12, 349);
        String instruction = lives == 0 ? "Signal lost   |   R: retry" :
                finished ? "Signal restored!   |   R: replay" :
                hasKey ? "Head to the exit   |   R: retry" : "Pick up the relay key   |   Space: jump";
        font.draw(batch, instruction + "   |   Esc: menu", 12, 322);
        batch.end();
    }

    private static float follow(double position, float viewport, int extent) {
        float half = viewport / 2;
        return (float) Math.max(half, Math.min(Math.max(half, extent - half), position));
    }

    private static void drawActor(SpriteBatch batch, TextureRegion sprite, PlatformMotion body) {
        batch.draw(sprite, (float) body.x, (float) body.y, (float) PlatformMotion.WIDTH, (float) PlatformMotion.HEIGHT);
    }

    @Override
    public void resize(int width, int height) {
        worldView.update(width, height);
        hudView.update(width, height, true);
    }

    @Override
    public void dispose() {
        terrain.dispose();
        characters.dispose();
    }

    private final class Patrol {
        private final PlatformMotion body;
        private int direction = 1;
        private boolean walkingTick;

        private Patrol(LevelMap.Cell cell) {
            body = new PlatformMotion(cell.x() + 0.15, cell.y(), false);
        }

        private void step() {
            if (body.grounded && blockedAhead(direction)) direction = -direction;
            walkingTick = !walkingTick;
            body.step(level, walkingTick && !blockedAhead(direction) ? direction : 0, false, false);
        }

        private boolean blockedAhead(int heading) {
            double leadingEdge = heading > 0 ? body.x + PlatformMotion.WIDTH + 0.12 : body.x - 0.12;
            int column = (int) Math.floor(leadingEdge);
            int row = (int) Math.floor(body.y);
            return level.isSolid(column, row) || (!level.isSolid(column, row - 1)
                    && level.idAt(column, row - 1) != LevelMap.PLATFORM);
        }
    }
}
