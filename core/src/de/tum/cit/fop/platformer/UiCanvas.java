package de.tum.cit.fop.platformer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

/** Draws menus and HUD in a shared, full-window coordinate system. */
final class UiCanvas {
    static final Color INK = Color.valueOf("0b162c");
    static final Color PANEL = Color.valueOf("14233d");
    static final Color ROW = Color.valueOf("213652");
    static final Color ICE = Color.valueOf("eff9ff");
    static final Color MUTED = Color.valueOf("a5bfd4");
    static final Color MINT = Color.valueOf("61efd4");
    static final Color GOLD = Color.valueOf("ffbf64");
    static final Color RED = Color.valueOf("ff8375");
    final SpriteBatch batch;
    final Texture pixel;
    final GameAssets assets;
    private final GlyphLayout measure = new GlyphLayout();
    private final BitmapFont text;
    private final BitmapFont heading;
    private final BitmapFont title;
    private final ExtendViewport view = new ExtendViewport(960, 540);

    /** Borrows screen-independent resources. */
    UiCanvas(PlatformerGame game) {
        assets = game.shared;
        batch = game.getSpriteBatch();
        pixel = game.getSkin().get("white", Texture.class);
        text = game.getSkin().getFont("font");
        heading = game.getSkin().getFont("button-font");
        title = game.getSkin().getFont("title-font");
    }

    /** Updates the safe layout rectangle before handling further pointer input. */
    void resize(int width, int height) {
        if (width > 0 && height > 0) view.update(width, height, true);
    }

    /** Converts desktop pointer positions to logical coordinates. */
    Vector2 pointer(int x, int y) {
        return view.unproject(new Vector2(x, y));
    }

    /** Returns the current logical width. */
    float width() {
        return view.getWorldWidth();
    }

    /** Returns the current logical height. */
    float height() {
        return view.getWorldHeight();
    }

    /** Selects the unshaken projection. */
    void begin() {
        view.apply();
        batch.setProjectionMatrix(view.getCamera().combined);
        batch.begin();
    }

    /** Flushes screen-space drawing. */
    void end() {
        batch.end();
    }

    /** Draws a solid rectangle. */
    void box(float x, float y, float w, float h, Color color) {
        box(x, y, w, h, color, 1);
    }

    /** Draws a translucent rectangle and restores the batch tint. */
    void box(float x, float y, float w, float h, Color color, float alpha) {
        batch.setColor(color.r, color.g, color.b, alpha);
        batch.draw(pixel, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    /** Frames each overlay with the same dark edge and narrow radio status strip. */
    void panel(float x, float y, float width, float height, Color accent) {
        box(x - 2, y - 3, width + 4, height + 5, INK, 0.9f);
        box(x, y, width, height, PANEL, 0.99f);
        box(x, y + height - 3, width, 3, accent);
    }

    /** Draws a line between two logical pixel positions. */
    void line(float x, float y, float endX, float endY, float weight, Color color) {
        float dx = endX - x;
        float dy = endY - y;
        batch.setColor(color);
        batch.draw(pixel, x, y - weight / 2, 0, weight / 2, (float) Math.hypot(dx, dy), weight,
                1, 1, (float) Math.toDegrees(Math.atan2(dy, dx)), 0, 0, 1, 1, false, false);
        batch.setColor(Color.WHITE);
    }

    /** Draws a single line by cap height with ellipsis for long file names. */
    void label(String value, float x, float y, float width, float size, Color color, int alignment) {
        BitmapFont font = size > 24 ? title : size > 16 ? heading : text;
        font.getData().setScale(1);
        font.getData().setScale(size / font.getCapHeight());
        measure.setText(font, value);
        if (measure.width > width - 2) {
            float factor = Math.max(0.78f, (width - 2) / measure.width);
            font.getData().setScale(font.getScaleX() * factor);
            size *= factor;
        }
        font.setColor(color);
        font.draw(batch, value, x, y + size / 2, 0, value.length(), width, alignment, false, "...");
    }

    /** Centers a label in its allotted width. */
    void center(String value, float x, float y, float width, float size, Color color) {
        label(value, x, y, width, size, color, Align.center);
    }

    /** Shows a terrain or inventory icon at screen scale. */
    void icon(Sprite sprite, float x, float y, float size) {
        batch.draw(assets.frame(sprite, false), x, y, size, size);
    }
}
