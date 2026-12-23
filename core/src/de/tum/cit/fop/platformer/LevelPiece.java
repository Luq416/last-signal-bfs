package de.tum.cit.fop.platformer;

import java.util.List;
import java.util.Map;
import static de.tum.cit.fop.platformer.LevelMap.*;

/** Authored roof sections with local floor heights, difficulty and identifiable mechanics. */
enum LevelPiece {
    STEP(Beat.EASY, 0, 1, "low step, fragment",
            "....*...",
            "....####",
            "########"),
    CANOPY(Beat.EASY, 0, 0, "upper planks, fragment",
            "....*....",
            "...===...",
            ".........",
            "#########"),
    BREAK(Beat.EASY, 0, 0, "short gap, fragment",
            "...*....",
            "###..###"),
    SLOPE(Beat.EASY, 1, 0, "descending ledges",
            ".....*...",
            "####.....",
            "####..###"),

    NEEDLES(Beat.CHALLENGE, 0, 0, "spikes, aerial fragment",
            "....*....",
            ".........",
            "...^^....",
            "#########"),
    SPAN(Beat.CHALLENGE, 0, 1, "one-way bridge, high landing",
            ".....*.....",
            "....===....",
            "........###",
            "###.....###"),
    TOWER(Beat.CHALLENGE, 0, 0, "two-block climb, gap",
            "....*.....",
            "...###....",
            "...###....",
            "######..##"),
    GAP(Beat.CHALLENGE, 0, 1, "long rising jump",
            "....*....",
            "......###",
            "###...###"),

    SHELTER(Beat.REST, 0, 0, "fragment, flat roof",
            ".....*..",
            "########"),
    LOFT(Beat.REST, 0, 0, "optional plank cache",
            ".....**..",
            "....===..",
            ".........",
            "#########"),
    DECK(Beat.REST, 1, 0, "low terrace, fragment",
            "........",
            "####.*..",
            "########"),
    ARCADE(Beat.REST, 0, 0, "covered passage, fragment",
            "....###..",
            ".........",
            ".....*...",
            "#########");

    /** One beat of the repeated level rhythm. */
    enum Beat { EASY, CHALLENGE, REST }

    final Beat beat;
    final int entry;
    final int exit;
    final String mechanics;
    final int width;
    final Map<Cell, Integer> cells;

    /** Confirms that the declared floor heights match both walkable end columns. */
    LevelPiece(Beat beat, int entry, int exit, String mechanics, String... drawing) {
        this.beat = beat;
        this.entry = entry;
        this.exit = exit;
        this.mechanics = mechanics;
        width = drawing[0].length();
        for (String line : drawing) if (line.length() != width) throw new IllegalArgumentException(name());
        cells = Map.copyOf(TextMap.cells(List.of(drawing)));
        if (!floor(0, entry) || !floor(width - 1, exit)) throw new IllegalArgumentException(name());
    }

    /** Tests for an exposed wall at a section connector. */
    private boolean floor(int x, int row) {
        return cells.getOrDefault(new Cell(x, row), EMPTY) == WALL
                && !cells.containsKey(new Cell(x, row + 1));
    }
}
