package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter;
import games.spooky.gdx.nativefilechooser.desktop.DesktopFileChooser;

/** Starts Last Signal using the LWJGL desktop backend. */
public class DesktopLauncher {

    /** Prevents construction of the launcher. */
    private DesktopLauncher() {
    }

    /** Opens a window scaled to the current desktop resolution. */
    @SuppressWarnings("ResultOfObjectAllocationIgnored")
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Last Signal");

        Graphics.DisplayMode displayMode = Lwjgl3ApplicationConfiguration.getDisplayMode();
        config.setWindowedMode(
                Math.round(0.8f * displayMode.width),
                Math.round(0.8f * displayMode.height)
        );
        config.setHdpiMode(HdpiMode.Pixels);
        config.useVsync(true);
        config.setForegroundFPS(60);

        PlatformerGame game = new PlatformerGame(new DesktopFileChooser());
        config.setWindowListener(new Lwjgl3WindowAdapter() {
            /** Also pause when another window receives focus without minimizing this one. */
            @Override
            public void focusLost() {
                game.pause();
            }
        });
        new Lwjgl3Application(game, config);
    }
}
