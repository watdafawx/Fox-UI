package io.github.watdafawx.foxui;

import org.joml.Matrix4f;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Theme-independent drawing primitives: frames, bevelled keys, nine-slices, scissoring and clipped text. */
final class GuiShapes {
    private GuiShapes() {
    }

    /** A 1 px frame drawn as four strips that never overlap (a translucent colour stays even). */
    static void frame(GuiGraphics gg, int x, int y, int w, int h, int color) {
        gg.fill(x, y, x + w, y + 1, color);
        gg.fill(x, y + h - 1, x + w, y + h, color);
        gg.fill(x, y + 1, x + 1, y + h - 1, color);
        gg.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** A flat glass surface: a fill inside a 1 px edge, as strips that never overlap, so both translucent colours stay even. */
    static void pane(GuiGraphics gg, int x, int y, int w, int h, int fill, int edge) {
        if (w < 3 || h < 3) {
            gg.fill(x, y, x + w, y + h, fill);
            return;
        }
        frame(gg, x, y, w, h, edge);
        gg.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    /**
     * AE2's raised surface, as non-overlapping strips (so translucent glass colours stay even): a 1 px {@code outline}, a 1 px
     * {@code rim} on all four sides of the flat {@code face}, then a {@code sideH} px {@code side} band along the bottom.
     */
    static void keycap(GuiGraphics gg, int x, int y, int w, int h, int sideH, int outline, int rim, int face, int side) {
        if (w < 3 || h < 3) {
            gg.fill(x, y, x + w, y + h, face);
            return;
        }
        frame(gg, x, y, w, h, outline);
        int sh = Math.max(0, Math.min(sideH, h - 4));
        int top = y + 1, bottom = y + h - 1 - sh; // the lit face, rim included: [top, bottom)
        if (sh > 0)
            gg.fill(x + 1, bottom, x + w - 1, y + h - 1, side);
        if (bottom - top >= 3 && w >= 5) {
            frame(gg, x + 1, top, w - 2, bottom - top, rim);
            gg.fill(x + 2, top + 1, x + w - 2, bottom - 1, face);
        } else {
            gg.fill(x + 1, top, x + w - 1, bottom, rim);
        }
    }

    /** Nine-slices a full square texture with a {@code b}-pixel border (AE2's {@code background.png}). */
    static void nineSlice(GuiGraphics gg, ResourceLocation tex, int x, int y, int w, int h, int size, int b) {
        int mid = size - 2 * b;
        int iw = w - 2 * b;
        int ih = h - 2 * b;
        gg.blit(tex, x, y, b, b, 0, 0, b, b, size, size);
        gg.blit(tex, x + w - b, y, b, b, size - b, 0, b, b, size, size);
        gg.blit(tex, x, y + h - b, b, b, 0, size - b, b, b, size, size);
        gg.blit(tex, x + w - b, y + h - b, b, b, size - b, size - b, b, b, size, size);
        gg.blit(tex, x + b, y, iw, b, b, 0, mid, b, size, size);
        gg.blit(tex, x + b, y + h - b, iw, b, b, size - b, mid, b, size, size);
        gg.blit(tex, x, y + b, b, ih, 0, b, b, mid, size, size);
        gg.blit(tex, x + w - b, y + b, b, ih, size - b, b, b, mid, size, size);
        gg.blit(tex, x + b, y + b, iw, ih, b, b, mid, mid, size, size);
    }

    /** Nine-slices a sub-rectangle strip from AE2's {@code text_field.png} (2px left/right, 3px top, 1px bottom). */
    static void nineSliceStrip(GuiGraphics gg, ResourceLocation tex, int x, int y, int w, int h,
                                       int u, int v, int sw, int sh, int texW, int texH) {
        int bL = 2, bR = 2, bT = 3, bB = 1;
        int midW = sw - bL - bR;
        int midH = sh - bT - bB;
        int iw = Math.max(0, w - bL - bR);
        int ih = Math.max(0, h - bT - bB);
        gg.blit(tex, x, y, bL, bT, u, v, bL, bT, texW, texH);
        gg.blit(tex, x + w - bR, y, bR, bT, u + sw - bR, v, bR, bT, texW, texH);
        gg.blit(tex, x, y + h - bB, bL, bB, u, v + sh - bB, bL, bB, texW, texH);
        gg.blit(tex, x + w - bR, y + h - bB, bR, bB, u + sw - bR, v + sh - bB, bR, bB, texW, texH);
        gg.blit(tex, x + bL, y, iw, bT, u + bL, v, midW, bT, texW, texH);
        gg.blit(tex, x + bL, y + h - bB, iw, bB, u + bL, v + sh - bB, midW, bB, texW, texH);
        gg.blit(tex, x, y + bT, bL, ih, u, v + bT, bL, midH, texW, texH);
        gg.blit(tex, x + w - bR, y + bT, bR, ih, u + sw - bR, v + bT, bR, midH, texW, texH);
        gg.blit(tex, x + bL, y + bT, iw, ih, u + bL, v + bT, midW, midH, texW, texH);
    }

    /** Transforms local {@code [minX, minY, maxX, maxY]} through the current pose stack before enabling scissor. */
    static void enablePoseScissor(GuiGraphics gg, int minX, int minY, int maxX, int maxY) {
        Matrix4f m = gg.pose().last().pose();
        float x00 = m.m00() * minX + m.m10() * minY + m.m30();
        float y00 = m.m01() * minX + m.m11() * minY + m.m31();
        float x10 = m.m00() * maxX + m.m10() * minY + m.m30();
        float y10 = m.m01() * maxX + m.m11() * minY + m.m31();
        float x01 = m.m00() * minX + m.m10() * maxY + m.m30();
        float y01 = m.m01() * minX + m.m11() * maxY + m.m31();
        float x11 = m.m00() * maxX + m.m10() * maxY + m.m30();
        float y11 = m.m01() * maxX + m.m11() * maxY + m.m31();
        int sx0 = Mth.floor(Math.min(Math.min(x00, x10), Math.min(x01, x11)));
        int sy0 = Mth.floor(Math.min(Math.min(y00, y10), Math.min(y01, y11)));
        int sx1 = Mth.ceil(Math.max(Math.max(x00, x10), Math.max(x01, x11)));
        int sy1 = Mth.ceil(Math.max(Math.max(y00, y10), Math.max(y01, y11)));
        gg.enableScissor(sx0, sy0, sx1, sy1);
    }

    /** Draws text clipped to {@code [minX, maxX]}, smoothly panning horizontally if it overflows. */
    static void drawClippedText(GuiGraphics gg, Font font, Component text, int minX, int maxX, int y, int color, boolean shadow) {
        int avail = maxX - minX;
        if (avail <= 0)
            return;
        int w = font.width(text);
        if (w <= avail) {
            gg.drawString(font, text, minX, y, color, shadow);
            return;
        }
        enablePoseScissor(gg, minX, y - 1, maxX, y + 10);
        int overflow = w - avail;
        double t = (Math.sin(Util.getMillis() / 1000.0 * 1.4) + 1.0) * 0.5;
        gg.drawString(font, text, minX - (int) Math.round(overflow * t), y, color, shadow);
        gg.disableScissor();
    }
}
