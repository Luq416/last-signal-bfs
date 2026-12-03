package de.tum.cit.fop.platformer.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;

/** Loads fonts and textures shared by game screens. */
public final class VisualAssets {
    /** Resources are created through the static loading methods. */
    private VisualAssets() { }

    /** Builds the shared game fonts and menu styles. */
    public static Skin createSkin() {
        Skin skin = new Skin();
        Color gold = new Color(1f, 0.88f, 0.35f, 1f);
        BitmapFont font = null;
        BitmapFont buttonFont = null;
        BitmapFont titleFont = null;
        FileHandle fontFile = find("fonts/DejaVuSans-Bold.ttf");
        if (!fontFile.exists()) fontFile = find("fonts/DejaVuSans.ttf");

        if (fontFile.exists()) {
            FreeTypeFontGenerator generator = null;
            try {
                generator = new FreeTypeFontGenerator(fontFile);
                font = generateFont(generator, 20, Color.WHITE, 1, 0.6f);
                buttonFont = generateFont(generator, 22, Color.WHITE, 0, 0);
                titleFont = generateFont(generator, 44, gold, 2, 0.7f);
            } catch (RuntimeException exception) {
                Gdx.app.error("Last Signal", "Could not load FreeType fonts, using fallback", exception);
            } finally {
                if (generator != null) generator.dispose();
            }
        }
        font = withFallback(font, 1);
        buttonFont = withFallback(buttonFont, 1);
        titleFont = withFallback(titleFont, 1.8f);
        skin.add("font", font);
        skin.add("button-font", buttonFont);
        skin.add("title-font", titleFont);

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        Texture white = new Texture(pixmap);
        pixmap.dispose();
        skin.add("white", white);

        TextButton.TextButtonStyle buttons = new TextButton.TextButtonStyle();
        buttons.up = skin.newDrawable("white", new Color(0.18f, 0.42f, 0.72f, 1f));
        buttons.down = skin.newDrawable("white", new Color(0.1f, 0.26f, 0.48f, 1f));
        buttons.over = skin.newDrawable("white", new Color(0.25f, 0.55f, 0.9f, 1f));
        buttons.font = buttonFont;
        buttons.fontColor = Color.WHITE;
        skin.add("default", buttons);
        TextButton.TextButtonStyle selected = new TextButton.TextButtonStyle(buttons);
        selected.up = buttons.over;
        selected.fontColor = gold;
        skin.add("campaign-selected", selected);
        Drawable scrollTrack = skin.newDrawable("white", new Color(0.13f, 0.18f, 0.28f, 1f));
        Drawable scrollThumb = skin.newDrawable("white", new Color(0.40f, 0.61f, 0.85f, 1f));
        scrollTrack.setMinWidth(14);
        scrollThumb.setMinWidth(14);
        scrollThumb.setMinHeight(26);
        skin.add("default", new ScrollPane.ScrollPaneStyle(null, null, null, scrollTrack, scrollThumb));
        skin.add("default", new Label.LabelStyle(font, Color.WHITE));
        skin.add("title", new Label.LabelStyle(titleFont, gold));
        return skin;
    }

    /** Generates a font with the common texture filtering settings. */
    private static BitmapFont generateFont(FreeTypeFontGenerator generator, int size, Color color,
                                           int shadowOffset, float shadowOpacity) {
        FreeTypeFontParameter parameters = new FreeTypeFontParameter();
        parameters.size = size;
        parameters.minFilter = TextureFilter.Linear;
        parameters.magFilter = TextureFilter.Linear;
        parameters.color = color;
        if (shadowOffset > 0) {
            parameters.shadowOffsetX = shadowOffset;
            parameters.shadowOffsetY = shadowOffset;
            parameters.shadowColor = new Color(0f, 0f, 0f, shadowOpacity);
        }
        return generator.generateFont(parameters);
    }

    /** Creates a default bitmap font if the requested font could not load. */
    private static BitmapFont withFallback(BitmapFont font, float scale) {
        if (font != null) return font;
        BitmapFont fallback = new BitmapFont();
        fallback.getData().setScale(scale);
        fallback.getRegion().getTexture().setFilter(TextureFilter.Linear, TextureFilter.Linear);
        return fallback;
    }

    /** Finds the asset when launched from the project, a module, or the classpath. */
    static FileHandle find(String path) {
        for (String location : new String[]{path, "assets/" + path, "../assets/" + path}) {
            FileHandle asset = Gdx.files.internal(location);
            if (asset.exists()) return asset;
        }
        return Gdx.files.internal(path);
    }
}
