package io.github.watdafawx.foxui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The WCAG maths every theme colour is solved with. */
class ContrastMathTest {

    private static final int WHITE = 0xFFFFFFFF, BLACK = 0xFF000000;

    @Test
    void luminanceAndRatioFollowWcag() {
        assertEquals(1.0, GuiKitTheme.relativeLuminance(WHITE), 1e-9);
        assertEquals(0.0, GuiKitTheme.relativeLuminance(BLACK), 1e-9);
        assertEquals(0.2126, GuiKitTheme.relativeLuminance(0xFFFF0000), 1e-9);
        assertEquals(0.7152, GuiKitTheme.relativeLuminance(0xFF00FF00), 1e-9);
        assertEquals(0.0722, GuiKitTheme.relativeLuminance(0xFF0000FF), 1e-9);
        assertEquals(21.0, GuiKitTheme.contrastRatio(BLACK, WHITE), 1e-9);
        assertEquals(21.0, GuiKitTheme.contrastRatio(WHITE, BLACK), 1e-9);
        assertEquals(1.0, GuiKitTheme.contrastRatio(0xFF123456, 0xFF123456), 1e-9);
        assertEquals(4.48, GuiKitTheme.contrastRatio(0xFF777777, WHITE), 0.005);
    }

    @Test
    void overCompositesByAlphaAndIsOpaque() {
        assertEquals(0xFF204060, GuiKitTheme.over(0x00FFFFFF, 0xFF204060));
        assertEquals(0xFF102030, GuiKitTheme.over(0xFF102030, WHITE));
        assertEquals(0xFF808080, GuiKitTheme.over(0x80FFFFFF, BLACK));
        assertEquals(0xFF7F7F7F, GuiKitTheme.over(0x80000000, WHITE));
        // the alpha of what is underneath is ignored
        assertEquals(0xFF808080, GuiKitTheme.over(0x80FFFFFF, 0x00000000));
    }

    @Test
    void ensureContrastKeepsAColourThatAlreadyReads() {
        assertEquals(0xFF102030, GuiKitTheme.ensureContrast(0x00102030, WHITE, 4.5));
        assertEquals(0xFFEEEEEE, GuiKitTheme.ensureContrast(0xFFEEEEEE, BLACK, 4.5));
    }

    @Test
    void ensureContrastReachesTheRatioOnEveryBackground() {
        for (int bg = 0; bg <= 255; bg += 5) {
            int back = 0xFF000000 | bg * 0x010101;
            for (int fg : new int[]{back, 0xFFCE2401, 0xFF9CD3FF, 0xFF878FA5}) {
                int got = GuiKitTheme.ensureContrast(fg, back, 4.5);
                assertEquals(0xFF, got >>> 24);
                assertTrue(GuiKitTheme.contrastRatio(got, back) >= 4.5, Integer.toHexString(fg) + " on " + Integer.toHexString(back));
            }
        }
    }

    @Test
    void ensureContrastMovesNoFurtherThanNeeded() {
        int got = GuiKitTheme.ensureContrast(0xFF999999, WHITE, 4.5);
        assertTrue(GuiKitTheme.contrastRatio(got, WHITE) >= 4.5);
        assertTrue(GuiKitTheme.contrastRatio(got, WHITE) < 4.65, "stops at the first shade that reads");
    }

    @Test
    void ensureContrastGivesTheBetterPoleWhenTheRatioIsOutOfReach() {
        assertEquals(BLACK, GuiKitTheme.ensureContrast(0xFF888888, 0xFFCCCCCC, 21));
        assertEquals(WHITE, GuiKitTheme.ensureContrast(0xFF888888, 0xFF222222, 21));
    }
}
