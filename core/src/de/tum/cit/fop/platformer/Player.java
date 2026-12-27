package de.tum.cit.fop.platformer;

import java.util.Set;

/** Handles jumps, ledge grace and short, collision-limited bursts of horizontal speed. */
final class Player extends Actor {
    PlayerAnimator animator = new PlayerAnimator();
    static final int DASH_COOLDOWN = PlatformMotion.HZ;
    private static final int DASH_DURATION = (int) Math.round(0.15 / PlatformMotion.STEP);
    private static final double DASH_FACTOR = 3;
    private static final double SPEED_FACTOR = 1.5;
    private static final int JUMP_BUFFER_STEPS = (int) Math.round(0.10 / PlatformMotion.STEP);
    private static final int COYOTE_STEPS = (int) Math.round(0.08 / PlatformMotion.STEP);
    private int direction;
    int jumpBuffer;
    int coyoteSteps;
    private boolean dropPending;
    int dashDirection;
    int dashRemaining;
    int cooldown;
    private boolean doubleJump;
    boolean airJumpUsed;
    private boolean longDash;

    /** Applies acquired upgrades without refilling an already spent air jump. */
    void equip(Set<Reward> rewards) {
        doubleJump = rewards.contains(Reward.DOUBLE_JUMP);
        longDash = rewards.contains(Reward.LONG_DASH);
    }

    /** Creates a right-facing technician with no buffered input. */
    Player(LevelMap level, LevelMap.Cell cell) {
        super(level, cell);
    }

    /** Locks the direction at takeoff and ignores new requests during cooldown. */
    void input(int direction, boolean jump, boolean drop, boolean dash, GameEvents events) {
        this.direction = direction;
        if (jump) jumpBuffer = JUMP_BUFFER_STEPS;
        dropPending |= drop;
        if (dash && cooldown == 0) {
            dashDirection = direction == 0 ? facing() : direction;
            dashRemaining = longDash ? DASH_DURATION * 3 / 2 : DASH_DURATION;
            cooldown = DASH_COOLDOWN;
            events.emit(GameEvent.DASHED);
        }
    }

    /** Returns the number of fixed steps until another dash is available. */
    int cooldown() {
        return cooldown;
    }

    /** Reports whether the burst is still propelling the technician. */
    boolean dashing() {
        return dashRemaining > 0;
    }

    /** Applies the burst or running multiplier without changing jump or gravity rules. */
    void update(LevelMap level, GameEvents events, boolean boosted) {
        boolean wasGrounded = body.grounded;
        if (wasGrounded) airJumpUsed = false;
        boolean groundJump = wasGrounded || coyoteSteps > 0;
        boolean jump = jumpBuffer > 0 && (groundJump || (doubleJump && !airJumpUsed));
        if (jump) {
            if (!groundJump) airJumpUsed = true;
            body.startJump();
            events.emit(GameEvent.JUMPED);
            jumpBuffer = 0;
        } else if (jumpBuffer > 0) {
            jumpBuffer--;
        }
        int heading = dashing() ? dashDirection : direction;
        double factor = dashing() ? DASH_FACTOR : boosted ? SPEED_FACTOR : 1;
        boolean moved = move(level, heading * factor, dropPending && !jump);
        if (!wasGrounded && body.grounded) events.emit(GameEvent.LANDED);
        face(moved ? heading : 0);
        animator.step(body, wasGrounded, moved && heading != 0, dashing(), factor);
        if (dashing()) dashRemaining = body.blocked ? 0 : dashRemaining - 1;
        if (cooldown > 0) cooldown--;

        // Only walking off an edge grants a late jump.
        if (jump || dropPending || body.grounded) coyoteSteps = 0;
        else if (wasGrounded) coyoteSteps = COYOTE_STEPS;
        else if (coyoteSteps > 0) coyoteSteps--;
        dropPending = false;
    }

    /** Draws the technician using the same interpolated feet as the camera. */
    @Override
    void draw(Painter painter, double alpha) {
        animator.draw(painter, facing() > 0, renderX(alpha) + width / 2, renderY(alpha));
    }
}
