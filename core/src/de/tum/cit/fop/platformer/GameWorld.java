package de.tum.cit.fop.platformer;

import java.util.ArrayList;
import java.util.List;

/** Runs one level's rules without requiring graphics, input devices or sound. */
final class GameWorld implements GameObject.Contacts {
    /** Input sampled for a frame, consumed only when a simulation step runs. */
    interface Controls {
        /** Returns the held horizontal direction for every step in this frame. */
        int direction();

        /** Consumes one queued jump press. */
        boolean takeJump();

        /** Consumes one queued drop press. */
        boolean takeDrop();
    }

    private final LevelMap level;
    private final GameEvents events;
    private final RespawnProtection protection = new RespawnProtection();
    private final List<TileObject> tiles = new ArrayList<>();
    private final List<Trigger> triggers = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private Player player;
    private int lives;
    private boolean hasKey;
    private boolean finished;
    private boolean damaged;
    private double elapsed;

    /** Creates the initial session and connects protection to respawn events. */
    GameWorld(LevelMap level, GameEvents events) {
        this.level = level;
        this.events = events;
        events.listen(protection::onEvent);
        restart();
    }

    /** Restores all keys, actors and lives in the original map order. */
    void restart() {
        elapsed = 0;
        lives = 3;
        hasKey = false;
        finished = false;
        damaged = false;
        player = GameObjectFactory.player(level);
        tiles.clear();
        triggers.clear();
        enemies.clear();
        for (LevelMap.Tile tile : level.tiles()) {
            GameObject object = GameObjectFactory.create(level, tile);
            if (object instanceof TileObject terrain) tiles.add(terrain);
            if (object instanceof Trigger trigger) triggers.add(trigger);
            if (object instanceof Enemy enemy) enemies.add(enemy);
        }
        events.emit(GameEvent.RESTARTED);
    }

    /** Runs complete fixed steps and returns the interpolation fraction for drawing. */
    double advance(float delta, Controls controls) {
        if (running()) elapsed += Math.min(delta, 0.1);
        while (elapsed >= PlatformMotion.STEP && running()) {
            step(controls.direction(), controls.takeJump(), controls.takeDrop());
            elapsed -= PlatformMotion.STEP;
        }
        return running() ? elapsed / PlatformMotion.STEP : 1;
    }

    /** Moves the player, resolves tiles in map order, then advances the patrols. */
    void step(int direction, boolean jump, boolean drop) {
        if (!running()) return;
        player.input(direction, jump, drop);
        player.update(level, events);
        if (player.y() < -2) {
            loseLife();
            return;
        }
        for (Trigger trigger : triggers) {
            trigger.checkContact(player, this);
            if (finished || damaged) break;
        }
        if (!finished && !damaged) {
            for (Enemy enemy : enemies) {
                enemy.update(level, events);
                enemy.checkContact(player, this);
                if (damaged) break;
            }
        }
        protection.advance();
        if (damaged) loseLife();
    }

    /** Turns the relay on when an uncollected key is touched. */
    @Override
    public void collectKey() {
        hasKey = true;
        events.emit(GameEvent.KEY_COLLECTED);
    }

    /** Completes the level only after a pickup. */
    @Override
    public void tryExit() {
        if (!hasKey) return;
        finished = true;
        events.emit(GameEvent.LEVEL_COMPLETED);
    }

    /** Defers the reset until contact iteration is complete. */
    @Override
    public void hit() {
        damaged = !protection.active();
    }

    /** Preserves collected keys but resets all moving objects after a death. */
    private void loseLife() {
        damaged = false;
        lives--;
        events.emit(GameEvent.LIFE_LOST);
        if (lives == 0) {
            events.emit(GameEvent.GAME_OVER);
            return;
        }
        player = GameObjectFactory.player(level);
        enemies.replaceAll(enemy -> GameObjectFactory.enemy(level, enemy.spawn));
        events.emit(GameEvent.RESPAWNED);
    }

    /** Returns the current player, including after a respawn. */
    Player player() {
        return player;
    }

    /** Returns terrain in back-to-front drawing order. */
    Iterable<TileObject> tiles() {
        return tiles;
    }

    /** Returns the patrols in simulation order. */
    Iterable<Enemy> enemies() {
        return enemies;
    }

    /** Reports whether the courier should be drawn during blinking. */
    boolean playerVisible() {
        return finished || protection.visible();
    }

    /** Reports whether the simulation accepts another step. */
    boolean running() {
        return lives > 0 && !finished;
    }

    /** Returns the remaining number of lives. */
    int lives() {
        return lives;
    }

    /** Reports whether a key has been collected. */
    boolean hasKey() {
        return hasKey;
    }

    /** Reports whether the exit has been reached with a key. */
    boolean finished() {
        return finished;
    }
}
