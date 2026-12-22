package de.tum.cit.fop.platformer;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Verifies generated courses by feeding the search inputs to the production player. */
final class RouteCheck {
    /** Prevents construction of this test helper. */
    private RouteCheck() { }

    /** Measures completed runs, rejected candidates and accepted fragment frequencies. */
    static void verifySeeds(int count) throws IOException {
        var frequencies = new EnumMap<LevelPiece, Integer>(LevelPiece.class);
        int retries = 0;
        int firstTry = 0;
        int maxRetries = 0;
        int finished = 0;
        Set<String> layouts = new HashSet<>();
        for (int seed = 0; seed < count; seed++) {
            BfsLevelGenerator.Result result = BfsLevelGenerator.generate(seed);
            String encoded = encode(result.map());
            layouts.add(encoded);
            var repeat = BfsLevelGenerator.generate(seed);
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
            GameWorld world = new GameWorld(LevelMap.read(new StringReader(encoded)), new GameEvents());
            for (LevelChecker.Move move : result.route()) {
                for (int tick = 0; tick < move.steps(); tick++) {
                    if (tick == 0 && move.jump() && !world.player().body.grounded) {
                        throw new AssertionError("Ungrounded jump " + seed);
                    }
                    world.step(move.directionAt(tick), tick == 0 && move.jump(), tick == 0 && move.drop());
                    if (world.lives() != 3 || world.speedSteps() != 0 || world.player().cooldown() != 0) {
                        throw new AssertionError("Damage or assisted move " + seed);
                    }
                }
            }
            if (!world.finished() || !world.hasKey()) throw new AssertionError("Unfinished seed " + seed);
            finished++;
        }
        System.out.printf(Locale.ROOT, "Passed: %d/%d (%.2f%%), %d unique maps, %d first try, "
                        + "%d retries total, %.3f mean, %d max%n",
                finished, count, 100.0 * finished / count, layouts.size(), firstTry, retries, (double) retries / count, maxRetries);
        System.out.println("Accepted pieces: " + frequencies);
    }

    /** Serializes with the same stable cell order as the desktop exporter. */
    private static String encode(LevelMap map) throws IOException {
        StringWriter writer = new StringWriter();
        map.write(writer);
        return writer.toString();
    }
}
