package de.tum.cit.fop.platformer.object;

/** An object placed at a coordinate in a level file. */
public abstract class GameObject {
    public static final int WALL = 0;
    public static final int BORDER = 1;
    public static final int ENTRY = 2;
    public static final int EXIT = 3;
    public static final int TRAP = 4;
    public static final int ENEMY = 5;
    public static final int KEY = 6;
    public static final int PLATFORM = 7;

    /** The gameplay event caused by touching this object. */
    public enum Contact {
        NONE, COLLECT_KEY, REACH_EXIT, DAMAGE
    }

    private final int x;
    private final int y;
    private final int tileId;
    private final Contact contact;

    /** Creates an object that has no contact event. */
    protected GameObject(int x, int y, int tileId) {
        this(x, y, tileId, Contact.NONE);
    }

    /** Creates an object with its course file ID and contact event. */
    protected GameObject(int x, int y, int tileId, Contact contact) {
        this.x = x;
        this.y = y;
        this.tileId = tileId;
        this.contact = contact;
    }

    /** Converts a .properties ID into the corresponding object. */
    public static GameObject fromTile(int x, int y, int id) {
        return switch (id) {
            case WALL -> new Wall(x, y);
            case BORDER -> new WorldBorder(x, y);
            case ENTRY -> new Entry(x, y);
            case EXIT -> new Exit(x, y);
            case TRAP -> new Trap(x, y);
            case ENEMY -> new Enemy(x, y);
            case KEY -> new Key(x, y);
            case PLATFORM -> new OneWayPlatform(x, y);
            default -> new GameObject(x, y, id) { };
        };
    }

    /** Returns the horizontal grid coordinate. */
    public final int x() {
        return x;
    }

    /** Returns the vertical grid coordinate. */
    public final int y() {
        return y;
    }

    /** Returns the ID used in files and to look up sprites. */
    public final int tileId() {
        return tileId;
    }

    /** Returns the event to apply when the player touches this object. */
    public final Contact contact() {
        return contact;
    }

    /** Indicates whether actors collide with the object's sides and underside. */
    public boolean isSolid() {
        return false;
    }

    /** Indicates whether actors can land on top of the object. */
    public boolean supportsLanding() {
        return isSolid();
    }
}
