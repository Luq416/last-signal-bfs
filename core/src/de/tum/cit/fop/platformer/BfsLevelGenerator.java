package de.tum.cit.fop.platformer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import static de.tum.cit.fop.platformer.LevelMap.*;

/** Stitches seeded sections and returns only candidates verified on the complete cell grid. */
final class BfsLevelGenerator {
    private static final int MAX_ATTEMPTS = 60;
    private static final int BEATS = 6;

    /** Stores accepted section order, rejected candidates and the exact replay inputs. */
    record Result(LevelMap map, List<LevelChecker.Move> route, List<LevelPiece> pieces, int retries) { }

    /** Prevents construction of the seeded generator. */
    private BfsLevelGenerator() { }

    /** Draws from one seeded stream throughout retries, preserving reproducibility. */
    static Result generate(long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        for (int retry = 0; retry < MAX_ATTEMPTS; retry++) {
            List<LevelPiece> pieces = choose(random);
            LevelMap map = stitch(random, pieces);
            LevelChecker.Result check = LevelChecker.check(map);
            if (check.reachable()) return new Result(map, check.route(), pieces, retry);
        }
        throw new IllegalStateException("No verified route for seed " + seed + " in " + MAX_ATTEMPTS + " attempts");
    }

    /** Repeats easy, challenge, rest twice and avoids repeating any section within a run. */
    private static List<LevelPiece> choose(SplittableRandom random) {
        List<LevelPiece> chosen = new ArrayList<>();
        LevelPiece.Beat[] rhythm = LevelPiece.Beat.values();
        for (int i = 0; i < BEATS; i++) {
            LevelPiece.Beat beat = rhythm[i % rhythm.length];
            List<LevelPiece> options = Arrays.stream(LevelPiece.values())
                    .filter(piece -> piece.beat == beat && !chosen.contains(piece)).toList();
            chosen.add(options.get(random.nextInt(options.size())));
        }
        return List.copyOf(chosen);
    }

    /** Aligns neighboring floor heights and inserts a short, seeded crossing between them. */
    private static LevelMap stitch(SplittableRandom random, List<LevelPiece> pieces) {
        Map<Cell, Integer> grid = new HashMap<>();
        int left = 0;
        int floor = 3;
        for (int index = 0; index < pieces.size(); index++) {
            LevelPiece piece = pieces.get(index);
            int base = floor - piece.entry;
            for (var tile : piece.cells.entrySet()) {
                Cell local = tile.getKey();
                grid.put(new Cell(left + local.x(), base + local.y()), tile.getValue());
            }
            if (index == 0) marker(grid, left + 1, floor + 1, ENTRY);
            if (index == 2) marker(grid, left + 2, floor + 1, KEY);
            floor = base + piece.exit;
            if (index == pieces.size() - 1) marker(grid, left + piece.width - 2, floor + 1, EXIT);
            left += piece.width + random.nextInt(3);
        }
        return new LevelMap(grid);
    }

    /** Fails fast if a new drawing would overwrite authored content. */
    private static void marker(Map<Cell, Integer> grid, int x, int y, int id) {
        if (grid.putIfAbsent(new Cell(x, y), id) != null) {
            throw new IllegalStateException("Occupied marker at " + x + "," + y);
        }
    }
}
