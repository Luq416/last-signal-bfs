package de.tum.cit.fop.platformer;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/** The course map format stores one object ID per occupied coordinate. */
final class LevelMap {
    static final int EMPTY = -1;
    static final int WALL = 0;
    static final int BORDER = 1;
    static final int ENTRY = 2;
    static final int EXIT = 3;
    static final int TRAP = 4;
    static final int ENEMY = 5;
    static final int KEY = 6;
    static final int PLATFORM = 7;
    static final int ATTACKER = 8;
    static final int JUMPER = 9;
    static final int WIRE = 10;
    static final int HEART = 11;
    static final int SPEED = 12;
    static final int SHIELD = 13;
    static final int FRAGMENT = 14;
    static final int SHUTTLE = 15;
    static final int LIFT = 16;
    static final int CRUMBLE = 17;
    static final int WEAK_WALL = 18;
    static final int JUMP_CHEST = 19;
    static final int DASH_CHEST = 20;
    static final int SIGNAL_GATE = 21;
    static final int BADGE = 22;
    static final int TAPE = 23;
    static final int SWITCH_ONE = 24;
    static final int SWITCH_TWO = 25;
    static final int SWITCH_THREE = 26;
    static final int RESET = 27;

    /** Integer map coordinates measured from the lower left. */
    record Cell(int x, int y) { }
    /** One occupied map cell and its object ID. */
    record Tile(Cell cell, int id) { }

    private static final Comparator<Cell> DRAW_ORDER =
            Comparator.comparingInt(Cell::y).thenComparingInt(Cell::x);
    private final Map<Cell, Integer> cells;
    private final List<Tile> tiles;
    private final int width;
    private final int height;
    private final Set<Cell> removed = new HashSet<>();

    /** Shares source markers but isolates collision changes per attempt. */
    LevelMap(LevelMap original) {
        cells = original.cells;
        tiles = original.tiles;
        width = original.width;
        height = original.height;
    }

    /** Disables an obstacle without losing its source marker. */
    void removeObstacle(Cell cell) {
        removed.add(cell);
    }

    /** Copies the grid and orders cells by row, then column. */
    LevelMap(Map<Cell, Integer> cells) {
        this.cells = Map.copyOf(cells);
        List<Cell> sorted = new ArrayList<>(cells.keySet());
        sorted.sort(DRAW_ORDER);
        tiles = sorted.stream().map(cell -> new Tile(cell, cells.get(cell))).toList();
        width = sorted.stream().mapToInt(Cell::x).max().orElse(0) + 1;
        height = sorted.stream().mapToInt(Cell::y).max().orElse(0) + 1;
    }

    /** Parses course coordinates, skips unsupported IDs and requires both endpoints. */
    static LevelMap read(Reader reader) throws IOException {
        Properties properties = new Properties();
        properties.load(reader);
        Map<Cell, Integer> cells = new HashMap<>();
        for (String coordinate : properties.stringPropertyNames()) {
            try {
                String[] parts = coordinate.split(",", -1);
                if (parts.length != 2) throw new NumberFormatException();
                int x = Integer.parseInt(parts[0].trim());
                int y = Integer.parseInt(parts[1].trim());
                int id = Integer.parseInt(properties.getProperty(coordinate).trim());
                if (x < 0 || y < 0 || x == Integer.MAX_VALUE || y == Integer.MAX_VALUE) {
                    throw new NumberFormatException();
                }
                if (id < WALL || id > RESET) {
                    System.getLogger("Last Signal").log(System.Logger.Level.WARNING,
                            "Skipping unknown object " + id + " at " + coordinate);
                    continue;
                }
                cells.put(new Cell(x, y), id);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Expected x,y=id at " + coordinate, exception);
            }
        }
        LevelMap level = new LevelMap(cells);
        level.first(ENTRY);
        level.first(EXIT);
        return level;
    }

    /** Writes occupied cells in stable x,y=id format. */
    void write(Writer writer) throws IOException {
        for (Tile tile : tiles) {
            writer.write(tile.cell().x() + "," + tile.cell().y() + "=" + tile.id() + "\n");
        }
    }

    /** Returns the immutable list in map drawing order. */
    List<Tile> tiles() {
        return tiles;
    }

    /** Counts the markers used in the level summary. */
    int count(int id) {
        return (int) tiles.stream().filter(tile -> tile.id() == id).count();
    }

    /** Finds the first occurrence of a required marker or reports a missing ID. */
    Cell first(int id) {
        return tiles.stream().filter(tile -> tile.id() == id).map(Tile::cell).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Map is missing object ID " + id));
    }

    /** Returns the object ID at a coordinate or EMPTY for vacant cells. */
    int idAt(int x, int y) {
        return cells.getOrDefault(new Cell(x, y), EMPTY);
    }

    /** Checks surfaces that block movement from every direction. */
    boolean isSolid(int x, int y) {
        int id = idAt(x, y);
        return id == WALL || id == BORDER
                || ((id == CRUMBLE || id == WEAK_WALL || id == SIGNAL_GATE)
                && !removed.contains(new Cell(x, y)));
    }

    /** Returns the column count including gaps. */
    int width() {
        return width;
    }

    /** Returns the row count including gaps. */
    int height() {
        return height;
    }
}
