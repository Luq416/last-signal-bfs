package de.tum.cit.fop.platformer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;

/** Offline converter, reachability check and seeded map exporter. */
public final class LevelTool {
    /** Prevents construction of this command-line entry point. */
    private LevelTool() { }

    /** Accepts file names relative to the project root and refuses to replace existing drawings. */
    public static void main(String[] args) throws IOException {
        if (args.length == 3 && args[0].equals("convert")) {
            write(TextMap.parse(Files.readAllLines(Path.of(args[1]))), Path.of(args[2]));
        } else if ((args.length == 3 || args.length == 4) && args[0].equals("generate")) {
            long seed = args[1].startsWith("-") ? Long.parseLong(args[1]) : Long.parseUnsignedLong(args[1]);
            var difficulty = args.length == 4 ? BfsLevelGenerator.Difficulty.valueOf(args[3].toUpperCase(Locale.ROOT))
                    : BfsLevelGenerator.Difficulty.NORMAL;
            BfsLevelGenerator.Result result = BfsLevelGenerator.generate(seed, difficulty);
            System.out.println(difficulty + " passed static search and one timed GameWorld replay.");
            System.out.println("Pieces " + result.pieces() + ", retries " + result.retries());
            write(result.map(), Path.of(args[2]));
        } else if (args.length == 2 && args[0].equals("check")) {
            try (var reader = Files.newBufferedReader(Path.of(args[1]))) {
                System.out.println("Static terrain only. No timing, moving decks, destruction, gate opening or switch logic.");
                LevelChecker.Result check = LevelChecker.check(LevelMap.read(reader));
                if (!check.reachable()) throw new IllegalArgumentException(check.message());
                System.out.println(check.message() + " in " + check.route().size() + " moves.");
            }
        } else {
            throw new IllegalArgumentException("Expected convert input.txt output.properties, "
                    + "check map.properties or generate seed output.properties [easy|normal|hard]");
        }
    }

    /** Writes only occupied course cells and creates the requested directory if necessary. */
    private static void write(LevelMap map, Path path) throws IOException {
        if (!path.toString().endsWith(".properties")) throw new IllegalArgumentException("Expected .properties output");
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        try (var writer = Files.newBufferedWriter(path, StandardOpenOption.CREATE_NEW)) {
            map.write(writer);
        }
        System.out.println("Saved " + path);
    }
}
