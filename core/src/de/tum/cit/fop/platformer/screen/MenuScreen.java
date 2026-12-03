package de.tum.cit.fop.platformer.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

/** Displays level choices and handles generation or file selection. */
public final class MenuScreen extends ScreenAdapter {
    private static final float BUTTON_WIDTH = 420;
    private static final String CAMPAIGN_HINT = "Up/Down: select   |   Enter: open";

    private final Stage stage;
    private final Skin skin;
    private final NativeFileChooser fileChooser;
    private final BiConsumer<LevelMap, String> playLevel;
    private final IntConsumer playCampaign;
    private final int unlockedLevel;
    private final LevelFiles levelFiles;
    private final Table menuLayout;
    private final ScrollPane levelList;
    private final List<TextButton> campaignButtons = new ArrayList<>();
    private final Label status;
    private int selectedIndex;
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
        selectedIndex = unlockedLevel;
        OrthographicCamera camera = new OrthographicCamera();
        Viewport viewport = new ScreenViewport(camera);
        stage = new Stage(viewport, batch);

        menuLayout = new Table();
        menuLayout.setFillParent(true);
        stage.addActor(menuLayout);

        Label titleLabel = new Label("Last Signal", skin, "title");
        menuLayout.add(titleLabel).padBottom(18).row();

        button(menuLayout, "Campaign  " + (unlockedLevel + 1) + "/" + Campaign.size(),
                () -> playCampaign.accept(unlockedLevel));
        button(menuLayout, "Endless BFS", playEndless);
        button(menuLayout, "Open .properties map", this::chooseMap);
        Table levels = new Table();
        for (int index = 0; index < Campaign.size(); index++) addCampaignLevel(levels, index);
        button(levels, "Generate BFS level", this::generateLevel);
        FileHandle demo = levelFiles.demo();
        button(levels, "Rooftop demo", () -> openLevel(demo));
        addFiles(levels, levelFiles.courseMaps(), demo.name(), true);
        addFiles(levels, levelFiles.generatedMaps(), "", false);
        levelList = new ScrollPane(levels, skin);
        levelList.setScrollingDisabled(true, false);
        levelList.setFadeScrollBars(false);
        levelList.setOverscroll(false, false);
        menuLayout.add(levelList).width(BUTTON_WIDTH + 22).maxHeight(265).row();
        status = new Label(CAMPAIGN_HINT, skin);
        status.setWrap(true);
        menuLayout.add(status).width(BUTTON_WIDTH).padBottom(6).row();
        button(menuLayout, "Exit", () -> Gdx.app.exit());
        bindCampaignKeys();
    }

    /** Adds a button whose action runs outside the stage's input event. */
    private TextButton button(Table table, String text, Runnable action) {
        TextButton button = new TextButton(text, skin);
        button.getLabel().setEllipsis(true);
        table.add(button).width(BUTTON_WIDTH).height(45).padBottom(8).row();
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                queueMenuAction(action);
            }
        });
        return button;
    }

    /** Defers actions that may switch away from this screen until input dispatch ends. */
    private void queueMenuAction(Runnable action) {
        Gdx.app.postRunnable(() -> {
            if (active) action.run();
        });
    }

    /** Lists a campaign stage and explains its prerequisite while locked. */
    private void addCampaignLevel(Table levels, int index) {
        boolean locked = index > unlockedLevel;
        String title = Campaign.title(index) + (locked ? " (locked)" : "");
        TextButton entry = button(levels, title, () -> {
            selectCampaignLevel(index);
            openCampaign(index);
        });
        campaignButtons.add(entry);
    }

    /** Moves the selection with the arrow keys and uses the same opener as a click. */
    private void bindCampaignKeys() {
        levelList.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                switch (keycode) {
                    case Keys.UP -> selectCampaignLevel(selectedIndex - 1);
                    case Keys.DOWN -> selectCampaignLevel(selectedIndex + 1);
                    case Keys.ENTER -> {
                        int index = selectedIndex;
                        queueMenuAction(() -> openCampaign(index));
                    }
                    default -> {
                        return false;
                    }
                }
                return true;
            }
        });
    }

    /** Changes the row's appearance without activating its click listener. */
    private void selectCampaignLevel(int index) {
        campaignButtons.get(selectedIndex).setStyle(skin.get(TextButton.TextButtonStyle.class));
        selectedIndex = MathUtils.clamp(index, 0, campaignButtons.size() - 1);
        campaignButtons.get(selectedIndex).setStyle(skin.get("campaign-selected", TextButton.TextButtonStyle.class));
        status.setText(CAMPAIGN_HINT);
        revealSelectedLevel();
    }

    /** Scrolls only as far as needed to show the selected row in the list. */
    private void revealSelectedLevel() {
        menuLayout.validate();
        levelList.validate();
        TextButton selected = campaignButtons.get(selectedIndex);
        // Check both edges as points so upward and downward scrolling reveal the whole row.
        levelList.scrollTo(selected.getX(), selected.getY(), selected.getWidth(), 0);
        levelList.scrollTo(selected.getX(), selected.getY() + selected.getHeight(), selected.getWidth(), 0);
        levelList.updateVisualScroll();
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
        revealSelectedLevel();
    }

    /** Connects the stage to input while the menu is visible. */
    @Override
    public void show() {
        active = true;
        stage.setScrollFocus(levelList);
        stage.setKeyboardFocus(levelList);
        Gdx.input.setInputProcessor(stage);
        stage.getViewport().update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        selectCampaignLevel(selectedIndex);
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
