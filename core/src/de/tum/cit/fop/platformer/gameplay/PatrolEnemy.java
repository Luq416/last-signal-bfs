package de.tum.cit.fop.platformer.gameplay;

import de.tum.cit.fop.platformer.level.LevelMap;
import de.tum.cit.fop.platformer.object.Enemy;

/** Movement state and patrol rules for a level's enemy. */
public final class PatrolEnemy {
    private final Enemy spawn;
    private final PlatformMotion body;
    private int direction = 1;
    private boolean walkingTick;

    /** Creates the actor from its placement in the level. */
    PatrolEnemy(Enemy spawn) {
        this.spawn = spawn;
        body = new PlatformMotion(spawn.x() + 0.15, spawn.y(), false);
    }

    /** Moves at half the player's pace and turns at a wall or an edge. */
    void step(LevelMap level) {
        if (body.grounded() && blockedAhead(level, direction)) direction = -direction;
        walkingTick = !walkingTick;
        body.step(level, walkingTick && !blockedAhead(level, direction) ? direction : 0, false, false);
    }

    /** Checks the leading tile and its support before taking a step. */
    private boolean blockedAhead(LevelMap level, int heading) {
        double leadingEdge = heading > 0 ? body.x() + PlatformMotion.WIDTH + 0.12 : body.x() - 0.12;
        int column = (int) Math.floor(leadingEdge);
        int row = (int) Math.floor(body.y());
        return level.isSolid(column, row) || !level.supportsLanding(column, row - 1);
    }

    /** Checks contact with the player. */
    boolean touches(PlatformMotion player) {
        return body.touches(player);
    }

    /** Returns the map object that defines the enemy's contact event. */
    Enemy spawn() {
        return spawn;
    }

    /** Returns the actor's horizontal position for drawing. */
    public double x() {
        return body.x();
    }

    /** Returns the actor's vertical position for drawing. */
    public double y() {
        return body.y();
    }
}
