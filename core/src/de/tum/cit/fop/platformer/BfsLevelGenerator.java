package de.tum.cit.fop.platformer;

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
final class BfsLevelGenerator {
    private static final int STAGES = 7;
    private static final int MAX_ATTEMPTS = 60;

    /** Contiguous solid cells on one row, with both endpoints included. */
    record Platform(int left, int right, int row) {
        /** Chooses a central column for the platform marker. */
        int middle() {
            return (left + right) / 2;
        }

        /** Places an entry, key or exit immediately above the platform. */
        LevelMap.Cell marker() {
            return new LevelMap.Cell(middle(), row + 1);
        }

        /** Tests whether a grounded body overlaps the top of this platform. */
        boolean supports(PlatformMotion player) {
            return player.grounded && player.y == row + 1
                    && player.x + PlatformMotion.WIDTH > left && player.x < right + 1;
        }
    }

    /** Distinguishes visits to a platform before and after the key pickup. */
    private record SearchState(Platform platform, boolean hasKey) { }
    /** Final map and its verified sequence of landings. */
    record Result(LevelMap map, List<Platform> route) { }

    /** Builds seeded candidates and verifies reachability again after pruning. */
    static Result generate(long seed) {
        Random random = new Random(seed);
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            List<Platform> candidates = new ArrayList<>();
            List<Platform> mainPlatforms = new ArrayList<>();
            int left = 1;
            int row = 2;
            for (int stage = 0; stage < STAGES; stage++) {
                int right = left + random.nextInt(3, 6) - 1;
                Platform platform = new Platform(left, right, row);
                candidates.add(platform);
                mainPlatforms.add(platform);
                if (stage > 0 && stage < STAGES - 1 && random.nextBoolean()) {
                    candidates.add(new Platform(left, right, row + 3));
                }
                left = right + random.nextInt(2, 4);
                row = Math.max(1, Math.min(4, row + random.nextInt(-1, 2)));
            }

            Platform start = mainPlatforms.get(0);
            Platform key = mainPlatforms.get(STAGES / 2);
            Platform exit = mainPlatforms.get(STAGES - 1);
            LevelMap candidateMap = mapOf(candidates, start, key, exit);
            List<Platform> route = search(candidateMap, candidates, start, key, exit);
            if (route.isEmpty()) continue;

            List<Platform> selected = List.copyOf(new LinkedHashSet<>(route));
            LevelMap finishedMap = mapOf(selected, start, key, exit);
            List<Platform> verifiedRoute = search(finishedMap, selected, start, key, exit);
            if (!verifiedRoute.isEmpty()) return new Result(finishedMap, verifiedRoute);
        }
        throw new IllegalStateException("Could not generate a playable rooftop.");
    }

    /** Fills the chosen rooftops and places the three route markers. */
    private static LevelMap mapOf(List<Platform> platforms, Platform start, Platform key, Platform exit) {
        Map<LevelMap.Cell, Integer> tiles = new HashMap<>();
        for (Platform platform : platforms) {
            for (int x = platform.left(); x <= platform.right(); x++) {
                tiles.put(new LevelMap.Cell(x, platform.row()), LevelMap.WALL);
            }
        }
        tiles.put(start.marker(), LevelMap.ENTRY);
        tiles.put(key.marker(), LevelMap.KEY);
        tiles.put(exit.marker(), LevelMap.EXIT);
        return new LevelMap(tiles);
    }

    /** Finds a shortest sequence of jumps that visits the key before finishing. */
    private static List<Platform> search(LevelMap map, List<Platform> platforms,
                                         Platform start, Platform key, Platform exit) {
        Map<Platform, Set<Platform>> jumps = new HashMap<>();
        for (Platform platform : platforms) {
            jumps.put(platform, jumpDestinations(map, platforms, platform));
        }

        SearchState entry = new SearchState(start, false);
        ArrayDeque<SearchState> queue = new ArrayDeque<>();
        Map<SearchState, SearchState> previous = new HashMap<>();
        queue.addLast(entry);
        previous.put(entry, null);
        while (!queue.isEmpty()) {
            SearchState current = queue.removeFirst();
            if (current.platform().equals(exit) && current.hasKey()) {
                List<Platform> route = new ArrayList<>();
                for (SearchState step = current; step != null; step = previous.get(step)) {
                    route.add(step.platform());
                }
                Collections.reverse(route);
                return List.copyOf(route);
            }
            for (Platform next : jumps.get(current.platform())) {
                SearchState nextState = new SearchState(next, current.hasKey() || next.equals(key));
                if (previous.containsKey(nextState)) continue;
                previous.put(nextState, current);
                queue.addLast(nextState);
            }
        }
        return List.of();
    }

    /** Simulates ordinary jumps from sampled takeoff points in both directions. */
    private static Set<Platform> jumpDestinations(LevelMap map, List<Platform> platforms, Platform origin) {
        Set<Platform> destinations = new LinkedHashSet<>();
        for (int direction : new int[]{1, -1}) {
            for (double inset : new double[]{0.2, 0.6, 1.0, 1.4}) {
                double x = direction > 0
                        ? origin.right() + 1 - PlatformMotion.WIDTH - inset : origin.left() + inset;
                PlatformMotion jumper = new PlatformMotion(x, origin.row() + 1, true);
                for (int frame = 0; frame < 180; frame++) {
                    jumper.step(map, direction, frame == 0, false);
                    if (jumper.grounded) {
                        for (Platform landing : platforms) {
                            if (!landing.equals(origin) && landing.supports(jumper)) destinations.add(landing);
                        }
                        break;
                    }
                    if (jumper.y < -2) break;
                }
            }
        }
        return destinations;
    }
}
