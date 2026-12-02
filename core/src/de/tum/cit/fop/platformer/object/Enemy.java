package de.tum.cit.fop.platformer.object;

/** The spawn position and contact behavior of an enemy in the level. */
public final class Enemy extends GameObject {
    /** Places an enemy spawn marker. */
    Enemy(int x, int y) {
        super(x, y, ENEMY, Contact.DAMAGE);
    }
}
