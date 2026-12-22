package io.github.watdafawx.foxui;

import org.jetbrains.annotations.Nullable;

import io.github.watdafawx.foxui.ThemePalettes.Glass;
import io.github.watdafawx.foxui.ThemePalettes.Inks;
import io.github.watdafawx.foxui.ThemePalettes.Palette;

import static io.github.watdafawx.foxui.ContrastMath.ensureContrast;
import static io.github.watdafawx.foxui.ContrastMath.onGlass;
import static io.github.watdafawx.foxui.ContrastMath.over;
import static io.github.watdafawx.foxui.ContrastMath.relativeLuminance;
import static io.github.watdafawx.foxui.ThemePalettes.AE2_SELECT;
import static io.github.watdafawx.foxui.ThemePalettes.AE2_SELECT_INK;

/**
 * Resolves every colour of a theme from its palettes, with each text colour contrast-checked on the surface it sits on.
 * {@link GuiKitTheme} publishes the fields under the same names and documents them.
 */
final class ThemeColors {
    final Palette palette;
    /** Null unless the theme is frosted glass. */
    final @Nullable Glass glass;
    final boolean dark;

    final int panelBg, text, muted, error, dividerDark, dividerLight, btnBg, btnHoverBg, btnDisabledBg, btnText, btnHoverText;
    final int btnDisabledText, fieldBg, fieldDisabledBg, fieldText, fieldDisabledText, fieldHint, focusRing, pillOnBg;
    final int pillOnText, pillOnBorder, pillOffBg, pillOffText, pillOffBorder, pillDisBg, pillDisOnText, pillDisOffText;
    final int pillDisBorder, accentGold, accentGreen, accentBlue, wellBg, rowBg, rowHoverBg, rowSelBg, rowSelBorder, rowText;
    final int rowMuted, rowAccentGold, rowAccentGreen, scrollTrack, scrollThumb, overlayBg, overlayOuter, overlayInner;
    final int overlayText, overlayMuted, overlayAccent, overlayHover, panelFill, wellFill, rowFill, rowHoverFill, rowSelFill;
    final int btnFill, btnHoverFill, btnDisabledFill, fieldFill, fieldDisabledFill, overlayFill, edge, rimLight, rimDark;
    final int rowSelText, insetRim, slotBg, slotShade, popoverFill, backdropFill;
    /** The picked segment of a disabled strip: a washed-out selection face, the colour it reads as, its frame and its label. */
    final int segOffFill, segOffBg, segOffEdge, segOffText;

    ThemeColors(Palette p, @Nullable Glass g, boolean dark, Inks inks) {
        this.palette = p;
        this.glass = g;
        this.dark = dark;
        this.focusRing = inks.focusRing();
        int panelBg = p.panel(), btnBg = p.rest().face(), btnHoverBg = p.hover().face(), btnDisabledBg = p.disabled().face();
        int fieldBg = p.field(), fieldDisabledBg = p.fieldDis();
        this.insetRim = g != null ? g.wellEdge() : p.fieldFrame();
        this.slotBg = p.slot();
        this.slotShade = p.slotShade();

        if (g != null) {
            panelBg = g.typical(g.panel());
            btnBg = g.typicalOnPanel(g.btn());
            btnHoverBg = g.typicalOnPanel(g.btnHover());
            btnDisabledBg = g.typicalOnPanel(g.btnDisabled());
            fieldBg = g.typicalOnPanel(g.field());
            fieldDisabledBg = g.typicalOnPanel(g.fieldDisabled());
        }
        this.panelBg = panelBg;
        this.btnBg = btnBg;
        this.btnHoverBg = btnHoverBg;
        this.btnDisabledBg = btnDisabledBg;
        this.fieldBg = fieldBg;
        this.fieldDisabledBg = fieldDisabledBg;
        this.panelFill = g != null ? g.panel() : panelBg;
        this.btnFill = g != null ? g.btn() : btnBg;
        this.btnHoverFill = g != null ? g.btnHover() : btnHoverBg;
        this.btnDisabledFill = g != null ? g.btnDisabled() : btnDisabledBg;
        this.fieldFill = g != null ? g.field() : fieldBg;
        this.fieldDisabledFill = g != null ? g.fieldDisabled() : fieldDisabledBg;
        this.popoverFill = g != null ? g.popover() : panelBg;
        this.backdropFill = g != null ? g.backdrop() : 0x90000000;
        this.edge = g != null ? g.panelEdge() : p.outline();
        this.rimLight = g != null ? g.btnEdge() : p.rest().rim();
        this.rimDark = g != null ? 0 : p.rest().side();

        this.text = g != null ? onGlass(inks.text(), 5.5, g.panel()) : ensureContrast(inks.text(), panelBg, 5.5);
        this.muted = g != null ? onGlass(inks.muted(), 4.7, g.panel()) : ensureContrast(inks.muted(), panelBg, 4.7);
        this.error = g != null ? onGlass(inks.error(), 4.8, g.panel()) : ensureContrast(inks.error(), panelBg, 4.8);
        // AE2 separates areas with its panel's own two tones: the shade below, the lit rim above. Glass has one thin line.
        this.dividerDark = g != null ? g.line() : p.panelShade();
        this.dividerLight = g != null ? 0 : p.panelHi();

        if (g != null) {
            this.btnText = onGlass(dark ? 0xFFF5F8FF : 0xFF1D1E2A, 5.0, g.panel(), g.btn());
            // Hovered and picked faces are both blue: white text on either.
            this.btnHoverText = 0xFFFFFFFF;
            this.btnDisabledText = onGlass(dark ? 0xFFAAB0C4 : 0xFF4A5064, 4.6, g.panel(), g.btnDisabled());
            this.fieldText = onGlass(inks.fieldText(), 5.5, g.panel(), g.field());
            this.fieldDisabledText = onGlass(dark ? 0xFFC2C7D6 : 0xFF232534, 4.8, g.panel(), g.fieldDisabled());
            this.fieldHint = onGlass(dark ? 0xFF8D95AA : 0xFF474C60, 4.5, g.panel(), g.field());
        } else {
            boolean btnIsDark = relativeLuminance(btnBg) < 0.25;
            boolean hoverIsDark = relativeLuminance(btnHoverBg) < 0.25;
            boolean disIsDark = relativeLuminance(btnDisabledBg) < 0.25;
            this.btnText = ensureContrast(btnIsDark ? 0xFFF2F2F2 : 0xFF1D1E2A, btnBg, 5.0);
            // AE2's own hover ink (517497) on its light-blue face, darkened just enough to read.
            this.btnHoverText = ensureContrast(hoverIsDark ? 0xFFF5F8FF : AE2_SELECT_INK, btnHoverBg, 5.0);
            this.btnDisabledText = ensureContrast(disIsDark ? 0xFFAAB0C4 : 0xFF232534, btnDisabledBg, 4.6);

            boolean fldIsDark = relativeLuminance(fieldBg) < 0.25;
            boolean fldDisIsDark = relativeLuminance(fieldDisabledBg) < 0.25;
            this.fieldText = ensureContrast(fldIsDark ? inks.fieldText() : 0xFF1A1C28, fieldBg, 5.5);
            this.fieldDisabledText = ensureContrast(fldDisIsDark ? 0xFFC2C7D6 : 0xFF232534, fieldDisabledBg, 4.8);
            this.fieldHint = ensureContrast(fldIsDark ? 0xFF8D95AA : 0xFF474C60, fieldBg, 4.5);
        }

        // ON / OFF pills speak AE2's switch language: ON is the light-blue selection face, OFF the sunken (disabled) field.
        // On glass they are solid chips in the glass tones: ON the selection blue with white text and the accent edge.
        this.pillOnBg = g != null ? g.typicalOnPanel(g.select()) : p.hover().face();
        this.pillOnBorder = g != null ? g.accent() : p.outline();
        this.pillOnText = ensureContrast(g != null ? 0xFFFFFFFF : AE2_SELECT_INK, pillOnBg, 5.0);
        this.pillOffBg = g != null ? fieldBg : p.fieldDis();
        this.pillOffBorder = g != null ? over(g.fieldEdge(), fieldBg) : p.outline();
        this.pillOffText = ensureContrast(dark ? 0xFFCBCCD4 : g != null ? 0xFF474C60 : 0xFFDEDFE3, pillOffBg, 5.0);
        this.pillDisBg = g != null ? btnDisabledBg : p.disabled().face();
        this.pillDisBorder = g != null ? over(g.btnEdge(), btnDisabledBg) : p.outline();
        this.pillDisOnText = ensureContrast(g != null ? g.accent() : AE2_SELECT.face(), pillDisBg, 4.5);
        this.pillDisOffText = ensureContrast(dark ? 0xFF8E8E8E : g != null ? 0xFF4A5064 : 0xFFCBCCD4, pillDisBg, 4.5);

        int gold = dark ? 0xFFFFC94D : 0xFF8F5200, green = dark ? 0xFF66EE88 : 0xFF116B2D, blue = dark ? 0xFF7CC8FF : 0xFF16569C;
        this.accentGold = g != null ? onGlass(gold, 4.7, g.panel()) : ensureContrast(gold, panelBg, 4.7);
        this.accentGreen = g != null ? onGlass(green, 4.7, g.panel()) : ensureContrast(green, panelBg, 4.7);
        this.accentBlue = g != null ? onGlass(blue, 4.7, g.panel()) : ensureContrast(blue, panelBg, 4.7);

        // A recessed list in AE2's own tones: the well is a sunken field, rows are slot faces, the hovered row rises to the panel
        // colour (as AE2's focused tab does) and the picked one takes the light-blue selection face.
        int wellBg = p.field();
        int rowBg = p.slot();
        int rowHoverBg = p.panel();
        int rowSelBg = p.hover().face();
        if (g != null) {
            wellBg = g.typicalOnPanel(g.well());
            rowBg = over(g.row(), wellBg);
            rowHoverBg = over(g.rowHover(), wellBg);
            rowSelBg = over(g.select(), wellBg);
        }
        this.wellBg = wellBg;
        this.rowBg = rowBg;
        this.rowHoverBg = rowHoverBg;
        this.rowSelBg = rowSelBg;
        this.wellFill = g != null ? g.well() : wellBg;
        this.rowFill = g != null ? g.row() : rowBg;
        this.rowHoverFill = g != null ? g.rowHover() : rowHoverBg;
        this.rowSelFill = g != null ? g.select() : rowSelBg;
        int rText = dark ? 0xFFEDF0F7 : 0xFF1D1F2C, rMuted = dark ? 0xFF9EA6BC : 0xFF42475B;
        int rGold = dark ? 0xFFFFCA4F : 0xFF7C4400, rGreen = dark ? 0xFF6AFF90 : 0xFF0E6028;
        if (g != null) {
            this.rowSelBorder = g.accent();
            // The harder of the two rows: the hovered one for light text, the resting one for dark text.
            int row = dark ? g.rowHover() : g.row();
            this.rowText = onGlass(rText, 5.5, g.panel(), g.well(), row);
            this.rowMuted = onGlass(rMuted, 4.7, g.panel(), g.well(), row);
            this.rowSelText = 0xFFFFFFFF;
            this.rowAccentGold = onGlass(rGold, 4.7, g.panel(), g.well(), row);
            this.rowAccentGreen = onGlass(rGreen, 4.7, g.panel(), g.well(), row);
        } else {
            // AE2's selection blue; on a light panel its ink blue, so a selection frame still stands out (>= 3:1).
            this.rowSelBorder = dark ? p.hover().face() : AE2_SELECT_INK;
            this.rowText = ensureContrast(rText, rowBg, 5.5);
            this.rowMuted = ensureContrast(rMuted, rowBg, 4.7);
            this.rowSelText = ensureContrast(dark ? 0xFFF5F8FF : 0xFF10243C, rowSelBg, 5.5);
            this.rowAccentGold = ensureContrast(rGold, rowSelBg, 4.7);
            this.rowAccentGreen = ensureContrast(rGreen, rowBg, 4.7);
        }
        // Disabled controls still show their state (as KitSwitch and KitCheckbox do, by washing it out with the panel colour).
        if (g != null) {
            this.segOffFill = halfAlpha(g.select());
            this.segOffBg = g.typicalOnPanel(segOffFill);
            this.segOffEdge = halfAlpha(g.accent());
            this.segOffText = onGlass(dark ? 0xFFF5F8FF : 0xFF10243C, 4.5, g.panel(), segOffFill);
        } else {
            this.segOffBg = over(((dark ? 0xA0 : 0x80) << 24) | (panelBg & 0xFFFFFF), p.hover().face());
            this.segOffFill = segOffBg;
            this.segOffEdge = p.outline();
            this.segOffText = ensureContrast(dark ? 0xFFF5F8FF : AE2_SELECT_INK, segOffBg, 4.5);
        }
        this.scrollTrack = g != null ? g.scrollTrack() : p.field();
        this.scrollThumb = g != null ? g.typicalOnPanel(g.thumb()) : p.rest().face();

        // Compact overlay box (for ToggleScreen — stays tight and tooltip-like, never a bulky modal panel)
        this.overlayBg = g != null ? (g.overlay() & 0xFF000000) | (g.typical(g.overlay()) & 0xFFFFFF)
                : (0xF2 << 24) | (p.panel() & 0xFFFFFF);
        this.overlayFill = g != null ? g.overlay() : overlayBg;
        this.overlayOuter = g != null ? g.panelEdge() : p.outline();
        this.overlayInner = g != null ? 0 : p.panelHi();
        int oText = dark ? 0xFFF0F3FA : 0xFF1E202E, oMuted = dark ? 0xFFA2AAC0 : 0xFF494E64, oAccent = dark ? 0xFFFFC94D : 0xFF8E4D00;
        this.overlayText = g != null ? onGlass(oText, 6.0, g.overlay()) : ensureContrast(oText, overlayBg, 6.0);
        this.overlayMuted = g != null ? onGlass(oMuted, 4.8, g.overlay()) : ensureContrast(oMuted, overlayBg, 4.8);
        this.overlayAccent = g != null ? onGlass(oAccent, 4.8, g.overlay()) : ensureContrast(oAccent, overlayBg, 4.8);
        this.overlayHover = g != null ? g.rowHover() : (0x50 << 24) | (p.hover().face() & 0xFFFFFF);
    }

    private static int halfAlpha(int argb) {
        return ((argb >>> 25) << 24) | (argb & 0xFFFFFF);
    }

    /** See {@link GuiKitTheme#fillFor}. */
    int fillFor(int surface) {
        if (glass == null)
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
        return surface;
    }
}
