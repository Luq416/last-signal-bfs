package de.tum.cit.fop.platformer.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import de.tum.cit.fop.platformer.generation.BfsLevelGenerator;
import de.tum.cit.fop.platformer.level.Campaign;
import de.tum.cit.fop.platformer.level.LevelFiles;
import de.tum.cit.fop.platformer.level.LevelMap;
import games.spooky.gdx.nativefilechooser.NativeFileChooser;
import games.spooky.gdx.nativefilechooser.NativeFileChooserCallback;
import games.spooky.gdx.nativefilechooser.NativeFileChooserConfiguration;
import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

/** Displays level choices and handles generation or file selection. */
public final class MenuScreen extends ScreenAdapter {
    private static final float BUTTON_WIDTH = 420;


    private final Stage stage;
    private final Skin skin;
    private final NativeFileChooser fileChooser;
    private final BiConsumer<LevelMap, String> playLevel;
    private final IntConsumer playCampaign;
    private final int unlockedLevel;
    private final LevelFiles levelFiles;
    private final Label status;
    private boolean active;

    /** Creates the menu with its shared UI resources and level-start action. */
    public MenuScreen(SpriteBatch batch, Skin skin, NativeFileChooser fileChooser,
                      LevelFiles levelFiles, BiConsumer<LevelMap, String> playLevel,
                      IntConsumer playCampaign, int unlockedLevel, Runnable playEndless) {
        this.skin = skin;
        this.fileChooser = fileChooser;
        this.levelFiles = levelFiles;
        this.playLevel = playLevel;
        this.playCampaign = playCampaign;
        this.unlockedLevel = unlockedLevel;
        OrthographicCamera camera = new OrthographicCamera();
        Viewport viewport = new ScreenViewport(camera);
        stage = new Stage(viewport, batch);

        Table table = new Table();
        table.setFillParent(true);
        stage.addActor(table);

        Label titleLabel = new Label("Last Signal", skin, "title");
        table.add(titleLabel).padBottom(18).row();

        button(table, "Campaign  " + (unlockedLevel + 1) + "/" + Campaign.size(),
                () -> playCampaign.accept(unlockedLevel));
        button(table, "Endless BFS", playEndless);
        button(table, "Open .properties map", this::chooseMap);
        Table levels = new Table();
        for (int index = 0; index < Campaign.size(); index++) addCampaignLevel(levels, index);
        button(levels, "Generate BFS level", this::generateLevel);
        FileHandle demo = levelFiles.demo();
        button(levels, "Rooftop demo", () -> openLevel(demo));
        addFiles(levels, levelFiles.courseMaps(), demo.name(), true);
        addFiles(levels, levelFiles.generatedMaps(), "", false);
        ScrollPane scroll = new ScrollPane(levels, new ScrollPane.ScrollPaneStyle());
        scroll.setScrollingDisabled(true, false);
        table.add(scroll).width(BUTTON_WIDTH + 8).maxHeight(250).row();
        status = new Label("", skin);
        status.setWrap(true);
        table.add(status).width(BUTTON_WIDTH).padBottom(6).row();
        button(table, "Exit", () -> Gdx.app.exit());
    }

    /** Adds a button whose action runs outside the stage's input event. */
    private void button(Table table, String text, Runnable action) {
        TextButton button = new TextButton(text, skin);
        button.getLabel().setEllipsis(true);
        table.add(button).width(BUTTON_WIDTH).height(45).padBottom(8).row();
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Gdx.app.postRunnable(() -> {
                    if (active) action.run();
                });
            }
        });
    }

    /** Lists a campaign stage and explains its prerequisite while locked. */
    private void addCampaignLevel(Table levels, int index) {
        boolean locked = index > unlockedLevel;
        String title = Campaign.title(index) + (locked ? " (locked)" : "");
        button(levels, title, () -> openCampaign(index));
    }

    /** Enforces campaign order for both the menu and the file chooser. */
    private void openCampaign(int index) {
        if (index <= unlockedLevel) playCampaign.accept(index);
        else status.setText("Clear " + Campaign.title(index - 1) + " to unlock this level.");
    }

    /** Generates, saves, and opens a new map. */
    private void generateLevel() {
        long seed = ThreadLocalRandom.current().nextLong();
        try {
            LevelMap map = BfsLevelGenerator.generate(seed);
            openLevel(levelFiles.saveGenerated(map, seed));
        } catch (IOException | RuntimeException exception) {
            showError(exception);
        }
    }

    /** Prompts the player to choose a course-format map. */
    private void chooseMap() {
        NativeFileChooserConfiguration configuration = new NativeFileChooserConfiguration();
        configuration.title = "Open a platformer .properties map";
        configuration.directory = levelFiles.chooserFolder();
        configuration.nameFilter = (directory, name) -> name.endsWith(".properties");
        fileChooser.chooseFile(configuration, new NativeFileChooserCallback() {
            @Override
            public void onFileChosen(FileHandle file) {
                Gdx.app.postRunnable(() -> openLevel(file));
            }

            @Override
            public void onCancellation() { }

            @Override
            public void onError(Exception exception) {
                Gdx.app.postRunnable(() -> showError(exception));
            }
        });
    }

    /** Loads the chosen map and requests the transition to gameplay. */
    private void openLevel(FileHandle file) {
        if (!active) return;
        try {
            int campaignIndex = Campaign.indexOf(file, levelFiles);
            if (campaignIndex >= 0) {
                openCampaign(campaignIndex);
                return;
            }
            LevelMap level = levelFiles.load(file);
            playLevel.accept(level, file.nameWithoutExtension());
        } catch (IOException | RuntimeException exception) {
            showError(exception);
        }
    }

    /** Reports a loading error without closing the menu. */
    public void showError(Exception exception) {
        Gdx.app.error("Last Signal", "Could not open level", exception);
        if (active) status.setText(exception.getMessage());
    }

    /** Lists playable files in name order. */
    private void addFiles(Table table, FileHandle[] files, String skip, boolean skipCampaign) {
        Arrays.sort(files, Comparator.comparing(FileHandle::name));
        for (FileHandle file : files) {
            if (file.name().equals(skip) || (skipCampaign && Campaign.indexOf(file, levelFiles) >= 0)) continue;
            button(table, file.nameWithoutExtension(), () -> openLevel(file));
        }
    }

    /** Draws the menu and advances the LibGDX UI stage. */
    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.12f, 0.12f, 0.18f, 1f);

        stage.act(Math.min(Gdx.graphics.getDeltaTime(), 1f / 30f));
        stage.draw();
    }

    /** Fits the menu stage to the window. */
    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    /** Connects the stage to input while the menu is visible. */
    @Override
    public void show() {
        active = true;
        Gdx.input.setInputProcessor(stage);
        stage.getViewport().update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    /** Disconnects the stage and ignores any late file-picker results. */
    @Override
    public void hide() {
        active = false;
        Gdx.input.setInputProcessor(null);
    }

    /** Releases the stage without disposing shared game resources. */
    @Override
    public void dispose() {
        stage.dispose();
    }
}
