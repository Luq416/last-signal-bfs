package de.tum.cit.fop.platformer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayDeque;

/** Short-lived presentation effects that never change the player's hitbox or the simulation. */
final class PlayerEffects {
    /** A sampled pose that fades independently of the player's next movement. */
    private record Echo(float x, float y, boolean right, float time) { }

    private static final float TRAIL_LIFETIME = 0.15f;
    private static final float SHAKE_TIME = 0.20f;
    private static final float RECOIL_TIME = 0.16f;
    private final SpriteBatch batch;
    private final Texture pixel;
    private final ArrayDeque<Echo> trail = new ArrayDeque<>();
    private float time;
    private float hitAge = 1;
    private float finishAge;
    private float burstX;
    private float burstY;

    /** Borrows the white pixel and listens only to this level's events. */
    PlayerEffects(SpriteBatch batch, Texture pixel, GameEvents events) {
        this.batch = batch;
        this.pixel = pixel;
        events.listen(this::onEvent);
    }

    /** Clears stale trail positions on teleport and starts a fresh hit animation on damage. */
    private void onEvent(GameEvent event) {
        if (event == GameEvent.LIFE_LOST || event == GameEvent.RESTARTED) {
            trail.clear();
            finishAge = 0;
            hitAge = event == GameEvent.LIFE_LOST ? 0 : 1;
        }
    }

    /** Returns a small decaying camera displacement, with a different frequency per axis. */
    float shake(float frequency) {
        float strength = Math.max(0, 1 - hitAge / SHAKE_TIME);
        return (float) Math.cos(hitAge * frequency) * 0.065f * strength;
    }

    /** Draws the trail, shield, blinking courier and damage sparks in world coordinates. */
    void draw(GameObject.Painter painter, GameWorld world, double alpha, float delta) {
        Player player = world.player();
        float x = (float) (player.renderX(alpha) + player.width / 2);
        float y = (float) player.renderY(alpha);
        while (!trail.isEmpty() && time - trail.getFirst().time >= TRAIL_LIFETIME) trail.removeFirst();
        for (Echo pose : trail) {
            float opacity = 0.58f * (1 - (time - pose.time) / TRAIL_LIFETIME);
            batch.setColor(0.35f, 0.95f, 1, opacity);
            painter.technician(PlayerAnimator.Pose.DASH, 0, pose.right, pose.x, pose.y);
        }
        if (world.running() && player.dashing() && (trail.isEmpty() || time - trail.getLast().time >= 0.025f)) {
            trail.addLast(new Echo(x, y, player.facing() > 0, time));
        }
        if (world.shielded() && !world.finished()) drawShield(x, y + 0.45f);
        if (hitAge == 0) {
            burstX = x;
            burstY = y + 0.45f;
        }
        if (hitAge < 0.5f) drawSparks();
        float tint = hitAge < 1 && !world.finished() ? 0.16f : 1;
        batch.setColor(1, tint, tint, world.playerVisible() ? 1 : 0.32f);
        if (world.finished()) {
            PlayerAnimator.drawFinish(painter, world.reachedExit(), x, y, finishAge);
            finishAge += delta;
        } else if (world.lives() == 0 || (hitAge < RECOIL_TIME && !player.dashing())) {
            painter.technician(PlayerAnimator.Pose.HURT, 0, player.facing() > 0, x, y);
        } else {
            player.draw(painter, alpha);
        }
        batch.setColor(Color.WHITE);
        time += delta;
        hitAge += delta;
    }

    /** Outlines the courier so the remaining shield charge can be seen during a jump. */
    private void drawShield(float x, float y) {
        batch.setColor(0.32f, 0.92f, 1, 0.85f);
        for (int i = 0; i < 36; i++) {
            double angle = i * Math.PI / 18;
            float dx = (float) Math.cos(angle) * 0.57f;
            float dy = (float) Math.sin(angle) * 0.57f;
            batch.draw(pixel, x + dx - 0.04f, y + dy - 0.04f, 0.08f, 0.08f);
        }
    }

    /** Sends alternating red and gold particles out from the visible respawn location. */
    private void drawSparks() {
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8;
            float radius = 0.25f + hitAge * (2 + i % 3);
            float dx = (float) Math.cos(angle) * radius;
            float dy = (float) Math.sin(angle) * radius - 3 * hitAge * hitAge;
            batch.setColor(1, i % 2 == 0 ? 0.24f : 0.72f, 0.15f, 1 - hitAge * 2);
            batch.draw(pixel, burstX + dx, burstY + dy, 0.1f, 0.1f);
        }
    }
}
