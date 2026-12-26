package de.tum.cit.fop.platformer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import static de.tum.cit.fop.platformer.LevelMap.*;

/** Pixel patterns for rooftop machinery, drawn on a sixteen-unit grid per cell. */
final class DeviceRenderer {
    private static final int DARK = 0x152139;
    private static final int STEEL = 0x436386;
    private static final int CYAN = 0x41e7ed;
    private static final int LIGHT = 0xe6fffb;
    private static final String[] ARROWS_UP_DOWN = {
            "..#......#####",
            ".###......###.",
            "#####......#.."
    };
    private final SpriteBatch batch;
    private final Texture pixel;
    private float left;
    private float bottom;

    /** Borrows the existing batch and skin pixel without allocating textures. */
    DeviceRenderer(SpriteBatch batch, Texture pixel) {
        this.batch = batch;
        this.pixel = pixel;
    }

    /** Positions the local grid and restores the batch tint after each object. */
    void draw(int id, float x, float y, float state) {
        left = x;
        bottom = y;
        switch (id) {
            case SHUTTLE, LIFT -> deck(id == LIFT);
            case WEAK_WALL -> accessPanel();
            case CRUMBLE -> floor(state);
            case JUMP_CHEST, DASH_CHEST -> chest(id == JUMP_CHEST, state > 0);
            case SIGNAL_GATE -> gate((int) state);
            case BADGE, TAPE -> relic(id == BADGE, state > 0);
            case SWITCH_ONE, SWITCH_TWO, SWITCH_THREE, RESET -> station(id, state > 0);
        }
        batch.setColor(Color.WHITE);
    }

    /** Labels the switch cabinet in Roman numerals with an independent status light. */
    private void station(int id, boolean live) {
        int lamp = id == RESET ? 0xff615b : live ? 0x54f0ab : 0xffc253;
        box(0, 0, 16, 16, DARK);
        box(1, 1, 14, 14, STEEL);
        box(2, 5, 12, 9, DARK);
        box(3, 2, 10, 2, lamp);
        if (id == RESET) {
            box(5, 6, 2, 7, lamp);
            box(7, 11, 4, 2, lamp);
            box(9, 9, 2, 2, lamp);
            box(7, 8, 3, 2, lamp);
            box(9, 6, 2, 2, lamp);
        } else {
            int number = id - SWITCH_ONE + 1;
            for (int i = 0; i < number; i++) {
                box(7 - (number - 1) * 2 + i * 4, 6, 2, 7, live ? lamp : LIGHT);
            }
        }
    }

    /** Retracts the bars when all three indicator lights are lit. */
    private void gate(int lights) {
        box(0, 13, 16, 3, DARK);
        if (lights < SignalGate.REQUIRED) {
            box(0, 0, 16, 13, STEEL);
            for (int i = 1; i < 16; i += 4) box(i, 0, 2, 13, DARK);
            box(0, 6, 16, 2, CYAN);
        }
        for (int i = 0; i < SignalGate.REQUIRED; i++) {
            box(1 + i * 5, 13, 4, 2, i < lights ? 0x66ff9a : 0xffaa44);
        }
    }

    /** Distinguishes a ribbon badge from a two-reel cassette on a display stand. */
    private void relic(boolean badge, boolean taken) {
        box(1, 0, 14, 2, STEEL);
        box(3, 1, 10, 1, CYAN);
        if (taken) return;
        if (badge) {
            box(3, 9, 10, 6, 0xcd435f);
            box(7, 9, 2, 6, LIGHT);
            box(3, 4, 10, 6, 0xf6a32c);
            box(5, 3, 6, 8, 0xffdc77);
            box(7, 6, 2, 3, LIGHT);
        } else {
            box(0, 3, 16, 11, DARK);
            box(1, 4, 14, 9, 0xafa0ff);
            box(2, 7, 12, 5, DARK);
            box(3, 8, 3, 3, LIGHT);
            box(10, 8, 3, 3, LIGHT);
            box(5, 4, 6, 2, DARK);
        }
    }

    /** Draws a brass chest with an upward or forward chevron on the lid. */
    private void chest(boolean jump, boolean open) {
        int brass = open ? STEEL : 0xffc252;
        box(0, 0, 16, 9, DARK);
        box(1, 1, 14, 7, brass);
        box(3, 2, 10, 5, 0x98472a);
        box(1, 5, 14, 1, DARK);
        box(6, 4, 4, 3, brass);
        if (open) {
            box(2, 7, 12, 3, DARK);
            box(2, 10, 12, 1, STEEL);
            return;
        }
        box(1, 8, 14, 2, brass);
        for (int i = 0; i < 4; i++) {
            if (jump) box(4 + i, 11 + i, 8 - 2 * i, 1, CYAN);
            else box(6 + i, 10 + i, 1, 7 - 2 * i, LIGHT);
        }
    }

    /** Marks removable sections with a bolted magenta frame and a white X. */
    private void accessPanel() {
        box(0, 0, 16, 16, DARK);
        box(1, 1, 14, 14, 0xc54382);
        box(2, 2, 12, 12, 0x692d59);
        for (int i = 3; i < 12; i++) {
            box(i, i, 2, 2, LIGHT);
            box(i, 14 - i, 2, 2, LIGHT);
        }
        for (int x = 1; x <= 13; x += 12) {
            box(x, 1, 2, 2, 0xffacda);
            box(x, 13, 2, 2, 0xffacda);
        }
    }

    /** Extends a dark fracture through a striped warning plate. */
    private void floor(float state) {
        box(0, 0, 16, 16, DARK);
        box(1, 1, 14, 14, state > 0 ? 0xf17838 : 0xf7c54e);
        box(0, 14, 16, 2, 0xffec94);
        for (int i = 0; i < 3; i++) {
            box(2 + 5 * i, 3, 3, 2, DARK);
            box(1 + 5 * i, 1, 3, 2, DARK);
        }
        if (state > 0) {
            for (int i = 0; i < Math.min(16, 4 + state * 12); i++) {
                box(6 + Math.abs(i % 6 - 3), 15 - i, 2, 1, DARK);
                if (i > 6 && i < 11) box(i + 1, 15 - i, 2, 1, DARK);
            }
        }
    }

    /** Draws a high-contrast rail and a pair of opposed direction arrows. */
    private void deck(boolean vertical) {
        box(0, 9, 16, 7, DARK);
        box(1, 10, 14, 5, STEEL);
        box(0, 15, 16, 1, CYAN);
        box(2, 8, 3, 2, CYAN);
        box(11, 8, 3, 2, CYAN);
        if (vertical) {
            drawLiftArrows();
        } else {
            for (int i = 0; i < 3; i++) {
                box(3 + i, 12 - i, 1, 1 + 2 * i, LIGHT);
                box(12 - i, 12 - i, 1, 1 + 2 * i, LIGHT);
            }
        }
    }

    /** Centers the top-down pixel pattern in the lift's 14 by 5 panel using SpriteBatch's upward Y axis. */
    private void drawLiftArrows() {
        int startX = 1 + (14 - ARROWS_UP_DOWN[0].length()) / 2;
        int startY = 10 + (5 - ARROWS_UP_DOWN.length) / 2;
        for (int row = 0; row < ARROWS_UP_DOWN.length; row++) {
            String line = ARROWS_UP_DOWN[row];
            int y = startY + ARROWS_UP_DOWN.length - 1 - row;
            for (int col = 0; col < line.length(); col++) {
                if (line.charAt(col) == '#') {
                    box(startX + col, y, 1, 1, LIGHT);
                }
            }
        }
    }

    /** Draws a rectangle in local pixel units with an opaque RGB tint. */
    private void box(float x, float y, float width, float height, int rgb) {
        batch.setColor((rgb >> 16) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, 1);
        batch.draw(pixel, left + x / 16, bottom + y / 16, width / 16, height / 16);
    }
}
