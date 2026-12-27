package io.github.watdafawx.foxui;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import io.github.watdafawx.foxui.ThemePalettes.Inks;
import io.github.watdafawx.foxui.ThemePalettes.Key;
import io.github.watdafawx.foxui.ThemePalettes.Palette;

import static io.github.watdafawx.foxui.GuiKitTheme.AE2_BTN_DISABLED_TEX;
import static io.github.watdafawx.foxui.GuiKitTheme.AE2_BTN_HOVER_TEX;
import static io.github.watdafawx.foxui.GuiKitTheme.AE2_BTN_TEX;
import static io.github.watdafawx.foxui.GuiKitTheme.AE2_PALETTE;
import static io.github.watdafawx.foxui.GuiKitTheme.AE2_PANEL;
import static io.github.watdafawx.foxui.GuiKitTheme.AE2_TEXT_FIELD;
import static io.github.watdafawx.foxui.ThemePalettes.AE2_SELECT_INK;
import static io.github.watdafawx.foxui.ThemePalettes.PAL_DARK;
import static io.github.watdafawx.foxui.ThemePalettes.PAL_LIGHT;

/**
 * What the active resource packs make of AE2: its polarity, the colours of its textures and the inks of its {@code palette.json}.
 * Without AE2, {@code present} is false, {@code dark} true and the colours are AE2's own light ones.
 */
record Ae2Pack(boolean present, boolean dark, Palette palette, Inks inks) {
    static Ae2Pack read(ResourceManager rm) {
        boolean present = rm.getResource(AE2_PANEL).isPresent() && rm.getResource(AE2_PALETTE).isPresent();
        int text = 0xFF413F54, muted = 0xFF878FA5, error = 0xFFCE2401, fieldText = 0xFFF2F2F2;
        boolean dark = true;
        Palette surfaces = PAL_LIGHT;
        if (present) {
            int panel = sample(rm, AE2_PANEL, new int[]{PAL_LIGHT.panel()}, 128, 128)[0];
            dark = ContrastMath.relativeLuminance(panel) < 0.25;
            surfaces = samplePalette(rm, dark ? PAL_DARK : PAL_LIGHT);

            JsonObject palette = readPalette(rm);
            if (palette != null) {
                text = parseColor(palette, "DEFAULT_TEXT_COLOR", text);
                muted = parseColor(palette, "MUTED_TEXT_COLOR", muted);
                error = parseColor(palette, "ERROR", error);
                fieldText = parseColor(palette, "TEXTFIELD_TEXT", fieldText);
            }
        }
        return new Ae2Pack(present, dark, surfaces, new Inks(text, muted, error, fieldText, dark ? surfaces.select().face() : AE2_SELECT_INK));
    }

    /** Reads every surface colour from the active AE2 pack's own textures, falling back to {@code fb} per pixel. */
    private static Palette samplePalette(ResourceManager rm, Palette fb) {
        int[] panel = sample(rm, AE2_PANEL, new int[]{fb.outline(), fb.panelHi(), fb.panel(), fb.panelShade()},
                0, 0, 1, 1, 128, 128, 1, 253);
        Key rest = sampleKey(rm, AE2_BTN_TEX, fb.rest(), 0, 17);
        Key select = sampleKey(rm, AE2_BTN_HOVER_TEX, fb.select(), 1, 18);
        Key disabled = sampleKey(rm, AE2_BTN_DISABLED_TEX, fb.disabled(), 2, 18);
        int[] field = sample(rm, AE2_TEXT_FIELD, new int[]{fb.fieldFrame(), fb.fieldShade(), fb.field(), fb.fieldDisShade(), fb.fieldDis()},
                0, 0, 1, 1, 64, 6, 1, 13, 64, 18);
        int[] slot = sample(rm, KitSprites.STATES, new int[]{fb.slot(), fb.slotShade()}, 200, 200, 200, 193);
        return new Palette(panel[0], panel[1], panel[2], panel[3], rest, select, disabled,
                field[0], field[1], field[2], field[3], field[4], slot[0], slot[1]);
    }

    /** One button sprite's colours: its outline on row {@code top}, rim just inside, face at the centre, side band on {@code sideRow}. */
    private static Key sampleKey(ResourceManager rm, ResourceLocation tex, Key fb, int top, int sideRow) {
        int[] c = sample(rm, tex, new int[]{fb.outline(), fb.rim(), fb.face(), fb.side()},
                0, top + 1, 1, top + 1, 100, 10, 1, sideRow);
        return new Key(c[0], c[1], c[2], c[3]);
    }

    private static JsonObject readPalette(ResourceManager rm) {
        var res = rm.getResource(AE2_PALETTE);
        if (res.isEmpty())
            return null;
        try (var in = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(in).getAsJsonObject();
            return root.has("palette") ? root.getAsJsonObject("palette") : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * Reads opaque ARGB pixels at {@code xy} (x, y pairs) from a loaded resource texture, so drawing and contrast use the real
     * surface colours of the active pack. Each missing or translucent pixel keeps its {@code fallback}.
     */
    private static int[] sample(ResourceManager rm, ResourceLocation tex, int[] fallback, int... xy) {
        int[] out = fallback.clone();
        var res = rm.getResource(tex);
        if (res.isEmpty())
            return out;
        try (var stream = res.get().open(); NativeImage img = NativeImage.read(stream)) {
            for (int i = 0; i < out.length && 2 * i + 1 < xy.length; i++) {
                int px = Math.max(0, Math.min(img.getWidth() - 1, xy[2 * i]));
                int py = Math.max(0, Math.min(img.getHeight() - 1, xy[2 * i + 1]));
                // NativeImage#getPixelRGBA returns ABGR in memory on little-endian systems.
                int abgr = img.getPixelRGBA(px, py);
                if (((abgr >>> 24) & 0xFF) < 128)
                    continue;
                int r = abgr & 0xFF;
                int g = (abgr >>> 8) & 0xFF;
                int b = (abgr >>> 16) & 0xFF;
                out[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        } catch (IOException | RuntimeException e) {
            return fallback.clone();
        }
        return out;
    }

    private static int parseColor(JsonObject palette, String key, int fallback) {
        if (!palette.has(key))
            return fallback;
        String s = palette.get(key).getAsString().trim();
        if (s.startsWith("#"))
            s = s.substring(1);
        try {
            long v = Long.parseLong(s, 16);
            return (int) (s.length() <= 6 ? 0xFF000000L | v : v);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
