package de.tum.cit.fop.platformer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import static de.tum.cit.fop.platformer.LevelMap.*;

/** Stitches seeded sections and returns only candidates verified on the complete cell grid. */
final class BfsLevelGenerator {
    private static final int MAX_ATTEMPTS = 60;
    private static final int BEATS = 6;

    /** Each tier adds a guarded crossing and removes one supply from the starting roof. */
    enum Difficulty {
        EASY(1), NORMAL(2), HARD(3);

        final int crossings;

        /** Sets the budget for enemies and pairs of spikes. */
        Difficulty(int crossings) {
            this.crossings = crossings;
        }
    }

    /** Stores accepted section order, rejected candidates and the exact replay inputs. */
    record Result(LevelMap map, List<LevelChecker.Move> route, List<LevelPiece> pieces, int retries) { }

    /** Prevents construction of the seeded generator. */
    private BfsLevelGenerator() { }

    /** Keeps the original one-argument tool on normal difficulty. */
    static Result generate(long seed) {
        return generate(seed, Difficulty.NORMAL);
    }

    /** Checks the finished map first, then tests one exact timing with the real game rules. */
    static Result generate(long seed, Difficulty difficulty) {
        SplittableRandom random = new SplittableRandom(seed);
        for (int retry = 0; retry < MAX_ATTEMPTS; retry++) {
            List<LevelPiece> pieces = choose(random);
            LevelMap map = stitch(random, pieces, difficulty);
            LevelChecker.Result check = LevelChecker.checkGenerated(map);
            if (check.reachable() && survives(map, check.route())) {
                return new Result(map, check.route(), pieces, retry);
            }
        }
        throw new IllegalStateException("No verified route for seed " + seed + " in " + MAX_ATTEMPTS + " attempts");
    }

    /** Rejects even shield hits so this timing never needs an item, extra life or special move. */
    private static boolean survives(LevelMap map, List<LevelChecker.Move> route) {
        GameEvents events = new GameEvents();
        var log = EnumSet.noneOf(GameEvent.class);
        events.listen(log::add);
        GameWorld world = new GameWorld(map, events);
        for (var move : route) {
            for (int tick = 0; tick < move.steps(); tick++) {
                move.replay(world, tick);
                if (world.speedSteps() > 0 || log.contains(GameEvent.LIFE_LOST)
                        || log.contains(GameEvent.SHIELD_BROKEN)) return false;
            }
        }
        return world.hasKey() && world.finished();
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
    private static LevelMap stitch(SplittableRandom random, List<LevelPiece> pieces, Difficulty difficulty) {
        Map<Cell, Integer> grid = new HashMap<>();
        int floor = 4;
        int left = 8;
        roof(grid, 1, left, floor);
        marker(grid, 2, floor + 1, ENTRY);
        marker(grid, 4, floor + 1, SHIELD);
        if (difficulty != Difficulty.HARD) marker(grid, 6, floor + 1, HEART);
        if (difficulty == Difficulty.EASY) marker(grid, 7, floor + 1, HEART);
        int crossing = 0;
        for (int index = 0; index < pieces.size(); index++) {
            LevelPiece piece = pieces.get(index);
            int base = floor - piece.entry;
            for (var tile : piece.cells.entrySet()) {
                Cell local = tile.getKey();
                marker(grid, left + local.x(), base + local.y(), tile.getValue());
            }
            if (index == 2) marker(grid, left + 2, floor + 1, KEY);
            floor = base + piece.exit;
            left += piece.width;
            if (index == pieces.size() - 1) break;
            if ((index == 0 || index == 3 || index == 4) && crossing < difficulty.crossings) {
                boolean addSpikes = crossing > 0 || !pieces.contains(LevelPiece.NEEDLES);
                left = crossing(grid, left, floor, crossing++, addSpikes);
            }
            left += random.nextInt(3);
        }
        roof(grid, left, left + 5, floor);
        marker(grid, left + 2, floor + 1, EXIT);
        for (int y = 0; y <= 13; y++) {
            marker(grid, 0, y, BORDER);
            marker(grid, left + 5, y, BORDER);
        }
        return new LevelMap(grid);
    }

    /** Places hazards between long flat approaches, away from the seams and required landings. */
    private static int crossing(Map<Cell, Integer> grid, int start, int floor, int index, boolean spikes) {
        int trench = start + (spikes ? 10 : 4);
        roof(grid, start, trench, floor);
        if (spikes) {
            marker(grid, start + 4, floor + 1, TRAP);
            marker(grid, start + 5, floor + 1, TRAP);
        }
        roof(grid, trench, trench + 3, floor - 1);
        int enemy = switch (index) {
            case 0 -> ENEMY;
            case 1 -> ATTACKER;
            default -> JUMPER;
        };
        marker(grid, trench + 1, floor, enemy);
        marker(grid, trench + 1, floor + 3, FRAGMENT);
        int end = trench + (index == 0 ? 7 : 12);
        roof(grid, trench + 3, end, floor);
        if (index > 0) marker(grid, trench + 7, floor + 1, WIRE);
        return end;
    }

    /** Fills a horizontal span with a single solid roof. */
    private static void roof(Map<Cell, Integer> grid, int from, int end, int floor) {
        for (int x = from; x < end; x++) marker(grid, x, floor, WALL);
    }

    /** Fails fast if a new drawing would overwrite authored content. */
    private static void marker(Map<Cell, Integer> grid, int x, int y, int id) {
        if (grid.putIfAbsent(new Cell(x, y), id) != null) {
            throw new IllegalStateException("Occupied marker at " + x + "," + y);
        }
    }
}
