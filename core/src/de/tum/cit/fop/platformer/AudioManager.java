package de.tum.cit.fop.platformer;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import java.util.EnumMap;
import java.util.Map;

/** Switches a single active stream and mixes gameplay events at the current volume. */
final class AudioManager {
    /** One independent looping track for each playback context. */
    enum Scene { MENU, PLAY, PAUSE }

    private final Sound click;
    private final Music menu;
    private final Music pause;
    private final Music level;
    private final GameSettings settings;
    private Music active;
    private final Map<GameEvent, Sound> effects = new EnumMap<>(GameEvent.class);

    /** Opens the three tracks and all effects once for the lifetime of the game. */
    AudioManager(GameAssets assets, GameSettings settings) {
        this.settings = settings;
        menu = assets.music("menu.mp3");
        level = assets.music("background.mp3");
        pause = assets.music("standby.wav");
        pause.setLooping(true);
        menu.setLooping(true);
        level.setLooping(true);
        effects.put(GameEvent.JUMPED, assets.sound("jump"));
        effects.put(GameEvent.LIFE_LOST, assets.sound("hurt"));
        effects.put(GameEvent.KEY_COLLECTED, assets.sound("key"));
        effects.put(GameEvent.DOOR_OPENED, assets.sound("door"));
        effects.put(GameEvent.PANEL_OPENED, effects.get(GameEvent.DOOR_OPENED));
        effects.put(GameEvent.POWER_UP, assets.sound("powerup"));
        effects.put(GameEvent.FRAGMENT_COLLECTED, assets.sound("coin"));
        click = assets.sound("click");
        effects.put(GameEvent.SHIELD_BROKEN, click);
        effects.put(GameEvent.DASHED, effects.get(GameEvent.POWER_UP));
        effects.put(GameEvent.LEVEL_COMPLETED, assets.sound("win"));
        effects.put(GameEvent.GAME_OVER, assets.sound("gameover"));
    }

    /** Confirms an enabled menu action using the current effects volume. */
    void confirm() {
        if (settings.profile().effects > 0) click.play(settings.profile().effects / 160f, 1.25f, 0);
    }

    /** Plays a sound only if this transition has one. */
    void playEffect(GameEvent event) {
        Sound sound = effects.get(event);
        float gain = settings.profile().effects / 100f;
        if (gain == 0 || sound == null) return;
        if (event == GameEvent.DASHED) sound.play(gain * 0.72f, 1.65f, 0);
        else sound.play(gain);
    }

    /** Pauses the old track first and resumes the chosen one at its last position. */
    void select(Scene scene) {
        Music next = switch (scene) {
            case PLAY -> level;
            case PAUSE -> pause;
            case MENU -> menu;
        };
        if (next == active) return;
        if (active != null) active.pause();
        active = next;
        volume();
        active.play();
    }

    /** Applies a music adjustment without restarting the current track. */
    void volume() {
        if (active != null) active.setVolume(settings.profile().music / 100f);
    }
}
