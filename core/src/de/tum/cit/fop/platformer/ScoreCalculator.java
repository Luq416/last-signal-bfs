package de.tum.cit.fop.platformer;

/** Computes the current or final score from the same three session statistics. */
final class ScoreCalculator {
    /** Prevents construction of this stateless calculator. */
    private ScoreCalculator() { }

    /** Awards up to 3,000 time points plus remaining-life and signal bonuses. */
    static int calculate(int seconds, int lives, int fragments) {
        int timeBonus = Math.max(0, 3000 - 10 * seconds);
        return timeBonus + lives * 500 + fragments * 200;
    }
}
