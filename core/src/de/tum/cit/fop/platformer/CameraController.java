package de.tum.cit.fop.platformer;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** Tracks the interpolated courier within the map's original camera limits. */
final class CameraController {
    private final FitViewport worldView = new FitViewport(16, 9);
    private final LevelMap level;

    /** Uses map extents without adding collision tiles. */
    CameraController(LevelMap level) {
        this.level = level;
    }

    /** Applies the fixed-aspect world view and centers it on the player where possible. */
    void apply(SpriteBatch batch, Player player, double alpha, float shakeX, float shakeY) {
        float x = follow(player.renderX(alpha) + player.width / 2, worldView.getWorldWidth(), level.width());
        float y = follow(player.renderY(alpha) + player.height / 2, worldView.getWorldHeight(), level.height() + 3);
        worldView.getCamera().position.set(x + shakeX, y + shakeY, 0);
        worldView.apply();
        batch.setProjectionMatrix(worldView.getCamera().combined);
    }

    /** Includes cells crossing either horizontal edge of the view. */
    boolean visible(int column) {
        float center = worldView.getCamera().position.x;
        float half = worldView.getWorldWidth() / 2;
        return column >= center - half - 1 && column <= center + half;
    }

    /** Clamps a camera axis, keeping short levels anchored at the origin. */
    private static float follow(double position, float viewport, int extent) {
        float half = viewport / 2;
        return (float) Math.max(half, Math.min(Math.max(half, extent - half), position));
    }

    /** Recalculates letterboxing after a window resize. */
    void resize(int width, int height) {
        worldView.update(width, height);
    }
}
