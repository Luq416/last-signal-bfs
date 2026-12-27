package de.tum.cit.fop.platformer;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** Runs one level's rules without requiring graphics, input devices or sound. */
final class GameWorld implements GameObject.Contacts {
    static final int MAX_LIVES = 5;
    private static final int SPEED_DURATION = 5 * PlatformMotion.HZ;
    private static final int SHIELD_GRACE = PlatformMotion.HZ / 2;

    /** Input sampled for a frame, consumed only when a simulation step runs. */
    interface Controls {
        /** Returns the held horizontal direction for every step in this frame. */
        int direction();

        /** Consumes one queued jump press. */
        boolean takeJump();

        /** Consumes one queued drop press. */
        boolean takeDrop();

        /** Consumes a press at the switch under the player. */
        default boolean takeUse() {
            return false;
        }

        /** Consumes a single maintenance tool strike. */
        default boolean takeStrike() {
            return false;
        }

        /** Consumes one queued Shift press, if this input source supports dashing. */
        default boolean takeDash() {
            return false;
        }
    }

    private final LevelMap source;
    private PowerCircuit circuit;
    private LevelMap level;
    private final List<FragileTile> panels = new ArrayList<>();
    private final List<SignalGate> gates = new ArrayList<>();
    private final List<HiddenRoom> rooms = new ArrayList<>();
    private final boolean keyRequired;
    private final GameEvents events;
    private final RespawnProtection protection = new RespawnProtection();
    private final List<TileObject> tiles = new ArrayList<>();
    private final List<Trigger> triggers = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Wire> wires = new ArrayList<>();
    private final List<MovingPlatform> decks = new ArrayList<>();
    private Player player;
    private int lives;
    boolean cheated;
    boolean god;
    private LevelMap.Cell reachedExit;
    private DamageCause pendingHit;
    private DamageCause lastLoss;
    private int lossSteps;
    private double elapsed;
    private int ticks;
    private int keyHint;
    private int speedSteps;
    private int shieldGrace;
    private boolean shield;
    private int fragments;
    private int keysCollected;
    private final EnumSet<Reward> rewards;
    private final Runnable save;
    private String notice = "";
    private int noticeSteps;

    /** Creates the initial session and connects protection to respawn events. */
    GameWorld(LevelMap level, GameEvents events) {
        this(level, events, EnumSet.noneOf(Reward.class), () -> { });
    }

    /** Shares permanent finds with the current profile, keeping probes isolated. */
    GameWorld(LevelMap level, GameEvents events, EnumSet<Reward> rewards, Runnable save) {
        this.rewards = rewards;
        this.save = save;
        source = level;
        keyRequired = level.tiles().stream().anyMatch(tile -> tile.id() == LevelMap.KEY);
        this.events = events;
        events.listen(protection::onEvent);
        restart();
    }

    /** Restores the timer, inventory, actors and all original map objects. */
    void restart() {
        god = false;
        elapsed = 0;
        ticks = 0;
        noticeSteps = 0;
        fragments = 0;
        keysCollected = 0;
        speedSteps = 0;
        shieldGrace = 0;
        shield = false;
        lives = 3;
        reachedExit = null;
        pendingHit = lastLoss = null;
        lossSteps = 0;
        level = new LevelMap(source);
        circuit = new PowerCircuit(level);
        rooms.clear();
        gates.clear();
        panels.clear();
        decks.clear();
        tiles.clear();
        triggers.clear();
        enemies.clear();
        wires.clear();
        for (LevelMap.Tile tile : level.tiles()) {
            GameObject object = GameObjectFactory.create(level, tile);
            if (object instanceof TileObject terrain) tiles.add(terrain);
            if (object instanceof Trigger trigger) triggers.add(trigger);
            if (object instanceof RewardTile find) {
                find.taken = rewards.contains(find.reward);
                HiddenRoom room = HiddenRoom.find(level, find.spawn, find.reward);
                if (room != null) rooms.add(room);
            }
            if (object instanceof Enemy enemy) enemies.add(enemy);
            if (object instanceof Wire wire) wires.add(wire);
            if (object instanceof MovingPlatform deck) decks.add(deck);
            if (object instanceof FragileTile panel) panels.add(panel);
            if (object instanceof SignalGate gate) gates.add(gate);
            if (object instanceof PowerSwitch station) circuit.add(station);
        }
        spawnPlayer();
        events.emit(GameEvent.RESTARTED);
    }

    /** Applies a locked exit to this player alone, leaving map and generator probes unchanged. */
    private void spawnPlayer() {
        keyHint = 0;
        player = GameObjectFactory.player(level);
        player.body.decks = decks;
        player.equip(rewards);
        for (MovingPlatform deck : decks) {
            if (deck.top(1) == player.y() && deck.under(player.x(), 1)) player.body.grounded = true;
        }
        if (!exitOpen()) {
            player.body.setExtraSolid(LevelMap.EXIT);
            if (level.idAt(player.spawn.x(), player.spawn.y() - 1) == LevelMap.EXIT) {
                player.body.grounded = true;
            }
        }
    }

    /** Runs complete fixed steps and returns the interpolation fraction for drawing. */
    double advance(float delta, Controls controls) {
        if (running()) elapsed += Math.min(delta, 0.1);
        while (elapsed >= PlatformMotion.STEP && running()) {
            if (controls.takeUse()) use();
            if (controls.takeStrike()) strike(controls.direction());
            step(controls.direction(), controls.takeJump(), controls.takeDrop(), controls.takeDash());
            elapsed -= PlatformMotion.STEP;
        }
        return running() ? elapsed / PlatformMotion.STEP : 1;
    }

    /** Returns the current attempt's power indicators. */
    PowerCircuit circuit() {
        return circuit;
    }

    /** Routes a single interaction and recomputes both exit requirements. */
    void use() {
        if (!circuit.present()) return;
        boolean wasOpen = exitOpen();
        announce(circuit.activate(player));
        refreshExit(wasOpen);
    }

    /** Synchronizes physical blocking with the decision used by the flag trigger. */
    private void refreshExit(boolean wasOpen) {
        keyHint = 0;
        player.body.setExtraSolid(exitOpen() ? LevelMap.EMPTY : LevelMap.EXIT);
        if (!wasOpen && exitOpen()) events.emit(GameEvent.DOOR_OPENED);
    }

    /** Resolves a tool press against one facing access panel. */
    void strike(int direction) {
        int heading = direction == 0 ? player.facing() : direction;
        for (FragileTile panel : panels) {
            if (panel.strike(level, player, heading)) {
                events.emit(GameEvent.PANEL_OPENED);
                break;
            }
        }
    }

    /** Runs an ordinary movement step, as used by the generated-route checks. */
    void step(int direction, boolean jump, boolean drop) {
        step(direction, jump, drop, false);
    }

    /** Resolves movement, falls, contacts and enemy actions on one fixed clock. */
    void step(int direction, boolean jump, boolean drop, boolean dash) {
        if (!running()) return;
        ticks++;
        if (noticeSteps > 0) noticeSteps--;
        if (lossSteps > 0) lossSteps--;
        if (keyHint > 0) keyHint--;
        if (shieldGrace > 0) shieldGrace--;
        for (Wire wire : wires) wire.advance();
        for (FragileTile panel : panels) panel.advance(level, player);
        player.input(direction, jump, drop, dash, events);
        player.update(level, events, speedSteps > 0);
        if (speedSteps > 0) speedSteps--;
        if (player.body.touchedExtraSolid) keyHint = PlatformMotion.HZ;
        if (player.y() < -2) {
            loseLife(DamageCause.FALL);
            return;
        }
        for (Trigger trigger : triggers) {
            trigger.checkContact(player, this);
            if (finished() || pendingHit != null) break;
        }
        if (!finished() && pendingHit == null) {
            for (Enemy enemy : enemies) {
                enemy.update(level, player);
                enemy.checkContact(player, this);
                if (pendingHit != null) break;
            }
        }
        protection.advance();
        if (pendingHit != null) loseLife(pendingHit);
    }

    /** Equips a new ability immediately and persists the profile before level completion. */
    @Override
    public void unlock(Reward reward) {
        if (cheated) {
            announce("Practice run   /   Permanent rewards disabled");
            return;
        }
        if (!rewards.add(reward)) return;
        player.equip(rewards);
        save.run();
        events.emit(GameEvent.POWER_UP);
        announce("Unlocked   /   " + reward.label);
    }

    /** Reports a profile flag without exposing the mutable set. */
    boolean owns(Reward reward) {
        return rewards.contains(reward);
    }

    /** Shows a short message on the simulation clock. */
    private void announce(String message) {
        notice = message;
        noticeSteps = PlatformMotion.HZ * 2;
    }

    /** Returns the current equipment or objective message. */
    String notice() {
        return noticeSteps > 0 ? notice : "";
    }

    /** Turns the relay on when an uncollected key is touched. */
    @Override
    public void collectKey() {
        boolean wasOpen = exitOpen();
        keysCollected++;
        events.emit(GameEvent.KEY_COLLECTED);
        refreshExit(wasOpen);
    }

    /** Applies a single item, leaving excess hearts and shields on the map. */
    @Override
    public boolean collect(Pickup.Kind kind) {
        switch (kind) {
            case HEART -> {
                if (lives >= MAX_LIVES) return false;
                lives++;
            }
            case SPEED -> speedSteps = SPEED_DURATION;
            case SHIELD -> {
                if (shield) return false;
                shield = true;
            }
            case FRAGMENT -> {
                fragments++;
                boolean opened = false;
                for (SignalGate gate : gates) opened |= gate.update(level, fragments);
                if (opened) {
                    announce("3 signals   /   Archive open");
                    events.emit(GameEvent.PANEL_OPENED);
                }
            }
        }
        events.emit(kind == Pickup.Kind.FRAGMENT ? GameEvent.FRAGMENT_COLLECTED : GameEvent.POWER_UP);
        return true;
    }

    /** Completes a level only after all of its requirements are met. */
    @Override
    public void tryExit(LevelMap.Cell exit) {
        if (!exitOpen()) return;
        reachedExit = exit;
        events.emit(GameEvent.LEVEL_COMPLETED);
    }

    /** Absorbs one impact and gives time to leave the obstacle before the next hit. */
    @Override
    public void hit(DamageCause cause) {
        if (god || protection.active() || shieldGrace > 0) return;
        if (shield) {
            shield = false;
            shieldGrace = SHIELD_GRACE;
            announce("Shield broken   /   " + cause.label);
            events.emit(GameEvent.SHIELD_BROKEN);
        } else {
            pendingHit = cause;
        }
    }

    /** Returns the latest cause during recovery and indefinitely on the loss screen. */
    DamageCause loss() {
        return lossSteps > 0 ? lastLoss : null;
    }

    /** Respawns actors while preserving inventory, terrain and machinery state. */
    private void loseLife(DamageCause cause) {
        pendingHit = null;
        lastLoss = cause;
        lossSteps = 3 * PlatformMotion.HZ;
        noticeSteps = 0;
        if (!god) lives--;
        events.emit(GameEvent.LIFE_LOST);
        if (lives == 0) {
            events.emit(GameEvent.GAME_OVER);
            return;
        }
        spawnPlayer();
        enemies.replaceAll(enemy -> GameObjectFactory.enemy(level, enemy.spawn));
        events.emit(GameEvent.RESPAWNED);
    }

    /** Returns the current player, including after a respawn. */
    Player player() {
        return player;
    }

    /** Covers undiscovered archive interiors before the player is drawn. */
    void drawCovers(GameObject.Painter painter) {
        for (HiddenRoom room : rooms) room.draw(painter, level);
    }

    /** Returns moving surfaces in simulation order. */
    List<MovingPlatform> decks() {
        return decks;
    }

    /** Returns terrain in back-to-front drawing order. */
    Iterable<TileObject> tiles() {
        return tiles;
    }

    /** Returns all enemy types in simulation order. */
    Iterable<Enemy> enemies() {
        return enemies;
    }

    /** Reports whether the technician is in the bright part of a respawn blink. */
    boolean playerVisible() {
        return finished() || protection.visible();
    }

    /** Reports whether the simulation accepts another step. */
    boolean running() {
        return lives > 0 && !finished();
    }

    /** Returns the remaining number of lives. */
    int lives() {
        return lives;
    }

    /** Reports whether a key has been collected. */
    boolean hasKey() {
        return keysCollected > 0;
    }

    /** Requires both conditions on maps combining keys and switches. */
    boolean exitOpen() {
        return circuit.powered() && (!keyRequired || hasKey());
    }

    /** Displays the locked-door hint briefly after contact ends. */
    boolean needsKeyHint() {
        return keyHint > 0;
    }

    /** Returns the number of unspent shield charges as a yes/no flag. */
    boolean shielded() {
        return shield;
    }

    /** Returns the exact remaining duration of the speed boost. */
    int speedSteps() {
        return speedSteps;
    }

    /** Returns all signal pieces picked up in this attempt. */
    int fragments() {
        return fragments;
    }

    /** Counts each key once, including optional keys after unlocking. */
    int keysCollected() {
        return keysCollected;
    }

    /** Counts whole simulated seconds, frozen on completion or game over. */
    int seconds() {
        return ticks / PlatformMotion.HZ;
    }

    /** Computes the live score, which becomes final when the simulation stops. */
    int score() {
        return ScoreCalculator.calculate(seconds(), lives, fragments);
    }

    /** Reports whether the open exit was reached. */
    boolean finished() {
        return reachedExit != null;
    }

    /** Returns the actual flag touched on a map with one or more exits. */
    LevelMap.Cell reachedExit() {
        return reachedExit;
    }

    /** Places the technician on an unobstructed cell, clearing old platform contacts. */
    void teleport(int x, int y) {
        if (x < 0 || y < 0 || x >= level.width() || y >= level.height() || level.isSolid(x, y)
                || !exitOpen() && level.idAt(x, y) == LevelMap.EXIT) {
            throw new IllegalArgumentException("Destination blocked or outside map.");
        }
        spawnPlayer();
        player.body.x = player.previousX = x + (1 - player.width) / 2;
        player.body.y = player.previousY = y;
        player.body.grounded = level.isSolid(x, y - 1) || level.idAt(x, y - 1) == LevelMap.PLATFORM;
    }

    /** Applies a validated console life count. */
    void setLives(int value) {
        if (value < 1 || value > MAX_LIVES) throw new IllegalArgumentException("Lives must be 1 to 5.");
        lives = value;
    }

    /** Copies gameplay state at a fixed-step boundary, including the fractional frame. */
    RunSnapshot snapshot() {
        RunSnapshot s = new RunSnapshot();
        s.lives = lives;
        s.score = score();
        s.ticks = ticks;
        s.elapsed = elapsed;
        s.keys = keysCollected;
        s.keyHint = keyHint;
        s.fragments = fragments;
        s.speed = speedSteps;
        s.shield = shield;
        s.grace = shieldGrace;
        s.protection = protection.remaining;
        s.connected = circuit.connected();
        s.god = god;
        s.cheated = cheated;
        if (finished()) {
            s.exitX = reachedExit.x();
            s.exitY = reachedExit.y();
        }
        s.player = RunSnapshot.Body.capture(player);
        s.enemies = enemies.stream().map(RunSnapshot.Body::capture).toArray(RunSnapshot.Body[]::new);
        s.panels = panels.stream().mapToInt(panel -> panel.age).toArray();
        s.wires = wires.stream().mapToInt(wire -> wire.tick).toArray();
        s.taken = new boolean[triggers.size()];
        for (int i = 0; i < triggers.size(); i++) {
            Trigger t = triggers.get(i);
            s.taken[i] = t instanceof Key k && k.collected || t instanceof Pickup p && p.collected
                    || t instanceof RewardTile r && r.taken;
        }
        s.decks = new RunSnapshot.Deck[decks.size()];
        for (int i = 0; i < decks.size(); i++) {
            MovingPlatform d = decks.get(i);
            var saved = new RunSnapshot.Deck();
            saved.phase = d.phase;
            saved.offset = d.offset;
            saved.previous = d.previous;
            s.decks[i] = saved;
        }
        return s;
    }

    /** Applies a checkpoint to a fresh world without firing pickups or completion events. */
    void restore(RunSnapshot s) {
        if (s.lives < 1 || s.lives > MAX_LIVES || s.ticks < 0 || s.god && !s.cheated
                || s.score != ScoreCalculator.calculate(s.ticks / PlatformMotion.HZ, s.lives, s.fragments)
                || s.decks.length != decks.size() || s.enemies.length != enemies.size()
                || s.panels.length != panels.size() || s.wires.length != wires.size()
                || s.taken.length != triggers.size() || s.player.animation == null
                || s.player.animation.index < 0 || s.player.animation.index >= s.player.animation.pose.count) {
            throw new IllegalArgumentException("Invalid checkpoint");
        }
        lives = s.lives;
        ticks = s.ticks;
        elapsed = s.elapsed;
        keysCollected = s.keys;
        keyHint = s.keyHint;
        fragments = s.fragments;
        speedSteps = s.speed;
        shield = s.shield;
        shieldGrace = s.grace;
        protection.remaining = s.protection;
        god = s.god;
        cheated = s.cheated;
        if (s.exitX >= 0) reachedExit = new LevelMap.Cell(s.exitX, s.exitY);
        circuit.restore(s.connected);
        for (SignalGate gate : gates) gate.update(level, fragments);
        for (int i = 0; i < panels.size(); i++) {
            FragileTile panel = panels.get(i);
            panel.age = s.panels[i];
            if (panel.age >= FragileTile.DELAY) level.removeObstacle(panel.spawn);
        }
        for (int i = 0; i < wires.size(); i++) wires.get(i).tick = s.wires[i];
        for (int i = 0; i < triggers.size(); i++) {
            Trigger t = triggers.get(i);
            if (t instanceof Key k) k.collected = s.taken[i];
            if (t instanceof Pickup p) p.collected = s.taken[i];
            if (t instanceof RewardTile r) r.taken = s.taken[i] || rewards.contains(r.reward);
        }
        for (int i = 0; i < decks.size(); i++) {
            MovingPlatform d = decks.get(i);
            d.phase = s.decks[i].phase;
            d.previous = s.decks[i].previous;
            d.offset = s.decks[i].offset;
        }
        for (int i = 0; i < enemies.size(); i++) s.enemies[i].apply(enemies.get(i));
        s.player.apply(player);
        player.body.setExtraSolid(exitOpen() ? LevelMap.EMPTY : LevelMap.EXIT);
    }
}
