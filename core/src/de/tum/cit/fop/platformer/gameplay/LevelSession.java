package de.tum.cit.fop.platformer.gameplay;

import de.tum.cit.fop.platformer.level.LevelMap;
import de.tum.cit.fop.platformer.object.Enemy;
import de.tum.cit.fop.platformer.object.GameObject;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Tracks a single attempt at a level without depending on the graphics library. */
public final class LevelSession {
    public static final int STARTING_LIVES = 3;

    private final LevelMap level;
    private final int startingLives;
    private final LevelMap.Cell entry;
    private final List<GameObject> interactiveObjects;
    private final boolean requiresKey;
    private final Set<GameObject> collected = new HashSet<>();
    private List<PatrolEnemy> enemies;
    private PlatformMotion player;
    private boolean hasKey;
    private boolean finished;
    private int lives;

    /** Starts a session at the entrance of the given level. */
    public LevelSession(LevelMap level) {
        this(level, STARTING_LIVES);
    }

    /** Starts a session with the lives carried over from a previous round. */
    public LevelSession(LevelMap level, int startingLives) {
        this.level = level;
        this.startingLives = startingLives;
        entry = level.first(GameObject.ENTRY);
        interactiveObjects = level.objects().stream()
                .filter(object -> object.contact() != GameObject.Contact.NONE && !(object instanceof Enemy))
                .toList();
        requiresKey = interactiveObjects.stream().anyMatch(object -> object.contact() == GameObject.Contact.COLLECT_KEY);
        restart();
    }

    /** Resets lives, enemies, and collected objects to start a new attempt. */
    public void restart() {
        lives = startingLives;
        hasKey = false;
        finished = false;
        collected.clear();
        enemies = level.objects().stream().filter(Enemy.class::isInstance)
                .map(Enemy.class::cast).map(PatrolEnemy::new).toList();
        placeAtEntrance();
    }

    /** Advances the player and enemies, then applies contact events for this step. */
    public void step(int direction, boolean jump, boolean drop) {
        if (lives == 0 || finished) return;
        player.step(level, direction, jump, drop, exitLocked());
        if (player.y() < -2) {
            loseLife();
            return;
        }
        for (GameObject object : interactiveObjects) {
            if (player.touches(object) && applyContact(object)) return;
        }
        for (PatrolEnemy enemy : enemies) {
            enemy.step(level);
            if (enemy.touches(player) && applyContact(enemy.spawn())) return;
        }
    }

    /** Applies contact and reports whether the current simulation step should end. */
    private boolean applyContact(GameObject object) {
        switch (object.contact()) {
            case COLLECT_KEY -> {
                if (collected.add(object)) hasKey = true;
            }
            case REACH_EXIT -> {
                finished = !exitLocked();
                return finished;
            }
            case DAMAGE -> {
                loseLife();
                return true;
            }
            case NONE -> { }
        }
        return false;
    }

    /** Moves the player back to the stored entrance. */
    private void placeAtEntrance() {
        boolean onFloor = level.supportsLanding(entry.x(), entry.y() - 1);
        player = new PlatformMotion(entry.x() + 0.15, entry.y(), onFloor);
    }

    /** Deducts one life and respawns the player if another attempt remains. */
    private void loseLife() {
        lives--;
        if (lives > 0) placeAtEntrance();
    }

    /** Returns the map for the renderer. */
    public LevelMap level() {
        return level;
    }

    /** Returns the player's horizontal position. */
    public double playerX() {
        return player.x();
    }

    /** Returns the player's vertical position. */
    public double playerY() {
        return player.y();
    }

    /** Returns the actors currently patrolling the level. */
    public List<PatrolEnemy> enemies() {
        return enemies;
    }

    /** Reports whether a collectible should disappear from the level. */
    public boolean isCollected(GameObject object) {
        return collected.contains(object);
    }

    /** Reports whether the player has collected a key. */
    public boolean hasKey() {
        return hasKey;
    }

    /** Indicates whether an exit should block the player until the key is found. */
    public boolean exitLocked() {
        return requiresKey && !hasKey;
    }

    /** Reports whether the player reached the exit with a key. */
    public boolean finished() {
        return finished;
    }

    /** Returns the remaining lives. */
    public int lives() {
        return lives;
    }
}
