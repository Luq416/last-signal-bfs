package de.tum.cit.fop.platformer;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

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

    record Cell(int x, int y) { }
    record Tile(Cell cell, int id) { }

    private static final Comparator<Cell> DRAW_ORDER =
            Comparator.comparingInt(Cell::y).thenComparingInt(Cell::x);
    private final Map<Cell, Integer> cells;
    private final List<Tile> tiles;
    private final int width;
    private final int height;

    LevelMap(Map<Cell, Integer> cells) {
        this.cells = Map.copyOf(cells);
        List<Cell> sorted = new ArrayList<>(cells.keySet());
        sorted.sort(DRAW_ORDER);
        tiles = sorted.stream().map(cell -> new Tile(cell, cells.get(cell))).toList();
        width = sorted.stream().mapToInt(Cell::x).max().orElse(0) + 1;
        height = sorted.stream().mapToInt(Cell::y).max().orElse(0) + 1;
    }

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
                if (x < 0 || y < 0 || id < 0) throw new NumberFormatException();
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

    void write(Writer writer) throws IOException {
        for (Tile tile : tiles) {
            writer.write(tile.cell().x() + "," + tile.cell().y() + "=" + tile.id() + "\n");
        }
    }

    List<Tile> tiles() {
        return tiles;
    }

    Cell first(int id) {
        return tiles.stream().filter(tile -> tile.id() == id).map(Tile::cell).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Map is missing object ID " + id));
    }

    int idAt(int x, int y) {
        return cells.getOrDefault(new Cell(x, y), EMPTY);
    }

    boolean isSolid(int x, int y) {
        int id = idAt(x, y);
        return id == WALL || id == BORDER;
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }
}
