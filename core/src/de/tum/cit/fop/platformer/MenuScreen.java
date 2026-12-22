package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import games.spooky.gdx.nativefilechooser.NativeFileChooserCallback;
import games.spooky.gdx.nativefilechooser.NativeFileChooserConfiguration;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.ThreadLocalRandom;

/** Lists available maps and starts imported or generated levels. */
public class MenuScreen extends ScreenAdapter {

    private final Stage stage;
    private final GameAssets assets = new GameAssets();
    private final AudioManager audio = new AudioManager(assets, "menu");
    private final PlatformerGame game;
    private final Label status;

    /** Creates the Scene2D menu, level list and status label. */
    public MenuScreen(PlatformerGame game) {
        this.game = game;
        OrthographicCamera camera = new OrthographicCamera();
        Viewport viewport = new ScreenViewport(camera);
        stage = new Stage(viewport, game.getSpriteBatch());

        Table table = new Table();
        table.setFillParent(true);
        stage.addActor(table);

        Label titleLabel = new Label("Last Signal", game.getSkin(), "title");
        table.add(titleLabel).padBottom(18).row();

        button(table, "Generate BFS level", this::generateLevel);
        button(table, "Open .properties map", this::chooseMap);
        Table levels = new Table();
        FileHandle demo = GameAssets.resolveAsset("worlds/rooftop.properties");
        button(levels, "Rooftop demo", () -> openLevel(demo));
        FileHandle[] courseMaps = courseFolder().list(".properties");
        addFiles(levels, courseMaps, "rooftop.properties");
        FileHandle[] generatedMaps = Gdx.files.local("generated-worlds").list(".properties");
        addFiles(levels, generatedMaps, "");
        ScrollPane scroll = new ScrollPane(levels, new ScrollPane.ScrollPaneStyle());
        scroll.setScrollingDisabled(true, false);
        table.add(scroll).width(345).maxHeight(165).row();
        status = new Label("", game.getSkin());
        status.setWrap(true);
        table.add(status).width(345).padBottom(6).row();
        button(table, "Exit", () -> Gdx.app.exit());
    }

    /** Adds a menu action to run after the current input event. */
    private void button(Table table, String text, Runnable action) {
        TextButton button = new TextButton(text, game.getSkin());
        table.add(button).width(340).height(45).padBottom(8).row();
        button.addListener(new ChangeListener() {
            /** Queues the button action on the application thread. */
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Gdx.app.postRunnable(action);
            }
        });
    }

    /** Saves a verified random level and opens the saved copy. */
    private void generateLevel() {
        long seed = ThreadLocalRandom.current().nextLong();
        try {
            BfsLevelGenerator.Result result = BfsLevelGenerator.generate(seed);
            Path folder = Gdx.files.local("generated-worlds").file().toPath();
            Files.createDirectories(folder);
            Path target = folder.resolve("bfs-" + Long.toUnsignedString(seed) + ".properties");
            Path temporary = Files.createTempFile(folder, ".level-", ".tmp");
            try {
                try (var writer = Files.newBufferedWriter(temporary)) {
                    result.map().write(writer);
                }
                try {
                    Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException exception) {
                    Files.move(temporary, target);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
            openLevel(Gdx.files.absolute(target.toAbsolutePath().toString()));
        } catch (IOException | RuntimeException exception) {
            showError(exception);
        }
    }

    /** Opens the existing course file chooser for properties files. */
    private void chooseMap() {
        NativeFileChooserConfiguration configuration = new NativeFileChooserConfiguration();
        configuration.title = "Open a platformer .properties map";
        configuration.directory = Gdx.files.absolute(courseFolder().file().getAbsolutePath());
        configuration.nameFilter = (directory, name) -> name.endsWith(".properties");
        game.getFileChooser().chooseFile(configuration, new NativeFileChooserCallback() {
            /** Queues the chosen file for loading on the application thread. */
            @Override
            public void onFileChosen(FileHandle file) {
                Gdx.app.postRunnable(() -> openLevel(file));
            }

            /** Leaves the current menu unchanged when selection is cancelled. */
            @Override
            public void onCancellation() { }

            /** Passes chooser failures to the menu status label. */
            @Override
            public void onError(Exception exception) {
                Gdx.app.postRunnable(() -> showError(exception));
            }
        });
    }

    /** Validates the map before changing screens and releasing menu resources. */
    private void openLevel(FileHandle file) {
        if (game.getScreen() != this) return;
        LevelMap level;
        try (var reader = file.reader("UTF-8")) {
            level = LevelMap.read(reader);
        } catch (IOException | RuntimeException exception) {
            showError(exception);
            return;
        }
        game.setScreen(new GameScreen(game, level, file.nameWithoutExtension()));
        dispose();
    }

    /** Logs a loading failure and displays it if the menu is still active. */
    private void showError(Exception exception) {
        Gdx.app.error("Last Signal", "Could not open level", exception);
        if (game.getScreen() == this) status.setText(exception.getMessage());
    }

    /** Finds the course directory for the current working directory. */
    private static FileHandle courseFolder() {
        FileHandle folder = Gdx.files.internal("assets/worlds");
        return folder.isDirectory() ? folder : Gdx.files.internal("worlds");
    }

    /** Lists maps alphabetically, omitting the separately listed demo. */
    private void addFiles(Table table, FileHandle[] files, String skip) {
        Arrays.sort(files, Comparator.comparing(FileHandle::name));
        for (FileHandle file : files) {
            if (!file.name().equals(skip)) button(table, file.nameWithoutExtension(), () -> openLevel(file));
        }
    }

    /** Advances and draws the menu stage. */
    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.12f, 0.12f, 0.18f, 1f);

        stage.act(Math.min(Gdx.graphics.getDeltaTime(), 1f / 30f));
        stage.draw();
    }

    /** Centers the menu viewport after a resize. */
    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    /** Connects stage input and starts the menu track. */
    @Override
    public void show() {
        audio.play();
        Gdx.input.setInputProcessor(stage);
        stage.getViewport().update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    /** Stops menu playback and releases input focus. */
    @Override
    public void hide() {
        audio.stop();
        Gdx.input.setInputProcessor(null);
    }

    /** Disposes menu resources while retaining the shared batch. */
    @Override
    public void dispose() {
        assets.dispose();
        stage.dispose();
    }
}
