package io.github.watdafawx.foxui;

import java.util.stream.Stream;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * Every text/background pair of the themes meets the documented WCAG AA ratio (4.5:1; pills 6:1). The procedural skins go through
 * the real {@link GuiKitTheme#load} with a client that has no resource packs; AE2's textured skin needs a running client.
 */
class GuiKitThemeContrastTest {

    private static final double AA = 4.5;
    private static final int[] WORLDS = {0xFFFFFFFF, 0xFF000000, 0xFF808080, 0xFF7BA4FF, 0xFF4C7A2E};

    static Stream<GuiKitTheme> procedural() {
        try (MockedStatic<Minecraft> client = mockStatic(Minecraft.class)) {
            Minecraft mc = mock(Minecraft.class);
            ResourceManager noPacks = mock(ResourceManager.class); // every resource is absent
            when(mc.getResourceManager()).thenReturn(noPacks);
            client.when(Minecraft::getInstance).thenReturn(mc);
            return Stream.of(GuiKitTheme.load(GuiKitTheme.Mode.LIGHT), GuiKitTheme.load(GuiKitTheme.Mode.DARK));
        }
    }

    private static void reads(String what, int text, int bg, double ratio) {
        double got = GuiKitTheme.contrastRatio(text, bg);
        assertTrue(got >= ratio, String.format("%s %06X on %06X: %.2f < %.2f", what, text & 0xFFFFFF, bg & 0xFFFFFF, got, ratio));
    }

    /** {@code text} reads on the stacked translucent surfaces over every world. */
    private static void readsOnGlass(String what, int text, int... layers) {
        readsOnGlass(what, AA, text, layers);
    }

    private static void readsOnGlass(String what, double ratio, int text, int... layers) {
        for (int world : WORLDS) {
            int bg = world;
            for (int layer : layers) bg = GuiKitTheme.over(layer, bg);
            // compositing rounds each channel per layer
            reads(what, text, bg, ratio - 0.05);
        }
    }

    @Test
    void loadGivesTheProceduralSkinsWithoutAe2() {
        var themes = procedural().toList();
        assertEquals(GuiKitTheme.Skin.PROCEDURAL_LIGHT, themes.get(0).skin);
        assertEquals(GuiKitTheme.Skin.PROCEDURAL_DARK, themes.get(1).skin);
        assertTrue(themes.stream().noneMatch(t -> t.glass || t.hasAe2));
    }

    @ParameterizedTest
    @MethodSource("procedural")
    void proceduralTextReads(GuiKitTheme t) {
        reads("text", t.text, t.panelBg, AA);
        reads("muted", t.muted, t.panelBg, AA);
        reads("error", t.error, t.panelBg, AA);
        reads("gold", t.accentGold, t.panelBg, AA);
        reads("green", t.accentGreen, t.panelBg, AA);
        reads("blue", t.accentBlue, t.panelBg, AA);
        reads("button", t.btnText, t.btnBg, AA);
        reads("hovered button", t.btnHoverText, t.btnHoverBg, AA);
        reads("selected button", t.btnSelectedText, t.btnSelectedBg, AA);
        reads("primary button", t.btnPrimaryText, t.btnPrimaryBg, AA);
        reads("disabled button", t.btnDisabledText, t.btnDisabledBg, ThemeColors.DISABLED_RATIO);
        reads("field", t.fieldText, t.fieldBg, AA);
        reads("disabled field", t.fieldDisabledText, t.fieldDisabledBg, AA);
        reads("hint", t.fieldHint, t.fieldBg, AA);
        reads("row", t.rowText, t.rowBg, AA);
        reads("muted row", t.rowMuted, t.rowBg, AA);
        reads("selected row", t.rowSelText, t.rowSelBg, AA);
        reads("gold on selected row", t.rowAccentGold, t.rowSelBg, AA);
        reads("green row", t.rowAccentGreen, t.rowBg, AA);
        reads("overlay", t.overlayText, t.overlayBg, AA);
        reads("muted overlay", t.overlayMuted, t.overlayBg, AA);
        reads("overlay accent", t.overlayAccent, t.overlayBg, AA);
        reads("disabled selected segment", t.segmentDisabledSelectedText(), t.segmentDisabledSelectedBg(), AA);
        statusPillsRead(t);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void frostedTextReadsOverAnyWorld(boolean dark) {
        GuiKitTheme t = GuiKitTheme.frosted(dark);
        assertTrue(t.glass);
        assertEquals(dark, t.dark);
        int panel = t.panelFill, well = t.wellFill;
        readsOnGlass("text", t.text, panel);
        readsOnGlass("muted", t.muted, panel);
        // the coloured inks are solved through the dim every glass screen lays over the world
        int dim = t.backdropFill;
        readsOnGlass("error", t.error, dim, panel);
        readsOnGlass("gold", t.accentGold, dim, panel);
        readsOnGlass("green", t.accentGreen, dim, panel);
        readsOnGlass("blue", t.accentBlue, dim, panel);
        readsOnGlass("error on a button", t.buttonError(), panel, t.btnFill);
        readsOnGlass("button", t.btnText, panel, t.btnFill);
        readsOnGlass("hovered button", t.btnHoverText, panel, t.btnHoverFill);
        readsOnGlass("primary button", t.btnPrimaryText, panel, t.btnPrimaryFill);
        readsOnGlass("disabled button", ThemeColors.DISABLED_RATIO, t.btnDisabledText, panel, t.btnDisabledFill);
        readsOnGlass("selected button", t.btnSelectedText, panel, t.btnSelectedFill);
        readsOnGlass("field", t.fieldText, panel, t.fieldFill);
        readsOnGlass("disabled field", t.fieldDisabledText, panel, t.fieldDisabledFill);
        readsOnGlass("hint", t.fieldHint, panel, t.fieldFill);
        for (int row : new int[]{t.rowFill, t.rowHoverFill}) {
            readsOnGlass("row", t.rowText, panel, well, row);
            readsOnGlass("muted row", t.rowMuted, panel, well, row);
            readsOnGlass("section header", t.rowText, panel, row);
            readsOnGlass("disabled section header", t.rowMuted, panel, row);
            readsOnGlass("gold row", t.rowAccentGold, panel, well, row);
            readsOnGlass("green row", t.rowAccentGreen, panel, well, row);
        }
        readsOnGlass("selected row", t.rowSelText, panel, well, t.rowSelFill);
        readsOnGlass("overlay", t.overlayText, t.overlayFill);
        readsOnGlass("muted overlay", t.overlayMuted, t.overlayFill);
        readsOnGlass("overlay accent", t.overlayAccent, t.overlayFill);
        readsOnGlass("popover", t.text, t.popoverFill);
        for (int accent : new int[]{0xFF4ADE80, 0xFF60A5FA, 0xFFFFC94D}) {
            int tint = 0x24000000 | (accent & 0xFFFFFF);
            readsOnGlass("slider value", t.inkOnField(accent, tint, 5.0), panel, t.fieldFill, tint);
        }
        readsOnGlass("pill on", t.pillOnText, panel, t.btnFill, t.statePillFill(true, true));
        readsOnGlass("pill off", t.pillOffText, panel, t.btnFill, t.statePillFill(false, true));
        readsOnGlass("pill on, hovered", t.pillOnText, panel, t.btnHoverFill, t.statePillFill(true, true));
        readsOnGlass("pill off, hovered", t.pillOffText, panel, t.btnHoverFill, t.statePillFill(false, true));
        readsOnGlass("disabled pill on", t.pillDisOnText, panel, t.btnDisabledFill, t.statePillFill(true, false));
        readsOnGlass("disabled pill off", t.pillDisOffText, panel, t.btnDisabledFill, t.statePillFill(false, false));
        readsOnGlass("disabled selected segment", t.segmentDisabledSelectedText(), panel, t.segmentDisabledSelectedFill());
        statusPillsRead(t);
    }

    /** Hovered, selected, primary and disabled keys are told apart from the resting one and from each other by the face alone. */
    @ParameterizedTest
    @MethodSource("procedural")
    void everyStateHasItsOwnFace(GuiKitTheme t) {
        assertTrue(GuiKitTheme.contrastRatio(t.btnHoverBg, t.btnBg) >= 1.8, "hover stands out from rest");
        int[] faces = {t.btnBg, t.btnHoverBg, t.btnSelectedBg, t.btnPrimaryBg, t.btnDisabledBg};
        assertEquals(faces.length, java.util.Arrays.stream(faces).distinct().count());
        // Hover keeps the key's grey; selection is blue.
        assertTrue(saturation(t.btnHoverBg) < saturation(t.btnSelectedBg) / 2, "hover is not blue");
    }

    private static int saturation(int argb) {
        int r = argb >> 16 & 0xFF, g = argb >> 8 & 0xFF, b = argb & 0xFF;
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
    }

    @Test
    void blurStrengthRunsFromSharpToTwiceTheUsual() {
        assertEquals(0, KitBackdrop.radius(1080, 0));
        assertEquals(KitBackdrop.radius(1080, 0F), KitBackdrop.radius(1080, 50));
        assertEquals(16, KitBackdrop.radius(1080, 100));
        assertTrue(KitBackdrop.radius(480, 5) >= 1, "the lowest step still blurs");
    }

    private static void statusPillsRead(GuiKitTheme t) {
        reads("pill on", t.pillOnText, t.pillOnBg, AA);
        reads("pill off", t.pillOffText, t.pillOffBg, AA);
        reads("disabled pill on", t.pillDisOnText, t.pillDisBg, AA);
        reads("disabled pill off", t.pillDisOffText, t.pillDisBg, AA);
    }

    @Test
    void sharedPillPalettesReadAtSixToOne() {
        for (GuiKitTheme.PillColors pill : new GuiKitTheme.PillColors[]{GuiKitTheme.PILL_ON, GuiKitTheme.PILL_OFF,
                GuiKitTheme.PILL_DIS_ON, GuiKitTheme.PILL_DIS_OFF, GuiKitTheme.PILL_DIS_NEUTRAL, GuiKitTheme.PILL_SAPPHIRE,
                GuiKitTheme.PILL_TEAL, GuiKitTheme.PILL_AMBER, GuiKitTheme.PILL_VIOLET, GuiKitTheme.PILL_SLATE})
            reads("pill", pill.text(), pill.bg(), 6.0);
    }
}
