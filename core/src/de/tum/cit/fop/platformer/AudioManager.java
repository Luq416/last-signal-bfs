package de.tum.cit.fop.platformer;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import java.util.EnumMap;
import java.util.Map;

/** Controls playback while the screen's GameAssets owns the audio resources. */
final class AudioManager {
    private final Music music;
    private final Map<GameEvent, Sound> effects = new EnumMap<>(GameEvent.class);

    /** Opens the looping track for one screen. */
    AudioManager(GameAssets assets, String track) {
        music = assets.music(track);
    }

    /** Loads the level track and subscribes its effects once for this session. */
    AudioManager(GameAssets assets, GameEvents events) {
        this(assets, "background");
        effects.put(GameEvent.JUMPED, assets.sound("jump"));
        effects.put(GameEvent.LIFE_LOST, assets.sound("hurt"));
        effects.put(GameEvent.KEY_COLLECTED, assets.sound("key"));
        effects.put(GameEvent.DOOR_OPENED, assets.sound("door"));
        effects.put(GameEvent.POWER_UP, assets.sound("powerup"));
        effects.put(GameEvent.FRAGMENT_COLLECTED, assets.sound("coin"));
        effects.put(GameEvent.SHIELD_BROKEN, assets.sound("click"));
        effects.put(GameEvent.DASHED, effects.get(GameEvent.POWER_UP));
        effects.put(GameEvent.LEVEL_COMPLETED, assets.sound("win"));
        effects.put(GameEvent.GAME_OVER, assets.sound("gameover"));
        events.listen(this::playEffect);
    }

    /** Plays a sound only if this transition has one. */
    private void playEffect(GameEvent event) {
        Sound sound = effects.get(event);
        if (event == GameEvent.DASHED) sound.play(0.36f, 1.65f, 0);
        else if (sound != null) sound.play(0.5f);
    }

    /** Starts the screen's music. */
    void play() {
        music.setLooping(true);
        music.setVolume(0.25f);
        music.play();
    }

    /** Stops playback when the screen is hidden. */
    void stop() {
        music.stop();
    }
}
