package de.tum.cit.fop.platformer;

/** Converts player intent into ordinary jumps, buffered jumps and ledge grace. */
final class Player extends Actor {
    private static final int JUMP_BUFFER_STEPS = (int) Math.round(0.10 / PlatformMotion.STEP);
    private static final int COYOTE_STEPS = (int) Math.round(0.08 / PlatformMotion.STEP);
    private int direction;
    private int jumpBuffer;
    private int coyoteSteps;
    private boolean dropPending;

    /** Creates a right-facing courier with no buffered input. */
    Player(LevelMap level, LevelMap.Cell cell) {
        super(level, cell, Sprite.PLAYER_IDLE, Sprite.PLAYER_STRIDE);
    }

    /** Preserves one-shot input across frames without a physics step. */
    void input(int direction, boolean jump, boolean drop) {
        this.direction = direction;
        if (jump) jumpBuffer = JUMP_BUFFER_STEPS;
        dropPending |= drop;
    }

    /** Consumes jump and drop requests once and advances the grace periods. */
    @Override
    void update(LevelMap level, GameEvents events) {
        boolean wasGrounded = body.grounded;
        boolean jump = jumpBuffer > 0 && (wasGrounded || coyoteSteps > 0);
        if (jump) {
            body.startJump();
            events.emit(GameEvent.JUMPED);
            jumpBuffer = 0;
        } else if (jumpBuffer > 0) {
            jumpBuffer--;
        }
        boolean moved = move(level, direction, dropPending && !jump);
        animate(moved ? direction : 0);

        // Only walking off an edge grants a late jump.
        if (jump || dropPending || body.grounded) coyoteSteps = 0;
        else if (wasGrounded) coyoteSteps = COYOTE_STEPS;
        else if (coyoteSteps > 0) coyoteSteps--;
        dropPending = false;
    }
}
