package de.tum.cit.fop.platformer;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static de.tum.cit.fop.platformer.GameEvent.*;

/** Exercises stage two with ordinary inputs and small, isolated course maps. */
final class MechanicsCheck {
    /** Prevents construction of this test helper. */
    private MechanicsCheck() { }

    /** Runs the fixed-step checks and a complete pass through the menu's mechanics map. */
    static void verify(LevelMap mechanics) throws IOException {
        dashAndDoor();
        pickupsAndDamage();
        wireCycle();
        enemies();
        replay(mechanics);
        System.out.println("Passed: dash, locked/keyless exits, pickups, wire, enemies and test-mechanics");
    }

    /** Builds a 13-column test lane with optional holes, using the course parser. */
    private static LevelMap lane(String objects, int... gaps) throws IOException {
        StringBuilder text = new StringBuilder("1,1=2\n12,1=3\n");
        for (int x = 0; x <= 12; x++) {
            boolean floor = true;
            for (int gap : gaps) if (x == gap) floor = false;
            if (floor) text.append(x).append(",0=0\n");
        }
        return LevelMap.read(new StringReader(text.append(objects).toString()));
    }

    /** Advances without special actions. */
    private static void move(GameWorld world, int direction, int steps) {
        for (int i = 0; i < steps; i++) world.step(direction, false, false);
    }

    /** Fails even when Java's optional assertions are disabled. */
    private static void require(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }

    /** Checks dash collision, a second press during cooldown and a wall-free generator probe. */
    private static void dashAndDoor() throws IOException {
        GameEvents events = new GameEvents();
        List<GameEvent> log = new ArrayList<>();
        events.listen(log::add);
        GameWorld wall = new GameWorld(lane("3,1=0"), events);
        wall.step(0, false, false, true);
        move(wall, 0, 20);
        require(wall.player().x() == 3 - PlatformMotion.WIDTH && !wall.player().dashing(), "Dash crossed wall");
        wall.step(-1, false, false, true);
        require(Collections.frequency(log, DASHED) == 1, "Early dash");
        move(wall, 0, 98);
        wall.step(-1, false, false, true);
        require(Collections.frequency(log, DASHED) == 2 && wall.player().dashing(), "Cooldown never ended");
        move(wall, 0, 20);
        require(wall.player().x() == 0, "Dashed through invisible edge");

        LevelMap locked = lane("3,1=3\n6,1=6");
        GameWorld door = new GameWorld(locked, new GameEvents());
        door.step(1, false, false, true);
        move(door, 1, 25);
        require(door.player().x() == 3 - PlatformMotion.WIDTH && !door.exitOpen()
                && door.needsKeyHint() && !door.finished(), "Locked exit failed to block or prompt");
        PlatformMotion probe = new PlatformMotion(1.15, 1, true);
        for (int i = 0; i < 50; i++) probe.step(locked, 1, false, false);
        require(probe.touches(new LevelMap.Cell(3, 1)) && !locked.isSolid(3, 1), "Lock leaked into BFS");
        GameWorld above = new GameWorld(lane("1,3=3\n8,1=6"), new GameEvents());
        above.step(0, true, false);
        move(above, 0, 28);
        require(above.needsKeyHint() && above.player().y() <= 3 - PlatformMotion.HEIGHT, "Lock ceiling");
        GameWorld open = new GameWorld(lane("3,1=3"), new GameEvents());
        move(open, 1, 60);
        require(open.finished() && open.exitOpen() && !open.hasKey(), "Keyless exit stayed closed");
    }

    /** Verifies caps, exact boost expiry, one-use shielding, fall damage and respawn protection. */
    private static void pickupsAndDamage() throws IOException {
        GameWorld hearts = new GameWorld(lane("2,1=11\n3,1=11\n4,1=11\n5,1=14"), new GameEvents());
        move(hearts, 1, 92);
        move(hearts, -1, 92);
        require(hearts.lives() == 5 && hearts.fragments() == 1, "Life cap or pickup consumed twice");
        GameWorld speed = new GameWorld(lane("2,1=12"), new GameEvents());
        double start = speed.player().x();
        move(speed, 1, 4);
        double boostedStart = speed.player().x();
        require(speed.speedSteps() == 600, "Boost not granted for five seconds");
        move(speed, 1, 4);
        double fast = speed.player().x() - boostedStart;
        move(speed, 0, 596);
        double normalStart = speed.player().x();
        move(speed, 1, 4);
        require(speed.speedSteps() == 0 && Math.abs(fast - (boostedStart - start) * 1.5) < 1e-8
                && Math.abs(speed.player().x() - normalStart - (boostedStart - start)) < 1e-8, "Speed expiry");

        GameWorld spikes = new GameWorld(lane("2,1=13\n3,1=4\n6,1=4"), new GameEvents());
        move(spikes, 1, 62);
        require(!spikes.shielded() && spikes.lives() == 3 && spikes.player().x() > 3, "Shield failed");
        move(spikes, 1, 38);
        require(spikes.lives() == 2 && spikes.player().x() < 1.5, "Second impact did not respawn");
        move(spikes, 1, 45);
        move(spikes, 0, 125);
        require(spikes.lives() == 2 && !spikes.shielded(), "Respawn protection or single-use pickup");
        move(spikes, 0, 15);
        require(spikes.lives() == 1, "Respawn protection did not end");
        GameWorld pit = new GameWorld(lane("2,1=13", 3, 4, 5, 6, 7), new GameEvents());
        for (int i = 0; i < 200 && pit.lives() == 3; i++) move(pit, 1, 1);
        require(pit.lives() == 2 && pit.shielded() && pit.player().x() == 1.15, "Shield blocked a fall");
    }

    /** Holds still on the cable across exact phase boundaries, then checks the next safe window. */
    private static void wireCycle() throws IOException {
        GameWorld world = new GameWorld(lane("2,1=10"), new GameEvents());
        Wire wire = null;
        for (TileObject tile : world.tiles()) if (tile instanceof Wire cable) wire = cable;
        require(wire != null && wire.phase() == Wire.Phase.SAFE, "Missing safe wire");
        move(world, 1, 23);
        move(world, 0, 216);
        require(wire.phase() == Wire.Phase.SAFE && world.lives() == 3, "Early spark");
        move(world, 0, 120);
        require(wire.phase() == Wire.Phase.WARNING && world.lives() == 3, "Harmful warning");
        move(world, 0, 1);
        require(wire.phase() == Wire.Phase.LIVE && world.lives() == 2, "Live wire not harmful");
        move(world, 0, 180);
        require(wire.phase() == Wire.Phase.SAFE && world.lives() == 2, "Cable did not cycle");
    }

    /** Exercises each enemy in isolation so a death cannot reset the state being inspected. */
    private static void enemies() throws IOException {
        for (String obstacle : List.of("5,1=0", "5,1=1", "")) {
            LevelMap map = lane("3,1=5\n" + obstacle, obstacle.isEmpty() ? 5 : -1);
            Enemy patrol = GameObjectFactory.enemy(map, new LevelMap.Cell(3, 1));
            Player target = GameObjectFactory.player(map);
            for (int tick = 0; tick < 60; tick++) patrol.update(map, target);
            require(patrol instanceof PatrolEnemy && patrol.state == Enemy.State.PATROLLING
                    && patrol.facing() < 0 && patrol.y() == 1, "Patrol did not reverse at " + obstacle);
        }
        for (String obstacle : List.of("3,1=0", "3,1=4", "3,1=10", "")) {
            LevelMap map = lane("5,1=8\n" + obstacle, obstacle.isEmpty() ? 3 : -1);
            AttackEnemy attacker = (AttackEnemy) GameObjectFactory.enemy(map, new LevelMap.Cell(5, 1));
            Player far = new Player(map, new LevelMap.Cell(11, 1));
            attacker.update(map, far);
            require(!attacker.alerted() && attacker.x() == 5.15, "Distant sentry moved");
            Player target = GameObjectFactory.player(map);
            attacker.update(map, target);
            require(attacker.state == Enemy.State.CHASING && attacker.x() < 5.15, "No detection");
            for (int tick = 0; tick < 60; tick++) attacker.update(map, target);
            double stopped = attacker.x();
            for (int tick = 0; tick < 60; tick++) attacker.update(map, target);
            require(attacker.alerted() && attacker.state == Enemy.State.BLOCKED && stopped == attacker.x()
                    && attacker.facing() < 0, "Sentry turned at " + obstacle);
            attacker.update(map, far);
            require(!attacker.alerted() && attacker.x() == stopped, "Sentry did not return to idle");
        }
        LevelMap map = lane("5,1=9");
        Enemy jumper = GameObjectFactory.enemy(map, new LevelMap.Cell(5, 1));
        Player target = GameObjectFactory.player(map);
        double[] peaks = new double[2];
        for (int tick = 1; tick < 720; tick++) {
            jumper.update(map, target);
            require(jumper.x() == 5.15, "Jump drift");
            if (tick >= 240) {
                int cycle = tick / 240 - 1;
                peaks[cycle] = Math.max(peaks[cycle], jumper.y());
                if (tick % 240 == 0) require(jumper.state == Enemy.State.JUMPING, "Jump timing");
                if (tick % 240 == 239) require(jumper.state == Enemy.State.IDLE, "Jumper did not land");
            }
        }
        require(peaks[0] > 3 && peaks[0] == peaks[1], "Different jump heights");
    }

    /** Runs to the locked exit, turns back for the raised key and finishes with all three fragments. */
    private static void replay(LevelMap mechanics) {
        GameEvents events = new GameEvents();
        List<GameEvent> log = new ArrayList<>();
        events.listen(log::add);
        GameWorld world = new GameWorld(mechanics, events);
        for (int tick = 0; tick < 900; tick++) {
            boolean jump = switch (tick) {
                case 26, 285, 355, 470, 565, 750 -> true;
                default -> false;
            };
            int direction = tick >= 735 && tick < 810 ? -1 : 1;
            world.step(direction, jump, false, tick == 0);
            if (tick == 734) require(world.needsKeyHint() && !world.exitOpen(), "Missed the lock");
        }
        require(world.finished() && world.hasKey() && world.lives() == 4 && world.fragments() == 3
                && world.seconds() == 7 && world.score() == 5530, "Mechanics replay failed: " + log);
        require(Collections.frequency(log, DOOR_OPENED) == 1 && log.contains(SHIELD_BROKEN)
                && log.indexOf(KEY_COLLECTED) < log.indexOf(DOOR_OPENED)
                && log.indexOf(DOOR_OPENED) < log.indexOf(LEVEL_COMPLETED), "Door event order");
        move(world, -1, 240);
        require(world.score() == 5530 && ScoreCalculator.calculate(500, 2, 1) == 1200, "Score not frozen");
        world.restart();
        require(!world.exitOpen() && world.lives() == 3 && world.fragments() == 0
                && world.speedSteps() == 0 && world.seconds() == 0 && world.player().cooldown() == 0,
                "Restart kept a previous run");
    }
}
