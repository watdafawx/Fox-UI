package io.github.watdafawx.foxui;

import static io.github.watdafawx.foxui.ContrastMath.alpha;
import static io.github.watdafawx.foxui.ContrastMath.blend;
import static io.github.watdafawx.foxui.ContrastMath.stack;

/** The raw surface colours {@link GuiKitTheme} is built from: AE2's light and dark palettes, and how Frosted Glass tints them. */
final class ThemePalettes {
    private ThemePalettes() {
    }

    /** The foreground colours a theme starts from, before the contrast solver, and its focus ring. */
    record Inks(int text, int muted, int error, int fieldText, int focusRing) {}

    /**
     * One raised face in AE2's design language (button, scroller, switch knob): a 1 px {@code outline}, a lit 1 px {@code rim} on
     * all four sides of the flat {@code face}, and a darker {@code side} band along the bottom edge only.
     */
    record Key(int outline, int rim, int face, int side) {}

    /**
     * Every surface colour of one polarity. The procedural values are AE2's measured palette (light) and AE2 Darkmode's (dark),
     * so the procedural skin matches the textures pixel for pixel; with AE2 installed they are re-sampled from the active pack.
     */
    record Palette(int outline, int panelHi, int panel, int panelShade,
                   Key rest, Key select, Key disabled,
                   int fieldFrame, int fieldShade, int field, int fieldDisShade, int fieldDis,
                   int slot, int slotShade) {
        /** The resting key lit up: the same grey, clearly lighter, so it cannot be taken for the blue of a selected one. */
        Key hover(boolean dark) {
            return dark
                    ? new Key(rest.outline(), blend(rest.rim(), DARK_LIGHT, 0.80), blend(rest.face(), DARK_LIGHT, 0.38), blend(rest.side(), DARK_LIGHT, 0.26))
                    : new Key(rest.outline(), 0xFFFFFFFF, blend(rest.face(), LIGHT_LIGHT, 0.75), blend(rest.side(), LIGHT_LIGHT, 0.45));
        }

        /** The resting key sunk most of the way into the panel, outline included, and without its side band. */
        Key off() {
            int face = blend(rest.face(), panel, 0.70);
            return new Key(blend(outline, panel, 0.55), blend(rest.rim(), panel, 0.75), face, face);
        }
    }

    /** What a hovered key is lit with, on a light and on a dark theme. */
    private static final int LIGHT_LIGHT = 0xFFF4F7FF, DARK_LIGHT = 0xFFB8C4F0;

    /** AE2's selection / ON face: the same light blue in AE2 and AE2 Darkmode. */
    static final Key AE2_SELECT = new Key(0xFF413F54, 0xFFDAFFFF, 0xFF9CD3FF, 0xFF708CBA);
    /** The main action of a screen: a blue dark enough for white text, so it is not taken for a selected button. */
    static final Key PRIMARY = new Key(0xFF1B2B47, 0xFF7FA3D6, 0xFF466AA2, 0xFF2E4873);
    static final Key PRIMARY_HOVER = new Key(0xFF1B2B47, 0xFFC4DAFF, 0xFF4F74AE, 0xFF34507F);
    /** AE2's ink on the selection face. */
    static final int AE2_SELECT_INK = 0xFF517497;
    /** The same ink dark enough for a see-through selection face, before the contrast solver. */
    static final int GLASS_SELECT_INK = 0xFF1D3550;

    static final Palette PAL_LIGHT = new Palette(
            0xFF413F54, 0xFFF2F2F2, 0xFFCBCCD4, 0xFF878FA5,
            new Key(0xFF413F54, 0xFFADB0C4, 0xFF9A9FB4, 0xFF696D88),
            AE2_SELECT,
            new Key(0xFF413F54, 0xFF878FA5, 0xFF696D88, 0xFF696D88),
            0xFFF2F2F2, 0xFF696D88, 0xFF9A9FB4, 0xFF413F54, 0xFF4D4D67,
            0xFFADB0C4, 0xFF9A9FB4);

    static final Palette PAL_DARK = new Palette(
            0xFF0A090E, 0xFF8E8E8E, 0xFF42434B, 0xFF1D2029,
            new Key(0xFF0A090E, 0xFF2D2F3C, 0xFF242631, 0xFF14151D),
            new Key(0xFF0A090E, AE2_SELECT.rim(), AE2_SELECT.face(), AE2_SELECT.side()),
            new Key(0xFF0A090E, 0xFF1D2029, 0xFF14151D, 0xFF14151D),
            0xFF8E8E8E, 0xFF14151D, 0xFF242631, 0xFF0A090E, 0xFF0D0D13,
            0xFF2D2F3C, 0xFF242631);

    /** The world behind a glass screen, blurred and dimmed: what glass is usually seen over. */
    static final int TYPICAL_BACKDROP = 0xFF3A4048;

    /**
     * Frosted Glass ("AE2 quartz"): how opaque each part of a palette is drawn. The colours and the geometry are the solid theme's;
     * only outlines of keys stay solid.
     */
    static final class Glass {
        static final int PANEL = 0xC2, PANEL_EDGE = 0xD9;
        static final int KEY = 0x9E, KEY_HOVER = 0xC4, KEY_SELECTED = 0xD1, KEY_PRIMARY = 0xF0;
        static final int FIELD = 0x99, FIELD_FRAME = 0xB3, FIELD_SHADE = 0xBF;
        /** Disabled fields and pills are denser: on light glass their mid tone would otherwise read with neither ink. */
        static final int FIELD_DISABLED = 0xCC, PILL = 0xD1, PILL_DISABLED = 0xF0;
        static final int WELL = 0x8C, WELL_SHADE = 0xB3;
        static final int SLOT = 0x8C, SLOT_SHADE = 0xBF, SLOT_RIM = 0x38;
        static final int ROW = 0x73, ROW_HOVER = 0x99, ROW_SELECTED = 0xD9, ROW_SELECTED_RIM = 0xB3;
        static final int POPOVER = 0xFC;
        /** Denser than a panel: overlay boxes float over the live world, neither blurred nor dimmed. */
        static final int OVERLAY = 0xDB;

        private Glass() {
        }

        static Key key(Key k, int alpha) {
            return new Key(k.outline(), alpha(k.rim(), alpha), alpha(k.face(), alpha), alpha(k.side(), alpha));
        }

        /** {@code p} as it is drawn on glass. Each shade is already laid over its field or slot, so it is one strip, not two. */
        static Palette tint(Palette p) {
            int field = alpha(p.field(), FIELD), fieldDis = alpha(p.fieldDis(), FIELD_DISABLED), slot = alpha(p.slot(), SLOT);
            return new Palette(p.outline(), alpha(p.panelHi(), PANEL), alpha(p.panel(), PANEL), alpha(p.panelShade(), PANEL),
                    key(p.rest(), KEY), key(p.select(), KEY), key(p.disabled(), KEY),
                    alpha(p.fieldFrame(), FIELD_FRAME), stack(alpha(p.fieldShade(), FIELD_SHADE), field), field,
                    stack(alpha(p.fieldDisShade(), FIELD_SHADE), fieldDis), fieldDis,
                    slot, stack(alpha(p.slotShade(), SLOT_SHADE), slot));
        }
    }
}
