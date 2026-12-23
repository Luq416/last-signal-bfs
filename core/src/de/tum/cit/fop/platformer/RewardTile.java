package de.tum.cit.fop.platformer;

/** A single permanent find whose collected appearance survives restarts. */
final class RewardTile extends Trigger {
    final Reward reward;
    boolean taken;

    /** Associates a full-cell pickup with a named unlock. */
    RewardTile(LevelMap.Cell cell, Reward reward) {
        super(cell, Sprite.FRAGMENT);
        this.reward = reward;
    }

    /** Opens the chest once and leaves it visibly empty on repeat visits. */
    @Override
    void onPlayerContact(Contacts world) {
        if (!taken) {
            taken = true;
            world.unlock(reward);
        }
    }

    /** Selects the open or closed pixel pattern. */
    @Override
    void draw(Painter painter, double alpha) {
        painter.device(reward.id, x(), y(), taken ? 1 : 0);
    }
}
