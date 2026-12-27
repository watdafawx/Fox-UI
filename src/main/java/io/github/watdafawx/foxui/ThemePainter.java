package io.github.watdafawx.foxui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import io.github.watdafawx.foxui.GuiKitTheme.KeyState;
import io.github.watdafawx.foxui.GuiKitTheme.PillColors;
import io.github.watdafawx.foxui.GuiKitTheme.Skin;
import io.github.watdafawx.foxui.ThemePalettes.Glass;
import io.github.watdafawx.foxui.ThemePalettes.Key;
import io.github.watdafawx.foxui.ThemePalettes.Palette;

import static io.github.watdafawx.foxui.ContrastMath.alpha;
import static io.github.watdafawx.foxui.GuiShapes.drawClippedText;
import static io.github.watdafawx.foxui.GuiShapes.frame;
import static io.github.watdafawx.foxui.GuiShapes.nineSlice;
import static io.github.watdafawx.foxui.GuiShapes.nineSliceStrip;
import static io.github.watdafawx.foxui.GuiShapes.pane;

/**
 * Draws a theme's surfaces and controls. Each method backs the {@link GuiKitTheme} method of the same name, which documents it.
 *
 * <p>Glass and solid themes share this geometry: {@code pal} is the palette as drawn, translucent on glass. So parts never overlap,
 * except where an opaque one covers what is under it.
 */
final class ThemePainter {
    private final Skin skin;
    private final ThemeColors c;
    private final Palette pal;
    private final boolean glass;

    ThemePainter(Skin skin, ThemeColors colors) {
        this.skin = skin;
        this.c = colors;
        this.pal = colors.surfaces;
        this.glass = colors.glass;
    }

    void drawPanel(GuiGraphics gg, int x, int y, int w, int h) {
        if (skin == Skin.AE2_TEXTURES)
            nineSlice(gg, GuiKitTheme.AE2_PANEL, x, y, w, h, 256, 4);
        else
            // AE2's background.png: outline, lit rim on all four sides, flat panel, 2 px shade band along the bottom.
            keycap(gg, x, y, w, h, 2, new Key(c.panelOutline, pal.panelHi(), pal.panel(), pal.panelShade()));
    }

    void drawPopover(GuiGraphics gg, int x, int y, int w, int h) {
        if (!glass) {
            drawPanel(gg, x, y, w, h);
            return;
        }
        Palette p = c.palette;
        keycap(gg, x, y, w, h, 2,
                new Key(c.popoverOutline, alpha(p.panelHi(), Glass.POPOVER), c.popoverFill, alpha(p.panelShade(), Glass.POPOVER)));
    }

    void drawOverlayBox(GuiGraphics gg, int x, int y, int w, int h) {
        frame(gg, x, y, w, h, c.overlayOuter);
        pane(gg, x + 1, y + 1, w - 2, h - 2, c.overlayFill, c.overlayInner);
    }

    /** AE2 has one light-blue sprite for hovered and selected, so its sprites serve the resting and selected keys only. */
    void drawButtonBg(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hovered, boolean selected) {
        if (skin == Skin.AE2_TEXTURES && active && (selected || !hovered)) {
            if (selected && hovered)
                gg.blitSprite(GuiKitTheme.AE2_BUTTON_SPRITES.enabledFocused(), x, y, w, h);
            else if (selected)
                // The highlighted sprite lifted 1 px: same blue face, top edge level with its resting neighbours.
                gg.blitSprite(GuiKitTheme.AE2_BUTTON_SPRITES.enabledFocused(), x, y - 1, w, h + 1);
            else
                gg.blitSprite(GuiKitTheme.AE2_BUTTON_SPRITES.enabled(), x, y, w, h);
            return;
        }
        if (active && selected && hovered)
            key(gg, x, y, w, h, KeyState.HOVER, c.selected);
        else
            drawKey(gg, x, y, w, h, !active ? KeyState.DISABLED : hovered ? KeyState.HOVER : selected ? KeyState.SELECTED : KeyState.REST);
    }

    void drawPrimaryButton(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hovered) {
        if (!active)
            drawKey(gg, x, y, w, h, KeyState.DISABLED);
        else
            key(gg, x, y, w, h, hovered ? KeyState.HOVER : KeyState.REST, hovered ? c.primaryHovered : c.primary);
    }

    void drawKey(GuiGraphics gg, int x, int y, int w, int h, KeyState state) {
        key(gg, x, y, w, h, state, switch (state) {
            case REST -> pal.rest();
            case HOVER -> c.hovered;
            case SELECTED -> c.selected;
            case DISABLED -> c.off;
        });
    }

    /** The same keys, opaque on glass too. */
    private Key solidKey(KeyState state) {
        Palette p = c.palette;
        return switch (state) {
            case REST -> p.rest();
            case HOVER -> p.hover(c.dark);
            case SELECTED -> p.select();
            case DISABLED -> p.off();
        };
    }

    private static void key(GuiGraphics gg, int x, int y, int w, int h, KeyState state, Key k) {
        switch (state) {
            case REST -> keycap(gg, x, y, w, h, 3, k);
            case HOVER -> keycap(gg, x, y + 1, w, h - 1, 2, k);
            case SELECTED -> keycap(gg, x, y, w, h, 2, k);
            case DISABLED -> keycap(gg, x, y, w, h, 1, k);
        }
    }

    private static void keycap(GuiGraphics gg, int x, int y, int w, int h, int sideH, Key k) {
        GuiShapes.keycap(gg, x, y, w, h, sideH, k.outline(), k.rim(), k.face(), k.side());
    }

    /**
     * One key of a connected strip, sharing its 1 px outline with its neighbours: that outline is opaque, on glass too, so drawing it
     * from both sides stays even. {@code picked} keeps the washed-out selection face on a disabled strip.
     */
    private void drawStripKey(GuiGraphics gg, int x, int w, int y, int h, KeyState state, boolean picked) {
        if (state == KeyState.DISABLED && picked) {
            keycap(gg, x, y, w, h, 2, c.segOffKey);
            return;
        }
        if (state == KeyState.HOVER)
            gg.fill(x, y, x + w, y + 1, pal.outline());
        drawKey(gg, x, y, w, h, state);
    }

    void drawGlassStrip(GuiGraphics gg, int y, int h, int[] bounds, int selected, int hovered, boolean active) {
        for (int i = 0; i < bounds.length - 1; i++) {
            KeyState state = !active ? KeyState.DISABLED : i == selected ? KeyState.SELECTED : i == hovered ? KeyState.HOVER : KeyState.REST;
            // Off glass a key also runs under its right neighbour's rim, which covers it; a see-through rim would not.
            int under = glass && i < bounds.length - 2 ? 1 : 2;
            drawStripKey(gg, bounds[i] - 1, bounds[i + 1] - bounds[i] + under, y, h, state, i == selected);
        }
    }

    void drawHandle(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hot, boolean selected) {
        if (!glass) {
            drawButtonBg(gg, x, y, w, h, active, hot, selected);
            return;
        }
        KeyState state = !active ? KeyState.DISABLED : selected ? KeyState.SELECTED : hot ? KeyState.HOVER : KeyState.REST;
        key(gg, x, y, w, h, state, solidKey(state));
    }

    /** A colour of a small control: at half strength when it is disabled on glass (off glass its widget lays a veil over it). */
    private int part(int color, boolean active) {
        return !glass || active ? color : alpha(color, (color >>> 24) / 2);
    }

    private Key part(Key k, int rim, boolean active) {
        return new Key(part(k.outline(), active), part(rim, active), part(k.face(), active), part(k.side(), active));
    }

    void drawSwitch(GuiGraphics gg, int x, int y, boolean on, boolean hot, boolean active) {
        Key lit = c.selected, low = pal.disabled(), k = pal.rest();
        int outline = part(glass ? alpha(pal.outline(), Glass.KEY) : pal.outline(), active);
        int face = part(on ? lit.face() : low.face(), active);
        // Track: 1 px lower than the knob and outlined on its three free sides. It ends where the 12 px knob begins.
        int knobX = on ? x + 10 : x;
        int x0 = on ? x : x + 12, x1 = on ? x + 10 : x + 22;
        gg.fill(x0, y + 1, x1, y + 2, outline);
        gg.fill(x0, y + 11, x1, y + 12, outline);
        gg.fill(on ? x : x + 21, y + 2, on ? x + 1 : x + 22, y + 11, outline);
        gg.fill(on ? x + 1 : x + 12, y + 2, on ? x + 10 : x + 21, y + 11, face);
        if (on) {
            gg.fill(x + 5, y + 4, x + 6, y + 9, part(c.palette.select().rim(), active));
        } else {
            int ring = part(c.palette.disabled().rim(), active);
            gg.fill(x + 15, y + 4, x + 18, y + 5, ring);
            gg.fill(x + 15, y + 8, x + 18, y + 9, ring);
            gg.fill(x + 14, y + 5, x + 15, y + 8, ring);
            gg.fill(x + 18, y + 5, x + 19, y + 8, ring);
        }
        keycap(gg, knobX, y, 12, 12, 2, part(k, hot ? c.palette.select().rim() : k.rim(), active));
    }

    void drawTickBox(GuiGraphics gg, int x, int y, boolean checked, boolean hot, boolean active) {
        if (!checked) {
            Key k = pal.rest();
            keycap(gg, x + 1, y + 1, 12, 12, 2, part(k, hot ? c.palette.select().rim() : k.rim(), active));
            return;
        }
        Key k = c.selected;
        keycap(gg, x + 1, y + 2, 12, 11, 1, part(k, k.rim(), active));
        drawTick(gg, x, y, part(c.btnSelectedText, active));
    }

    /** A tick, two pixels thick, inside the 14x14 box at {@code (x, y)}. */
    static void drawTick(GuiGraphics gg, int x, int y, int color) {
        int[] tops = {6, 7, 8, 7, 6, 5};
        for (int i = 0; i < tops.length; i++)
            gg.fill(x + 4 + i, y + tops[i], x + 5 + i, y + tops[i] + 2, color);
    }

    void drawFieldBg(GuiGraphics gg, int x, int y, int w, int h, boolean editable, boolean focused) {
        if (skin == Skin.AE2_TEXTURES) {
            nineSliceStrip(gg, GuiKitTheme.AE2_TEXT_FIELD, x, y, w, h, 0, editable ? 0 : 12, 128, 12, 128, 128);
            return;
        }
        frame(gg, x, y, w, h, pal.fieldFrame());
        int shadeEnd = y + Math.min(3, h - 1);
        gg.fill(x + 1, y + 1, x + w - 1, shadeEnd, editable ? pal.fieldShade() : pal.fieldDisShade());
        gg.fill(x + 1, shadeEnd, x + w - 1, y + h - 1, editable ? pal.field() : pal.fieldDis());
    }

    void drawDivider(GuiGraphics gg, int x, int y, int w) {
        gg.fill(x, y, x + w, y + 1, c.dividerDark);
        gg.fill(x, y + 1, x + w, y + 2, c.dividerLight);
    }

    void drawVerticalDivider(GuiGraphics gg, int x, int y, int h) {
        gg.fill(x, y, x + 1, y + h, c.dividerDark);
        gg.fill(x + 1, y, x + 2, y + h, c.dividerLight);
    }

    void drawInsetFrame(GuiGraphics gg, int x, int y, int w, int h, int innerBg) {
        frame(gg, x - 1, y - 1, w + 2, h + 2, c.insetRim);
        int fill = c.fillFor(innerBg);
        int top = h >= 3 ? y + 1 : y;
        if (top > y)
            gg.fill(x, y, x + w, top, c.shadeFor(innerBg, fill));
        gg.fill(x, top, x + w, y + h, fill);
    }

    /** AE2's SLOT_BACKGROUND: a 16x16 face with a 1 px shade along its top. Glass adds a faint rim, or the cells would run together. */
    void drawSlot(GuiGraphics gg, int x, int y) {
        if (glass)
            frame(gg, x, y, 18, 18, c.slotRim);
        gg.fill(x + 1, y + 1, x + 17, y + 2, pal.slotShade());
        gg.fill(x + 1, y + 2, x + 17, y + 17, pal.slot());
    }

    /** The strip behind a column of icon buttons: a panel framed on top, left and bottom, its right edge open to meet the panel. */
    void drawButtonRail(GuiGraphics gg, int x, int y, int w, int h) {
        int outline = c.panelOutline, rim = pal.panelHi();
        gg.fill(x, y, x + w, y + 1, outline);
        gg.fill(x, y + h - 1, x + w, y + h, outline);
        gg.fill(x, y + 1, x + 1, y + h - 1, outline);
        gg.fill(x + 1, y + 1, x + w, y + 2, rim);
        gg.fill(x + 1, y + 2, x + 2, y + h - 4, rim);
        gg.fill(x + 2, y + 2, x + w, y + h - 4, pal.panel());
        // AE2's rail: the lit rim runs along the bottom too, above a 2 px shade band.
        gg.fill(x + 1, y + h - 4, x + w, y + h - 3, rim);
        gg.fill(x + 1, y + h - 3, x + w, y + h - 1, pal.panelShade());
    }

    void drawRailGutter(GuiGraphics gg, int x, int y, int w, int h) {
        drawInsetFrame(gg, x + 1, y + 1, w - 2, h - 2, c.wellBg);
    }

    void drawRailPlate(GuiGraphics gg, int x, int y, int w, int h, KeyState state, KitRail.Edge side) {
        drawKey(gg, x, y, w, h, state);
        if (state != KeyState.SELECTED)
            return;
        int bar = c.btnSelectedText;
        switch (side) {
            case RIGHT -> gg.fill(x + w - 3, y + 2, x + w - 1, y + h - 2, bar);
            case LEFT -> gg.fill(x + 1, y + 2, x + 3, y + h - 2, bar);
            case BOTTOM -> gg.fill(x + 2, y + h - 3, x + w - 2, y + h - 1, bar);
            case TOP -> gg.fill(x + 2, y + 1, x + w - 2, y + 3, bar);
        }
    }

    void drawRow(GuiGraphics gg, int x, int y, int w, int h, boolean hovered, boolean selected) {
        if (selected)
            pane(gg, x, y, w, h, c.rowSelFill, c.rowSelRim);
        else
            gg.fill(x, y, x + w, y + h, hovered ? c.rowHoverFill : c.rowFill);
    }

    void drawPill(GuiGraphics gg, Font font, int x, int y, int w, int h, Component label, PillColors colors) {
        pane(gg, x, y, w, h, colors.bg(), colors.border());
        int lw = font.width(label);
        int ty = y + (h - 7) / 2;
        drawClippedText(gg, font, label, x + Math.max(2, (w - lw) / 2), x + w - 2, ty, colors.text(), false);
    }

    /** The face of an ON / OFF pill on a button: the same colours as the {@code pill*Bg} fields, see-through on glass. */
    void drawStatePill(GuiGraphics gg, int x, int y, int w, int h, boolean on, boolean active) {
        pane(gg, x, y, w, h, c.statePillFill(on, active), c.pillOnBorder);
    }

    void drawScrollbar(GuiGraphics gg, int x, int y, int w, int h, int scroll, int maxScroll, int visible, int total) {
        if (maxScroll <= 0 || total <= 0)
            return;
        int knobH = Math.max(12, h * visible / total);
        int knobY = y + (h - knobH) * scroll / maxScroll;
        drawInsetFrame(gg, x + 1, y + 1, w - 2, h - 2, c.scrollTrack);
        drawScroller(gg, x, knobY, w, knobH, true);
    }

    void drawScroller(GuiGraphics gg, int x, int y, int w, int h, boolean live) {
        if (live)
            keycap(gg, x, y, w, h, 2, pal.rest());
        else
            keycap(gg, x, y, w, h - 1, 1, c.off);
    }
}
