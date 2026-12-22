package de.tum.cit.fop.platformer;

import de.tum.cit.fop.platformer.PlayerAnimator.Pose;
import java.io.IOException;
import java.io.StringReader;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/** Records the frames requested by the real player without a graphics context. */
final class PlayerAnimationCheck implements GameObject.Painter {
    private Pose pose;
    private int index;
    private boolean right;
    private double feet;

    /** Starts a recorder with no previous frame. */
    private PlayerAnimationCheck() { }

    /** Exercises idle, run, air, landing, dash and repair poses on the simulation clock. */
    static void verify(LevelMap rooftop) throws IOException {
        var recorder = new PlayerAnimationCheck();
        recorder.movement(new GameWorld(rooftop, new GameEvents()));
        recorder.finish();
        System.out.println("Passed: technician frames, direction, landing and exit repair");
    }

    /** Checks indexed cycles and the last facing direction after the player stops. */
    private void movement(GameWorld world) {
        Set<Integer> idle = new HashSet<>();
        for (int tick = 0; tick < 360; tick++) {
            world.step(0, false, false);
            world.player().draw(this, 1);
            if (pose != Pose.IDLE || !right) throw new AssertionError("Unexpected idle pose");
            idle.add(index);
        }
        Set<Integer> run = new HashSet<>();
        for (int tick = 0; tick < 80; tick++) {
            world.step(1, false, false);
            world.player().draw(this, 1);
            if (pose != Pose.RUN || feet != world.player().y()) throw new AssertionError("Run anchor");
            run.add(index);
        }
        if (idle.size() != 2 || run.size() != 8) throw new AssertionError("Incomplete frame sequence");
        world.step(-1, false, false, true);
        world.player().draw(this, 1);
        if (right || pose != Pose.DASH) throw new AssertionError("Left dash");

        var air = EnumSet.noneOf(Pose.class);
        for (int tick = 0; tick < 120; tick++) {
            world.step(0, tick == 0, false);
            world.player().draw(this, 1);
            air.add(pose);
        }
        if (right || pose != Pose.IDLE || !air.containsAll(EnumSet.of(Pose.RISE, Pose.FALL, Pose.LAND))) {
            throw new AssertionError("Jump or facing at rest: " + air);
        }
    }

    /** Ends a jump at the second flag and verifies that the visual landing leaves physics frozen. */
    private void finish() throws IOException {
        LevelMap level = LevelMap.read(new StringReader("0,0=3\n1,0=0\n1,1=2\n5,0=0\n5,1=3\n"));
        GameWorld world = new GameWorld(level, new GameEvents());
        for (int i = 0; i < 120 && world.running(); i++) world.step(1, i == 0, false);
        LevelMap.Cell exit = world.reachedExit();
        if (!new LevelMap.Cell(5, 1).equals(exit)) throw new AssertionError("Wrong repair location");
        Player player = world.player();
        double y = player.y();
        double x = player.x() + player.width / 2;
        PlayerAnimator.drawFinish(this, exit, x, y, 0);
        if (pose != Pose.FALL || y <= exit.y()) throw new AssertionError("Expected airborne finish");
        PlayerAnimator.drawFinish(this, exit, x, y, 1);
        if (pose != Pose.REPAIR || feet != exit.y() || player.y() != y) throw new AssertionError("Repair anchor");
        world.restart();
        world.player().draw(this, 1);
        if (world.finished() || pose != Pose.IDLE) throw new AssertionError("Stale repair pose");
    }

    /** Captures the selected frame and rejects invalid texture indices. */
    @Override
    public void technician(Pose pose, int index, boolean right, double centerX, double feetY) {
        if (index < 0 || index >= pose.count) throw new AssertionError("Invalid frame: " + pose + index);
        this.pose = pose;
        this.index = index;
        this.right = right;
        this.feet = feetY;
    }

    /** A player must never draw from the enemy sheet. */
    @Override
    public void actor(Sprite sprite, boolean right, double centerX, double feetY) {
        throw new AssertionError("Unexpected enemy frame");
    }

    /** A player must never draw a terrain tile. */
    @Override
    public void tile(Sprite sprite, int x, int y) {
        throw new AssertionError("Unexpected terrain frame");
    }
}
