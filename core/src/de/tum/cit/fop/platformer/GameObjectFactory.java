package de.tum.cit.fop.platformer;

/** Translates course object IDs into their runtime representations. */
final class GameObjectFactory {
    /** Prevents instances of this stateless factory. */
    private GameObjectFactory() { }

    /** Creates the technician at the first entrance in map order. */
    static Player player(LevelMap level) {
        return new Player(level, level.first(LevelMap.ENTRY));
    }

    /** Restores the original enemy type and behaviour after a lost life. */
    static Enemy enemy(LevelMap level, LevelMap.Cell spawn) {
        return switch (level.idAt(spawn.x(), spawn.y())) {
            case LevelMap.ENEMY -> new PatrolEnemy(level, spawn);
            case LevelMap.ATTACKER -> new AttackEnemy(level, spawn);
            case LevelMap.JUMPER -> new JumpEnemy(level, spawn);
            default -> throw new IllegalArgumentException("No enemy at " + spawn);
        };
    }

    /** Builds a map object, leaving unsupported cells empty. */
    static GameObject create(LevelMap level, LevelMap.Tile tile) {
        LevelMap.Cell cell = tile.cell();
        return switch (tile.id()) {
            case LevelMap.WALL -> new Wall(cell);
            case LevelMap.BORDER -> new Border(cell);
            case LevelMap.ENTRY -> new Entry(cell);
            case LevelMap.EXIT -> new Exit(cell);
            case LevelMap.TRAP -> new Trap(cell);
            case LevelMap.ENEMY, LevelMap.ATTACKER, LevelMap.JUMPER -> enemy(level, cell);
            case LevelMap.KEY -> new Key(cell);
            case LevelMap.PLATFORM -> new Platform(cell);
            case LevelMap.WIRE -> new Wire(cell);
            case LevelMap.HEART -> new Pickup(cell, Pickup.Kind.HEART);
            case LevelMap.SPEED -> new Pickup(cell, Pickup.Kind.SPEED);
            case LevelMap.SHIELD -> new Pickup(cell, Pickup.Kind.SHIELD);
            case LevelMap.FRAGMENT -> new Pickup(cell, Pickup.Kind.FRAGMENT);
            case LevelMap.SHUTTLE -> new MovingPlatform(level, cell, false);
            case LevelMap.LIFT -> new MovingPlatform(level, cell, true);
            case LevelMap.CRUMBLE -> new FragileTile(cell, false);
            case LevelMap.WEAK_WALL -> new FragileTile(cell, true);
            case LevelMap.JUMP_CHEST -> new RewardTile(cell, Reward.DOUBLE_JUMP);
            case LevelMap.DASH_CHEST -> new RewardTile(cell, Reward.LONG_DASH);
            case LevelMap.SIGNAL_GATE -> new SignalGate(cell);
            case LevelMap.BADGE -> new RewardTile(cell, Reward.BADGE);
            case LevelMap.TAPE -> new RewardTile(cell, Reward.TAPE);
            case LevelMap.SWITCH_ONE -> new PowerSwitch(cell, LevelMap.SWITCH_ONE);
            case LevelMap.SWITCH_TWO -> new PowerSwitch(cell, LevelMap.SWITCH_TWO);
            case LevelMap.SWITCH_THREE -> new PowerSwitch(cell, LevelMap.SWITCH_THREE);
            case LevelMap.RESET -> new PowerSwitch(cell, LevelMap.RESET);
            default -> null;
        };
    }
}
