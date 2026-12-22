package de.tum.cit.fop.platformer;

/** Translates course object IDs into their runtime representations. */
final class GameObjectFactory {
    /** Prevents instances of this stateless factory. */
    private GameObjectFactory() { }

    /** Creates the courier at the first entrance in map order. */
    static Player player(LevelMap level) {
        return new Player(level, level.first(LevelMap.ENTRY));
    }

    /** Creates the same patrol on initial load and after a lost life. */
    static Enemy enemy(LevelMap level, LevelMap.Cell spawn) {
        return new Enemy(level, spawn);
    }

    /** Builds a map object, leaving unsupported cells empty. */
    static GameObject create(LevelMap level, LevelMap.Tile tile) {
        LevelMap.Cell cell = tile.cell();
        return switch (tile.id()) {
            case LevelMap.WALL -> new Wall(cell);
            case LevelMap.BORDER -> new Border(cell);
            case LevelMap.ENTRY -> new Entry(cell);
            case LevelMap.EXIT -> new Exit(cell);
            case LevelMap.TRAP -> new Trap(cell);
            case LevelMap.ENEMY -> enemy(level, cell);
            case LevelMap.KEY -> new Key(cell);
            case LevelMap.PLATFORM -> new Platform(cell);
            default -> null;
        };
    }
}
