package de.tum.cit.fop.platformer;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

/** Fills the window and prioritizes the technician's safe area over the map edges. */
final class CameraController {
    private final OrthographicCamera camera = new OrthographicCamera();
    private final ExtendViewport view = new ExtendViewport(16, 9, camera);
    private final LevelMap level;

    /** Stores physical map extents without adding collision tiles. */
    CameraController(LevelMap level) {
        this.level = level;
    }

    /** Scales the visible area without distorting square tiles. */
    void zoom(float amount) {
        camera.zoom = MathUtils.clamp(camera.zoom * (float) Math.pow(1.13, amount), 0.55f, 2.5f);
        camera.update();
    }

    /** Tracks the player and returns the camera's horizontal center for parallax. */
    float track(Player player, double alpha, float shakeX, float shakeY) {
        double x = player.renderX(alpha) + player.width / 2;
        double y = player.renderY(alpha) + player.height / 2;
        float span = view.getWorldHeight() * camera.zoom;
        float center = follow(y, span, level.height(), shakeY);
        // Keep the head below the two HUD rows even at maximum zoom.
        center = Math.max(center, (float) y + 0.5f - span * 0.30f);
        camera.position.set(follow(x, view.getWorldWidth() * camera.zoom, level.width(), shakeX), center, 0);
        return camera.position.x;
    }

    /** Applies the foreground projection after the sky has finished drawing. */
    void apply(SpriteBatch batch) {
        view.apply();
        batch.setProjectionMatrix(camera.combined);
    }

    /** Keeps the entire one-tile pose in the inner 80 percent, even during shake. */
    static float follow(double position, float span, int extent, float shake) {
        float half = span * 0.5f;
        float center = (float) position;
        float ideal = extent < span ? MathUtils.clamp(extent / 2f + shake, extent - half, half)
                : MathUtils.clamp(center + shake, half, extent - half);
        float margin = Math.max(0, span * 0.4f - 0.5f);
        return MathUtils.clamp(ideal, center - margin, center + margin);
    }

    /** Includes partially visible columns at the current zoom. */
    boolean visible(int column) {
        float half = view.getWorldWidth() * camera.zoom / 2;
        return column >= camera.position.x - half - 1 && column <= camera.position.x + half;
    }

    /** Updates the aspect ratio without a letterbox. */
    void resize(int width, int height) {
        if (width > 0 && height > 0) view.update(width, height);
    }
}
