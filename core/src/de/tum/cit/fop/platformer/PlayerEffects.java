package de.tum.cit.fop.platformer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayDeque;

/** Short-lived presentation effects that never change the player's hitbox or the simulation. */
final class PlayerEffects {
    /** A sampled pose that fades independently of the player's next movement. */
    private record Echo(float x, float y, boolean right, float time) { }

    /** A burst anchored where the physics event occurred, independent of later movement. */
    private record Burst(float x, float y, float start, boolean dust) { }

    private final ArrayDeque<Burst> bursts = new ArrayDeque<>();
    private final GameSettings settings;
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
    PlayerEffects(SpriteBatch batch, Texture pixel, GameEvents events, GameWorld world, GameSettings settings) {
        this.batch = batch;
        this.pixel = pixel;
        this.settings = settings;
        events.listen(event -> onEvent(event, world.player()));
    }

    /** Samples the current feet on landing and the center on a successful pickup. */
    private void onEvent(GameEvent event, Player player) {
        if (event == GameEvent.LANDED || event == GameEvent.KEY_COLLECTED
                || event == GameEvent.FRAGMENT_COLLECTED || event == GameEvent.POWER_UP) {
            boolean dust = event == GameEvent.LANDED;
            bursts.add(new Burst((float) (player.x() + player.width / 2),
                    (float) player.y() + (dust ? 0 : 0.5f), time, dust));
        }
        if (event == GameEvent.LIFE_LOST || event == GameEvent.RESTARTED) {
            trail.clear();
            bursts.clear();
            finishAge = 0;
            hitAge = event == GameEvent.LIFE_LOST ? 0 : 1;
        }
    }

    /** Returns a small decaying camera displacement, with a different frequency per axis. */
    float shake(float frequency) {
        if (!settings.profile().screenShake) return 0;
        float strength = Math.max(0, 1 - hitAge / SHAKE_TIME);
        return (float) Math.cos(hitAge * frequency) * 0.065f * strength;
    }

    /** Renders all particles and echoes behind solid tiles, live wires, spikes and enemies. */
    void backdrop(GameObject.Painter painter, GameWorld world, double alpha, float delta) {
        Player player = world.player();
        float x = (float) (player.renderX(alpha) + player.width / 2);
        float y = (float) player.renderY(alpha);
        boolean steady = settings.profile().reduceFlashes;
        bursts.removeIf(b -> time - b.start >= (b.dust ? 0.24f : 0.42f));
        for (Burst burst : bursts) particles(burst, steady);
        if (steady) trail.clear();
        while (!trail.isEmpty() && time - trail.getFirst().time >= TRAIL_LIFETIME) trail.removeFirst();
        for (Echo pose : trail) {
            float opacity = 0.58f * (1 - (time - pose.time) / TRAIL_LIFETIME);
            batch.setColor(0.35f, 0.95f, 1, opacity);
            painter.technician(PlayerAnimator.Pose.DASH, 0, pose.right, pose.x, pose.y);
        }
        if (!steady && delta > 0 && world.running() && player.dashing() && (trail.isEmpty() || time - trail.getLast().time >= 0.025f)) {
            trail.addLast(new Echo(x, y, player.facing() > 0, time));
        }
        if (world.shielded() && !world.finished()) drawShield(x, y + 0.45f);
        if (hitAge == 0) {
            burstX = x;
            burstY = y + 0.45f;
        }
        if (!steady && hitAge < 0.5f) drawSparks();
        batch.setColor(Color.WHITE);
    }

    /** Sends two low fans of dust outward or a small ring of gold sparks upward. */
    private void particles(Burst burst, boolean steady) {
        float t = (time - burst.start) / (burst.dust ? 0.24f : 0.42f);
        int count = steady ? 4 : 8;
        float size = (burst.dust ? 0.14f : 0.10f) * (1 - 0.55f * t);
        for (int i = 0; i < count; i++) {
            float dx;
            float dy;
            if (burst.dust) {
                dx = (i % 2 == 0 ? 1 : -1) * (0.22f + t * (0.48f + i / 2 * 0.21f));
                dy = (0.52f + i % 3 * 0.34f) * t * (1 - t);
                batch.setColor(1, 0.85f, 0.66f, 0.94f * (1 - t));
            } else {
                double angle = 2 * Math.PI * i / count;
                dx = (float) Math.cos(angle) * (0.32f + t * 0.43f);
                dy = (float) Math.sin(angle) * (0.38f + t * 0.35f) + t * 0.7f;
                batch.setColor(1, 0.84f, 0.38f, 1 - t);
            }
            batch.draw(pixel, burst.x + dx - size / 2, burst.y + dy, size, size);
        }
    }

    /** Draws the player last. With reduced flashes, the protected character stays fully visible. */
    void draw(GameObject.Painter painter, GameWorld world, double alpha, float delta) {
        Player player = world.player();
        float x = (float) (player.renderX(alpha) + player.width / 2);
        float y = (float) player.renderY(alpha);
        boolean steady = settings.profile().reduceFlashes;
        float tint = hitAge < 1 && !world.finished() ? (steady ? 0.72f : 0.16f) : 1;
        batch.setColor(1, tint, tint, steady || world.playerVisible() ? 1 : 0.32f);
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

    /** Outlines the technician so the remaining shield charge can be seen during a jump. */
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
