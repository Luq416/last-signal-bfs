package de.tum.cit.fop.platformer;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import static de.tum.cit.fop.platformer.LevelMap.*;

/** Verifies generated courses by feeding the search inputs to the production player. */
final class RouteCheck {
    /** Prevents construction of this test helper. */
    private RouteCheck() { }

    /** Measures completed runs, rejected candidates and accepted fragment frequencies. */
    static void verifySeeds(int count) throws IOException {
        for (var difficulty : BfsLevelGenerator.Difficulty.values()) verifySeeds(count, difficulty);
    }

    /** Repeats generation per tier and replays the serialized version of each accepted course. */
    private static void verifySeeds(int count, BfsLevelGenerator.Difficulty difficulty) throws IOException {
        var frequencies = new EnumMap<LevelPiece, Integer>(LevelPiece.class);
        int retries = 0;
        int firstTry = 0;
        int maxRetries = 0;
        int finished = 0;
        int delayedHits = 0;
        Set<String> layouts = new HashSet<>();
        for (int seed = 0; seed < count; seed++) {
            BfsLevelGenerator.Result result = BfsLevelGenerator.generate(seed, difficulty);
            checkLayout(result.map(), difficulty.crossings);
            String encoded = encode(result.map());
            layouts.add(encoded);
            var repeat = BfsLevelGenerator.generate(seed, difficulty);
            if (!encoded.equals(encode(repeat.map())) || repeat.retries() != result.retries()
                    || !repeat.route().equals(result.route())) throw new AssertionError("Unstable seed " + seed);
            if (result.retries() == 0) firstTry++;
            retries += result.retries();
            maxRetries = Math.max(maxRetries, result.retries());
            Set<LevelPiece> seen = new HashSet<>();
            int index = 0;
            for (LevelPiece piece : result.pieces()) {
                if (!seen.add(piece) || piece.beat.ordinal() != index++ % 3) {
                    throw new AssertionError("Broken rhythm " + seed);
                }
                frequencies.merge(piece, 1, Integer::sum);
            }
            var log = EnumSet.noneOf(GameEvent.class);
            GameEvents events = new GameEvents();
            events.listen(log::add);
            LevelMap reloaded = LevelMap.read(new StringReader(encoded));
            GameWorld world = new GameWorld(reloaded, events);
            for (LevelChecker.Move move : result.route()) {
                for (int tick = 0; tick < move.steps(); tick++) {
                    if (tick == 0 && move.jump() && !world.player().body.grounded) {
                        throw new AssertionError("Ungrounded jump " + seed);
                    }
                    move.replay(world, tick);
                    if (log.contains(GameEvent.LIFE_LOST) || log.contains(GameEvent.SHIELD_BROKEN)
                            || world.speedSteps() != 0 || world.player().cooldown() != 0) {
                        throw new AssertionError("Damage or assisted move " + seed);
                    }
                }
            }
            if (!world.finished() || !world.hasKey()) throw new AssertionError("Unfinished seed " + seed);
            finished++;
            if (difficulty == BfsLevelGenerator.Difficulty.HARD) {
                world.restart();
                log.clear();
                for (int i = 0; i < PlatformMotion.HZ; i++) world.step(0, false, false);
                for (var move : result.route()) {
                    for (int tick = 0; tick < move.steps(); tick++) {
                        move.replay(world, tick);
                    }
                }
                if (log.contains(GameEvent.LIFE_LOST) || log.contains(GameEvent.SHIELD_BROKEN)) delayedHits++;
            }
        }
        System.out.printf(Locale.ROOT, "Passed: " + difficulty + " %d/%d (%.2f%%), %d unique maps, %d first try, "
                        + "%d retries total, %.3f mean, %d max%n",
                finished, count, 100.0 * finished / count, layouts.size(), firstTry, retries, (double) retries / count, maxRetries);
        System.out.println("Accepted pieces: " + frequencies);
        if (difficulty == BfsLevelGenerator.Difficulty.HARD) {
            System.out.println("Timing sample only: " + delayedHits + "/" + count
                    + " hard replays hit after waiting one second at spawn.");
        }
    }

    /** Checks budgets, safe spawn, exclusive borders and the walls that confine each enemy. */
    private static void checkLayout(LevelMap map, int n) {
        if (map.count(TRAP) != 2 * n || map.count(ENEMY) != 1 || map.count(ATTACKER) != (n >= 2 ? 1 : 0)
                || map.count(JUMPER) != (n == 3 ? 1 : 0) || map.count(WIRE) != n - 1
                || map.count(HEART) != 3 - n || map.count(SHIELD) != 1 || map.count(FRAGMENT) < n
                || map.count(KEY) != 1 || map.count(ENTRY) != 1 || map.count(EXIT) != 1) {
            throw new AssertionError("Wrong difficulty budget");
        }
        for (int y = 0; y < map.height(); y++) {
            if (map.idAt(0, y) != BORDER || map.idAt(map.width() - 1, y) != BORDER) {
                throw new AssertionError("Missing perimeter");
            }
        }
        for (Tile tile : map.tiles()) {
            int id = tile.id();
            int x = tile.cell().x();
            int y = tile.cell().y();
            boolean enemy = id == ENEMY || id == ATTACKER || id == JUMPER;
            if (enemy || id == TRAP || id == WIRE) {
                if (x - map.first(ENTRY).x() < 8 || map.first(EXIT).x() - x < 5 || !map.isSolid(x, y - 1)) {
                    throw new AssertionError("Unsafe marker or unsupported hazard " + tile);
                }
            }
            if (enemy && (!map.isSolid(x - 2, y) || !map.isSolid(x + 2, y))) {
                throw new AssertionError("Open patrol lane");
            }
        }
    }

    /** Serializes with the same stable cell order as the desktop exporter. */
    private static String encode(LevelMap map) throws IOException {
        StringWriter writer = new StringWriter();
        map.write(writer);
        return writer.toString();
    }
}
