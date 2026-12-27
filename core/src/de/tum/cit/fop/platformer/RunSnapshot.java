package de.tum.cit.fop.platformer;

/** Data only. Actors and devices follow LevelMap's stable row and column order. */
final class RunSnapshot {
    int index, ticks, lives, score, fragments, keys, speed, grace, protection, connected, keyHint;
    int exitX = -1, exitY = -1;
    double elapsed;
    boolean shield, cheated, god;
    String filename, map;
    Body player;
    Body[] enemies;
    int[] panels, wires;
    boolean[] taken;
    Deck[] decks;

    /** Stores a moving surface on both sides of the interpolation interval. */
    static final class Deck {
        int phase;
        double previous, offset;
    }

    /** Holds motion plus the timers used by the particular actor type. */
    static final class Body {
        double x, y, previousX, previousY, verticalSpeed, walkTime;
        boolean right, grounded, airJumpUsed;
        int dropSteps, standing, boarding, direction, untilJump;
        int jumpBuffer, coyoteSteps, dashDirection, dashRemaining, cooldown;
        Enemy.State state;
        PlayerAnimator animation;

        /** Captures motion and references to this run's platforms by index. */
        static Body capture(Actor actor) {
            Body data = new Body();
            PlatformMotion body = actor.body;
            data.x = body.x;
            data.y = body.y;
            data.verticalSpeed = body.verticalSpeed;
            data.grounded = body.grounded;
            data.dropSteps = body.dropSteps;
            data.standing = body.standingOn == null ? -1 : body.decks.indexOf(body.standingOn);
            data.boarding = body.boardingLift == null ? -1 : body.decks.indexOf(body.boardingLift);
            data.previousX = actor.previousX;
            data.previousY = actor.previousY;
            data.right = actor.facingRight;
            if (actor instanceof Player p) {
                data.jumpBuffer = p.jumpBuffer;
                data.coyoteSteps = p.coyoteSteps;
                data.dashDirection = p.dashDirection;
                data.dashRemaining = p.dashRemaining;
                data.cooldown = p.cooldown;
                data.airJumpUsed = p.airJumpUsed;
                data.animation = p.animator.copy();
            } else if (actor instanceof Enemy enemy) {
                data.state = enemy.state;
                data.walkTime = enemy.walkTime;
                if (enemy instanceof PatrolEnemy patrol) data.direction = patrol.direction;
                if (enemy instanceof JumpEnemy jumper) data.untilJump = jumper.untilJump;
            }
            return data;
        }

        /** Reconnects contacts to fresh objects without simulating an extra step. */
        void apply(Actor actor) {
            PlatformMotion body = actor.body;
            body.x = x;
            body.y = y;
            body.verticalSpeed = verticalSpeed;
            body.grounded = grounded;
            body.dropSteps = dropSteps;
            body.standingOn = standing < 0 ? null : body.decks.get(standing);
            body.boardingLift = boarding < 0 ? null : body.decks.get(boarding);
            actor.previousX = previousX;
            actor.previousY = previousY;
            actor.facingRight = right;
            if (actor instanceof Player p) {
                p.jumpBuffer = jumpBuffer;
                p.coyoteSteps = coyoteSteps;
                p.dashDirection = dashDirection;
                p.dashRemaining = dashRemaining;
                p.cooldown = cooldown;
                p.airJumpUsed = airJumpUsed;
                p.animator = animation.copy();
            } else if (actor instanceof Enemy enemy) {
                enemy.state = state;
                enemy.walkTime = walkTime;
                if (enemy instanceof PatrolEnemy patrol) patrol.direction = direction;
                if (enemy instanceof JumpEnemy jumper) jumper.untilJump = untilJump;
            }
        }
    }
}
