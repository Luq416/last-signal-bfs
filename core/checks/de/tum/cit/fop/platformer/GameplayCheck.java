package de.tum.cit.fop.platformer;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static de.tum.cit.fop.platformer.GameEvent.*;

/** Replays level inputs without a window, assets other than maps, or libGDX. */
public final class GameplayCheck implements GameWorld.Controls {
    private boolean jump;
    private boolean drop;
    private boolean dash;

    /** Starts with no queued input. */
    private GameplayCheck() { }

    /** Holds right throughout each replay. */
    @Override
    public int direction() {
        return 1;
    }

    /** Consumes a jump once, even when several steps run in one frame. */
    @Override
    public boolean takeJump() {
        boolean pressed = jump;
        jump = false;
        return pressed;
    }

    /** Consumes a request to drop through the planks. */
    @Override
    public boolean takeDrop() {
        boolean pressed = drop;
        drop = false;
        return pressed;
    }

    /** Keeps Shift queued across a frame with no simulation step. */
    @Override
    public boolean takeDash() {
        boolean pressed = dash;
        dash = false;
        return pressed;
    }

    /** Keeps internal fixtures outside the player-facing worlds directory. */
    private static LevelMap load(String name) throws IOException {
        String folder = name.startsWith("test-") ? "core/checks/worlds" : "assets/worlds";
        try (var reader = Files.newBufferedReader(Path.of(folder, name + ".properties"))) {
            return LevelMap.read(reader);
        }
    }

    /** Checks the completion frame and event order recorded before refactoring. */
    private static void replay(String name, LevelMap level, int firstJump, int secondJump,
                               int dropFrame, int finishFrame) {
        GameEvents events = new GameEvents();
        List<GameEvent> received = new ArrayList<>();
        events.listen(received::add);
        GameWorld world = new GameWorld(level, events);
        GameplayCheck input = new GameplayCheck();
        for (int frame = 0; frame <= finishFrame; frame++) {
            input.jump = frame == firstJump || frame == secondJump;
            input.drop = frame == dropFrame;
            world.advance(1f / 60, input);
            if (world.finished() != (frame == finishFrame)) {
                throw new AssertionError(name + " unexpected finish state at frame " + frame);
            }
        }
        List<GameEvent> expected = dropFrame < 0
                ? List.of(RESTARTED, JUMPED, LANDED, KEY_COLLECTED, DOOR_OPENED, JUMPED, LANDED, LEVEL_COMPLETED)
                : List.of(RESTARTED, JUMPED, KEY_COLLECTED, DOOR_OPENED, LANDED, LANDED,
                        JUMPED, LANDED, LEVEL_COMPLETED);
        if (!world.hasKey() || world.lives() != 3 || !received.equals(expected)) {
            throw new AssertionError(name + " failed: " + received);
        }
    }

    /** Walks into spikes and continues through the pits until the last life is lost. */
    private static void checkGameOver(LevelMap level) {
        GameEvents events = new GameEvents();
        List<GameEvent> received = new ArrayList<>();
        events.listen(received::add);
        GameWorld world = new GameWorld(level, events);
        GameplayCheck input = new GameplayCheck();
        for (int frame = 0; frame < 460; frame++) {
            world.advance(1f / 60, input);
            if (frame == 48 && (world.lives() != 2 || world.playerVisible())) {
                throw new AssertionError("Expected first spike hit and respawn blink");
            }
        }
        List<GameEvent> expected = List.of(RESTARTED, LIFE_LOST, RESPAWNED, LIFE_LOST,
                RESPAWNED, LIFE_LOST, GAME_OVER);
        if (world.running() || world.finished() || world.lives() != 0 || !received.equals(expected)) {
            throw new AssertionError("Unexpected game over: " + received);
        }
    }

    /** Checks that a patrol hit preserves the key and a full restart restores it. */
    private static void checkRespawn(LevelMap level) {
        GameEvents events = new GameEvents();
        List<GameEvent> received = new ArrayList<>();
        events.listen(received::add);
        GameWorld world = new GameWorld(level, events);
        GameplayCheck input = new GameplayCheck();
        for (int frame = 0; frame <= 93; frame++) {
            input.jump = frame == 8 || frame == 52;
            world.advance(1f / 60, input);
        }
        List<GameEvent> expected = List.of(RESTARTED, JUMPED, KEY_COLLECTED, DOOR_OPENED, LANDED,
                JUMPED, LIFE_LOST, RESPAWNED);
        if (!world.hasKey() || world.lives() != 2 || !received.equals(expected)) {
            throw new AssertionError("Unexpected patrol contact: " + received);
        }
        world.restart();
        if (world.hasKey() || world.lives() != 3 || !world.playerVisible() || !world.running()) {
            throw new AssertionError("Restart did not restore the initial state");
        }
        for (int frame = 0; frame < 40; frame++) {
            input.jump = frame == 8;
            world.advance(1f / 60, input);
        }
        if (!world.hasKey()) throw new AssertionError("Key missing after restart");
    }

    /** Compares a half-second of movement against sixty individual physics steps. */
    private static void checkTiming(LevelMap level, boolean dash) {
        GameWorld reference = new GameWorld(level, new GameEvents());
        for (int step = 0; step < 60; step++) reference.step(1, step == 0, false, dash && step == 0);
        for (int fps : new int[]{30, 60, 120, 144, 240}) {
            GameWorld world = new GameWorld(level, new GameEvents());
            GameplayCheck input = new GameplayCheck();
            input.jump = true;
            input.dash = dash;
            for (int frame = 0; frame < fps / 2; frame++) world.advance(1f / fps, input);
            if (world.player().x() != reference.player().x() || world.player().y() != reference.player().y()
                    || world.player().cooldown() != reference.player().cooldown()) {
                throw new AssertionError("Movement changed at " + fps + " FPS");
            }
        }
    }

    /** Loads a sparse unbounded course, skips an unknown ID and reaches a second exit. */
    private static void checkImport() throws IOException {
        LevelMap map = LevelMap.read(new StringReader("0,0=0\n1,0=0\n2,0=0\n3,0=0\n4,0=0\n"
                + "0,1=2\n1,1=99\n2,1=6\n4,1=3\n0,8=3\n"));
        if (map.idAt(1, 1) != LevelMap.EMPTY || map.count(LevelMap.EXIT) != 2 || map.count(LevelMap.BORDER) != 0) {
            throw new AssertionError("Unexpected import");
        }
        GameWorld world = new GameWorld(map, new GameEvents());
        for (int i = 0; i < 80; i++) world.step(-1, false, false);
        if (world.player().x() != 0) throw new AssertionError("Invisible left boundary");
        for (int i = 0; i < 120; i++) world.step(1, false, false);
        if (!world.hasKey() || !new LevelMap.Cell(4, 1).equals(world.reachedExit())) {
            throw new AssertionError("Custom course failed");
        }
        System.out.println("Passed: sparse course, unknown ID, invisible edge and multiple exits");
    }

    /** Runs the regression suite from the repository root. */
    public static void main(String[] args) throws IOException {
        LevelMap rooftop = load("rooftop");
        LevelMap actors = load("test-actors");
        checkTiming(rooftop, false);
        checkTiming(rooftop, true);
        replay("rooftop", rooftop, 40, 155, -1, 230);
        replay("test-actors", actors, 8, 163, 49, 232);
        checkRespawn(actors);
        checkGameOver(actors);
        System.out.println("Passed: rooftop, test-actors, events, restart and 30/60/120/144/240 FPS");
        MechanicsCheck.verify(load("test-mechanics"));
        PlayerAnimationCheck.verify(rooftop);
        LevelToolCheck.verify(rooftop, actors, load("test-mechanics"));
        checkImport();
        ReleaseCheck.verify();
        ExtensionCheck.verify();
        CampaignCheck.verify();
        RouteCheck.verifySeeds(1000);
    }
}
