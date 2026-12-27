package de.tum.cit.fop.platformer;

import java.io.IOException;
import java.util.List;

/** Exercises the full jump arc, recovery prompts and the two mandatory dash gaps. */
final class ReleaseCheck implements GameWorld.Controls {
    private final GameWorld world;
    private double peak;
    private double landing;
    private int steps;
    private final boolean dash;

    /** Records exact physics positions even if a single frame contains several steps. */
    private ReleaseCheck(boolean dash) {
        GameEvents events = new GameEvents();
        world = new GameWorld(TextMap.parse(List.of("S............E", "##############")), events);
        events.listen(event -> {
            if (event == GameEvent.LANDED) landing = world.player().x();
        });
        this.dash = dash;
    }

    /** Samples the state before every step while holding right. */
    @Override
    public int direction() {
        peak = Math.max(peak, world.player().y());
        steps++;
        return 1;
    }

    /** Starts exactly one jump. */
    @Override
    public boolean takeJump() {
        return steps == 1;
    }

    /** Optionally combines the first jump with a dash. */
    @Override
    public boolean takeDash() {
        return dash && steps == 1;
    }

    /** Keeps the test character on the landing surface. */
    @Override
    public boolean takeDrop() {
        return false;
    }

    /** Measures apex height and horizontal travel until first landing in tiles. */
    private static void arc(boolean dash) {
        double height = 0;
        double distance = 0;
        for (int fps : new int[]{30, 60, 120, 144, 240}) {
            ReleaseCheck run = new ReleaseCheck(dash);
            double x = run.world.player().x();
            double y = run.world.player().y();
            for (int i = 0; i < fps; i++) run.world.advance(1f / fps, run);
            if (fps == 30) {
                height = run.peak - y;
                distance = run.landing - x;
            }
            if (run.steps != PlatformMotion.HZ || height < 2 || distance < (dash ? 5 : 4)
                    || run.peak - y != height || run.landing - x != distance) {
                throw new AssertionError("Jump changed at " + fps + " FPS");
            }
        }
        System.out.printf(java.util.Locale.ROOT, "30/60/120/144/240 FPS, dash=%s, height %.5f, distance %.5f%n",
                dash, height, distance);
    }

    /** Checks real collisions on both a respawn and a final loss. */
    private static void cause(String floor, String lane, DamageCause cause) {
        for (int lives : new int[]{1, 3}) {
            GameWorld world = new GameWorld(TextMap.parse(List.of(lane, floor)), new GameEvents());
            world.setLives(lives);
            for (int i = 0; i < 500 && world.lives() == lives; i++) {
                world.step(world.player().x() < 2.15 ? 1 : 0, false, false);
            }
            if (world.loss() != cause || world.lives() != lives - 1) throw new AssertionError("Cause " + cause);
            world.restart();
            if (world.loss() != null) throw new AssertionError("Stale cause");
        }
    }

    /** Samples early and late takeoffs without upgrades, starting 2.5 tiles from the lip. */
    private static void gap(String name, int edge) throws IOException {
        LevelMap map = ExtensionCheck.load(name);
        int wins = 0;
        int longest = 0;
        int streak = 0;
        for (int delay = 0; delay < 84; delay++) {
            GameWorld world = new GameWorld(map, new GameEvents());
            world.teleport(edge - 3, name.equals("skybridge") ? 4 : 6);
            for (int i = 0; i < delay + 103; i++) world.step(1, i == delay, false, i == delay);
            if (world.lives() == 3 && world.player().x() > edge + 4.3 && world.player().body.grounded) {
                wins++;
                longest = Math.max(longest, ++streak);
            } else streak = 0;
        }
        System.out.println(name + " gap: " + wins + "/84 takeoffs landed, longest window " + longest + " ticks");
        if (longest < 24) throw new AssertionError("Narrow dash window on " + name);
    }

    /** Starts at a lower landing or just beyond the key and escapes using one normal jump. */
    private static void recover(String name, int x, int y, int direction, int targetY) throws IOException {
        GameWorld world = new GameWorld(ExtensionCheck.load(name), new GameEvents());
        world.teleport(x, y);
        for (int step = 0; step < 105; step++) {
            world.step(step < 75 ? direction : 0, step == 0, false);
        }
        if (world.lives() != 3 || !world.player().body.grounded || world.player().y() < targetY
                || direction < 0 && !world.hasKey()) {
            throw new AssertionError("Recovery on " + name + " from " + x + "," + y
                    + " ended at " + world.player().x() + "," + world.player().y() + " lives " + world.lives());
        }
    }

    /** Runs the release checks without touching the player's profile. */
    static void verify() throws IOException {
        arc(false);
        arc(true);
        cause("#####", "S.^.E", DamageCause.SPIKES);
        cause("#####", "S.~.E", DamageCause.WIRE);
        cause("#####", "S.P.E", DamageCause.PATROL);
        cause("#####", "S.A.E", DamageCause.SENTRY);
        cause("#####", "S.J.E", DamageCause.JUMPER);
        cause("#...#", "S...E", DamageCause.FALL);
        System.out.println("Passed: six damage sources on respawn and game over");
        gap("skybridge", 23);
        gap("beacon", 47);
        recover("first-light", 5, 2, 0, 4);
        recover("first-light", 21, 2, 0, 4);
        recover("switchyard", 7, 2, 0, 4);
        recover("substation", 6, 2, 0, 4);
        recover("skybridge", 9, 2, 0, 4);
        recover("skybridge", 47, 5, -1, 7);
        System.out.println("Passed: five lower exits and return to the missed Skybridge key");
    }
}
