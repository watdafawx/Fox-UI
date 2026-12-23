package io.github.watdafawx.foxui;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Text colours that are readable inside a sunken well or on a list row (the theme's own text colours are only checked against
 * the panel, which is lighter than the light theme's well). Nothing is cached per theme: a theme change shows at once.
 */
public final class KitInks {
    private final Supplier<GuiKitTheme> theme;
    /** The mod's near-white primary and secondary text in Dark mode. */
    private final IntSupplier darkText, darkMuted;
    /** Solved colours, by raw colour and background: the solver is a search, and every label asks every frame. */
    private final Map<Long, Integer> solved = new HashMap<>();

    public final IntSupplier text, muted, accent, blue, green, red, violet;

    public KitInks(Supplier<GuiKitTheme> theme, IntSupplier darkText, IntSupplier darkMuted) {
        this.theme = theme;
        this.darkText = darkText;
        this.darkMuted = darkMuted;
        this.text = () -> theme.get().dark ? darkText.getAsInt() : onWell(0xFFEDF0F7, 0xFF1D1F2C);
        this.muted = () -> theme.get().dark ? darkMuted.getAsInt() : onWell(0xFF9EA6BC, 0xFF42475B);
        this.accent = ink(0xFFFFCA4F, 0xFF7C4400);
        this.blue = ink(0xFF7CC8FF, 0xFF16569C);
        this.green = ink(0xFF6AFF90, 0xFF0E6028);
        this.red = ink(0xFFFF9090, 0xFFA21C00);
        this.violet = ink(0xFFD4B2FF, 0xFF5B2A8C);
    }

    /** A colour of your own for each mode, nudged until it is readable. */
    public IntSupplier ink(int forDark, int forLight) {
        return () -> onWell(forDark, forLight);
    }

    private int onWell(int forDark, int forLight) {
        GuiKitTheme t = theme.get();
        int raw = t.dark ? forDark : forLight;
        // The worst background: the lightest one for light text, the darkest one for dark text. Dark mode leaves out the picked
        // row (a light face): text on it is dark ink, chosen by onRow, so the rest of the text stays light.
        int a = t.panelBg, b = t.dark ? lighter(t.wellBg, t.rowHoverBg) : t.wellBg;
        boolean aLighter = GuiKitTheme.relativeLuminance(a) > GuiKitTheme.relativeLuminance(b);
        return solve(raw, aLighter == t.dark ? a : b);
    }

    private static int lighter(int a, int b) {
        return GuiKitTheme.relativeLuminance(a) >= GuiKitTheme.relativeLuminance(b) ? a : b;
    }

    private int solve(int raw, int worst) {
        if (solved.size() > 256) solved.clear();
        return solved.computeIfAbsent((long) raw << 32 | (worst & 0xFFFFFFFFL), k -> GuiKitTheme.ensureContrast(raw, worst, 4.6));
    }

    /**
     * The colour for a label on a list row: as given while the row is plain, and in Dark mode dark ink on the light face of the
     * picked row, solved against that face so an accent (green, red ...) stays readable on it too.
     */
    public IntSupplier onRow(boolean selected, IntSupplier color) {
        if (!selected) return color;
        return () -> {
            GuiKitTheme t = theme.get();
            if (!t.dark) return color.getAsInt();
            if (color == text || color == muted) return t.rowSelText;
            return solve(color.getAsInt(), t.rowSelBg);
        };
    }
}
