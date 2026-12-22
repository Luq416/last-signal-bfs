package de.tum.cit.fop.platformer;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** Displays lives, relay status and controls in a fixed 640 by 360 view. */
final class Hud {
    private final FitViewport hudView = new FitViewport(640, 360);
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final String name;

    /** Borrows the shared text resources for a named level. */
    Hud(PlatformerGame game, String name) {
        batch = game.getSpriteBatch();
        font = game.getSkin().getFont("font");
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
        String relay = world.hasKey() ? "online" : "off";
        font.draw(batch, "Lives " + world.lives() + "    Relay " + relay + "    " + name, 12, 349);
        String instruction = world.lives() == 0 ? "Signal lost   |   R: retry" :
                world.finished() ? "Signal restored!   |   R: replay" :
                world.hasKey() ? "Head to the exit   |   R: retry" : "Pick up the relay key   |   Space: jump";
        font.draw(batch, instruction + "   |   Esc: menu", 12, 322);
        batch.end();
    }
}
