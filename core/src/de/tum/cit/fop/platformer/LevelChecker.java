package de.tum.cit.fop.platformer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static de.tum.cit.fop.platformer.LevelMap.*;

/** Breadth-first search over real landings on arbitrary cell grids, independent of generator pieces. */
final class LevelChecker {
    /** One replayable burst of walking, jumping, falling or dropping through a plank. */
    record Move(int direction, int delay, int hold, boolean jump, boolean drop, int steps) {
        /** Returns the direction held during a particular physics step. */
        int directionAt(int tick) {
            return tick >= delay && tick - delay < hold ? direction : 0;
        }

        /** Sends one recorded step to the real player without using a dash. */
        void replay(GameWorld world, int tick) {
            world.step(directionAt(tick), tick == 0 && jump, tick == 0 && drop);
        }
    }

    /** A positive result contains every input needed to reproduce the route. */
    record Result(boolean reachable, List<Move> route, String message) { }

    /** Only the visited set is quantized. Simulation always starts at the actual landing. */
    private record State(long horizontal, int row, boolean unlocked) { }

    /** Links one actual motion snapshot to the input that led to it. */
    private record Node(PlatformMotion body, Cell key, Node parent, Move move) { }

    private final LevelMap map;
    private final List<Cell> keys = new ArrayList<>();
    private final List<Cell> exits = new ArrayList<>();
    private final List<Trigger> hazards = new ArrayList<>();
    private final ArrayDeque<Node> queue = new ArrayDeque<>();
    private final Set<State> seen = new HashSet<>();
    private int precision;
    private Node finish;
    private Cell pickedUp;
    private Cell closest;
    private Cell target;
    private double distance = Double.POSITIVE_INFINITY;

    /** Reads actual trigger positions, including multiple keys and flags. */
    private LevelChecker(LevelMap map, boolean reserveLanes) {
        this.map = map;
        for (Tile tile : map.tiles()) {
            switch (tile.id()) {
                case KEY -> keys.add(tile.cell());
                case EXIT -> exits.add(tile.cell());
                case TRAP -> hazards.add(new Trap(tile.cell()));
                case WIRE -> {
                    if (reserveLanes) hazards.add(new Wire(tile.cell()));
                }
                case ENEMY, ATTACKER, JUMPER -> {
                    // Generated sentries live in three-cell channels. Reserve their whole floor.
                    if (reserveLanes) {
                        for (int dx = -1; dx <= 1; dx++) {
                            hazards.add(new Trap(new Cell(tile.cell().x() + dx, tile.cell().y())));
                        }
                    }
                }
                default -> { }
            }
        }
    }

    /** Tries long strides first and refines both footing and airborne steering if necessary. */
    static Result check(LevelMap map) {
        return search(map, false);
    }

    /** Keeps generated routes off cable contacts and the floors of all enemy channels. */
    static Result checkGenerated(LevelMap map) {
        return search(map, true);
    }

    /** Searches static constraints without advancing the enemy or electrical clocks. */
    private static Result search(LevelMap map, boolean reserveLanes) {
        LevelChecker search = new LevelChecker(map, reserveLanes);
        search.explore(2);
        if (search.finish == null) search.explore(8);
        return search.result();
    }

    /** Starts at the same centered entrance and locked-door state as the real player. */
    private void explore(int resolution) {
        precision = resolution;
        seen.clear();
        queue.clear();
        Player player = GameObjectFactory.player(map);
        if (!keys.isEmpty()) {
            player.body.setExtraSolid(EXIT);
            if (map.idAt(player.spawn.x(), player.spawn.y() - 1) == EXIT) player.body.grounded = true;
        }
        enqueue(new Node(player.body, null, null, null));
        while (!queue.isEmpty() && finish == null) {
            Node from = queue.removeFirst();
            boolean grounded = from.body.grounded;
            boolean plank = onPlank(from.body);
            for (int direction = 1; direction >= -1; direction--) {
                if (direction != 0 || !grounded) probe(from, direction, 0, Integer.MAX_VALUE, false, false);
                if (grounded) probe(from, direction, 0, Integer.MAX_VALUE, true, false);
                if (plank) probe(from, direction, 0, Integer.MAX_VALUE, false, true);
                if (precision > 2 && direction != 0) {
                    for (int hold = 12; hold < 96; hold += 12) {
                        probe(from, direction, 0, hold, grounded, false);
                    }
                    for (int delay = 15; delay <= 60; delay += 15) {
                        probe(from, direction, delay, Integer.MAX_VALUE, grounded, false);
                    }
                }
            }
        }
    }

    /** Recognizes one-way support under either side of the player's feet. */
    private boolean onPlank(PlatformMotion body) {
        int row = (int) body.y - 1;
        return body.grounded && (map.idAt((int) body.x, row) == PLATFORM
                || map.idAt((int) (body.x + PlatformMotion.WIDTH - 0.00001), row) == PLATFORM);
    }

    /** Runs the common fixed-step collision code and checks triggers on every airborne step too. */
    private void probe(Node from, int direction, int delay, int hold, boolean jump, boolean drop) {
        if (finish != null) return;
        PlatformMotion body = new PlatformMotion(from.body);
        Cell collected = from.key;
        boolean unlocked = keys.isEmpty() || collected != null;
        int stride = precision == 2 ? 12 : 4;
        for (int tick = 0; ; tick++) {
            int run = tick >= delay && tick - delay < hold ? direction : 0;
            body.step(map, run, jump && tick == 0, drop && tick == 0);
            if (body.y < -2 || hitsHazard(body)) return;
            if (!unlocked) {
                for (Cell key : keys) {
                    if (!body.touches(key)) continue;
                    unlocked = true;
                    body.setExtraSolid(EMPTY);
                    collected = key;
                    if (pickedUp == null) distance = Double.POSITIVE_INFINITY;
                    remember(body, exits, collected);
                    break;
                }
            }
            if (unlocked) {
                for (Cell flag : exits) {
                    if (body.touches(flag)) {
                        finish = new Node(body, collected, from, new Move(direction, delay, hold, jump, drop, tick + 1));
                        return;
                    }
                }
            }
            if (body.grounded && (jump || drop || !from.body.grounded || body.blocked || tick + 1 >= stride)) {
                enqueue(new Node(body, collected, from, new Move(direction, delay, hold, jump, drop, tick + 1)));
                return;
            }
        }
    }

    /** Tests static exclusion rectangles without shield or respawn effects. */
    private boolean hitsHazard(PlatformMotion body) {
        for (Trigger hazard : hazards) {
            if (body.overlaps(hazard.x(), hazard.y(), hazard.width, hazard.height)) return true;
        }
        return false;
    }

    /** Visits each sampled position independently before and after the key pickup. */
    private void enqueue(Node node) {
        PlatformMotion body = node.body;
        long column = Math.round((body.x + PlatformMotion.WIDTH / 2) * precision);
        boolean unlocked = keys.isEmpty() || node.key != null;
        if (!seen.add(new State(column, (int) body.y, unlocked))) return;
        queue.addLast(node);
        if (unlocked || pickedUp == null) remember(body, unlocked ? exits : keys, node.key);
    }

    /** Records a nearby reachable cell for a useful failure diagnostic. */
    private void remember(PlatformMotion body, List<Cell> goals, Cell collected) {
        double x = body.x + PlatformMotion.WIDTH / 2;
        for (Cell goal : goals) {
            double d = Math.abs(x - goal.x() - 0.5) + Math.abs(body.y - goal.y());
            if (d >= distance) continue;
            closest = new Cell((int) x, (int) body.y);
            pickedUp = collected;
            target = goal;
            distance = d;
        }
    }

    /** Reconstructs a physical route, or identifies the failed leg and nearest frontier. */
    private Result result() {
        if (finish == null) {
            String origin = pickedUp != null ? "key " + pickedUp : "entry " + map.first(ENTRY);
            String goal = pickedUp != null || keys.isEmpty() ? "exit " : "key ";
            return new Result(false, List.of(), "No sampled route from " + origin + " to " + goal + target
                    + ". Closest reachable position: " + closest);
        }
        List<Move> actions = new ArrayList<>();
        for (Node node = finish; node.parent != null; node = node.parent) actions.add(node.move);
        Collections.reverse(actions);
        return new Result(true, List.copyOf(actions), keys.isEmpty() ? "Entry -> exit" : "Entry -> key -> exit");
    }
}
