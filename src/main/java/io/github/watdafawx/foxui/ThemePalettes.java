package io.github.watdafawx.foxui;

import static io.github.watdafawx.foxui.ContrastMath.over;

/** The raw surface colours {@link GuiKitTheme} is built from: AE2's light and dark palettes and the two frosted glass ones. */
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
                   Key rest, Key hover, Key disabled,
                   int fieldFrame, int fieldShade, int field, int fieldDisShade, int fieldDis,
                   int slot, int slotShade) {}

    /** AE2's selection / hover / ON face: the same light blue in AE2 and AE2 Darkmode. */
    static final Key AE2_SELECT = new Key(0xFF413F54, 0xFFDAFFFF, 0xFF9CD3FF, 0xFF708CBA);
    /** AE2's ink on the selection face (hovered button text, the tick of a ticked box). */
    static final int AE2_SELECT_INK = 0xFF517497;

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

    /**
     * Frosted glass colours. {@code select} is the translucent blue of everything picked or ON and {@code accent} its solid edge;
     * {@code knob} is the solid face of small handles that move over a track. {@code line} is the single thin divider.
     */
    record Glass(int panel, int panelEdge, int popover, int overlay,
                 int btn, int btnHover, int btnDisabled, int btnEdge, int hoverEdge,
                 int select, int accent,
                 int field, int fieldDisabled, int fieldEdge,
                 int well, int wellEdge, int row, int rowHover,
                 int scrollTrack, int thumb, int knob, int line, int backdrop) {
        /** What a surface looks like over a typical dimmed world. */
        int typical(int fill) {
            return over(fill, TYPICAL_BACKDROP);
        }

        int typicalOnPanel(int fill) {
            return over(fill, typical(panel));
        }
    }

    /** The world behind a glass screen, blurred and dimmed: what glass is usually seen over. */
    static final int TYPICAL_BACKDROP = 0xFF3A4048;

    static final Glass GLASS_DARK = new Glass(
            0xCC18202E, 0x40FFFFFF, 0xF418202E, 0xCC18202E,
            0x1CFFFFFF, 0x407FB2F0, 0x0DFFFFFF, 0x2EFFFFFF, 0x73FFFFFF,
            0xA62F74C4, 0xFF8CC4FF,
            0x80090D15, 0x4D090D15, 0x33FFFFFF,
            0x5C0A0F18, 0x24FFFFFF, 0x0FFFFFFF, 0x2BFFFFFF,
            0x4D090D15, 0x66FFFFFF, 0xFFD5DEEC, 0x2EFFFFFF, 0x4D0A0E16);

    // On pale glass a white line only shows round the panel itself; controls get an equally thin slate one.
    static final Glass GLASS_LIGHT = new Glass(
            0xD6E9EDF5, 0xD9FFFFFF, 0xF6EEF1F7, 0xDCE9EDF5,
            0x73FFFFFF, 0xD93A5F96, 0x4DAAB4C6, 0x5C5A6B88, 0x99FFFFFF,
            0xD91F5AAE, 0xFF174A94,
            0xB3FFFFFF, 0x59B4BCCB, 0x665A6B88,
            0x3D5F7090, 0x4D5A6B88, 0x66FFFFFF, 0xB3FFFFFF,
            0x335F7090, 0xB35A6B88, 0xFF5A6B88, 0x405A6B88, 0x330A0E16);
}
