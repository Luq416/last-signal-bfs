package de.tum.cit.fop.platformer;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import games.spooky.gdx.nativefilechooser.desktop.DesktopFileChooser;

public class DesktopLauncher {

    private DesktopLauncher() {
    }

    @SuppressWarnings("ResultOfObjectAllocationIgnored")
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("2D Platformer");

        Graphics.DisplayMode displayMode = Lwjgl3ApplicationConfiguration.getDisplayMode();
        config.setWindowedMode(
                Math.round(0.8f * displayMode.width),
                Math.round(0.8f * displayMode.height)
        );
        config.setHdpiMode(HdpiMode.Pixels);
        config.useVsync(true);
        config.setForegroundFPS(60);

        new Lwjgl3Application(new PlatformerGame(new DesktopFileChooser()), config);
    }
}