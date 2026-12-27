package io.github.watdafawx.foxui;

/** WCAG contrast and alpha compositing maths behind {@link GuiKitTheme}'s colours. */
final class ContrastMath {
    private ContrastMath() {
    }

    static double relativeLuminance(int argb) {
        double r = linearize(((argb >> 16) & 0xFF) / 255.0);
        double g = linearize(((argb >> 8) & 0xFF) / 255.0);
        double b = linearize((argb & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearize(double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    static double contrastRatio(int fg, int bg) {
        double l1 = relativeLuminance(fg);
        double l2 = relativeLuminance(bg);
        double hi = Math.max(l1, l2);
        double lo = Math.min(l1, l2);
        return (hi + 0.05) / (lo + 0.05);
    }

    /** Nudges {@code fg} toward white or black (whichever has higher contrast against {@code bg}) until >= {@code minRatio}. */
    static int ensureContrast(int fg, int bg, double minRatio) {
        int base = 0xFF000000 | (fg & 0xFFFFFF);
        if (contrastRatio(base, bg) >= minRatio)
            return base;
        int pole = contrastRatio(0xFFFFFFFF, bg) >= contrastRatio(0xFF000000, bg) ? 0xFFFFFFFF : 0xFF000000;
        if (contrastRatio(pole, bg) < minRatio)
            return pole;
        double lo = 0.0;
        double hi = 1.0;
        for (int i = 0; i < 16; i++) {
            double mid = (lo + hi) * 0.5;
            if (contrastRatio(blend(base, pole, mid), bg) >= minRatio)
                hi = mid;
            else
                lo = mid;
        }
        return blend(base, pole, hi);
    }

    /** {@code a} moved {@code t} of the way to {@code b}; opaque. */
    static int blend(int a, int b, double t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) Math.round(ar + (br - ar) * t);
        int g = (int) Math.round(ag + (bg - ag) * t);
        int bl = (int) Math.round(ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Alpha-composites {@code fill} over an opaque {@code under}; the result is opaque. */
    static int over(int fill, int under) {
        double a = ((fill >>> 24) & 0xFF) / 255.0;
        int r = (int) Math.round(((fill >> 16) & 0xFF) * a + ((under >> 16) & 0xFF) * (1 - a));
        int gr = (int) Math.round(((fill >> 8) & 0xFF) * a + ((under >> 8) & 0xFF) * (1 - a));
        int b = (int) Math.round((fill & 0xFF) * a + (under & 0xFF) * (1 - a));
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }

    /** {@code argb} with its alpha replaced. */
    static int alpha(int argb, int alpha) {
        return (alpha << 24) | (argb & 0xFFFFFF);
    }

    /** The one translucent colour that looks like {@code top} laid over {@code bottom}, so the two need not be drawn overlapping. */
    static int stack(int top, int bottom) {
        double t = (top >>> 24) / 255.0, b = (bottom >>> 24) / 255.0 * (1 - t), a = t + b;
        if (a == 0)
            return 0;
        int out = (int) Math.round(a * 255);
        for (int shift = 16; shift >= 0; shift -= 8)
            out = (out << 8) | (int) Math.round((((top >> shift) & 0xFF) * t + ((bottom >> shift) & 0xFF) * b) / a);
        return out;
    }

    /**
     * {@code raw} nudged until it has {@code ratio} contrast on a stack of translucent {@code layers} (bottom first), over a white
     * or a black world, whichever is harder for it.
     */
    static int onGlass(int raw, double ratio, int... layers) {
        int hi = 0xFFFFFFFF, lo = 0xFF000000;
        for (int layer : layers) {
            hi = over(layer, hi);
            lo = over(layer, lo);
        }
        int base = 0xFF000000 | raw;
        boolean hiFirst = contrastRatio(base, hi) < contrastRatio(base, lo);
        // Moving a mid tone away from one world can bring it closer to the other, so both are solved.
        return ensureContrast(ensureContrast(base, hiFirst ? hi : lo, ratio), hiFirst ? lo : hi, ratio);
    }
}
