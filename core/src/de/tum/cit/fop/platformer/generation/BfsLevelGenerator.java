package de.tum.cit.fop.platformer.generation;

import de.tum.cit.fop.platformer.gameplay.PlatformMotion;
import de.tum.cit.fop.platformer.level.LevelMap;
import de.tum.cit.fop.platformer.object.GameObject;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Builds candidate rooftops, searches their jump graph, and exports a playable route. */
public final class BfsLevelGenerator {
    private static final int MAX_ATTEMPTS = 20;

    /** A run of candidate terrain tiles at one height. */
    private record Platform(int left, int right, int row, boolean oneWay) {
        /** Finds a central column for a marker. */
        int middle() {
            return (left + right) / 2;
        }

        /** Places a marker just above the platform. */
        LevelMap.Cell marker() {
            return new LevelMap.Cell(middle(), row + 1);
        }

        /** Checks whether the actor landed on this platform. */
        boolean supports(PlatformMotion player) {
            return player.grounded() && player.y() == row + 1
                    && player.x() + PlatformMotion.WIDTH > left && player.x() < right + 1;
        }
    }

    /** A platform can be visited separately before and after the key is found. */
    private record SearchState(Platform platform, boolean hasKey) { }

    /** Holds one arrangement before its key route is checked. */
    private record Layout(LevelMap map, List<Platform> safeSpans, Platform start, Platform key, Platform exit) { }

    /** The generator exposes a seed-based factory. */
    private BfsLevelGenerator() { }

    /** Produces a deterministic level with a verified route for the given seed. */
    public static LevelMap generate(long seed) {
        return generate(seed, 0);
    }

    /** Adds more rooftops, longer gaps and more traps as an endless run advances. */
    public static LevelMap generate(long seed, long round) {
        int difficulty = (int) Math.min(Math.max(0, round), 10);
        Random random = new Random(seed);
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            Layout layout = candidate(random, difficulty, false);
            if (!search(layout).isEmpty()) return layout.map();
        }
        // Wide, level rooftops with one-tile gaps provide a simpler recovery layout for rare seeds.
        Layout fallback = candidate(random, difficulty, true);
        if (!search(fallback).isEmpty()) return fallback.map();
        throw new IllegalStateException("Could not verify an endless rooftop.");
    }

    /** Drafts rooftops, optional upper paths and a key, then splits spans at spike tiles. */
    private static Layout candidate(Random random, int difficulty, boolean easy) {
        int count = 7 + difficulty;
        int keyIndex = random.nextInt(count / 3, 2 * count / 3 + 1);
        Map<LevelMap.Cell, Integer> tiles = new HashMap<>();
        List<Platform> safeSpans = new ArrayList<>();
        Platform start = null;
        Platform key = null;
        Platform exit = null;
        int left = 1;
        int row = 2;
        int top = row;
        for (int index = 0; index < count; index++) {
            int right = left + random.nextInt(5, 9) - 1;
            Platform roof = new Platform(left, right, row, false);
            addRoof(tiles, roof);
            boolean middle = index > 0 && index < count - 1;
            boolean upperPath = !easy && middle && (index == keyIndex || random.nextInt(3) == 0);
            if (upperPath) {
                Platform upper = new Platform(left + 1, right - 1, row + 2, true);
                addRoof(tiles, upper);
                safeSpans.add(upper);
                top = Math.max(top, upper.row());
                if (index == keyIndex) key = upper;
            }
            boolean spikes = !easy && middle && index != keyIndex && random.nextInt(12) < 2 + difficulty;
            if (spikes) {
                int spike = roof.middle();
                tiles.put(new LevelMap.Cell(spike, row + 1), GameObject.TRAP);
                safeSpans.add(new Platform(left, spike - 1, row, false));
                safeSpans.add(new Platform(spike + 1, right, row, false));
            } else {
                safeSpans.add(roof);
            }
            if (index == 0) start = roof;
            if (index == keyIndex && key == null) key = roof;
            if (index == count - 1) exit = roof;
            top = Math.max(top, row);
            int maxGap = difficulty < 3 ? 2 : 3;
            left = right + 1 + (easy ? 1 : random.nextInt(1, maxGap + 1));
            if (!easy) row = Math.max(1, Math.min(5, row + random.nextInt(-1, 2)));
        }
        int east = exit.right() + 1;
        for (int y = 0; y <= top + 3; y++) {
            tiles.put(new LevelMap.Cell(0, y), GameObject.BORDER);
            tiles.put(new LevelMap.Cell(east, y), GameObject.BORDER);
        }
        tiles.put(start.marker(), GameObject.ENTRY);
        tiles.put(key.marker(), GameObject.KEY);
        tiles.put(exit.marker(), GameObject.EXIT);
        return new Layout(new LevelMap(tiles), safeSpans, start, key, exit);
    }

    /** Places the solid or one-way tiles for one roof. */
    private static void addRoof(Map<LevelMap.Cell, Integer> tiles, Platform roof) {
        int id = roof.oneWay() ? GameObject.PLATFORM : GameObject.WALL;
        for (int x = roof.left(); x <= roof.right(); x++) {
            tiles.put(new LevelMap.Cell(x, roof.row()), id);
        }
    }

    /** Finds a route to the exit with the key using a first-in, first-out queue. */
    private static List<Platform> search(Layout layout) {
        Map<Platform, Set<Platform>> jumps = new HashMap<>();
        SearchState entry = new SearchState(layout.start(), false);
        ArrayDeque<SearchState> queue = new ArrayDeque<>();
        Map<SearchState, SearchState> previous = new HashMap<>();
        queue.addLast(entry);
        previous.put(entry, null);
        while (!queue.isEmpty()) {
            SearchState current = queue.removeFirst();
            if (current.platform().equals(layout.exit()) && current.hasKey()) {
                List<Platform> route = new ArrayList<>();
                for (SearchState step = current; step != null; step = previous.get(step)) {
                    route.add(step.platform());
                }
                Collections.reverse(route);
                return List.copyOf(route);
            }
            Set<Platform> destinations = jumps.computeIfAbsent(current.platform(),
                    origin -> jumpDestinations(layout, origin));
            for (Platform next : destinations) {
                SearchState nextState = new SearchState(next, current.hasKey() || next.equals(layout.key()));
                if (previous.containsKey(nextState)) continue;
                previous.put(nextState, current);
                queue.addLast(nextState);
            }
        }
        return List.of();
    }

    /** Tries different takeoff positions with the same motion rules used during play. */
    private static Set<Platform> jumpDestinations(Layout layout, Platform origin) {
        Set<Platform> destinations = new LinkedHashSet<>();
        double center = origin.middle() + (1 - PlatformMotion.WIDTH) / 2;
        simulate(layout, origin, center, 0, 0, true, destinations);
        if (origin.oneWay()) simulate(layout, origin, center, 0, 0, false, destinations);
        for (int direction : new int[]{1, -1}) {
            for (double inset : new double[]{0.1, 0.5, 0.9, 1.4}) {
                double x = direction > 0
                        ? origin.right() + 1 - PlatformMotion.WIDTH - inset : origin.left() + inset;
                if (x < origin.left() || x + PlatformMotion.WIDTH > origin.right() + 1) continue;
                for (int moveFrames : new int[]{22, 46, 70, 180}) {
                    simulate(layout, origin, x, direction, moveFrames, true, destinations);
                }
            }
        }
        return destinations;
    }

    /** Records a safe landing using the same fixed-step physics as player input. */
    private static void simulate(Layout layout, Platform origin, double x, int direction, int moveFrames,
                                 boolean jump, Set<Platform> destinations) {
        PlatformMotion jumper = new PlatformMotion(x, origin.row() + 1, true);
        for (int frame = 0; frame < 180; frame++) {
            jumper.step(layout.map(), frame < moveFrames ? direction : 0, jump && frame == 0, !jump && frame == 0);
            if (jumper.y() < -2 || jumper.touchesTrap(layout.map())) return;
            if (jumper.grounded()) {
                for (Platform landing : layout.safeSpans()) {
                    if (!landing.equals(origin) && landing.supports(jumper)) destinations.add(landing);
                }
                return;
            }
        }
    }
}
