package io.github.watdafawx.foxui;

import io.github.watdafawx.foxui.ThemePalettes.Glass;
import io.github.watdafawx.foxui.ThemePalettes.Inks;
import io.github.watdafawx.foxui.ThemePalettes.Key;
import io.github.watdafawx.foxui.ThemePalettes.Palette;

import static io.github.watdafawx.foxui.ContrastMath.alpha;
import static io.github.watdafawx.foxui.ContrastMath.ensureContrast;
import static io.github.watdafawx.foxui.ContrastMath.onGlass;
import static io.github.watdafawx.foxui.ContrastMath.over;
import static io.github.watdafawx.foxui.ContrastMath.relativeLuminance;
import static io.github.watdafawx.foxui.ContrastMath.stack;
import static io.github.watdafawx.foxui.ThemePalettes.AE2_SELECT;
import static io.github.watdafawx.foxui.ThemePalettes.AE2_SELECT_INK;
import static io.github.watdafawx.foxui.ThemePalettes.GLASS_SELECT_INK;
import static io.github.watdafawx.foxui.ThemePalettes.PRIMARY;
import static io.github.watdafawx.foxui.ThemePalettes.PRIMARY_HOVER;
import static io.github.watdafawx.foxui.ThemePalettes.TYPICAL_BACKDROP;

/**
 * Resolves every colour of a theme from its palettes, with each text colour contrast-checked on the surface it sits on.
 * {@link GuiKitTheme} publishes the fields under the same names and documents them.
 */
final class ThemeColors {
    /** Disabled labels are faint on purpose (WCAG exempts them), but still legible. */
    static final double DISABLED_RATIO = 3.0;

    final Palette palette;
    /** The palette as it is drawn: tinted on glass, else {@link #palette} itself. */
    final Palette surfaces;
    final boolean glass;
    final boolean dark;

    final int panelBg, text, muted, error, dividerDark, dividerLight, btnBg, btnHoverBg, btnDisabledBg, btnText, btnHoverText, btnSelectedText;
    final int btnDisabledText, fieldBg, fieldDisabledBg, fieldText, fieldDisabledText, fieldHint, focusRing, pillOnBg;
    final int pillOnText, pillOnBorder, pillOffBg, pillOffText, pillOffBorder, pillDisBg, pillDisOnText, pillDisOffText;
    final int pillDisBorder, accentGold, accentGreen, accentBlue, wellBg, rowBg, rowHoverBg, rowSelBg, rowSelBorder, rowText;
    final int rowMuted, rowAccentGold, rowAccentGreen, scrollTrack, scrollThumb, overlayBg, overlayOuter, overlayInner;
    final int overlayText, overlayMuted, overlayAccent, overlayHover, panelFill, wellFill, rowFill, rowHoverFill, rowSelFill;
    final int btnFill, btnHoverFill, btnDisabledFill, fieldFill, fieldDisabledFill, overlayFill, edge, rimLight, rimDark;
    final int rowSelText, insetRim, slotBg, slotShade, popoverFill, backdropFill;
    final int btnSelectedBg, btnSelectedFill, btnPrimaryBg, btnPrimaryFill, btnPrimaryText;
    /** The keys as drawn (translucent on glass) other than {@link #surfaces}' resting one: selected, hovered, disabled, primary. */
    final Key selected, hovered, off, primary, primaryHovered;
    final int panelOutline, popoverOutline, wellShade, rowSelRim, slotRim, pillOnFill, pillOffFill, pillDisFill, btnError;
    /** The picked segment of a disabled strip: a washed-out selection key, its face, the colour that reads as and its label. */
    final Key segOffKey;
    final int segOffFill, segOffBg, segOffText;

    ThemeColors(Palette p, boolean glass, boolean dark, Inks inks) {
        this.palette = p;
        this.glass = glass;
        this.dark = dark;
        this.focusRing = inks.focusRing();
        Palette s = glass ? Glass.tint(p) : p;
        this.surfaces = s;
        this.panelOutline = glass ? alpha(p.outline(), Glass.PANEL_EDGE) : p.outline();
        this.popoverOutline = glass ? alpha(p.outline(), Glass.POPOVER) : p.outline();
        this.selected = glass ? Glass.key(p.select(), Glass.KEY_SELECTED) : p.select();
        this.hovered = glass ? Glass.key(p.hover(dark), Glass.KEY_HOVER) : p.hover(dark);
        this.off = glass ? Glass.key(p.off(), Glass.KEY) : p.off();
        this.primary = glass ? Glass.key(PRIMARY, Glass.KEY_PRIMARY) : PRIMARY;
        this.primaryHovered = glass ? Glass.key(PRIMARY_HOVER, Glass.KEY_PRIMARY) : PRIMARY_HOVER;

        // What to draw each surface with: the palette itself, or its glass tint.
        this.panelFill = s.panel();
        this.btnFill = s.rest().face();
        this.btnHoverFill = hovered.face();
        this.btnSelectedFill = selected.face();
        this.btnPrimaryFill = primary.face();
        this.btnDisabledFill = off.face();
        this.fieldFill = s.field();
        this.fieldDisabledFill = s.fieldDis();
        this.popoverFill = glass ? alpha(p.panel(), Glass.POPOVER) : p.panel();
        this.backdropFill = !glass ? 0x90000000 : dark ? 0x4D0A0E16 : 0x330A0E16;
        // A recessed list in AE2's own tones: the well is a sunken field, rows are slot faces, the hovered row rises to the panel
        // colour (as AE2's focused tab does) and the picked one takes the light-blue selection face.
        this.wellFill = glass ? alpha(p.field(), Glass.WELL) : p.field();
        this.wellShade = glass ? stack(alpha(p.fieldShade(), Glass.WELL_SHADE), wellFill) : p.fieldShade();
        this.rowFill = glass ? alpha(p.slot(), Glass.ROW) : p.slot();
        this.rowHoverFill = glass ? alpha(p.panel(), Glass.ROW_HOVER) : p.panel();
        this.rowSelFill = glass ? alpha(p.select().face(), Glass.ROW_SELECTED) : p.select().face();
        // AE2's selection blue; on a light panel its ink blue, so a selection frame still stands out (>= 3:1).
        this.rowSelBorder = dark ? p.select().face() : AE2_SELECT_INK;
        this.rowSelRim = glass ? stack(alpha(p.select().rim(), Glass.ROW_SELECTED_RIM), rowSelFill) : rowSelBorder;
        this.slotRim = glass ? alpha(p.fieldFrame(), Glass.SLOT_RIM) : 0;
        this.scrollTrack = wellFill;
        this.edge = panelOutline;
        this.rimLight = s.rest().rim();
        this.rimDark = s.rest().side();
        this.insetRim = glass ? alpha(p.fieldFrame(), Glass.WELL) : p.fieldFrame();
        // AE2 separates areas with its panel's own two tones: the shade below, the lit rim above.
        this.dividerDark = glass ? alpha(p.panelShade(), Glass.WELL_SHADE) : p.panelShade();
        this.dividerLight = glass ? alpha(p.panelHi(), Glass.WELL) : p.panelHi();
        // Glass seldom shows the panel's pure colour, so the opaque fields hold what each surface looks like over a typical world.
        this.panelBg = over(panelFill, TYPICAL_BACKDROP);
        this.btnBg = over(btnFill, panelBg);
        this.btnHoverBg = over(btnHoverFill, panelBg);
        this.btnSelectedBg = over(btnSelectedFill, panelBg);
        this.btnPrimaryBg = over(btnPrimaryFill, panelBg);
        this.btnDisabledBg = over(btnDisabledFill, panelBg);
        this.fieldBg = over(fieldFill, panelBg);
        this.fieldDisabledBg = over(fieldDisabledFill, panelBg);
        this.wellBg = over(wellFill, panelBg);
        this.rowBg = over(rowFill, wellBg);
        this.rowHoverBg = over(rowHoverFill, wellBg);
        this.rowSelBg = over(rowSelFill, wellBg);
        this.slotBg = over(s.slot(), panelBg);
        this.slotShade = over(s.slotShade(), panelBg);
        this.scrollThumb = btnBg;

        this.text = ink(inks.text(), 5.5, panelFill);
        this.muted = ink(inks.muted(), 4.7, panelFill);
        // Coloured inks on dark glass would have to turn white to read over a white world with nothing in between. Every screen dims
        // the world, so these are solved through the theme's own (lightest) dim, which keeps their hue.
        this.error = accent(inks.error(), 4.8);
        this.accentGold = accent(dark ? 0xFFFFC94D : 0xFF8F5200, 4.7);
        this.accentGreen = accent(dark ? 0xFF66EE88 : 0xFF116B2D, 4.7);
        this.accentBlue = accent(dark ? 0xFF7CC8FF : 0xFF16569C, 4.7);

        this.btnText = ink(isDark(p.rest().face()) ? 0xFFF2F2F2 : 0xFF1D1E2A, 5.0, panelFill, btnFill);
        // AE2's own ink (517497) on its light-blue face, darkened just enough to read.
        int selectInk = glass ? GLASS_SELECT_INK : AE2_SELECT_INK;
        this.btnSelectedText = ink(isDark(p.select().face()) ? 0xFFF5F8FF : selectInk, 5.0, panelFill, btnSelectedFill);
        this.btnHoverText = ink(isDark(p.hover(dark).face()) ? 0xFFFFFFFF : 0xFF1D1E2A, 5.0, panelFill, btnHoverFill);
        this.btnPrimaryText = ink(0xFFFFFFFF, 4.5, panelFill, btnPrimaryFill);
        this.btnDisabledText = ink(dark ? 0xFF85899A : 0xFF7C8094, DISABLED_RATIO, panelFill, btnDisabledFill);
        this.btnError = glass ? onGlass(error, 4.6, panelFill, btnFill) : ensureContrast(error, btnBg, 4.5);

        boolean fldIsDark = isDark(p.field());
        this.fieldText = ink(fldIsDark ? inks.fieldText() : 0xFF1A1C28, 5.5, panelFill, fieldFill);
        this.fieldDisabledText = ink(isDark(p.fieldDis()) ? 0xFFC2C7D6 : 0xFF232534, 4.8, panelFill, fieldDisabledFill);
        this.fieldHint = ink(fldIsDark ? 0xFF8D95AA : 0xFF474C60, 4.5, panelFill, fieldFill);

        // ON / OFF pills speak AE2's switch language: ON is the light-blue selection face, OFF the sunken (disabled) field.
        this.pillOnFill = glass ? alpha(p.select().face(), Glass.PILL) : p.select().face();
        this.pillOffFill = glass ? alpha(p.fieldDis(), Glass.PILL) : p.fieldDis();
        this.pillDisFill = glass ? alpha(p.disabled().face(), Glass.PILL_DISABLED) : p.disabled().face();
        this.pillOnBg = over(pillOnFill, btnBg);
        this.pillOffBg = over(pillOffFill, btnBg);
        this.pillDisBg = over(pillDisFill, btnDisabledBg);
        this.pillOnBorder = this.pillOffBorder = this.pillDisBorder = p.outline();
        this.pillOnText = ink(selectInk, 5.0, panelFill, btnFill, pillOnFill);
        this.pillOffText = ink(dark ? 0xFFCBCCD4 : 0xFFDEDFE3, 5.0, panelFill, btnFill, pillOffFill);
        this.pillDisOnText = ink(AE2_SELECT.face(), 4.5, panelFill, btnDisabledFill, pillDisFill);
        this.pillDisOffText = ink(dark ? 0xFF8E8E8E : 0xFFCBCCD4, 4.5, panelFill, btnDisabledFill, pillDisFill);

        int rText = dark ? 0xFFEDF0F7 : 0xFF1D1F2C, rMuted = dark ? 0xFF9EA6BC : 0xFF42475B;
        int rGold = dark ? 0xFFFFCA4F : 0xFF7C4400, rGreen = dark ? 0xFF6AFF90 : 0xFF0E6028;
        if (glass) {
            this.rowText = onRow(rText, 5.5);
            this.rowMuted = onRow(rMuted, 4.7);
            this.rowAccentGold = onRow(rGold, 4.7);
            this.rowAccentGreen = onRow(rGreen, 4.7);
            this.rowSelText = onGlass(selectInk, 5.5, panelFill, wellFill, rowSelFill);
        } else {
            this.rowText = ensureContrast(rText, rowBg, 5.5);
            this.rowMuted = ensureContrast(rMuted, rowBg, 4.7);
            this.rowSelText = ensureContrast(dark ? 0xFFF5F8FF : 0xFF10243C, rowSelBg, 5.5);
            this.rowAccentGold = ensureContrast(rGold, rowSelBg, 4.7);
            this.rowAccentGreen = ensureContrast(rGreen, rowBg, 4.7);
        }
        // Disabled controls still show their state (as KitSwitch and KitCheckbox do, by washing it out with the panel colour).
        int washed = over(alpha(p.panel(), glass ? (dark ? 0xC0 : 0x80) : dark ? 0xA0 : 0x80), p.select().face());
        this.segOffFill = glass ? alpha(washed, Glass.KEY_SELECTED) : washed;
        this.segOffBg = over(segOffFill, panelBg);
        this.segOffKey = glass
                ? Glass.key(new Key(p.outline(), over(alpha(p.select().rim(), 0x80), washed), washed, over(alpha(p.select().side(), 0x80), washed)),
                        Glass.KEY_SELECTED)
                : new Key(p.outline(), over(alpha(p.select().rim(), 0x80), washed), washed, over(alpha(p.select().side(), 0x80), washed));
        this.segOffText = ink(dark ? 0xFFF5F8FF : selectInk, 4.5, panelFill, segOffFill);

        // Compact overlay box (for ToggleScreen — stays tight and tooltip-like, never a bulky modal panel)
        this.overlayFill = alpha(p.panel(), glass ? Glass.OVERLAY : 0xF2);
        this.overlayBg = glass ? alpha(over(overlayFill, TYPICAL_BACKDROP), Glass.OVERLAY) : overlayFill;
        this.overlayOuter = panelOutline;
        this.overlayInner = s.panelHi();
        int oText = dark ? 0xFFF0F3FA : 0xFF1E202E, oMuted = dark ? 0xFFA2AAC0 : 0xFF494E64, oAccent = dark ? 0xFFFFC94D : 0xFF8E4D00;
        this.overlayText = glass ? onGlass(oText, 6.0, overlayFill) : ensureContrast(oText, overlayBg, 6.0);
        this.overlayMuted = glass ? onGlass(oMuted, 4.8, overlayFill) : ensureContrast(oMuted, overlayBg, 4.8);
        this.overlayAccent = glass ? onGlass(oAccent, 4.8, overlayFill) : ensureContrast(oAccent, overlayBg, 4.8);
        this.overlayHover = alpha(p.select().face(), 0x50);
    }

    int statePillFill(boolean on, boolean active) {
        return !active ? pillDisFill : on ? pillOnFill : pillOffFill;
    }

    private static boolean isDark(int argb) {
        return relativeLuminance(argb) < 0.25;
    }

    /**
     * {@code raw} nudged until it reads on a stack of fills (bottom first): on glass over a white and a black world, else on the top
     * one, which is opaque.
     */
    int ink(int raw, double ratio, int... layers) {
        return glass ? onGlass(raw, ratio, layers) : ensureContrast(raw, layers[layers.length - 1], ratio);
    }

    /** A coloured ink on the panel, over the dimmed world. */
    private int accent(int raw, double ratio) {
        return ink(raw, ratio, backdropFill, panelFill);
    }

    /** An ink on a glass row, resting or hovered, in a well or straight on the panel (a section header). */
    private int onRow(int raw, double ratio) {
        for (int row : new int[]{rowFill, rowHoverFill})
            raw = onGlass(onGlass(raw, ratio, panelFill, wellFill, row), ratio, panelFill, row);
        return raw;
    }

    /** The shade along the top of a sunken area that is filled with {@code fill} for {@code surface}. */
    int shadeFor(int surface, int fill) {
        if (surface == slotBg)
            return surfaces.slotShade();
        if (surface == wellBg || surface == wellFill)
            return wellShade;
        if (surface == fieldBg)
            return surfaces.fieldShade();
        return stack(dark ? 0x38000000 : 0x24000000, fill);
    }

    /** See {@link GuiKitTheme#fillFor}. */
    int fillFor(int surface) {
        if (!glass)
            return surface;
        if (surface == panelBg) return panelFill;
        if (surface == wellBg) return wellFill;
        if (surface == rowBg) return rowFill;
        if (surface == rowHoverBg) return rowHoverFill;
        if (surface == rowSelBg) return rowSelFill;
        if (surface == btnBg) return btnFill;
        if (surface == btnHoverBg) return btnHoverFill;
        if (surface == btnDisabledBg) return btnDisabledFill;
        if (surface == fieldBg) return fieldFill;
        if (surface == fieldDisabledBg) return fieldDisabledFill;
        if (surface == slotBg) return surfaces.slot();
        return surface;
    }
}
