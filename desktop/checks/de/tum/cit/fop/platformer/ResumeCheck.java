package de.tum.cit.fop.platformer;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import java.nio.file.Path;

/** Reopens the previous flow check's checkpoint in a separate JVM. */
public final class ResumeCheck extends ApplicationAdapter {
    private final PlatformerGame game = new PlatformerGame(null);

    /** Uses only Gradle's isolated working directory. */
    public static void main(String[] args) {
        if (!Path.of("").toAbsolutePath().endsWith(Path.of("build", "flow-check", "run")))
            throw new IllegalStateException("Use :desktop:resumeCheck");
        if (!Path.of(System.getProperty("user.home")).equals(Path.of("account").toAbsolutePath()))
            throw new IllegalStateException("Use the isolated account configured by Gradle");
        var config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.disableAudio(true);
        new Lwjgl3Application(new ResumeCheck(), config);
    }

    /** Continues the saved lift ride and completes the restored run without posting a score. */
    @Override
    public void create() {
        game.create();
        Gdx.input.getInputProcessor().keyDown(Keys.ENTER);
        if (game.session == null || game.getScreen() != game.session) throw new AssertionError("Continue");
        var world = game.session.world;
        if (!world.cheated || !world.god || world.snapshot().ticks != 140 || world.player().body.standingOn == null)
            throw new AssertionError("Lost lift contact, elapsed time or practice status");
        game.session.render(1);
        world.tryExit(game.session.map.first(LevelMap.EXIT));
        game.session.render(0);
        var saved = new CampaignProgress(game.files.profile("progress.json"));
        if (!saved.warning().isEmpty() || saved.data.run.exitX < 0 || !saved.data.boards.isEmpty())
            throw new AssertionError("Restored practice run posted a score");
        System.out.println("Passed: separate JVM Continue, lift contact, practice flag and ranking exclusion");
        Gdx.app.exit();
    }

    /** Releases the game's shared assets. */
    @Override
    public void dispose() {
        game.dispose();
    }
}
