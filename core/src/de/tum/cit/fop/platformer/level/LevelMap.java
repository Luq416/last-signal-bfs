package de.tum.cit.fop.platformer.level;

import de.tum.cit.fop.platformer.object.GameObject;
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
public final class LevelMap {
    /** One position on the course grid. */
    public record Cell(int x, int y) { }

    private static final Comparator<Cell> DRAW_ORDER =
            Comparator.comparingInt(Cell::y).thenComparingInt(Cell::x);
    private final Map<Cell, GameObject> cells;
    private final List<GameObject> objects;
    private final int width;
    private final int height;

    /** Builds the immutable level from the IDs stored at occupied coordinates. */
    public LevelMap(Map<Cell, Integer> tileIds) {
        Map<Cell, GameObject> placed = new HashMap<>();
        tileIds.forEach((cell, id) -> placed.put(cell, GameObject.fromTile(cell.x(), cell.y(), id)));
        cells = Map.copyOf(placed);
        List<Cell> sorted = new ArrayList<>(placed.keySet());
        sorted.sort(DRAW_ORDER);
        objects = sorted.stream().map(cells::get).toList();
        width = sorted.stream().mapToInt(Cell::x).max().orElse(0) + 1;
        height = sorted.stream().mapToInt(Cell::y).max().orElse(0) + 1;
    }

    /** Reads course coordinates and checks that the level has an entrance and exit. */
    public static LevelMap read(Reader reader) throws IOException {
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
        level.first(GameObject.ENTRY);
        level.first(GameObject.EXIT);
        return level;
    }

    /** Writes coordinates in a stable order so maps are easy to diff. */
    public void write(Writer writer) throws IOException {
        for (GameObject object : objects) {
            writer.write(object.x() + "," + object.y() + "=" + object.tileId() + "\n");
        }
    }

    /** Returns all placed objects in coordinate order. */
    public List<GameObject> objects() {
        return objects;
    }

    /** Finds the first coordinate that contains the given object ID. */
    public Cell first(int id) {
        return objects.stream().filter(object -> object.tileId() == id)
                .map(object -> new Cell(object.x(), object.y())).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Map is missing object ID " + id));
    }

    /** Checks whether the cell blocks movement on all sides. */
    public boolean isSolid(int x, int y) {
        return isSolid(x, y, false);
    }

    /** Includes the locked exit in solid collision checks when needed. */
    public boolean isSolid(int x, int y, boolean lockedExit) {
        GameObject object = cells.get(new Cell(x, y));
        return object != null && (object.isSolid() || (lockedExit && object.tileId() == GameObject.EXIT));
    }

    /** Checks whether an actor can land on the cell. */
    public boolean supportsLanding(int x, int y) {
        return supportsLanding(x, y, false);
    }

    /** Checks whether the cell provides support, including an optionally locked exit. */
    public boolean supportsLanding(int x, int y, boolean lockedExit) {
        GameObject object = cells.get(new Cell(x, y));
        return object != null && (object.supportsLanding() || (lockedExit && object.tileId() == GameObject.EXIT));
    }

    /** Checks whether the cell contains a stationary obstacle that damages on contact. */
    public boolean isTrap(int x, int y) {
        GameObject object = cells.get(new Cell(x, y));
        return object != null && object.tileId() == GameObject.TRAP;
    }

    /** Returns the horizontal extent of the level in tiles. */
    public int width() {
        return width;
    }

    /** Returns the vertical extent of the level in tiles. */
    public int height() {
        return height;
    }
}
