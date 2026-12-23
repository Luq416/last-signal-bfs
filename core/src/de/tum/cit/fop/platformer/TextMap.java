package de.tum.cit.fop.platformer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static de.tum.cit.fop.platformer.LevelMap.*;

/** Converts top-down character drawings to bottom-up course cells outside the game. */
final class TextMap {
    private static final Map<Character, Integer> SYMBOLS = Map.ofEntries(
            Map.entry('.', EMPTY), Map.entry(' ', EMPTY), Map.entry('#', WALL), Map.entry('|', BORDER),
            Map.entry('S', ENTRY), Map.entry('E', EXIT), Map.entry('^', TRAP), Map.entry('P', ENEMY),
            Map.entry('K', KEY), Map.entry('=', PLATFORM), Map.entry('A', ATTACKER), Map.entry('J', JUMPER),
            Map.entry('~', WIRE), Map.entry('+', HEART), Map.entry('>', SPEED), Map.entry('O', SHIELD),
            Map.entry('*', FRAGMENT),
            Map.entry('H', SHUTTLE),
            Map.entry('V', LIFT),
            Map.entry('C', CRUMBLE),
            Map.entry('X', WEAK_WALL),
            Map.entry('B', JUMP_CHEST),
            Map.entry('D', DASH_CHEST),
            Map.entry('G', SIGNAL_GATE),
            Map.entry('M', BADGE),
            Map.entry('T', TAPE),
            Map.entry('1', SWITCH_ONE),
            Map.entry('2', SWITCH_TWO),
            Map.entry('3', SWITCH_THREE),
            Map.entry('R', RESET));

    /** Prevents construction of the converter. */
    private TextMap() { }

    /** Reports all missing endpoints at the first position after the drawing. */
    static LevelMap parse(List<String> rows) {
        Map<Cell, Integer> cells = cells(rows);
        boolean entry = cells.containsValue(ENTRY);
        boolean exit = cells.containsValue(EXIT);
        if (!entry || !exit) {
            String missing = entry ? "E (exit)" : exit ? "S (entry)" : "S (entry) and E (exit)";
            throw new IllegalArgumentException("Line " + (rows.size() + 1) + ", column 1 (end of map): missing " + missing);
        }
        return new LevelMap(cells);
    }

    /** Decodes a drawing, or a built-in fragment which needs no endpoints of its own. */
    static Map<Cell, Integer> cells(List<String> rows) {
        Map<Cell, Integer> result = new HashMap<>();
        for (int line = 0; line < rows.size(); line++) {
            String row = rows.get(line);
            if (line == 0 && row.startsWith("\uFEFF")) row = row.substring(1);
            for (int column = 0; column < row.length(); column++) {
                char symbol = row.charAt(column);
                Integer id = SYMBOLS.get(symbol);
                if (id == null) {
                    throw new IllegalArgumentException("Line " + (line + 1) + ", column " + (column + 1)
                            + ": unknown character '" + symbol + "'");
                }
                if (id != EMPTY) result.put(new Cell(column, rows.size() - line - 1), id);
            }
        }
        return result;
    }
}
