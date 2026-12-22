package de.tum.cit.fop.platformer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** Keeps inventory, cooldown and score readable independently of the shaking world camera. */
final class Hud {
    private final FitViewport hudView = new FitViewport(960, 540);
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final Texture pixel;
    private final GameAssets assets;
    private final String name;

    /** Borrows the shared text resources for a named level. */
    Hud(PlatformerGame game, GameAssets assets, String name) {
        batch = game.getSpriteBatch();
        font = game.getSkin().getFont("font");
        pixel = game.getSkin().get("white", Texture.class);
        this.assets = assets;
        this.name = name;
    }

    /** Keeps labels fixed on screen when the window changes size. */
    void resize(int width, int height) {
        hudView.update(width, height, true);
    }

    /** Renders the status and the instruction for the current game state. */
    void draw(GameWorld world) {
        hudView.apply();
        batch.setProjectionMatrix(hudView.getCamera().combined);
        batch.begin();
        panel(0, 488, 960, 52);
        icon(Sprite.HEART, 16, 498);
        font.draw(batch, world.lives() + " / " + GameWorld.MAX_LIVES, 54, 523);
        icon(world.exitOpen() ? Sprite.FLAG : Sprite.LOCK, 137, 498);
        font.draw(batch, world.exitOpen() ? "Open" : "Locked", 176, 523);
        icon(Sprite.FRAGMENT, 280, 498);
        font.draw(batch, "x " + world.fragments(), 313, 523);
        font.draw(batch, "Time " + world.seconds() + "s", 408, 523);
        font.draw(batch, "Score " + world.score(), 577, 523);
        int cooldown = world.player().cooldown();
        font.draw(batch, cooldown == 0 ? "Dash ready" : "Recharging", 767, 527);
        batch.setColor(0.35f, 0.94f, 0.90f, 1);
        batch.draw(pixel, 768, 496, 158 * (1f - (float) cooldown / Player.DASH_COOLDOWN), 4);
        batch.setColor(Color.WHITE);
        if (world.running()) drawControls(world);
        else drawResult(world);
        batch.end();
    }

    /** Shows active powers and gives the locked-door hint priority over other tips. */
    private void drawControls(GameWorld world) {
        font.draw(batch, "Space jump    Shift dash    R retry    Esc menu", 18, 477);
        font.draw(batch, name, 588, 477, 0, name.length(), 352, Align.right, false, "...");
        if (world.speedSteps() > 0) {
            icon(Sprite.SPEED, 15, 411);
            int seconds = (world.speedSteps() + PlatformMotion.HZ - 1) / PlatformMotion.HZ;
            font.draw(batch, "Speed " + seconds + "s", 55, 436);
        }
        if (world.shielded()) {
            icon(Sprite.SHIELD, 184, 411);
            font.draw(batch, "Shield", 222, 436);
        }
        if (world.needsKeyHint()) {
            panel(377, 360, 206, 56);
            icon(Sprite.KEY, 388, 372);
            batch.setColor(1, 0.84f, 0.26f, 1);
            KeyPrompt.draw(batch, pixel, 434, 373);
            batch.setColor(Color.WHITE);
        }
    }

    /** Shows the frozen run score and replay shortcuts. */
    private void drawResult(GameWorld world) {
        panel(240, 304, 480, 98);
        String title = world.finished() ? "Signal restored!" : "Signal lost";
        font.draw(batch, title + "    Score " + world.score(), 240, 380, 480, Align.center, false);
        font.draw(batch, "R replay     Esc menu", 240, 344, 480, Align.center, false);
    }

    /** Draws a dark backing without tinting subsequent text or icons. */
    private void panel(int x, int y, int width, int height) {
        batch.setColor(0.04f, 0.09f, 0.16f, 0.94f);
        batch.draw(pixel, x, y, width, height);
        batch.setColor(Color.WHITE);
    }

    /** Reuses the same item frame in the HUD and on the level. */
    private void icon(Sprite sprite, int x, int y) {
        batch.draw(assets.frame(sprite, false), x, y, 32, 32);
    }
}
