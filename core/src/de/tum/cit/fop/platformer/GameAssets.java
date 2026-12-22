package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

/** Owns resources for one lifetime, either the application or a single screen. */
final class GameAssets implements Disposable {
    private final EnumMap<Sprite, TextureRegion> frames = new EnumMap<>(Sprite.class);
    private final EnumMap<Sprite, TextureRegion> mirrored = new EnumMap<>(Sprite.class);
    private final EnumMap<PlayerAnimator.Pose, TextureRegion[]> technician =
            new EnumMap<>(PlayerAnimator.Pose.class);
    private final List<Disposable> owned = new ArrayList<>();

    /** Tracks each resource once, even when several objects share it. */
    private <T extends Disposable> T own(T resource) {
        owned.add(resource);
        return resource;
    }

    /** Creates the batch shared by the menu, world and HUD. */
    SpriteBatch batch() {
        return own(new SpriteBatch());
    }

    /** Loads the right-facing technician and slices the terrain and left-facing enemy sheets. */
    void loadSprites() {
        loadTechnician();
        Texture terrain = texture("platformer/tilemap_packed.png");
        Texture actors = texture("platformer/tilemap-characters_packed.png");
        for (Sprite sprite : Sprite.values()) {
            int size = sprite.character ? 24 : 18;
            Texture sheet = sprite.character ? actors : terrain;
            TextureRegion frame = new TextureRegion(sheet, sprite.column * size, sprite.row * size, size, size);
            frames.put(sprite, frame);
            if (sprite.character) {
                TextureRegion right = new TextureRegion(frame);
                right.flip(true, false);
                mirrored.put(sprite, right);
            }
        }
    }

    /** Resolves all named sequences once and releases their shared texture with this screen. */
    private void loadTechnician() {
        TextureAtlas atlas = own(new TextureAtlas(resolveAsset("platformer/technician/technician.atlas")));
        for (PlayerAnimator.Pose pose : PlayerAnimator.Pose.values()) {
            var sequence = atlas.findRegions(pose.region);
            if (sequence.size != pose.count) {
                throw new IllegalStateException("Expected " + pose.count + " technician frames for " + pose.region);
            }
            technician.put(pose, sequence.toArray(TextureRegion.class));
        }
    }

    /** Returns one right-facing frame without changing the shared region. */
    TextureRegion technicianFrame(PlayerAnimator.Pose pose, int index) {
        return technician.get(pose)[index];
    }

    /** Returns the original region or its precomputed right-facing copy. */
    TextureRegion frame(Sprite sprite, boolean right) {
        return (right ? mirrored : frames).get(sprite);
    }

    /** Loads a packed sprite sheet using its project-relative path. */
    private Texture texture(String path) {
        return own(new Texture(resolveAsset(path)));
    }

    /** Opens the named music stream for this screen. */
    Music music(String name) {
        return own(Gdx.audio.newMusic(resolveAsset("Music/" + name + ".mp3")));
    }

    /** Loads one short effect into memory. */
    Sound sound(String name) {
        return own(Gdx.audio.newSound(resolveAsset("sounds/" + name + ".ogg")));
    }

    /** Releases only resources created in this scope. */
    @Override
    public void dispose() {
        for (int i = owned.size() - 1; i >= 0; i--) owned.get(i).dispose();
        owned.clear();
    }

    /** Builds the shared menu and HUD styles, falling back to built-in fonts. */
    Skin createDefaultSkin() {
        Skin defaultSkin = new Skin() {
            /** Logs a failed skin release without blocking shutdown. */
            @Override
            public void dispose() {
                try {
                    super.dispose();
                } catch (Exception e) {
                    Gdx.app.debug("PlatformerGame", "Ignored exception during skin disposal", e);
                }
            }
        };

        BitmapFont font = null;
        BitmapFont titleFont = null;
        BitmapFont buttonFont = null;

        String fontPath = "fonts/DejaVuSans-Bold.ttf";
        FileHandle fontFile = resolveAsset(fontPath);
        if (!fontFile.exists()) {
            fontPath = "fonts/DejaVuSans.ttf";
            fontFile = resolveAsset(fontPath);
        }

        if (fontFile.exists()) {
            FreeTypeFontGenerator generator = null;
            try {
                generator = new FreeTypeFontGenerator(fontFile);

                font = font(generator, 20, Color.WHITE, 1, 0.6f);
                buttonFont = font(generator, 22, Color.WHITE, 0, 0);
                titleFont = font(generator, 44, new Color(1f, 0.88f, 0.35f, 1f), 2, 0.7f);
            } catch (Exception e) {
                Gdx.app.error("PlatformerGame", "Error generating FreeType HiDPI fonts, using fallback", e);
            } finally {
                if (generator != null) {
                    generator.dispose();
                }
            }
        }

        if (font == null) font = fallbackFont(1);
        if (buttonFont == null) buttonFont = fallbackFont(1);
        if (titleFont == null) titleFont = fallbackFont(1.8f);

        defaultSkin.add("font", font);
        defaultSkin.add("button-font", buttonFont);
        defaultSkin.add("title-font", titleFont);

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        Texture whiteTexture = new Texture(pixmap);
        pixmap.dispose();
        defaultSkin.add("white", whiteTexture);

        TextButton.TextButtonStyle btnStyle = new TextButton.TextButtonStyle();
        btnStyle.up = defaultSkin.newDrawable("white", new Color(0.18f, 0.42f, 0.72f, 1f));
        btnStyle.down = defaultSkin.newDrawable("white", new Color(0.1f, 0.26f, 0.48f, 1f));
        btnStyle.over = defaultSkin.newDrawable("white", new Color(0.25f, 0.55f, 0.9f, 1f));
        btnStyle.font = buttonFont;
        btnStyle.fontColor = Color.WHITE;
        defaultSkin.add("default", btnStyle);

        Label.LabelStyle lblStyle = new Label.LabelStyle();
        lblStyle.font = font;
        lblStyle.fontColor = Color.WHITE;
        defaultSkin.add("default", lblStyle);

        Label.LabelStyle titleStyle = new Label.LabelStyle();
        titleStyle.font = titleFont;
        titleStyle.fontColor = new Color(1f, 0.88f, 0.35f, 1f);
        defaultSkin.add("title", titleStyle);

        return own(defaultSkin);
    }

    /** Generates a filtered font with an optional drop shadow. */
    private static BitmapFont font(FreeTypeFontGenerator generator, int size, Color color,
                                   int offset, float opacity) {
        FreeTypeFontParameter options = new FreeTypeFontParameter();
        options.size = size;
        options.color = color;
        options.minFilter = TextureFilter.Linear;
        options.magFilter = TextureFilter.Linear;
        options.shadowOffsetX = offset;
        options.shadowOffsetY = offset;
        options.shadowColor = new Color(0, 0, 0, opacity);
        return generator.generateFont(options);
    }

    /** Creates a separately owned fallback for one skin style. */
    private static BitmapFont fallbackFont(float scale) {
        BitmapFont font = new BitmapFont();
        font.getData().setScale(scale);
        font.getRegion().getTexture().setFilter(TextureFilter.Linear, TextureFilter.Linear);
        return font;
    }

    /** Resolves assets in both a packaged game and the project directory. */
    static FileHandle resolveAsset(String path) {
        FileHandle handle = Gdx.files.internal(path);
        if (handle.exists()) {
            return handle;
        }
        handle = Gdx.files.internal("assets/" + path);
        if (handle.exists()) {
            return handle;
        }
        handle = Gdx.files.internal("../assets/" + path);
        if (handle.exists()) {
            return handle;
        }
        return Gdx.files.internal(path);
    }
}
