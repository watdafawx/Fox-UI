package io.github.watdafawx.foxui;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import io.github.watdafawx.foxui.GuiKitTheme.KeyState;
import io.github.watdafawx.foxui.GuiKitTheme.PillColors;
import io.github.watdafawx.foxui.GuiKitTheme.Skin;
import io.github.watdafawx.foxui.ThemePalettes.Glass;
import io.github.watdafawx.foxui.ThemePalettes.Key;
import io.github.watdafawx.foxui.ThemePalettes.Palette;

import static io.github.watdafawx.foxui.ContrastMath.over;
import static io.github.watdafawx.foxui.GuiShapes.drawClippedText;
import static io.github.watdafawx.foxui.GuiShapes.frame;
import static io.github.watdafawx.foxui.GuiShapes.keycap;
import static io.github.watdafawx.foxui.GuiShapes.nineSlice;
import static io.github.watdafawx.foxui.GuiShapes.nineSliceStrip;
import static io.github.watdafawx.foxui.GuiShapes.pane;

/** Draws a theme's surfaces and controls. Each method backs the {@link GuiKitTheme} method of the same name, which documents it. */
final class ThemePainter {
    private final Skin skin;
    private final ThemeColors c;
    private final Palette pal;
    private final @Nullable Glass glass;

    ThemePainter(Skin skin, ThemeColors colors) {
        this.skin = skin;
        this.c = colors;
        this.pal = colors.palette;
        this.glass = colors.glass;
    }

    void drawPanel(GuiGraphics gg, int x, int y, int w, int h) {
        if (glass != null) {
            pane(gg, x, y, w, h, glass.panel(), glass.panelEdge());
            return;
        }
        if (skin == Skin.AE2_TEXTURES)
            nineSlice(gg, GuiKitTheme.AE2_PANEL, x, y, w, h, 256, 4);
        else
            // AE2's background.png: outline, lit rim on all four sides, flat panel, 2 px shade band along the bottom.
            keycap(gg, x, y, w, h, 2, pal.outline(), pal.panelHi(), pal.panel(), pal.panelShade());
    }

    void drawPopover(GuiGraphics gg, int x, int y, int w, int h) {
        if (glass != null)
            pane(gg, x, y, w, h, c.popoverFill, glass.panelEdge());
        else
            drawPanel(gg, x, y, w, h);
    }

    void drawOverlayBox(GuiGraphics gg, int x, int y, int w, int h) {
        if (glass != null) {
            pane(gg, x, y, w, h, glass.overlay(), glass.panelEdge());
            return;
        }
        gg.fill(x, y, x + w, y + h, c.overlayBg);
        gg.renderOutline(x, y, w, h, c.overlayOuter);
        gg.renderOutline(x + 1, y + 1, w - 2, h - 2, c.overlayInner);
    }

    void drawButtonBg(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hovered, boolean selected) {
        if (glass == null && skin == Skin.AE2_TEXTURES) {
            if (!active)
                gg.blitSprite(GuiKitTheme.AE2_BUTTON_SPRITES.disabled(), x, y - 2, w, h + 2);
            else if (hovered)
                gg.blitSprite(GuiKitTheme.AE2_BUTTON_SPRITES.enabledFocused(), x, y, w, h);
            else if (selected)
                // The highlighted sprite lifted 1 px: same blue face, top edge level with its resting neighbours.
                gg.blitSprite(GuiKitTheme.AE2_BUTTON_SPRITES.enabledFocused(), x, y - 1, w, h + 1);
            else
                gg.blitSprite(GuiKitTheme.AE2_BUTTON_SPRITES.enabled(), x, y, w, h);
            return;
        }
        drawKey(gg, x, y, w, h, !active ? KeyState.DISABLED : hovered ? KeyState.HOVER : selected ? KeyState.SELECTED : KeyState.REST);
    }

    void drawKey(GuiGraphics gg, int x, int y, int w, int h, KeyState state) {
        if (glass != null) {
            pane(gg, x, y, w, h, glassFace(state), switch (state) {
                case REST -> glass.btnEdge();
                case HOVER -> glass.hoverEdge();
                case SELECTED -> glass.accent();
                case DISABLED -> glass.wellEdge();
            });
            return;
        }
        Key k = switch (state) {
            case REST -> pal.rest();
            case HOVER, SELECTED -> pal.hover();
            case DISABLED -> pal.disabled();
        };
        int outline = k.outline(), rim = k.rim(), face = k.face(), side = k.side();
        switch (state) {
            case REST -> keycap(gg, x, y, w, h, 3, outline, rim, face, side);
            case HOVER -> keycap(gg, x, y + 1, w, h - 1, 2, outline, rim, face, side);
            case SELECTED -> keycap(gg, x, y, w, h, 2, outline, rim, face, side);
            case DISABLED -> keycap(gg, x, y, w, h, 1, outline, rim, face, side);
        }
    }

    private int glassFace(KeyState state) {
        return switch (state) {
            case REST -> glass.btn();
            case HOVER -> glass.btnHover();
            case SELECTED -> glass.select();
            case DISABLED -> glass.btnDisabled();
        };
    }

    void drawGlassStrip(GuiGraphics gg, int y, int h, int[] bounds, int selected, int hovered, boolean active) {
        int n = bounds.length - 1;
        int right = bounds[n];
        boolean picked = selected >= 0 && selected < n;
        // The accent frame takes the place of the strip's own lines, so a translucent line never shows under it.
        int sx0 = picked ? bounds[selected] - 1 : right + 1;
        int sx1 = picked ? (selected == n - 1 ? right + 1 : bounds[selected + 1]) : right + 1;
        for (int i = 0; i < n; i++) {
            KeyState state = !active ? KeyState.DISABLED : i == selected ? KeyState.SELECTED : i == hovered ? KeyState.HOVER : KeyState.REST;
            int x1 = i == n - 1 ? right : bounds[i + 1] - 1;
            gg.fill(bounds[i], y + 1, x1, y + h - 1, !active && i == selected ? c.segOffFill : glassFace(state));
            if (i < n - 1 && x1 != sx0 && x1 != sx1 - 1)
                gg.fill(x1, y + 1, x1 + 1, y + h - 1, glass.btnEdge());
        }
        int x0 = bounds[0] - 1, edge = glass.btnEdge();
        for (int ly : new int[]{y, y + h - 1}) {
            if (sx0 > x0)
                gg.fill(x0, ly, sx0, ly + 1, edge);
            if (sx1 < right + 1)
                gg.fill(sx1, ly, right + 1, ly + 1, edge);
        }
        if (sx0 > x0)
            gg.fill(x0, y + 1, x0 + 1, y + h - 1, edge);
        if (!picked || sx1 < right + 1)
            gg.fill(right, y + 1, right + 1, y + h - 1, edge);
        if (picked)
            frame(gg, sx0, y, sx1 - sx0, h, active ? glass.accent() : c.segOffEdge);
    }

    /** The picked key of a disabled strip off glass: the selected key, washed out towards the panel. */
    void drawMutedSelectedKey(GuiGraphics gg, int x, int y, int w, int h) {
        Key k = pal.hover();
        int veil = c.segOffBg;
        keycap(gg, x, y, w, h, 2, c.segOffEdge, over(0x80FFFFFF & k.rim(), veil), veil, over(0x80FFFFFF & k.side(), veil));
    }

    void drawHandle(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hot, boolean selected) {
        if (glass != null)
            pane(gg, x, y, w, h, active ? glass.knob() : c.scrollThumb,
                    active && (hot || selected) ? glass.accent() : glass.btnEdge());
        else
            drawButtonBg(gg, x, y, w, h, active, hot, selected);
    }

    void drawSwitch(GuiGraphics gg, int x, int y, boolean on, boolean hot) {
        Glass g = glass;
        if (g != null) {
            // Flat: a track of the same size with a solid square knob inside it.
            pane(gg, x, y, 22, 12, on ? g.select() : g.field(), on ? g.accent() : hot ? g.hoverEdge() : g.fieldEdge());
            int kx = on ? x + 12 : x + 2;
            gg.fill(kx, y + 2, kx + 8, y + 10, on ? 0xFFFFFFFF : g.knob());
            return;
        }
        int outline = pal.outline();
        int knobX = on ? x + 10 : x;
        int trackX0 = on ? x : x + 11, trackX1 = on ? x + 11 : x + 22;
        // Track: 1 px lower than the knob, outlined on its three free sides, then its face.
        gg.fill(trackX0, y + 1, trackX1, y + 2, outline);
        gg.fill(trackX0, y + 11, trackX1, y + 12, outline);
        gg.fill(on ? x : x + 21, y + 2, on ? x + 1 : x + 22, y + 11, outline);
        gg.fill(on ? x + 1 : x + 12, y + 2, on ? x + 10 : x + 21, y + 11, on ? pal.hover().face() : pal.disabled().face());
        if (on) {
            gg.fill(x + 5, y + 4, x + 6, y + 9, pal.hover().rim());
        } else {
            int ring = pal.disabled().rim();
            gg.fill(x + 15, y + 4, x + 18, y + 5, ring);
            gg.fill(x + 15, y + 8, x + 18, y + 9, ring);
            gg.fill(x + 14, y + 5, x + 15, y + 8, ring);
            gg.fill(x + 18, y + 5, x + 19, y + 8, ring);
        }
        Key k = pal.rest();
        keycap(gg, knobX, y, 12, 12, 2, outline, hot ? pal.hover().rim() : k.rim(), k.face(), k.side());
    }

    void drawTickBox(GuiGraphics gg, int x, int y, boolean checked, boolean hot) {
        Glass g = glass;
        if (g != null) {
            pane(gg, x + 1, y + 1, 12, 12, checked ? g.select() : g.field(), checked ? g.accent() : hot ? g.hoverEdge() : g.fieldEdge());
            if (checked)
                gg.fill(x + 5, y + 5, x + 9, y + 9, 0xFFFFFFFF);
            return;
        }
        int outline = pal.outline();
        if (!checked) {
            Key k = pal.rest();
            keycap(gg, x + 1, y + 1, 12, 12, 2, outline, hot ? pal.hover().rim() : k.rim(), k.face(), k.side());
            return;
        }
        Key k = pal.hover();
        keycap(gg, x + 1, y + 2, 12, 11, 1, outline, k.rim(), k.face(), k.side());
        gg.fill(x + 5, y + 5, x + 9, y + 6, c.btnHoverText);
        gg.fill(x + 5, y + 6, x + 9, y + 9, k.rim());
    }

    void drawFieldBg(GuiGraphics gg, int x, int y, int w, int h, boolean editable, boolean focused) {
        if (glass != null) {
            pane(gg, x, y, w, h, editable ? glass.field() : glass.fieldDisabled(), glass.fieldEdge());
            return;
        }
        if (skin == Skin.AE2_TEXTURES) {
            nineSliceStrip(gg, GuiKitTheme.AE2_TEXT_FIELD, x, y, w, h, 0, editable ? 0 : 12, 128, 12, 128, 128);
            return;
        }
        frame(gg, x, y, w, h, pal.fieldFrame());
        gg.fill(x + 1, y + 1, x + w - 1, y + h - 1, editable ? pal.field() : pal.fieldDis());
        gg.fill(x + 1, y + 1, x + w - 1, y + Math.min(3, h - 1), editable ? pal.fieldShade() : pal.fieldDisShade());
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
        if (glass != null) {
            gg.fill(x, y, x + w, y + h, c.fillFor(innerBg));
            return;
        }
        int shade = over(c.dark ? 0x38000000 : 0x24000000, 0xFF000000 | innerBg);
        if (innerBg == pal.slot()) {
            shade = pal.slotShade();
        } else if (innerBg == pal.field()) {
            shade = pal.fieldShade();
        }
        gg.fill(x, y, x + w, y + h, innerBg);
        if (h >= 3)
            gg.fill(x, y, x + w, y + 1, shade);
    }

    void drawRailGutter(GuiGraphics gg, int x, int y, int w, int h) {
        drawInsetFrame(gg, x + 1, y + 1, w - 2, h - 2, c.wellBg);
    }

    void drawRailPlate(GuiGraphics gg, int x, int y, int w, int h, KeyState state, KitRail.Edge side) {
        drawKey(gg, x, y, w, h, state);
        if (state != KeyState.SELECTED)
            return;
        int bar = c.btnHoverText;
        switch (side) {
            case RIGHT -> gg.fill(x + w - 3, y + 2, x + w - 1, y + h - 2, bar);
            case LEFT -> gg.fill(x + 1, y + 2, x + 3, y + h - 2, bar);
            case BOTTOM -> gg.fill(x + 2, y + h - 3, x + w - 2, y + h - 1, bar);
            case TOP -> gg.fill(x + 2, y + 1, x + w - 2, y + 3, bar);
        }
    }

    void drawRow(GuiGraphics gg, int x, int y, int w, int h, boolean hovered, boolean selected) {
        gg.fill(x, y, x + w, y + h, selected ? c.rowSelFill : hovered ? c.rowHoverFill : c.rowFill);
        if (selected)
            gg.renderOutline(x, y, w, h, c.rowSelBorder);
    }

    void drawPill(GuiGraphics gg, Font font, int x, int y, int w, int h, Component label, PillColors colors) {
        gg.fill(x, y, x + w, y + h, colors.border());
        gg.fill(x + 1, y + 1, x + w - 1, y + h - 1, colors.bg());
        int lw = font.width(label);
        int ty = y + (h - 7) / 2;
        drawClippedText(gg, font, label, x + Math.max(2, (w - lw) / 2), x + w - 2, ty, colors.text(), false);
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
        if (glass != null) {
            gg.fill(x + 1, y, x + w - 1, y + h, live ? glass.thumb() : glass.btnDisabled());
            return;
        }
        Key k = live ? pal.rest() : pal.disabled();
        if (live)
            keycap(gg, x, y, w, h, 2, k.outline(), k.rim(), k.face(), k.side());
        else
            keycap(gg, x, y, w, h - 1, 1, k.outline(), k.rim(), k.face(), k.side());
    }
}
