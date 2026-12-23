package de.tum.cit.fop.platformer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import static de.tum.cit.fop.platformer.LevelMap.*;

/** Replays each authored route with production collisions and clocks, without moving any objects by hand. */
final class CampaignCheck {
    /** Contains only executable checks. */
    private CampaignCheck() { }

    /** Validates each file and its locked-to-open transition. */
    static void verify() throws IOException {
        for (Campaign site : Campaign.values()) {
            LevelMap map;
            try (var reader = Files.newBufferedReader(Path.of("assets/worlds", site.file + ".properties"))) {
                map = LevelMap.read(reader);
            }
            for (int id : new int[]{ENTRY, EXIT, KEY}) {
                Cell cell = map.first(id);
                if (map.count(id) != 1 || !(map.isSolid(cell.x(), cell.y() - 1)
                        || map.idAt(cell.x(), cell.y() - 1) == PLATFORM)) throw new AssertionError(site + " marker " + cell);
            }
            for (int y = 0; y < map.height(); y++) {
                if (map.idAt(0, y) != BORDER || map.idAt(map.width() - 1, y) != BORDER) {
                    throw new AssertionError("Open side at " + y);
                }
            }
            if (site.ordinal() < Campaign.SKYBRIDGE.ordinal() && !LevelChecker.check(map).reachable()) {
                throw new AssertionError("Expected a basic route on " + site);
            }
            GameEvents events = new GameEvents();
            List<GameEvent> log = new ArrayList<>();
            events.listen(log::add);
            GameWorld world = new GameWorld(map, events);
            if (world.exitOpen()) throw new AssertionError("Unlocked start");
            play(site, world);
            if (world.owns(Reward.DOUBLE_JUMP) || world.owns(Reward.LONG_DASH)) {
                throw new AssertionError("Baseline replay picked up an upgrade");
            }
            GameWorld upgraded = new GameWorld(map, new GameEvents());
            upgraded.unlock(Reward.DOUBLE_JUMP);
            upgraded.unlock(Reward.LONG_DASH);
            play(site, upgraded);
            if (upgraded.lives() < world.lives()) throw new AssertionError("Upgrade penalty on " + site);
            if (log.contains(GameEvent.DASHED) != (site == Campaign.SKYBRIDGE || site == Campaign.BEACON)
                    || log.contains(GameEvent.LIFE_LOST) || !log.contains(GameEvent.DOOR_OPENED)
                    || log.indexOf(GameEvent.KEY_COLLECTED) >= log.indexOf(GameEvent.DOOR_OPENED)
                    || log.indexOf(GameEvent.DOOR_OPENED) >= log.indexOf(GameEvent.LEVEL_COMPLETED)) {
                throw new AssertionError(site + " events " + log);
            }
            System.out.println("Passed: " + site + " in " + world.seconds() + " seconds, score " + world.score());
        }
    }

    /** Negative waypoints add a dash on the same step as a jump. */
    static void play(Campaign site, GameWorld world) {
        double[] jumps = switch (site) {
            case FIRST_LIGHT -> new double[]{6, 15.7, 23, 27.1};
            case SWITCHYARD -> new double[]{16.5, 23.8, 29.7, 33.9, 39.4};
            case SUBSTATION -> new double[]{16.5, 20.5, 25.3, 30.9, 38.9, 43.2};
            case SKYBRIDGE -> new double[]{-22.55, 33.6, 38.3, 42, 49.5, 53.8};
            case BEACON -> new double[]{6.9, 11.6, 19.5, 24.3, 30.9, 35.1, 40.4, -46.6, 54, 63.1, 67, 71.8};
        };
        int next = 0;
        for (int tick = 0; tick < 2400 && world.running(); tick++) {
            double x = world.player().x() + PlatformMotion.WIDTH / 2;
            boolean jump = next < jumps.length && x >= Math.abs(jumps[next]);
            world.step(1, jump, false, jump && jumps[next] < 0);
            if (jump) next++;
        }
        if (!world.finished() || !world.hasKey()) throw new AssertionError(site + " stuck at "
                + world.player().x() + "," + world.player().y() + " after " + next + " jumps");
    }
}
