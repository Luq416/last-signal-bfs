package de.tum.cit.fop.platformer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Exercises new terrain and objectives on the production fixed clock. */
final class ExtensionCheck {
    /** Contains only replay helpers. */
    private ExtensionCheck() { }

    /** Reads the same playable maps as the level browser. */
    static LevelMap load(String name) throws IOException {
        try (var reader = Files.newBufferedReader(Path.of("assets/worlds", name + ".properties"))) {
            return LevelMap.read(reader);
        }
    }

    /** Runs the focused suite from the repository root. */
    public static void main(String[] args) throws IOException {
        verify();
    }

    /** Runs each independent extension test. */
    static void verify() throws IOException {
        platforms();
        upperRoute();
        bridgeJump();
        terrain();
        upgrades();
        archives();
        power();
        System.out.println("Passed: extension maps and mechanics");
    }

    /** Checks crack delay, loss of support, solid walls and per-attempt isolation. */
    private static void terrain() throws IOException {
        LevelMap source = load("fault-line");
        GameWorld world = new GameWorld(source, new GameEvents());
        for (int i = 0; i < 68; i++) world.step(1, false, false);
        for (int i = 0; i < 40; i++) world.step(0, false, false);
        require(world.player().y() == 3, "Crack delay");
        for (int i = 0; i < 120; i++) world.step(0, false, false);
        require(world.player().y() == 1, "Collapsed plate");
        for (int trial = 0; trial < 2; trial++) {
            world.restart();
            world.strike(1);
            for (int i = 0; i < 230; i++) world.step(1, false, false, i == 170);
            world.strike(-1);
            world.step(1, false, false);
            require(Math.abs(world.player().x() - 10.3) < 1e-8, "No remote, reverse or dash break");
            world.strike(1);
            for (int i = 0; i < 130; i++) world.step(1, false, false);
            require(world.finished() && source.isSolid(11, 3), "Strike and replay");
        }
    }

    /** Acquires both upgrades by walking, then checks impulses, cooldown and replay. */
    private static void upgrades() throws IOException {
        LevelMap map = load("workshop");
        GameWorld world = new GameWorld(map, new GameEvents());
        for (int i = 0; i < 245; i++) world.step(1, false, false);
        require(world.owns(Reward.DOUBLE_JUMP) && world.owns(Reward.LONG_DASH), "Both chests");
        world.restart();
        for (int i = 0; i < 45; i++) world.step(0, i == 0, false);
        world.step(0, true, false);
        require(world.player().body.verticalSpeed > 10, "Second impulse");
        for (int i = 0; i < 40; i++) world.step(0, i == 25, false);
        require(world.player().y() > 5.9 && world.player().body.verticalSpeed < 2, "Third impulse blocked");
        for (int i = 0; i < 180; i++) world.step(0, false, false);
        for (int i = 0; i < 50; i++) world.step(0, i == 0 || i == 49, false);
        require(world.player().body.verticalSpeed > 10, "Landing restores air jump");
        world.restart();
        GameWorld basic = new GameWorld(map, new GameEvents());
        for (int i = 0; i < 30; i++) {
            world.step(0, false, false, i == 0);
            basic.step(0, false, false, i == 0);
        }
        require(world.player().x() > basic.player().x() + 1
                && world.player().cooldown() == basic.player().cooldown(), "Long dash");
        world.hit(DamageCause.SPIKES);
        world.step(0, false, false);
        require(world.lives() == 2, "Respawn");
        for (int i = 0; i < 30; i++) world.step(0, false, false, i == 0);
        require(world.player().x() > basic.player().x() + 1, "Keep equipment after respawn");
        walk(world, 20);
        for (int i = 0; i < 70; i++) world.step(1, false, false);
        require(world.finished(), "Workshop exit");
    }

    /** Walks toward a cell center, failing if the path is obstructed. */
    static void walk(GameWorld world, int column) {
        for (int i = 0; i < 650; i++) {
            double remaining = column + 0.15 - world.player().x();
            if (Math.abs(remaining) < 0.03) return;
            world.step(remaining > 0 ? 1 : -1, false, false);
        }
        throw new AssertionError("Blocked going to " + column + " at " + world.player().x());
    }

    /** Drops through a hatch or jumps up through the same boards. */
    private static void hatch(GameWorld world, boolean down) {
        for (int i = 0; i < 110; i++) world.step(0, !down && i == 0, down && i == 0);
        require(world.player().body.grounded && world.player().y() == (down ? 2 : 4), "Hatch traversal");
    }

    /** Enters both closed rooms, exits through the hatches and checks permanent finds. */
    private static void archives() throws IOException {
        GameWorld world = new GameWorld(load("archives"), new GameEvents());
        walk(world, 5);
        hatch(world, true);
        for (int i = 0; i < 40; i++) world.step(-1, false, false);
        require(!world.owns(Reward.BADGE) && world.player().x() == 5, "Sealed wall");
        world.strike(-1);
        walk(world, 2);
        require(world.owns(Reward.BADGE), "Crew badge");
        walk(world, 5);
        hatch(world, false);
        walk(world, 15);
        require(world.fragments() == 3, "All signals");
        hatch(world, true);
        walk(world, 20);
        require(world.owns(Reward.TAPE), "Archive tape");
        walk(world, 16);
        hatch(world, false);
        for (int i = 0; i < 150; i++) world.step(1, false, false);
        require(world.finished(), "Archives exit");
        world.restart();
        require(world.owns(Reward.TAPE) && world.owns(Reward.BADGE) && world.fragments() == 0, "Restart inventory");
        walk(world, 8);
        for (int i = 0; i < 100; i++) world.step(1, i == 0, false);
        walk(world, 15);
        require(world.fragments() == 2, "Miss one signal");
        hatch(world, true);
        world.strike(1);
        for (int i = 0; i < 60; i++) world.step(1, false, false, i == 0);
        require(Math.abs(world.player().x() - 16.3) < 1e-8, "Signal gate bypass");
        hatch(world, false);

        GameWorld story = new GameWorld(load("first-light"), new GameEvents());
        walk(story, 5);
        hatch(story, true);
        story.strike(-1);
        walk(story, 2);
        walk(story, 5);
        hatch(story, false);
        walk(story, 6);
        for (int i = 0; i < 100; i++) story.step(1, i == 0, false);
        walk(story, 22);
        hatch(story, true);
        walk(story, 26);
        require(story.owns(Reward.BADGE) && story.owns(Reward.TAPE), "First light vaults");
        walk(story, 22);
        hatch(story, false);
    }

    /** Solves the power room after wrong attempts, a manual reset and a full retry. */
    private static void power() throws IOException {
        LevelMap map = load("power-room");
        GameWorld world = new GameWorld(map, new GameEvents());
        require(map.count(LevelMap.KEY) == 0 && !world.exitOpen(), "Keyless locked flag");
        for (int i = 0; i < 320; i++) world.step(1, false, false);
        require(!world.finished() && world.needsKeyHint() && world.player().x() < 14, "No bypass");
        for (int attempt = 0; attempt < 2; attempt++) {
            walk(world, 4);
            world.use();
            require(world.circuit().progress().equals("0/3"), "Wrong order trips breaker");
            walk(world, 11);
            world.use();
            require(world.circuit().progress().equals("1/3"), "First relay");
            walk(world, 6);
            world.use();
            require(world.circuit().progress().equals("0/3"), "Reset station");
            walk(world, 11);
            world.use();
            walk(world, 4);
            world.use();
            require(world.circuit().progress().equals("2/3") && !world.exitOpen(), "Two relays");
            for (int i = 0; i < 100; i++) world.step(1, i == 0, false);
            require(world.player().y() == 5, "Reach top switch with basic jump");
            world.use();
            require(world.exitOpen(), "Power online");
            if (attempt == 0) {
                world.restart();
                require(!world.exitOpen(), "Retry closes exit");
            }
        }
        for (int i = 0; i < 160; i++) world.step(1, false, false);
        require(world.finished() && world.lives() == 3 && !world.hasKey(), "Powered finish");
        GameWorld mixed = new GameWorld(TextMap.parse(List.of("SK.1.E", "######")), new GameEvents());
        walk(mixed, 3);
        require(mixed.hasKey() && !mixed.exitOpen(), "Key cannot bypass power");
        mixed.use();
        require(mixed.exitOpen(), "Both conditions met");
    }

    /** Samples a full lift cycle with a single jump left from the heart on the bridge. */
    private static void bridgeJump() throws IOException {
        LevelMap map = load("switchyard");
        int landed = 0;
        for (int delay = 0; delay < 360; delay++) {
            GameWorld world = new GameWorld(map, new GameEvents());
            walk(world, 14);
            for (int i = 0; i < delay; i++) world.step(0, false, false);
            for (int i = 0; i < 110; i++) world.step(i < 46 ? -1 : 0, i == 0, false);
            if (world.player().body.grounded && world.player().y() > 4) landed++;
        }
        require(landed >= PlatformMotion.HZ, "Less than one second to board the lift");
        System.out.println("Switchyard lift boarding: " + landed + "/360");
    }

    /** Takes the optional Switchyard route using only the ordinary jump. */
    private static void upperRoute() throws IOException {
        GameWorld world = new GameWorld(load("switchyard"), new GameEvents());
        for (int tick = 0; tick < 760; tick++) {
            boolean right = tick < 133 || (tick >= 210 && tick < 320) || (tick >= 540 && tick < 636);
            world.step(right ? 1 : 0, tick == 91 || tick == 221 || tick == 540, false);
            if (tick == 179) require(world.player().y() == 5, "Board upper shuttle " + world.player().x());
            if (tick == 539) require(world.player().y() == 8, "Board upper lift " + world.player().x());
        }
        require(world.fragments() == 1 && world.player().y() < 9 && world.lives() == 3, "Bonus and collapse");
    }

    /** Checks individual mechanics without a graphics backend. */
    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    /** Checks exact rider offsets at both endpoints and midway between updates. */
    private static void platforms() throws IOException {
        GameWorld world = new GameWorld(load("lift-yard"), new GameEvents());
        require(world.decks().size() == 2, "Both rails");
        for (int tick = 0; tick < 720 && world.running(); tick++) {
            boolean right = tick < 96 || (tick >= 180 && tick < 232)
                    || (tick >= 300 && tick < 348) || tick >= 540;
            world.step(right ? 1 : 0, tick == 0 || tick == 300 || tick == 540, false);
            if (tick == 179) require(world.player().x() > 7.5 && world.player().y() == 3, "Shuttle ride");
            if (tick == 539) require(world.player().y() == 6, "Lift ride");
        }
        require(world.finished() && world.lives() == 3, "Lift yard exit");
        for (int fps : new int[]{30, 60, 120, 144, 240}) {
            GameWorld lift = new GameWorld(TextMap.parse(List.of("S.E", "V.#")), new GameEvents());
            GameWorld.Controls idle = new GameWorld.Controls() {
                /** Stays over the lift. */
                public int direction() { return 0; }
                /** Leaves the jump key released. */
                public boolean takeJump() { return false; }
                /** Keeps both feet on the platform. */
                public boolean takeDrop() { return false; }
            };
            for (int frame = 0; frame < fps * 5; frame++) lift.advance(1f / fps, idle);
            require(lift.player().body.grounded && lift.player().y() == 3, "Lift at " + fps + " FPS");
            for (int tick = 0; tick < 40; tick++) lift.step(0, false, tick == 0);
            require(lift.player().y() < lift.decks().get(0).top(1), "Drop through descending lift");
        }
        for (int index = 0; index < 2; index++) {
            world.restart();
            MovingPlatform rail = world.decks().get(index);
            Player rider = world.player();
            rider.body.x = rail.left(1) + 0.15;
            rider.body.y = rail.top(1);
            rider.body.grounded = true;
            for (int i = 1; i <= 1440; i++) {
                world.step(0, false, false);
                require(rider.body.grounded && rider.y() == rail.top(1)
                        && Math.abs(rider.x() - rail.left(1) - 0.15) < 1e-8, "Ride " + i);
                if (i > 1) require(Math.abs(rider.renderY(0.5) - rail.top(0.5)) < 1e-8
                        && Math.abs(rider.renderX(0.5) - rail.left(0.5) - 0.15) < 1e-8, "Interpolation");
                if (i == 180) require(rail.left(1) + rail.top(1) == rail.spawn.x() + rail.spawn.y() + 4, "Range");
            }
            world.step(0, true, false);
            require(!rider.body.grounded && rider.y() > rail.top(1), "Jump off");
        }
        GameWorld wall = new GameWorld(TextMap.parse(List.of("S..#E", "H..##")), new GameEvents());
        for (int i = 0; i < 500; i++) {
            wall.step(0, false, false);
            require(wall.player().x() + PlatformMotion.WIDTH <= 3, "Wall clipping");
        }
        GameWorld roof = new GameWorld(TextMap.parse(List.of("#..", "...", "S.E", "V.#")), new GameEvents());
        for (int i = 0; i < 500; i++) {
            roof.step(0, false, false);
            require(roof.player().y() + PlatformMotion.HEIGHT <= 3, "Ceiling clipping");
        }
    }
}
