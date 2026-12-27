package de.tum.cit.fop.platformer;

/** Chooses technician frames from completed physics steps without changing motion. */
final class PlayerAnimator {
    /** Each pose maps to a named sequence in technician.atlas. */
    enum Pose {
        IDLE("idle", 2), RUN("run", 8), RISE("rise"), FALL("fall"),
        DASH("dash"), LAND("land"), HURT("hurt"), REPAIR("repair");

        final String region;
        final int count;

        /** Describes a single pose. */
        Pose(String region) {
            this(region, 1);
        }

        /** Describes a sequence of indexed frames in playback order. */
        Pose(String region, int count) {
            this.region = region;
            this.count = count;
        }
    }

    private static final double RUN_FRAME_SECONDS = 0.08;
    private static final double LAND_SECONDS = 0.10;
    private static final int BLINK_PERIOD = 3 * PlatformMotion.HZ;
    private static final int BLINK_DURATION = PlatformMotion.HZ / 8;
    Pose pose = Pose.IDLE;
    int index;
    private int idleTicks;
    private double runTime;
    private int landingTicks;

    /** Advances movement and blinking on the fixed clock, including the final dash step. */
    void step(PlatformMotion body, boolean wasGrounded, boolean moved, boolean dash, double speedFactor) {
        if (!body.grounded || dash) landingTicks = 0;
        else if (!wasGrounded) landingTicks = (int) Math.round(LAND_SECONDS * PlatformMotion.HZ);

        index = 0;
        if (dash && moved) {
            pose = Pose.DASH;
        } else if (!body.grounded) {
            pose = body.verticalSpeed > 0 ? Pose.RISE : Pose.FALL;
        } else if (landingTicks > 0) {
            pose = Pose.LAND;
            landingTicks--;
        } else if (moved) {
            pose = Pose.RUN;
            index = (int) (runTime / RUN_FRAME_SECONDS) % Pose.RUN.count;
            runTime += PlatformMotion.STEP * speedFactor;
        } else {
            pose = Pose.IDLE;
            idleTicks = (idleTicks + 1) % BLINK_PERIOD;
            if (idleTicks >= BLINK_PERIOD - BLINK_DURATION) index = 1;
        }
        if (pose != Pose.RUN) runTime = 0;
        if (pose != Pose.IDLE) idleTicks = 0;
    }

    /** Sends the current frame to the renderer without advancing the animation. */
    void draw(GameObject.Painter painter, boolean right, double x, double feet) {
        painter.technician(pose, index, right, x, feet);
    }

    /** Settles at the touched flag after scoring, using only a visual offset for airborne finishes. */
    static void drawFinish(GameObject.Painter painter, LevelMap.Cell exit, double x, double feet, double age) {
        double height = feet - exit.y();
        double duration = 0.18 * Math.sqrt(Math.abs(height));
        boolean right = x < exit.x() + 0.5;
        if (age < duration) {
            double progress = age / duration;
            double offset = height * (1 - progress * progress);
            painter.technician(height > 0 ? Pose.FALL : Pose.RISE, 0, right, x, exit.y() + offset);
        } else {
            Pose action = age < duration + LAND_SECONDS ? Pose.LAND : Pose.REPAIR;
            painter.technician(action, 0, right, x, exit.y());
        }
    }

    /** Detaches frame timers from a live session for persistence. */
    PlayerAnimator copy() {
        var result = new PlayerAnimator();
        result.pose = pose;
        result.index = index;
        result.idleTicks = idleTicks;
        result.runTime = runTime;
        result.landingTicks = landingTicks;
        return result;
    }
}
