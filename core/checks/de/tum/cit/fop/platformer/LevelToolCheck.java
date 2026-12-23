package de.tum.cit.fop.platformer;

import java.util.HashMap;
import java.util.List;
import static de.tum.cit.fop.platformer.LevelMap.*;

/** Exercises tile neighbors, drawing diagnostics and non-generator search cases. */
final class LevelToolCheck {
    /** Prevents construction of this test helper. */
    private LevelToolCheck() { }

    /** Covers independent map shapes and both failure legs. */
    static void verify(LevelMap... campaign) {
        walls();
        drawing();
        for (LevelMap map : campaign) check(map, true, "Entry -> key -> exit");
        check(map("E..S...K..E.K", "#############"), true, "Entry -> key -> exit");
        check(map("E..S...K", "########"), true, "Entry -> key -> exit");
        check(map("S.E", "###"), true, "Entry -> exit");
        check(map("..K....", ".......", "S.....E", "#######"), true, "Entry -> key -> exit");
        check(map("..K.E", "..===", "S....", "##..."), true, "Entry -> key -> exit");
        check(map("S.K", "===", "...", "..E", "###"), true, "Entry -> key -> exit");
        check(map("S.....", "......", "....KE", "######"), true, "Entry -> key -> exit");
        check(map("...#####", "...#..K#", "...#####", "S......E", "########"), false, "to key");
        check(map("S.K........E", "###........#"), false, "to exit");
        check(map("#######", "S..E.K.", "#######"), false, "to key");
        check(map("#######", "S.^..KE", "#######"), false, "to key");
        check(map("S..|..E", "###|###", "...|..."), true, "Entry -> exit");
        System.out.println("Passed: 16 wall masks, drawing diagnostics, campaign, irregular terrain and failed legs");
    }

    /** Permutes every neighbor combination, including non-wall supports. */
    private static void walls() {
        for (int mask = 0; mask < 16; mask++) {
            var cells = new HashMap<Cell, Integer>();
            cells.put(new Cell(1, 1), WALL);
            cells.put(new Cell(0, 1), (mask & 1) != 0 ? WALL : BORDER);
            cells.put(new Cell(2, 1), (mask & 2) != 0 ? WALL : PLATFORM);
            cells.put(new Cell(1, 2), (mask & 4) != 0 ? WALL : KEY);
            cells.put(new Cell(1, 0), (mask & 8) != 0 ? WALL : BORDER);
            LevelMap map = new LevelMap(cells);
            var expected = new WallTiles.Frame(new int[]{0, 3, 1, 2}[mask % 4], new int[]{2, 7, 3, 6}[mask / 4]);
            if (!WallTiles.at(map, 1, 1).equals(expected) || !map.isSolid(1, 1)) {
                throw new AssertionError("Wall mask " + mask);
            }
        }
    }

    /** Verifies each course ID, row inversion, empty cells and source line numbers. */
    private static void drawing() {
        LevelMap map = map("\uFEFF#|SE^PK=AJ~+>O*HVCXBDGMT123R", ".  ");
        for (int id = 0; id <= RESET; id++) {
            if (map.idAt(id, 1) != id || map.idAt(id, 0) != EMPTY) throw new AssertionError("ID " + id);
        }
        reject("Line 2, column 3", "S...", "..?E");
        reject("Line 2, column 1 (end of map): missing E", "S..");
        reject("Line 3, column 1 (end of map): missing S", ".E", "##");
        reject("missing S (entry) and E (exit)");
    }

    /** Uses one string per source row. */
    private static LevelMap map(String... lines) {
        return TextMap.parse(List.of(lines));
    }

    /** Requires a useful diagnostic rather than a silently incomplete map. */
    private static void reject(String expected, String... lines) {
        try {
            map(lines);
            throw new AssertionError("Accepted invalid drawing");
        } catch (IllegalArgumentException error) {
            if (!error.getMessage().contains(expected)) throw new AssertionError(error);
        }
    }

    /** Requires a matching result and a localized frontier for each failure. */
    private static void check(LevelMap map, boolean expected, String message) {
        LevelChecker.Result result = LevelChecker.check(map);
        if (result.reachable() != expected || !result.message().contains(message)
                || !expected && !result.message().contains("Closest reachable position: Cell")) {
            throw new AssertionError(result.message() + " expected " + message);
        }
    }
}
