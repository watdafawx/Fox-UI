package io.github.watdafawx.foxui;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Optional;
import java.util.function.Consumer;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** Frosted Glass draws the solid theme's shapes, in strips that never lay one translucent colour over another. */
class GlassGeometryTest {
    private static final int W = 80, H = 60;

    /** The colour of every pixel as the fills leave it on an empty (0) canvas; fails when a translucent fill lands on a drawn pixel. */
    private static int[] draw(String what, Consumer<GuiGraphics> painter) {
        int[] px = new int[W * H];
        GuiGraphics gg = mock(GuiGraphics.class);
        doAnswer(call -> {
            int x0 = call.getArgument(0), y0 = call.getArgument(1), x1 = call.getArgument(2), y1 = call.getArgument(3);
            int color = call.getArgument(4);
            for (int y = y0; y < y1; y++)
                for (int x = x0; x < x1; x++) {
                    assertTrue(color >>> 24 == 0xFF || px[y * W + x] == 0, what + ": translucent overlap at " + x + ", " + y);
                    px[y * W + x] = color;
                }
            return null;
        }).when(gg).fill(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
        painter.accept(gg);
        return px;
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void translucentStripsNeverOverlap(boolean dark) {
        GuiKitTheme t = GuiKitTheme.frosted(dark);
        draw("panel", gg -> t.drawPanel(gg, 2, 2, 60, 40));
        draw("popover", gg -> t.drawPopover(gg, 2, 2, 60, 40));
        draw("overlay box", gg -> t.drawOverlayBox(gg, 2, 2, 60, 24));
        for (GuiKitTheme.KeyState state : GuiKitTheme.KeyState.values()) {
            draw("key " + state, gg -> t.drawKey(gg, 2, 2, 40, 20, state));
            draw("rail plate " + state, gg -> t.drawRailPlate(gg, 2, 2, 20, 20, state, KitRail.Edge.RIGHT));
        }
        for (boolean active : new boolean[]{true, false}) {
            draw("strip", gg -> t.drawGlassStrip(gg, 2, 18, new int[]{3, 23, 43, 63}, 1, active ? 2 : -1, active));
            draw("field", gg -> t.drawFieldBg(gg, 2, 2, 60, 16, active, false));
            draw("scroller", gg -> t.drawScroller(gg, 2, 2, 12, 15, active));
            draw("pill", gg -> t.drawStatePill(gg, 2, 2, 24, 12, active, true));
            draw("switch", gg -> t.drawSwitch(gg, 2, 2, active, false));
            draw("tick box", gg -> t.drawTickBox(gg, 2, 2, active, false));
            draw("row", gg -> t.drawRow(gg, 2, 2, 60, 14, false, active));
        }
        for (int surface : new int[]{t.wellBg, t.slotBg, t.fieldBg, t.scrollTrack, t.fieldDisabledBg})
            draw("inset", gg -> t.drawInsetFrame(gg, 3, 3, 40, 20, surface));
        draw("slot", gg -> t.drawSlot(gg, 2, 2));
        draw("rail strip", gg -> t.drawButtonRail(gg, 2, 2, 24, 50));
    }

    /** Glass covers the same pixels with the same colours as the solid palette, only see-through (a shade is laid over its face). */
    @Test
    void keysKeepTheSolidShape() {
        GuiKitTheme glass = GuiKitTheme.frosted(true);
        int[] px = draw("key", gg -> glass.drawKey(gg, 0, 0, 40, 20, GuiKitTheme.KeyState.REST));
        assertEquals(0xFF0A090E, px[0], "solid outline");
        assertEquals(0x9E2D2F3C, px[W + 1], "lit rim");
        assertEquals(0x9E242631, px[5 * W + 5], "face");
        assertEquals(0x9E14151D, px[18 * W + 5], "side band");
        int[] sel = draw("key", gg -> glass.drawKey(gg, 0, 0, 40, 20, GuiKitTheme.KeyState.SELECTED));
        assertEquals(0xD19CD3FF, sel[5 * W + 5], "AE2 selection blue");
    }

    @Test
    void surfacesMapToTheirTranslucentFill() {
        for (boolean dark : new boolean[]{true, false}) {
            GuiKitTheme t = GuiKitTheme.frosted(dark);
            int[][] pairs = {{t.panelBg, t.panelFill}, {t.wellBg, t.wellFill}, {t.rowBg, t.rowFill}, {t.rowHoverBg, t.rowHoverFill},
                    {t.rowSelBg, t.rowSelFill}, {t.btnBg, t.btnFill}, {t.btnHoverBg, t.btnHoverFill}, {t.btnDisabledBg, t.btnDisabledFill},
                    {t.fieldBg, t.fieldFill}, {t.fieldDisabledBg, t.fieldDisabledFill}};
            for (int[] pair : pairs) {
                assertEquals(0xFF, pair[0] >>> 24, "the Bg field is opaque");
                assertNotEquals(0xFF, pair[1] >>> 24, "the Fill field is see-through");
                // Two surfaces may share one opaque colour (a dark key and a dark field); then either fill looks the same.
                assertEquals(GuiKitTheme.over(pair[1], t.panelBg), GuiKitTheme.over(t.fillFor(pair[0]), t.panelBg));
            }
        }
    }

    @Test
    void stackingEqualsDrawingOneOverTheOther() {
        int top = 0xB3696D88, bottom = 0x8C9A9FB4;
        for (int world : new int[]{0xFFFFFFFF, 0xFF000000, 0xFF7BA4FF}) {
            int two = ContrastMath.over(top, ContrastMath.over(bottom, world)), one = ContrastMath.over(ContrastMath.stack(top, bottom), world);
            for (int shift = 0; shift < 24; shift += 8)
                assertEquals((two >> shift) & 0xFF, (one >> shift) & 0xFF, 2);
        }
    }

    private static Resource resource(byte[] bytes) {
        return new Resource(mock(PackResources.class), () -> new ByteArrayInputStream(bytes));
    }

    /** A dark pack that recolours AE2: glass takes its colours when the polarity matches, else AE2's own light ones. */
    @Test
    void followsTheColoursOfAMatchingAe2Pack() throws Exception {
        BufferedImage flat = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < 256 * 256; i++)
            flat.setRGB(i % 256, i / 256, 0xFF401030);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(flat, "png", png);
        ResourceManager packs = mock(ResourceManager.class);
        when(packs.getResource(any())).thenReturn(Optional.of(resource(png.toByteArray())));
        when(packs.getResource(GuiKitTheme.AE2_PALETTE)).thenReturn(Optional.of(resource("{\"palette\":{}}".getBytes())));
        try (MockedStatic<Minecraft> client = mockStatic(Minecraft.class)) {
            Minecraft mc = mock(Minecraft.class);
            when(mc.getResourceManager()).thenReturn(packs);
            client.when(Minecraft::getInstance).thenReturn(mc);
            GuiKitTheme auto = GuiKitTheme.load(GuiKitTheme.Mode.AUTO, true);
            assertTrue(auto.glass && auto.dark && auto.hasAe2);
            assertEquals(0xC2401030, auto.panelFill);
            assertEquals(0x9E401030, auto.btnFill);
            assertEquals(GuiKitTheme.Skin.PROCEDURAL_DARK, auto.skin, "no opaque sprites");
            assertEquals(GuiKitTheme.frosted(false).panelFill, GuiKitTheme.load(GuiKitTheme.Mode.LIGHT, true).panelFill);
        }
    }
}
