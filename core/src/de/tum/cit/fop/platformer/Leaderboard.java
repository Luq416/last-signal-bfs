package de.tum.cit.fop.platformer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Keeps independent local top tens, using full physics ticks to break score ties. */
final class Leaderboard {
    String id, name;
    List<Entry> entries = new ArrayList<>();

    /** A single completed run, timed at 120 Hz. */
    static final class Entry {
        int score, ticks;
    }

    /** Separates custom maps from the campaign, including same-name imports. */
    static void record(List<Leaderboard> boards, RunSnapshot run, String name) {
        if (run.cheated || run.exitX < 0) return;
        String id = run.index >= 0 ? "story/" + run.index
                : "custom/" + name + "/" + Integer.toHexString(run.map.hashCode());
        Leaderboard board = boards.stream().filter(b -> id.equals(b.id)).findFirst().orElse(null);
        if (board == null) {
            board = new Leaderboard();
            board.id = id;
            board.name = run.index >= 0 ? name : name + "   /   " + Integer.toHexString(run.map.hashCode());
            boards.add(board);
        }
        Entry result = new Entry();
        result.score = run.score;
        result.ticks = run.ticks;
        board.entries.add(result);
        board.entries.sort(Comparator.comparingInt((Entry e) -> e.score).reversed().thenComparingInt(e -> e.ticks));
        if (board.entries.size() > 10) board.entries.remove(10);
    }
}
