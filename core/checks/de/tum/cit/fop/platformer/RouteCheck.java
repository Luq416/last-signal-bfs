package de.tum.cit.fop.platformer;

import de.tum.cit.fop.platformer.BfsLevelGenerator.Platform;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;

/** Plays generated routes with ordinary movement after saving and reloading the map. */
final class RouteCheck {
    /** Prevents construction of this test helper. */
    private RouteCheck() { }

    /** Runs each seed in a fresh world and identifies the failing map on error. */
    static void verifySeeds(int count) throws IOException {
        for (int seed = 0; seed < count; seed++) {
            BfsLevelGenerator.Result result = BfsLevelGenerator.generate(seed);
            StringWriter file = new StringWriter();
            result.map().write(file);
            LevelMap level = LevelMap.read(new StringReader(file.toString()));
            GameWorld world = new GameWorld(level, new GameEvents());
            for (Platform target : result.route()) {
                approach(world, level, target);
                if (world.finished()) break;
                if (world.lives() != 3 || !target.supports(world.player().body)) {
                    throw new AssertionError("Seed " + seed + " missed " + target);
                }
            }
            if (!world.finished() || !world.hasKey() || world.lives() != 3) {
                throw new AssertionError("Seed " + seed + " did not finish with the key and all lives");
            }
        }
        System.out.println("Passed: " + count + " generated maps (seeds 0.." + (count - 1) + ")");
    }

    /** Walks to a marker or jumps to the next roof, with a timeout for unreachable targets. */
    private static void approach(GameWorld world, LevelMap level, Platform target) {
        PlatformMotion body = world.player().body;
        // A route may cross the final roof on the way back to a lower key.
        // Aim beside the lock on that visit, keeping the real landing check intact.
        int goal = target.middle();
        if (!world.exitOpen() && target.marker().equals(level.first(LevelMap.EXIT))) {
            goal = target.left();
        }
        for (int step = 0; step < 400 && world.running() && world.lives() == 3; step++) {
            int direction = steer(body, goal);
            if (target.supports(body) && direction == 0) return;
            boolean jump = body.grounded && !target.supports(body) && canLand(level, body, target, goal);
            world.step(direction, jump, false);
        }
    }

    /** Probes one grounded jump without moving the real player. */
    private static boolean canLand(LevelMap level, PlatformMotion body, Platform target, int goal) {
        PlatformMotion probe = new PlatformMotion(body.x, body.y, true);
        for (int step = 0; step < 180; step++) {
            probe.step(level, steer(probe, goal), step == 0, false);
            if (probe.grounded) return target.supports(probe);
        }
        return false;
    }

    /** Aims for the chosen cell and stops within one horizontal step. */
    private static int steer(PlatformMotion body, int goal) {
        double distance = goal + 0.5 - (body.x + PlatformMotion.WIDTH / 2);
        if (Math.abs(distance) < 0.044) return 0;
        return distance > 0 ? 1 : -1;
    }
}
