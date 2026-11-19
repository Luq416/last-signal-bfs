package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import games.spooky.gdx.nativefilechooser.NativeFileChooser;

public class PlatformerGame extends Game {

    private SpriteBatch spriteBatch;
    private Skin skin;
    private final NativeFileChooser fileChooser;

    public PlatformerGame(NativeFileChooser fileChooser) {
        super();
        this.fileChooser = fileChooser;
    }

    @Override
    public void create() {
        spriteBatch = new SpriteBatch();
        skin = createDefaultSkin();
        setScreen(new MenuScreen(this));
    }

    private Skin createDefaultSkin() {
        Skin defaultSkin = new Skin() {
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

                FreeTypeFontParameter fontParam = new FreeTypeFontParameter();
                fontParam.size = 20;
                fontParam.minFilter = TextureFilter.Linear;
                fontParam.magFilter = TextureFilter.Linear;
                fontParam.color = Color.WHITE;
                fontParam.shadowOffsetX = 1;
                fontParam.shadowOffsetY = 1;
                fontParam.shadowColor = new Color(0f, 0f, 0f, 0.6f);
                font = generator.generateFont(fontParam);

                FreeTypeFontParameter btnParam = new FreeTypeFontParameter();
                btnParam.size = 22;
                btnParam.minFilter = TextureFilter.Linear;
                btnParam.magFilter = TextureFilter.Linear;
                btnParam.color = Color.WHITE;
                buttonFont = generator.generateFont(btnParam);

                FreeTypeFontParameter titleParam = new FreeTypeFontParameter();
                titleParam.size = 44;
                titleParam.minFilter = TextureFilter.Linear;
                titleParam.magFilter = TextureFilter.Linear;
                titleParam.color = new Color(1f, 0.88f, 0.35f, 1f);
                titleParam.shadowOffsetX = 2;
                titleParam.shadowOffsetY = 2;
                titleParam.shadowColor = new Color(0f, 0f, 0f, 0.7f);
                titleFont = generator.generateFont(titleParam);
            } catch (Exception e) {
                Gdx.app.error("PlatformerGame", "Error generating FreeType HiDPI fonts, using fallback", e);
            } finally {
                if (generator != null) {
                    generator.dispose();
                }
            }
        }

        if (font == null) {
            font = new BitmapFont();
            font.getRegion().getTexture().setFilter(TextureFilter.Linear, TextureFilter.Linear);
        }
        if (buttonFont == null) {
            buttonFont = new BitmapFont();
            buttonFont.getRegion().getTexture().setFilter(TextureFilter.Linear, TextureFilter.Linear);
        }
        if (titleFont == null) {
            titleFont = new BitmapFont();
            titleFont.getData().setScale(1.8f);
            titleFont.getRegion().getTexture().setFilter(TextureFilter.Linear, TextureFilter.Linear);
        }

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

        return defaultSkin;
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().hide();
            getScreen().dispose();
        }
        if (spriteBatch != null) {
            spriteBatch.dispose();
        }
        if (skin != null) {
            try {
                skin.dispose();
            } catch (Exception e) {
                Gdx.app.debug("PlatformerGame", "Ignored error disposing skin: " + e.getMessage());
            }
            skin = null;
        }
    }

    public SpriteBatch getSpriteBatch() {
        return spriteBatch;
    }

    public Skin getSkin() {
        return skin;
    }

    public NativeFileChooser getFileChooser() {
        return fileChooser;
    }

    public static FileHandle resolveAsset(String path) {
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