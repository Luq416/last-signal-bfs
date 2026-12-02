package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import de.tum.cit.fop.platformer.gameplay.LevelSession;
import de.tum.cit.fop.platformer.generation.BfsLevelGenerator;
import de.tum.cit.fop.platformer.level.Campaign;
import de.tum.cit.fop.platformer.level.LevelFiles;
import de.tum.cit.fop.platformer.level.LevelMap;
import de.tum.cit.fop.platformer.render.VisualAssets;
import de.tum.cit.fop.platformer.screen.GameScreen;
import de.tum.cit.fop.platformer.screen.MenuScreen;
import games.spooky.gdx.nativefilechooser.NativeFileChooser;
import java.io.IOException;
import java.util.concurrent.ThreadLocalRandom;

/** Owns shared resources and switches between the menu and gameplay. */
public final class PlatformerGame extends Game {
    private static final String UNLOCKED = "unlockedLevel";

    private final NativeFileChooser fileChooser;
    private LevelFiles files;
    private Preferences progress;
    private SpriteBatch batch;
    private Skin skin;

    /** Receives the native file chooser from the desktop launcher. */
    public PlatformerGame(NativeFileChooser fileChooser) {
        this.fileChooser = fileChooser;
    }

    /** Creates shared graphics resources and displays the menu. */
    @Override
    public void create() {
        batch = new SpriteBatch();
        skin = VisualAssets.createSkin();
        files = new LevelFiles();
        progress = Gdx.app.getPreferences("last-signal-campaign");
        showMenu();
    }

    /** Builds a new menu so newly saved maps appear in its list. */
    private void showMenu() {
        int unlocked = Math.max(0, Math.min(progress.getInteger(UNLOCKED), Campaign.size() - 1));
        replaceScreen(new MenuScreen(batch, skin, fileChooser, files, this::playLevel,
                this::playCampaign, unlocked, this::startEndless));
    }

    /** Starts playing a loaded map. */
    private void playLevel(LevelMap level, String name) {
        showLevel(level, name, LevelSession.STARTING_LIVES,
                new GameScreen.Progression("Level complete!", "Game over", null, null, null));
    }

    /** Loads the selected stage and unlocks the following one after its exit is reached. */
    private void playCampaign(int index) {
        boolean last = index == Campaign.size() - 1;
        try {
            LevelMap map = files.load(files.courseMap(Campaign.fileName(index)));
            showLevel(map, Campaign.title(index), LevelSession.STARTING_LIVES, new GameScreen.Progression(
                    last ? "Broadcast restored!" : "Level complete!", "Game over",
                    last ? null : () -> unlock(index + 1), last ? null : remaining -> playCampaign(index + 1), null));
        } catch (IOException | RuntimeException exception) {
            showLoadError(exception);
        }
    }

    /** Remembers the furthest reachable story level between launches. */
    private void unlock(int index) {
        if (index <= progress.getInteger(UNLOCKED)) return;
        progress.putInteger(UNLOCKED, index);
        try {
            progress.flush();
        } catch (RuntimeException exception) {
            Gdx.app.error("Last Signal", "Could not save campaign unlock", exception);
        }
    }

    /** Starts a new endless run with a fresh stock of lives. */
    private void startEndless() {
        playEndless(1, LevelSession.STARTING_LIVES);
    }

    /** Generates and saves the next round only when requested. */
    private void playEndless(long round, int lives) {
        long seed = ThreadLocalRandom.current().nextLong();
        try {
            LevelMap draft = BfsLevelGenerator.generate(seed, round);
            LevelMap map = files.load(files.saveEndless(draft, round, seed));
            String defeat = "Rounds cleared: " + (round - 1);
            showLevel(map, "Endless   Round " + round, lives, new GameScreen.Progression(
                    "Round complete!", defeat, null, remaining -> playEndless(round + 1, remaining),
                    this::startEndless));
        } catch (IOException | RuntimeException exception) {
            showLoadError(exception);
        }
    }

    /** Opens the gameplay screen using the same input and drawing code for every mode. */
    private void showLevel(LevelMap map, String name, int lives, GameScreen.Progression progression) {
        replaceScreen(new GameScreen(map, name, lives, batch, skin, this::showMenu, progression));
    }

    /** Keeps the current screen visible if the next map could not be opened. */
    private void showLoadError(Exception exception) {
        if (getScreen() instanceof MenuScreen menu) menu.showError(exception);
        else if (getScreen() instanceof GameScreen game) {
            Gdx.app.error("Last Signal", "Could not load level", exception);
            game.showLoadingError();
        }
    }

    /** Detaches and disposes the previous screen when it is replaced. */
    private void replaceScreen(Screen next) {
        Screen previous = getScreen();
        setScreen(next);
        if (previous != null) previous.dispose();
    }

    /** Disposes the active screen before releasing resources shared by screens. */
    @Override
    public void dispose() {
        replaceScreen(null);
        if (batch != null) batch.dispose();
        if (skin != null) {
            try {
                skin.dispose();
            } catch (RuntimeException exception) {
                Gdx.app.debug("Last Signal", "Could not dispose the shared skin", exception);
            }
        }
    }
}
