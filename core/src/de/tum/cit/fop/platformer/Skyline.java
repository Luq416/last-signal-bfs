package de.tum.cit.fop.platformer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.ScreenUtils;
import static de.tum.cit.fop.platformer.UiCanvas.*;

/** Combines the supplied horizon with layered rooftops and the broadcast mast. */
final class Skyline {
    private static final Color SKY = Color.valueOf("101b39");
    private static final Color DUSK = Color.valueOf("675582");
    private static final Color GLOW = Color.valueOf("e38779");
    private static final Color FAR = Color.valueOf("3f416c");
    private static final Color NEAR = Color.valueOf("212d50");
    private static final Color RIM = Color.valueOf("485e79");
    private static final int[] HORIZON = {0, 1, 0, 0, 2, 0, 3, 0};

    /** Keeps this static drawing helper stateless. */
    private Skyline() { }

    /** Keeps the title and epilogue aligned with the same rooftop. */
    static void title(UiCanvas ui, boolean restored, float time) {
        draw(ui, 0, true, restored, time);
    }

    /** Lets the camera pass through several layers while the beacon is still dark. */
    static void play(UiCanvas ui, float center) {
        draw(ui, center, false, false, 0);
    }

    /** Fills every aspect ratio, drifting the distant roofs slowly with the camera. */
    private static void draw(UiCanvas ui, float scroll, boolean home, boolean restored, float time) {
        ScreenUtils.clear(SKY);
        ui.begin();
        float w = ui.width();
        float h = ui.height();
        float mid = w / 2;
        float base = h / 2 - 270;
        Color band = new Color();
        for (int i = 0; i < 80; i++) {
            float t = i / 80f;
            band.set(SKY).lerp(DUSK, Math.min(1, t * 1.4f)).lerp(GLOW, Math.max(0, (t - 0.62f) * 2.6f));
            ui.box(0, h - (i + 1) * h / 100, w, h / 100 + 1, band);
        }
        for (int i = 0; i < w / 7; i++) {
            float x = Math.floorMod(i * 7919, (int) w);
            float y = h * 0.46f + Math.floorMod(i * 157 + i * i, (int) (h * 0.54f));
            ui.box(x, y, 2, 2, ICE, i % 3 == 0 ? 0.8f : 0.28f);
            if (i % 16 == 3) {
                ui.box(x - 3, y, 8, 2, ICE, 0.65f);
                ui.box(x, y - 3, 2, 8, ICE, 0.65f);
            }
        }
        float moon = mid + (home ? 152 : 318 - scroll * 0.6f);
        for (int i = -16; i <= 16; i++) {
            int dx = (int) Math.round(Math.sqrt(272 - i * i)) * 3;
            ui.box(moon - dx, base + 382 + i * 3, dx * 2, 3.2f, ICE, 0.92f);
        }
        for (int i = 0; i < w / 52; i++) {
            float x = Math.floorMod(i * 353, (int) w);
            ui.box(x, base + 260 + (i * 73 % 110), 34 + i * 17 % 106, 3, ICE, 0.16f);
        }
        float drift = scroll * 2;
        for (int i = (int) (drift / 144); i * 144 - drift < w; i++) {
            ui.batch.draw(ui.assets.horizon(HORIZON[i % HORIZON.length]), i * 144 - drift, base + 195, 144, 120);
        }
        buildings(ui, base, 39, 195, scroll * 4, FAR, restored);
        buildings(ui, base, 62, 120, scroll * 9, NEAR, restored);
        tower(ui, mid + (home ? 344 : 260 - scroll * 6), base + (home ? 145 : 120), restored, time);
        buildings(ui, base, 83, 44, scroll * 16, INK, restored);
        if (!home) ui.box(0, 0, w, h, INK, 0.28f);
        ui.end();
    }

    /** Repeats deterministic roofs and sparse windows across wide screens. */
    private static void buildings(UiCanvas ui, float base, int step, int height, float scroll,
                                  Color color, boolean restored) {
        int start = (int) Math.floor(scroll / step);
        for (int i = start; i <= start + ui.width() / step + 1; i++) {
            int hash = (i + step) * 7919;
            float x = i * step - scroll;
            float y = base + height + Math.floorMod(hash, 99);
            ui.box(x, 0, step + 1, y, color);
            ui.box(x + 12, y, step / 3, 7, color);
            if (i % 3 == 0) ui.box(x + 14, y, 2, 28, color);
            for (int row = 0; row < 7; row++) {
                for (int col = 0; col < step / 12; col++) {
                    int light = Math.floorMod(hash + row * 37 + col * 19 + row * col, 13);
                    if (light < (restored ? 8 : 4)) ui.box(x + 7 + 11 * col, y - 14 - 12 * row, 5, 6,
                            restored && light < 6 ? GOLD : MINT, restored ? 0.74f : 0.12f);
                }
            }
        }
    }

    /** Lights the lattice and sends expanding pulses only after restoring the last relay. */
    private static void tower(UiCanvas ui, float x, float y, boolean live, float time) {
        ui.box(x - 40, 0, 80, y, INK);
        ui.box(x - 44, y - 6, 88, 7, NEAR);
        for (int i = 0; i < 5; i++) ui.box(x - 31 + i * 14, y - 22, 6, 8, live ? GOLD : RIM);
        ui.box(x - 2, y, 4, 231, INK);
        for (int side : new int[]{-1, 1}) {
            ui.line(x + side * 32, y, x + side * 4, y + 190, 5, INK);
            for (int i = 0; i < 6; i++) {
                ui.line(x + side * (32 - i * 4.5f), y + i * 31, x - side * (27 - i * 4.5f),
                        y + i * 31 + 31, 3, INK);
            }
            if (live) {
                ui.line(x + side * 32, y, x + side * 4, y + 190, 2, GOLD);
                for (int i = 0; i < 6; i++) ui.box(x + side * (32 - i * 4.5f) - 3, y + i * 31, 6, 5, ICE);
                for (int i = 0; i < 4; i++) {
                    float phase = (time * 0.51f + i * 0.25f) % 1;
                    float radius = 16 + phase * 88;
                    for (int j = -23; j <= 23; j++) {
                        float dx = (float) Math.cos(j * 0.036) * radius;
                        float dy = (float) Math.sin(j * 0.036) * radius;
                        ui.box(x + side * dx - 2, y + 231 + dy - 2, 4, 4, MINT, 1 - phase);
                    }
                }
            }
        }
        ui.box(x - 18, y + 185, 36, 7, live ? GOLD : INK);
        if (live) {
            ui.box(x - 1, y + 192, 2, 36, ICE);
            for (int i = 1; i <= 5; i++) ui.box(x - i * 5, y + 231 - i * 5, 10 * i, 10 * i, GOLD, 0.1f);
        }
        ui.box(x - 6, y + 225, 12, 12, live ? GOLD : INK);
        ui.box(x - 3, y + 228, 6, 6, live ? ICE : RED);
    }

    /** Poses the technician on the foreground roof of the title screen. */
    static void hero(UiCanvas ui, float mid, float base) {
        float edge = mid + 24;
        float width = ui.width() - edge;
        ui.box(edge, 0, width, base + 128, INK);
        ui.box(edge - 10, base + 110, width + 10, 18, NEAR);
        ui.box(edge - 10, base + 125, width + 10, 5, RIM);
        ui.box(edge - 10, base + 130, width + 10, 3, GOLD);
        for (int i = 0; i < 6; i++) ui.box(edge + 18 + i * 10, base + 82, 5, 16, RIM);
        ui.batch.draw(ui.assets.technicianFrame(PlayerAnimator.Pose.IDLE, 0), mid + 42, base + 130, 205, 200);
    }
}
