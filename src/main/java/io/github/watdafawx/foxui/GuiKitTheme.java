package io.github.watdafawx.foxui;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Shared AE2-style visual theme, surface sampler, WCAG AA contrast solver and drawing helpers.
 *
 * <p>Zero compile-time AE2 dependency: when AE2 is installed and the desired polarity matches the active resource pack,
 * it renders AE2's own {@code background.png}, {@code button*.png} sprites and {@code text_field.png} directly (so
 * default AE2 gives light silver and AE2 Darkmode skins it automatically). When the player forces the opposite polarity
 * or AE2 is absent, a procedural skin ({@link Skin#PROCEDURAL_DARK} / {@link Skin#PROCEDURAL_LIGHT}) draws the same geometry
 * in AE2's measured light palette and AE2 Darkmode's dark one, so all three look alike. Every raised surface is AE2's key: a
 * 1 px outline, a lit rim on all four sides, a flat face and a darker band along the bottom; every sunken one a lit frame with a
 * shaded top. Hover, selection and ON share AE2's light-blue face; nothing is marked with a coloured outline or underline.
 *
 * <p>Every text colour is verified against the actual background pixel it sits on and nudged to meet WCAG AA
 * (&ge; 4.5:1) when a resource pack's raw palette falls short.
 *
 * <p><b>Frosted glass</b> ({@link #load(Mode, boolean)} with {@code glass = true}): flat, square, translucent surfaces with thin
 * white edges and no bevels, bands or sheen. Dark glass is a smoked blue-grey ({@code #18202E} at 80 %), Light glass a pale one.
 * Meant to sit on a blurred world ({@link KitBackdrop}). Anything picked or ON is a translucent blue with white text and a solid
 * {@link #rowSelBorder accent} edge. AE2's opaque textures cannot be frosted, so glass always uses its own geometry (AE2 still
 * decides which polarity Auto follows). Text colours are solved against both a white and a black world behind the glass, so labels
 * stay readable over any scene, blurred or not. The opaque surface fields ({@link #panelBg}, {@link #wellBg}, {@link #rowBg}, ...)
 * then hold what the glass looks like over a typical dimmed world; draw surfaces with the matching {@code *Fill} fields (or
 * {@link #fillFor}) so they stay translucent. Surfaces that open on top of other widgets (menus, popovers) use
 * {@link #drawPopover}, which is nearly solid so what is under them does not read through.
 */
public final class GuiKitTheme {
    public enum Skin {
        AE2_TEXTURES,
        PROCEDURAL_LIGHT,
        PROCEDURAL_DARK
    }

    /** Backlit pill colour triplet (solid recessed background guarantees high contrast across every skin). */
    public record PillColors(int bg, int border, int text) {
        public static PillColors of(int bg, int border, int rawText, double minRatio) {
            return new PillColors(bg, border, ensureContrast(rawText, bg, minRatio));
        }
    }

    public static final ResourceLocation AE2_PANEL = ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/background.png");
    public static final ResourceLocation AE2_TEXT_FIELD = ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/text_field.png");
    public static final ResourceLocation AE2_PALETTE = ResourceLocation.fromNamespaceAndPath("ae2", "screens/common/palette.json");
    public static final ResourceLocation AE2_BTN_TEX = ResourceLocation.fromNamespaceAndPath("ae2", "textures/gui/sprites/button.png");
    public static final ResourceLocation AE2_BTN_HOVER_TEX = ResourceLocation.fromNamespaceAndPath("ae2", "textures/gui/sprites/button_highlighted.png");
    public static final ResourceLocation AE2_BTN_DISABLED_TEX = ResourceLocation.fromNamespaceAndPath("ae2", "textures/gui/sprites/button_disabled.png");
    public static final WidgetSprites AE2_BUTTON_SPRITES = new WidgetSprites(
            ResourceLocation.fromNamespaceAndPath("ae2", "button"),
            ResourceLocation.fromNamespaceAndPath("ae2", "button_disabled"),
            ResourceLocation.fromNamespaceAndPath("ae2", "button_highlighted"));

    // Reusable semantic pill palettes (all >= 6:1 contrast on their own recessed dark fill)
    public static final PillColors PILL_ON = PillColors.of(0xFF14341D, 0xFF0A1D10, 0xFF6EFF92, 7.0);
    public static final PillColors PILL_OFF = PillColors.of(0xFF3D1619, 0xFF220A0C, 0xFFFF9696, 6.5);
    public static final PillColors PILL_DIS_ON = PillColors.of(0xFF242731, 0xFF14161D, 0xFF8FD9A0, 6.0);
    public static final PillColors PILL_DIS_OFF = PillColors.of(0xFF242731, 0xFF14161D, 0xFFE6A2A2, 5.5);
    public static final PillColors PILL_DIS_NEUTRAL = PillColors.of(0xFF242731, 0xFF14161D, 0xFFB8C0D2, 5.5);
    public static final PillColors PILL_SAPPHIRE = PillColors.of(0xFF1C2947, 0xFF0D1528, 0xFFA2C8FF, 6.5);
    public static final PillColors PILL_TEAL = PillColors.of(0xFF12363A, 0xFF081C1F, 0xFF72F0F5, 6.5);
    public static final PillColors PILL_AMBER = PillColors.of(0xFF3E290D, 0xFF211506, 0xFFFFD26E, 6.5);
    public static final PillColors PILL_VIOLET = PillColors.of(0xFF2B1E42, 0xFF160E24, 0xFFD4B2FF, 6.5);
    public static final PillColors PILL_SLATE = PillColors.of(0xFF252A36, 0xFF13161E, 0xFFD0D7E6, 6.5);

    /**
     * One raised face in AE2's design language (button, scroller, switch knob): a 1 px {@code outline}, a lit 1 px {@code rim} on
     * all four sides of the flat {@code face}, and a darker {@code side} band along the bottom edge only.
     */
    private record Key(int outline, int rim, int face, int side) {}

    /**
     * Every surface colour of one polarity. The procedural values are AE2's measured palette (light) and AE2 Darkmode's (dark),
     * so the procedural skin matches the textures pixel for pixel; with AE2 installed they are re-sampled from the active pack.
     */
    private record Palette(int outline, int panelHi, int panel, int panelShade,
                           Key rest, Key hover, Key disabled,
                           int fieldFrame, int fieldShade, int field, int fieldDisShade, int fieldDis,
                           int slot, int slotShade) {}

    /** AE2's selection / hover / ON face: the same light blue in AE2 and AE2 Darkmode. */
    private static final Key AE2_SELECT = new Key(0xFF413F54, 0xFFDAFFFF, 0xFF9CD3FF, 0xFF708CBA);
    /** AE2's ink on the selection face (hovered button text, the tick of a ticked box). */
    private static final int AE2_SELECT_INK = 0xFF517497;

    private static final Palette PAL_LIGHT = new Palette(
            0xFF413F54, 0xFFF2F2F2, 0xFFCBCCD4, 0xFF878FA5,
            new Key(0xFF413F54, 0xFFADB0C4, 0xFF9A9FB4, 0xFF696D88),
            AE2_SELECT,
            new Key(0xFF413F54, 0xFF878FA5, 0xFF696D88, 0xFF696D88),
            0xFFF2F2F2, 0xFF696D88, 0xFF9A9FB4, 0xFF413F54, 0xFF4D4D67,
            0xFFADB0C4, 0xFF9A9FB4);

    private static final Palette PAL_DARK = new Palette(
            0xFF0A090E, 0xFF8E8E8E, 0xFF42434B, 0xFF1D2029,
            new Key(0xFF0A090E, 0xFF2D2F3C, 0xFF242631, 0xFF14151D),
            new Key(0xFF0A090E, AE2_SELECT.rim(), AE2_SELECT.face(), AE2_SELECT.side()),
            new Key(0xFF0A090E, 0xFF1D2029, 0xFF14151D, 0xFF14151D),
            0xFF8E8E8E, 0xFF14151D, 0xFF242631, 0xFF0A090E, 0xFF0D0D13,
            0xFF2D2F3C, 0xFF242631);

    private static final ResourceLocation AE2_STATES = ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/states.png");

    /**
     * Frosted glass colours. {@code select} is the translucent blue of everything picked or ON and {@code accent} its solid edge;
     * {@code knob} is the solid face of small handles that move over a track. {@code line} is the single thin divider.
     */
    private record Glass(int panel, int panelEdge, int popover, int overlay,
                         int btn, int btnHover, int btnDisabled, int btnEdge, int hoverEdge,
                         int select, int accent,
                         int field, int fieldDisabled, int fieldEdge,
                         int well, int wellEdge, int row, int rowHover,
                         int scrollTrack, int thumb, int knob, int line, int backdrop) {
        /** What a surface looks like over a typical dimmed world. */
        int typical(int fill) {
            return over(fill, TYPICAL_BACKDROP);
        }

        int typicalOnPanel(int fill) {
            return over(fill, typical(panel));
        }
    }

    /** The world behind a glass screen, blurred and dimmed: what glass is usually seen over. */
    private static final int TYPICAL_BACKDROP = 0xFF3A4048;

    private static final Glass GLASS_DARK = new Glass(
            0xCC18202E, 0x40FFFFFF, 0xF418202E, 0xCC18202E,
            0x1CFFFFFF, 0x407FB2F0, 0x0DFFFFFF, 0x2EFFFFFF, 0x73FFFFFF,
            0xA62F74C4, 0xFF8CC4FF,
            0x80090D15, 0x4D090D15, 0x33FFFFFF,
            0x5C0A0F18, 0x24FFFFFF, 0x0FFFFFFF, 0x2BFFFFFF,
            0x4D090D15, 0x66FFFFFF, 0xFFD5DEEC, 0x2EFFFFFF, 0x4D0A0E16);

    // On pale glass a white line only shows round the panel itself; controls get an equally thin slate one.
    private static final Glass GLASS_LIGHT = new Glass(
            0xD6E9EDF5, 0xD9FFFFFF, 0xF6EEF1F7, 0xDCE9EDF5,
            0x73FFFFFF, 0xD93A5F96, 0x4DAAB4C6, 0x5C5A6B88, 0x99FFFFFF,
            0xD91F5AAE, 0xFF174A94,
            0xB3FFFFFF, 0x59B4BCCB, 0x665A6B88,
            0x3D5F7090, 0x4D5A6B88, 0x66FFFFFF, 0xB3FFFFFF,
            0x335F7090, 0xB35A6B88, 0xFF5A6B88, 0x405A6B88, 0x330A0E16);

    /**
     * {@code raw} nudged until it has {@code ratio} contrast on a stack of translucent {@code layers} (bottom first), over a white
     * or a black world, whichever is harder for it.
     */
    private static int onGlass(int raw, double ratio, int... layers) {
        int hi = 0xFFFFFFFF, lo = 0xFF000000;
        for (int layer : layers) {
            hi = over(layer, hi);
            lo = over(layer, lo);
        }
        int base = 0xFF000000 | raw;
        return ensureContrast(base, contrastRatio(base, hi) < contrastRatio(base, lo) ? hi : lo, ratio);
    }

    public final Skin skin;
    public final Mode mode;
    public final boolean hasAe2;
    public final boolean packIsDark;
    public final boolean dark;

    public final int panelBg;
    public final int text;
    public final int muted;
    public final int error;
    public final int dividerDark;
    public final int dividerLight;

    public final int btnBg;
    public final int btnHoverBg;
    public final int btnDisabledBg;
    public final int btnText;
    public final int btnHoverText;
    public final int btnDisabledText;
    public final boolean btnShadow;

    public final int fieldBg;
    public final int fieldDisabledBg;
    public final int fieldText;
    public final int fieldDisabledText;
    public final int fieldHint;
    public final int focusRing;

    // Backlit status pill colours (used inside ON/OFF toggle buttons; own solid bg guarantees >= 7:1 in every theme)
    public final int pillOnBg;
    public final int pillOnText;
    public final int pillOnBorder;
    public final int pillOffBg;
    public final int pillOffText;
    public final int pillOffBorder;
    public final int pillDisBg;
    public final int pillDisOnText;
    public final int pillDisOffText;
    public final int pillDisBorder;

    // Accent & list/well surface colours (all WCAG AA checked against their actual backgrounds)
    public final int accentGold;
    public final int accentGreen;
    public final int accentBlue;
    public final int wellBg;
    public final int rowBg;
    public final int rowHoverBg;
    public final int rowSelBg;
    public final int rowSelBorder;
    public final int rowText;
    public final int rowMuted;
    public final int rowAccentGold;
    public final int rowAccentGreen;
    public final int scrollTrack;
    public final int scrollThumb;

    // Compact tooltip-style overlay palette (for ToggleScreen)
    public final int overlayBg;
    public final int overlayOuter;
    public final int overlayInner;
    public final int overlayText;
    public final int overlayMuted;
    public final int overlayAccent;
    public final int overlayHover;

    // ---- since 1.1.0: frosted glass and shared edges ----

    /** True when surfaces are drawn as translucent frosted glass ({@link #load(Mode, boolean)}). */
    public final boolean glass;
    /** What to fill each surface with: the opaque colour above, or its translucent glass tint when {@link #glass}. */
    public final int panelFill;
    public final int wellFill;
    public final int rowFill;
    public final int rowHoverFill;
    public final int rowSelFill;
    public final int btnFill;
    public final int btnHoverFill;
    public final int btnDisabledFill;
    public final int fieldFill;
    public final int fieldDisabledFill;
    public final int overlayFill;
    /** The 1 px outer line of a surface, its lit top/left rim and its shaded bottom/right rim. */
    public final int edge;
    public final int rimLight;
    public final int rimDark;
    /** Text on a selected row or segment ({@link #rowSelBg}), contrast-checked. */
    public final int rowSelText;
    /** The lit 1 px frame AE2 draws around every sunken area (fields, slot grids, scroll tracks). */
    public final int insetRim;
    /** AE2's 16x16 item slot: its face and the 1 px shade along its top. */
    public final int slotBg;
    public final int slotShade;
    // ---- since 1.2.0 ----

    /** A menu or popover that opens over other widgets: the panel colour, nearly solid when {@link #glass}. */
    public final int popoverFill;
    /** The dim over the world behind a screen: light when {@link #glass}, whose blur already sets the screen apart. */
    public final int backdropFill;
    private final Glass glassPalette;
    private final Palette pal;

    private GuiKitTheme(Skin skin, Mode mode, boolean hasAe2, boolean packIsDark, boolean dark, Palette p,
                        int rawText, int rawMuted, int rawError, int rawFieldText, int focusRing, Glass g) {
        this.skin = skin;
        this.mode = mode;
        this.hasAe2 = hasAe2;
        this.packIsDark = packIsDark;
        this.dark = dark;
        this.glass = g != null;
        this.glassPalette = g;
        this.pal = p;
        this.btnShadow = false;
        this.focusRing = focusRing;
        int panelBg = p.panel(), btnBg = p.rest().face(), btnHoverBg = p.hover().face(), btnDisabledBg = p.disabled().face();
        int fieldBg = p.field(), fieldDisabledBg = p.fieldDis();
        this.insetRim = g != null ? g.wellEdge : p.fieldFrame();
        this.slotBg = p.slot();
        this.slotShade = p.slotShade();

        if (g != null) {
            panelBg = g.typical(g.panel);
            btnBg = g.typicalOnPanel(g.btn);
            btnHoverBg = g.typicalOnPanel(g.btnHover);
            btnDisabledBg = g.typicalOnPanel(g.btnDisabled);
            fieldBg = g.typicalOnPanel(g.field);
            fieldDisabledBg = g.typicalOnPanel(g.fieldDisabled);
        }
        this.panelBg = panelBg;
        this.btnBg = btnBg;
        this.btnHoverBg = btnHoverBg;
        this.btnDisabledBg = btnDisabledBg;
        this.fieldBg = fieldBg;
        this.fieldDisabledBg = fieldDisabledBg;
        this.panelFill = g != null ? g.panel : panelBg;
        this.btnFill = g != null ? g.btn : btnBg;
        this.btnHoverFill = g != null ? g.btnHover : btnHoverBg;
        this.btnDisabledFill = g != null ? g.btnDisabled : btnDisabledBg;
        this.fieldFill = g != null ? g.field : fieldBg;
        this.fieldDisabledFill = g != null ? g.fieldDisabled : fieldDisabledBg;
        this.popoverFill = g != null ? g.popover : panelBg;
        this.backdropFill = g != null ? g.backdrop : 0x90000000;
        this.edge = g != null ? g.panelEdge : p.outline();
        this.rimLight = g != null ? g.btnEdge : p.rest().rim();
        this.rimDark = g != null ? 0 : p.rest().side();

        this.text = g != null ? onGlass(rawText, 5.5, g.panel) : ensureContrast(rawText, panelBg, 5.5);
        this.muted = g != null ? onGlass(rawMuted, 4.7, g.panel) : ensureContrast(rawMuted, panelBg, 4.7);
        this.error = g != null ? onGlass(rawError, 4.8, g.panel) : ensureContrast(rawError, panelBg, 4.8);
        // AE2 separates areas with its panel's own two tones: the shade below, the lit rim above. Glass has one thin line.
        this.dividerDark = g != null ? g.line : p.panelShade();
        this.dividerLight = g != null ? 0 : p.panelHi();

        if (g != null) {
            this.btnText = onGlass(dark ? 0xFFF5F8FF : 0xFF1D1E2A, 5.0, g.panel, g.btn);
            // Hovered and picked faces are both blue: white text on either.
            this.btnHoverText = 0xFFFFFFFF;
            this.btnDisabledText = onGlass(dark ? 0xFFAAB0C4 : 0xFF4A5064, 4.6, g.panel, g.btnDisabled);
            this.fieldText = onGlass(rawFieldText, 5.5, g.panel, g.field);
            this.fieldDisabledText = onGlass(dark ? 0xFFC2C7D6 : 0xFF232534, 4.8, g.panel, g.fieldDisabled);
            this.fieldHint = onGlass(dark ? 0xFF8D95AA : 0xFF474C60, 4.5, g.panel, g.field);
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
            this.fieldText = ensureContrast(fldIsDark ? rawFieldText : 0xFF1A1C28, fieldBg, 5.5);
            this.fieldDisabledText = ensureContrast(fldDisIsDark ? 0xFFC2C7D6 : 0xFF232534, fieldDisabledBg, 4.8);
            this.fieldHint = ensureContrast(fldIsDark ? 0xFF8D95AA : 0xFF474C60, fieldBg, 4.5);
        }

        // ON / OFF pills speak AE2's switch language: ON is the light-blue selection face, OFF the sunken (disabled) field.
        // On glass they are solid chips in the glass tones: ON the selection blue with white text and the accent edge.
        this.pillOnBg = g != null ? g.typicalOnPanel(g.select) : p.hover().face();
        this.pillOnBorder = g != null ? g.accent : p.outline();
        this.pillOnText = ensureContrast(g != null ? 0xFFFFFFFF : AE2_SELECT_INK, pillOnBg, 5.0);
        this.pillOffBg = g != null ? fieldBg : p.fieldDis();
        this.pillOffBorder = g != null ? over(g.fieldEdge, fieldBg) : p.outline();
        this.pillOffText = ensureContrast(dark ? 0xFFCBCCD4 : g != null ? 0xFF474C60 : 0xFFDEDFE3, pillOffBg, 5.0);
        this.pillDisBg = g != null ? btnDisabledBg : p.disabled().face();
        this.pillDisBorder = g != null ? over(g.btnEdge, btnDisabledBg) : p.outline();
        this.pillDisOnText = ensureContrast(g != null ? g.accent : AE2_SELECT.face(), pillDisBg, 4.5);
        this.pillDisOffText = ensureContrast(dark ? 0xFF8E8E8E : g != null ? 0xFF4A5064 : 0xFFCBCCD4, pillDisBg, 4.5);

        int gold = dark ? 0xFFFFC94D : 0xFF8F5200, green = dark ? 0xFF66EE88 : 0xFF116B2D, blue = dark ? 0xFF7CC8FF : 0xFF16569C;
        this.accentGold = g != null ? onGlass(gold, 4.7, g.panel) : ensureContrast(gold, panelBg, 4.7);
        this.accentGreen = g != null ? onGlass(green, 4.7, g.panel) : ensureContrast(green, panelBg, 4.7);
        this.accentBlue = g != null ? onGlass(blue, 4.7, g.panel) : ensureContrast(blue, panelBg, 4.7);

        // A recessed list in AE2's own tones: the well is a sunken field, rows are slot faces, the hovered row rises to the panel
        // colour (as AE2's focused tab does) and the picked one takes the light-blue selection face.
        int wellBg = p.field();
        int rowBg = p.slot();
        int rowHoverBg = p.panel();
        int rowSelBg = p.hover().face();
        if (g != null) {
            wellBg = g.typicalOnPanel(g.well);
            rowBg = over(g.row, wellBg);
            rowHoverBg = over(g.rowHover, wellBg);
            rowSelBg = over(g.select, wellBg);
        }
        this.wellBg = wellBg;
        this.rowBg = rowBg;
        this.rowHoverBg = rowHoverBg;
        this.rowSelBg = rowSelBg;
        this.wellFill = g != null ? g.well : wellBg;
        this.rowFill = g != null ? g.row : rowBg;
        this.rowHoverFill = g != null ? g.rowHover : rowHoverBg;
        this.rowSelFill = g != null ? g.select : rowSelBg;
        int rText = dark ? 0xFFEDF0F7 : 0xFF1D1F2C, rMuted = dark ? 0xFF9EA6BC : 0xFF42475B;
        int rGold = dark ? 0xFFFFCA4F : 0xFF7C4400, rGreen = dark ? 0xFF6AFF90 : 0xFF0E6028;
        if (g != null) {
            this.rowSelBorder = g.accent;
            // The harder of the two rows: the hovered one for light text, the resting one for dark text.
            int row = dark ? g.rowHover : g.row;
            this.rowText = onGlass(rText, 5.5, g.panel, g.well, row);
            this.rowMuted = onGlass(rMuted, 4.7, g.panel, g.well, row);
            this.rowSelText = 0xFFFFFFFF;
            this.rowAccentGold = onGlass(rGold, 4.7, g.panel, g.well, row);
            this.rowAccentGreen = onGlass(rGreen, 4.7, g.panel, g.well, row);
        } else {
            // AE2's selection blue; on a light panel its ink blue, so a selection frame still stands out (>= 3:1).
            this.rowSelBorder = dark ? p.hover().face() : AE2_SELECT_INK;
            this.rowText = ensureContrast(rText, rowBg, 5.5);
            this.rowMuted = ensureContrast(rMuted, rowBg, 4.7);
            this.rowSelText = ensureContrast(dark ? 0xFFF5F8FF : 0xFF10243C, rowSelBg, 5.5);
            this.rowAccentGold = ensureContrast(rGold, rowSelBg, 4.7);
            this.rowAccentGreen = ensureContrast(rGreen, rowBg, 4.7);
        }
        this.scrollTrack = g != null ? g.scrollTrack : p.field();
        this.scrollThumb = g != null ? g.typicalOnPanel(g.thumb) : p.rest().face();

        // Compact overlay box (for ToggleScreen — stays tight and tooltip-like, never a bulky modal panel)
        this.overlayBg = g != null ? (g.overlay & 0xFF000000) | (g.typical(g.overlay) & 0xFFFFFF)
                : (0xF2 << 24) | (p.panel() & 0xFFFFFF);
        this.overlayFill = g != null ? g.overlay : overlayBg;
        this.overlayOuter = g != null ? g.panelEdge : p.outline();
        this.overlayInner = g != null ? 0 : p.panelHi();
        int oText = dark ? 0xFFF0F3FA : 0xFF1E202E, oMuted = dark ? 0xFFA2AAC0 : 0xFF494E64, oAccent = dark ? 0xFFFFC94D : 0xFF8E4D00;
        this.overlayText = g != null ? onGlass(oText, 6.0, g.overlay) : ensureContrast(oText, overlayBg, 6.0);
        this.overlayMuted = g != null ? onGlass(oMuted, 4.8, g.overlay) : ensureContrast(oMuted, overlayBg, 4.8);
        this.overlayAccent = g != null ? onGlass(oAccent, 4.8, g.overlay) : ensureContrast(oAccent, overlayBg, 4.8);
        this.overlayHover = g != null ? g.rowHover : (0x50 << 24) | (p.hover().face() & 0xFFFFFF);
    }

    /**
     * The fill to draw for one of this theme's opaque surface colours: its translucent glass tint when {@link #glass}, else the
     * colour itself. Any other colour is returned unchanged. Lets code written against {@code panelBg} / {@code rowBg} / ... frost.
     */
    public int fillFor(int surface) {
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
        return surface;
    }

    /** Alpha-composites {@code fill} over an opaque {@code under}; the result is opaque. */
    public static int over(int fill, int under) {
        double a = ((fill >>> 24) & 0xFF) / 255.0;
        int r = (int) Math.round(((fill >> 16) & 0xFF) * a + ((under >> 16) & 0xFF) * (1 - a));
        int gr = (int) Math.round(((fill >> 8) & 0xFF) * a + ((under >> 8) & 0xFF) * (1 - a));
        int b = (int) Math.round((fill & 0xFF) * a + (under & 0xFF) * (1 - a));
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }

    public enum Mode { AUTO, LIGHT, DARK }

    /** Cycles AUTO -> opposite of active pack -> same as active pack -> AUTO, so the first click always flips visually. */
    public Mode nextMode() {
        Mode opposite = packIsDark ? Mode.LIGHT : Mode.DARK;
        Mode same = packIsDark ? Mode.DARK : Mode.LIGHT;
        if (mode == Mode.AUTO)
            return opposite;
        if (mode == opposite)
            return same;
        return Mode.AUTO;
    }

    public static GuiKitTheme load(Mode mode) {
        return load(mode, false);
    }

    /**
     * Loads the theme for {@code mode}; {@code glass} draws every surface as translucent frosted glass (Light Glass or Dark
     * Glass). Glass always uses the procedural geometry; with {@code AUTO} it follows the AE2 pack's polarity (dark without AE2).
     */
    public static GuiKitTheme load(Mode mode, boolean glass) {
        ResourceManager rm = Minecraft.getInstance().getResourceManager();
        boolean hasAe2 = rm.getResource(AE2_PANEL).isPresent() && rm.getResource(AE2_PALETTE).isPresent();

        int ae2Text = 0xFF413F54;
        int ae2Muted = 0xFF878FA5;
        int ae2Error = 0xFFCE2401;
        int ae2FldText = 0xFFF2F2F2;

        boolean packIsDark = true;
        Palette ae2 = PAL_LIGHT;
        if (hasAe2) {
            int panel = sample(rm, AE2_PANEL, new int[]{PAL_LIGHT.panel()}, 128, 128)[0];
            packIsDark = relativeLuminance(panel) < 0.25;
            ae2 = samplePalette(rm, packIsDark ? PAL_DARK : PAL_LIGHT);

            JsonObject palette = readPalette(rm);
            if (palette != null) {
                ae2Text = parseColor(palette, "DEFAULT_TEXT_COLOR", ae2Text);
                ae2Muted = parseColor(palette, "MUTED_TEXT_COLOR", ae2Muted);
                ae2Error = parseColor(palette, "ERROR", ae2Error);
                ae2FldText = parseColor(palette, "TEXTFIELD_TEXT", ae2FldText);
            }
        }

        if (glass)
            return frosted(mode, hasAe2, packIsDark, mode == Mode.DARK || (mode == Mode.AUTO && (!hasAe2 || packIsDark)));

        Skin skin;
        if (mode == Mode.AUTO) {
            skin = hasAe2 ? Skin.AE2_TEXTURES : Skin.PROCEDURAL_DARK;
        } else if (mode == Mode.LIGHT) {
            skin = (hasAe2 && !packIsDark) ? Skin.AE2_TEXTURES : Skin.PROCEDURAL_LIGHT;
        } else {
            skin = (hasAe2 && packIsDark) ? Skin.AE2_TEXTURES : Skin.PROCEDURAL_DARK;
        }

        // Procedural text starts from AE2's (light) and AE2 Darkmode's (dark) palette.json; the contrast solver then lifts
        // whatever falls short of WCAG AA on the surface it sits on.
        return switch (skin) {
            case AE2_TEXTURES -> new GuiKitTheme(Skin.AE2_TEXTURES, mode, true, packIsDark, packIsDark, ae2,
                    ae2Text, ae2Muted, ae2Error, ae2FldText, packIsDark ? ae2.hover().face() : AE2_SELECT_INK, null);
            case PROCEDURAL_LIGHT -> new GuiKitTheme(Skin.PROCEDURAL_LIGHT, mode, hasAe2, packIsDark, false, PAL_LIGHT,
                    0xFF413F54, 0xFF878FA5, 0xFFCE2401, 0xFF1A1C28, AE2_SELECT_INK, null);
            case PROCEDURAL_DARK -> new GuiKitTheme(Skin.PROCEDURAL_DARK, mode, hasAe2, packIsDark, true, PAL_DARK,
                    0xFFF2F2F2, 0xFFCBCCD4, 0xFFFF9090, 0xFFF2F2F2, AE2_SELECT.face(), null);
        };
    }

    /** The Frosted Glass theme without looking at the resource packs (glass samples no textures). Since 1.2.0. */
    public static GuiKitTheme frosted(boolean dark) {
        return frosted(dark ? Mode.DARK : Mode.LIGHT, false, true, dark);
    }

    private static GuiKitTheme frosted(Mode mode, boolean hasAe2, boolean packIsDark, boolean dark) {
        return dark
                ? new GuiKitTheme(Skin.PROCEDURAL_DARK, mode, hasAe2, packIsDark, true, PAL_DARK,
                        0xFFF2F4FA, 0xFFC4CAD8, 0xFFFF9C9C, 0xFFF2F4FA, GLASS_DARK.accent, GLASS_DARK)
                : new GuiKitTheme(Skin.PROCEDURAL_LIGHT, mode, hasAe2, packIsDark, false, PAL_LIGHT,
                        0xFF20222E, 0xFF3E4256, 0xFF9A1A00, 0xFF1A1C28, GLASS_LIGHT.accent, GLASS_LIGHT);
    }

    /** Reads every surface colour from the active AE2 pack's own textures, falling back to {@code fb} per pixel. */
    private static Palette samplePalette(ResourceManager rm, Palette fb) {
        int[] panel = sample(rm, AE2_PANEL, new int[]{fb.outline(), fb.panelHi(), fb.panel(), fb.panelShade()},
                0, 0, 1, 1, 128, 128, 1, 253);
        Key rest = sampleKey(rm, AE2_BTN_TEX, fb.rest(), 0, 17);
        Key hover = sampleKey(rm, AE2_BTN_HOVER_TEX, fb.hover(), 1, 18);
        Key disabled = sampleKey(rm, AE2_BTN_DISABLED_TEX, fb.disabled(), 2, 18);
        int[] field = sample(rm, AE2_TEXT_FIELD, new int[]{fb.fieldFrame(), fb.fieldShade(), fb.field(), fb.fieldDisShade(), fb.fieldDis()},
                0, 0, 1, 1, 64, 6, 1, 13, 64, 18);
        int[] slot = sample(rm, AE2_STATES, new int[]{fb.slot(), fb.slotShade()}, 200, 200, 200, 193);
        return new Palette(panel[0], panel[1], panel[2], panel[3], rest, hover, disabled,
                field[0], field[1], field[2], field[3], field[4], slot[0], slot[1]);
    }

    /** One button sprite's colours: its outline on row {@code top}, rim just inside, face at the centre, side band on {@code sideRow}. */
    private static Key sampleKey(ResourceManager rm, ResourceLocation tex, Key fb, int top, int sideRow) {
        int[] c = sample(rm, tex, new int[]{fb.outline(), fb.rim(), fb.face(), fb.side()},
                0, top + 1, 1, top + 1, 100, 10, 1, sideRow);
        return new Key(c[0], c[1], c[2], c[3]);
    }

    // ---- Drawing helpers -------------------------------------------------------------------------------------------

    public void drawPanel(GuiGraphics gg, int x, int y, int w, int h) {
        if (glassPalette != null) {
            pane(gg, x, y, w, h, glassPalette.panel, glassPalette.panelEdge);
            return;
        }
        if (skin == Skin.AE2_TEXTURES)
            nineSlice(gg, AE2_PANEL, x, y, w, h, 256, 4);
        else
            // AE2's background.png: outline, lit rim on all four sides, flat panel, 2 px shade band along the bottom.
            keycap(gg, x, y, w, h, 2, pal.outline(), pal.panelHi(), pal.panel(), pal.panelShade());
    }

    /**
     * A menu or popover that opens over other widgets: {@link #drawPanel}, but nearly solid when {@link #glass}, so the labels under
     * it do not read through. Since 1.2.0.
     */
    public void drawPopover(GuiGraphics gg, int x, int y, int w, int h) {
        if (glassPalette != null)
            pane(gg, x, y, w, h, popoverFill, glassPalette.panelEdge);
        else
            drawPanel(gg, x, y, w, h);
    }

    /** Tight tooltip-proportioned floating overlay frame (outer 1px dark line + inner 1px bevel + translucent fill). */
    public void drawOverlayBox(GuiGraphics gg, int x, int y, int w, int h) {
        if (glassPalette != null) {
            pane(gg, x, y, w, h, glassPalette.overlay, glassPalette.panelEdge);
            return;
        }
        gg.fill(x, y, x + w, y + h, overlayBg);
        gg.renderOutline(x, y, w, h, overlayOuter);
        gg.renderOutline(x + 1, y + 1, w - 2, h - 2, overlayInner);
    }

    public void drawButtonBg(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hovered) {
        drawButtonBg(gg, x, y, w, h, active, hovered, false);
    }

    /**
     * A button face in AE2's language. Resting: the grey key. Hovered: the light-blue key pressed 1 px. Selected (a picked tab,
     * tool or toggle): the light-blue key standing at full height, as AE2's focused toolbar button. Disabled: the flat low key.
     * There is no outline, underline or other accent: the face colour alone says what the button is doing. Frosted Glass draws
     * flat faces instead ({@link #drawKey}), where a selected one also has the accent edge.
     */
    public void drawButtonBg(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hovered, boolean selected) {
        if (glassPalette == null && skin == Skin.AE2_TEXTURES) {
            if (!active)
                gg.blitSprite(AE2_BUTTON_SPRITES.disabled(), x, y - 2, w, h + 2);
            else if (hovered)
                gg.blitSprite(AE2_BUTTON_SPRITES.enabledFocused(), x, y, w, h);
            else if (selected)
                // The highlighted sprite lifted 1 px: same blue face, top edge level with its resting neighbours.
                gg.blitSprite(AE2_BUTTON_SPRITES.enabledFocused(), x, y - 1, w, h + 1);
            else
                gg.blitSprite(AE2_BUTTON_SPRITES.enabled(), x, y, w, h);
            return;
        }
        drawKey(gg, x, y, w, h, !active ? KeyState.DISABLED : hovered ? KeyState.HOVER : selected ? KeyState.SELECTED : KeyState.REST);
    }

    /** What a raised AE2 key is doing; {@link #drawKey} draws it. */
    public enum KeyState { REST, HOVER, SELECTED, DISABLED }

    /**
     * Draws a raised key procedurally in this theme's colours (a flat pane when {@link #glass}): the geometry of AE2's
     * {@code button*.png} sprites. Resting keys have a 3 px side band, hovered ones are pressed 1 px with a 2 px band, selected
     * ones stand at full height with a 2 px band, disabled ones are flat with a 1 px band.
     */
    public void drawKey(GuiGraphics gg, int x, int y, int w, int h, KeyState state) {
        if (glassPalette != null) {
            pane(gg, x, y, w, h, glassFace(state), switch (state) {
                case REST -> glassPalette.btnEdge;
                case HOVER -> glassPalette.hoverEdge;
                case SELECTED -> glassPalette.accent;
                case DISABLED -> glassPalette.wellEdge;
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
            case REST -> glassPalette.btn;
            case HOVER -> glassPalette.btnHover;
            case SELECTED -> glassPalette.select;
            case DISABLED -> glassPalette.btnDisabled;
        };
    }

    /**
     * The faces of a connected strip of keys on glass ({@link #glass} only): one thin frame round all of them, one thin line between
     * two neighbours (never doubled, so it stays even), the picked one in the selection blue with the accent edge. {@code bounds}
     * holds the left x of every segment, then the right end; {@code selected} and {@code hovered} may be -1. Since 1.2.0.
     */
    public void drawGlassStrip(GuiGraphics gg, int y, int h, int[] bounds, int selected, int hovered, boolean active) {
        int n = bounds.length - 1;
        int right = bounds[n];
        boolean picked = active && selected >= 0 && selected < n;
        // The accent frame takes the place of the strip's own lines, so a translucent line never shows under it.
        int sx0 = picked ? bounds[selected] - 1 : right + 1;
        int sx1 = picked ? (selected == n - 1 ? right + 1 : bounds[selected + 1]) : right + 1;
        for (int i = 0; i < n; i++) {
            KeyState state = !active ? KeyState.DISABLED : i == selected ? KeyState.SELECTED : i == hovered ? KeyState.HOVER : KeyState.REST;
            int x1 = i == n - 1 ? right : bounds[i + 1] - 1;
            gg.fill(bounds[i], y + 1, x1, y + h - 1, glassFace(state));
            if (i < n - 1 && x1 != sx0 && x1 != sx1 - 1)
                gg.fill(x1, y + 1, x1 + 1, y + h - 1, glassPalette.btnEdge);
        }
        int x0 = bounds[0] - 1, edge = glassPalette.btnEdge;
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
            frame(gg, sx0, y, sx1 - sx0, h, glassPalette.accent);
    }

    /** The handle of a slider. Solid on glass, so its track does not show through; a button face otherwise. Since 1.2.0. */
    public void drawHandle(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hot, boolean selected) {
        if (glassPalette != null)
            pane(gg, x, y, w, h, active ? glassPalette.knob : scrollThumb,
                    active && (hot || selected) ? glassPalette.accent : glassPalette.btnEdge);
        else
            drawButtonBg(gg, x, y, w, h, active, hot, selected);
    }

    /** A flat glass surface: a fill inside a 1 px edge, as strips that never overlap, so both translucent colours stay even. */
    private static void pane(GuiGraphics gg, int x, int y, int w, int h, int fill, int edge) {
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
    private static void keycap(GuiGraphics gg, int x, int y, int w, int h, int sideH, int outline, int rim, int face, int side) {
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

    /**
     * AE2's 22x12 switch ({@code checkbox.png}) in this theme's colours: a raised 12 px knob and a sunken track. Off, the knob is
     * left and the track shows a ring; on, the knob is right and the track is the light-blue selection face with a bar. {@code hot}
     * (hover or keyboard focus) lights the knob's rim.
     */
    public void drawSwitch(GuiGraphics gg, int x, int y, boolean on, boolean hot) {
        Glass g = glassPalette;
        if (g != null) {
            // Flat: a track of the same size with a solid square knob inside it.
            pane(gg, x, y, 22, 12, on ? g.select : g.field, on ? g.accent : hot ? g.hoverEdge : g.fieldEdge);
            int kx = on ? x + 12 : x + 2;
            gg.fill(kx, y + 2, kx + 8, y + 10, on ? 0xFFFFFFFF : g.knob);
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

    /**
     * AE2's 14x14 tick box ({@code checkbox.png}) in this theme's colours: unticked, a raised grey key; ticked, the light-blue key
     * pressed 1 px with AE2's square mark. {@code hot} (hover or keyboard focus) lights the rim.
     */
    public void drawTickBox(GuiGraphics gg, int x, int y, boolean checked, boolean hot) {
        Glass g = glassPalette;
        if (g != null) {
            pane(gg, x + 1, y + 1, 12, 12, checked ? g.select : g.field, checked ? g.accent : hot ? g.hoverEdge : g.fieldEdge);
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
        gg.fill(x + 5, y + 5, x + 9, y + 6, btnHoverText);
        gg.fill(x + 5, y + 6, x + 9, y + 9, k.rim());
    }

    /** Vertical text offset from the centred baseline: resting -1, hovered 0, disabled +1, following AE2's lowered button surface. */
    public int buttonTextYOffset(boolean active, boolean hovered) {
        if (glass)
            return 0; // flat faces: the whole face is the surface
        // Measured on AE2's own 20 px button sprites: the lit top surface is rows 1-15 resting, 2-16 hovered, 3-17 disabled, so text
        // (centred at (h-7)/2) sits 1 px low resting and 1 px high disabled. It follows the lit surface, not the whole sprite.
        return active && hovered ? 0 : -1;
    }

    /** Top y of a 7 px text line in a button of height {@code h} at {@code y}, centred on the lit surface of AE2's button for that state. */
    public int buttonTextY(int y, int h, boolean active, boolean hovered) {
        return y + (h - 7) / 2 + buttonTextYOffset(active, hovered);
    }

    /** Top y of a 7 px text line centred in a flat (unbevelled) box. */
    public int centredTextY(int y, int h) {
        return y + (h - 7) / 2;
    }

    /**
     * A text field in AE2's {@code text_field.png} geometry: a lit 1 px frame, a 2 px shade along the top, the flat field. Focus
     * does not change the frame (AE2's focused strip is identical to the resting one): the caret shows where typing goes.
     */
    public void drawFieldBg(GuiGraphics gg, int x, int y, int w, int h, boolean editable, boolean focused) {
        if (glassPalette != null) {
            pane(gg, x, y, w, h, editable ? glassPalette.field : glassPalette.fieldDisabled, glassPalette.fieldEdge);
            return;
        }
        if (skin == Skin.AE2_TEXTURES) {
            nineSliceStrip(gg, AE2_TEXT_FIELD, x, y, w, h, 0, editable ? 0 : 12, 128, 12, 128, 128);
            return;
        }
        frame(gg, x, y, w, h, pal.fieldFrame());
        gg.fill(x + 1, y + 1, x + w - 1, y + h - 1, editable ? pal.field() : pal.fieldDis());
        gg.fill(x + 1, y + 1, x + w - 1, y + Math.min(3, h - 1), editable ? pal.fieldShade() : pal.fieldDisShade());
    }

    public void drawDivider(GuiGraphics gg, int x, int y, int w) {
        gg.fill(x, y, x + w, y + 1, dividerDark);
        gg.fill(x, y + 1, x + w, y + 2, dividerLight);
    }

    public void drawVerticalDivider(GuiGraphics gg, int x, int y, int h) {
        gg.fill(x, y, x + 1, y + h, dividerDark);
        gg.fill(x + 1, y, x + 2, y + h, dividerLight);
    }

    /**
     * Draws a sunken area (an AE2 slot grid, scroll track or monitor cutout) for previews, lists and inset readouts: the lit 1 px
     * {@link #insetRim} all round, one pixel outside the given rectangle, the fill, and a 1 px shade along its top edge (none on
     * glass, which is flat). A fill that is not one of the theme's surfaces, such as a preview's backing, is drawn as given: opaque.
     */
    public void drawInsetFrame(GuiGraphics gg, int x, int y, int w, int h, int innerBg) {
        frame(gg, x - 1, y - 1, w + 2, h + 2, insetRim);
        if (glass) {
            gg.fill(x, y, x + w, y + h, fillFor(innerBg));
            return;
        }
        int shade = over(dark ? 0x38000000 : 0x24000000, 0xFF000000 | innerBg);
        if (innerBg == pal.slot()) {
            shade = pal.slotShade();
        } else if (innerBg == pal.field()) {
            shade = pal.fieldShade();
        }
        gg.fill(x, y, x + w, y + h, innerBg);
        if (h >= 3)
            gg.fill(x, y, x + w, y + 1, shade);
    }

    // ---- Rails (KitRail / KitRailButton), since 1.2.1 -----------------------------------------------------------------

    /**
     * The resting tone of rail plate number {@code zebra}: even ones are the slot tone, odd ones a step toward the panel, so a stack
     * of plates alternates (a zebra) and reads as a list of separate things. Translucent on glass.
     */
    public int railTone(int zebra) {
        if (glass)
            return (zebra & 1) == 0 ? rowFill : rowHoverFill;
        return (zebra & 1) == 0 ? rowBg : over((0xA0 << 24) | (panelBg & 0xFFFFFF), rowBg);
    }

    /** The recessed trough a rail sits in, as a sunken well with its rim on the given outer rectangle. */
    public void drawRailGutter(GuiGraphics gg, int x, int y, int w, int h) {
        drawInsetFrame(gg, x + 1, y + 1, w - 2, h - 2, wellBg);
    }

    /**
     * One rail plate. Resting: a small raised tile in {@link #railTone}, so it reads as a button while idle. Hovered: the same tile
     * lifted a step with the selection-coloured edge. Selected: AE2's standing light-blue key ({@link #drawKey}) plus a bar on
     * the edge that faces the content, {@code side}. Disabled: the kit's flat low key.
     */
    public void drawRailPlate(GuiGraphics gg, int x, int y, int w, int h, int zebra, KeyState state, KitRail.Edge side) {
        if (state == KeyState.SELECTED || state == KeyState.DISABLED) {
            drawKey(gg, x, y, w, h, state);
            if (state == KeyState.SELECTED) {
                int bar = btnHoverText;
                switch (side) {
                    case RIGHT -> gg.fill(x + w - 3, y + 2, x + w - 1, y + h - 2, bar);
                    case LEFT -> gg.fill(x + 1, y + 2, x + 3, y + h - 2, bar);
                    case BOTTOM -> gg.fill(x + 2, y + h - 3, x + w - 2, y + h - 1, bar);
                    case TOP -> gg.fill(x + 2, y + 1, x + w - 2, y + 3, bar);
                }
            }
            return;
        }
        boolean hov = state == KeyState.HOVER;
        if (glass) {
            pane(gg, x, y, w, h, hov ? glassFace(KeyState.HOVER) : railTone(zebra), hov ? glassPalette.hoverEdge : glassPalette.btnEdge);
            return;
        }
        int tone = hov ? over(0x2EFFFFFF, railTone(zebra)) : railTone(zebra);
        frame(gg, x, y, w, h, hov ? rowSelBorder : edge);
        gg.fill(x + 1, y + 1, x + w - 1, y + h - 1, tone);
        if (w >= 4 && h >= 4) {
            // A 1 px bevel: lit along the top and left, shaded along the bottom and right.
            gg.fill(x + 1, y + 1, x + w - 1, y + 2, over(0x3CFFFFFF, tone));
            gg.fill(x + 1, y + 2, x + 2, y + h - 2, over(0x3CFFFFFF, tone));
            gg.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, over(0x40000000, tone));
            gg.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, over(0x40000000, tone));
        }
    }

    /** A label colour with at least 5:1 contrast on the plate {@link #drawRailPlate} draws for this zebra index and state. */
    public int railText(int zebra, KeyState state) {
        if (state == KeyState.DISABLED)
            return btnDisabledText;
        if (state == KeyState.SELECTED)
            return btnHoverText;
        if (glass)
            return rowText;
        int tone = railTone(zebra);
        return ensureContrast(rowText, state == KeyState.HOVER ? over(0x2EFFFFFF, tone) : tone, 5.0);
    }

    /** One list row: resting, hovered or the picked one (AE2's light-blue selection face). Frosted when {@link #glass}. */
    public void drawRow(GuiGraphics gg, int x, int y, int w, int h, boolean hovered, boolean selected) {
        gg.fill(x, y, x + w, y + h, selected ? rowSelFill : hovered ? rowHoverFill : rowFill);
        if (selected)
            gg.renderOutline(x, y, w, h, rowSelBorder);
    }

    /** A 1 px frame drawn as four strips that never overlap (a translucent colour stays even). */
    private static void frame(GuiGraphics gg, int x, int y, int w, int h, int color) {
        gg.fill(x, y, x + w, y + 1, color);
        gg.fill(x, y + h - 1, x + w, y + h, color);
        gg.fill(x, y + 1, x + 1, y + h - 1, color);
        gg.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** Draws a backlit recessed pill badge (12 px tall leaves room for lowercase descenders). */
    public void drawPill(GuiGraphics gg, Font font, int x, int y, int w, int h, Component label, PillColors colors) {
        gg.fill(x, y, x + w, y + h, colors.border());
        gg.fill(x + 1, y + 1, x + w - 1, y + h - 1, colors.bg());
        int lw = font.width(label);
        int ty = y + (h - 7) / 2;
        drawClippedText(gg, font, label, x + Math.max(2, (w - lw) / 2), x + w - 2, ty, colors.text(), false);
    }

    /** Draws a compact vertical scrollbar: AE2's sunken track and its raised scroller key. */
    public void drawScrollbar(GuiGraphics gg, int x, int y, int w, int h, int scroll, int maxScroll, int visible, int total) {
        if (maxScroll <= 0 || total <= 0)
            return;
        int knobH = Math.max(12, h * visible / total);
        int knobY = y + (h - knobH) * scroll / maxScroll;
        drawInsetFrame(gg, x + 1, y + 1, w - 2, h - 2, scrollTrack);
        drawScroller(gg, x, knobY, w, knobH, true);
    }

    /**
     * AE2's scroller key ({@code small_scroller} / {@code big_scroller}): the resting key with a 2 px side band; when there is
     * nothing to scroll, the flat disabled key one pixel shorter. AE2 gives it no hover state.
     */
    public void drawScroller(GuiGraphics gg, int x, int y, int w, int h, boolean live) {
        if (glassPalette != null) {
            gg.fill(x + 1, y, x + w - 1, y + h, live ? glassPalette.thumb : glassPalette.btnDisabled);
            return;
        }
        Key k = live ? pal.rest() : pal.disabled();
        if (live)
            keycap(gg, x, y, w, h, 2, k.outline(), k.rim(), k.face(), k.side());
        else
            keycap(gg, x, y, w, h - 1, 1, k.outline(), k.rim(), k.face(), k.side());
    }

    /** Draws text clipped to {@code [minX, maxX]}, smoothly panning horizontally if it overflows. */
    public static void drawClippedText(GuiGraphics gg, Font font, Component text, int minX, int maxX, int y, int color, boolean shadow) {
        int avail = maxX - minX;
        if (avail <= 0)
            return;
        int w = font.width(text);
        if (w <= avail) {
            gg.drawString(font, text, minX, y, color, shadow);
            return;
        }
        gg.enableScissor(minX, y - 1, maxX, y + 10);
        int overflow = w - avail;
        double t = (Math.sin(Util.getMillis() / 1000.0 * 1.4) + 1.0) * 0.5;
        gg.drawString(font, text, minX - (int) Math.round(overflow * t), y, color, shadow);
        gg.disableScissor();
    }

    /** Nine-slices a full square texture with a {@code b}-pixel border (AE2's {@code background.png}). */
    private static void nineSlice(GuiGraphics gg, ResourceLocation tex, int x, int y, int w, int h, int size, int b) {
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
    private static void nineSliceStrip(GuiGraphics gg, ResourceLocation tex, int x, int y, int w, int h,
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

    // ---- Resource sampling & WCAG contrast math --------------------------------------------------------------------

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

    public static double relativeLuminance(int argb) {
        double r = linearize(((argb >> 16) & 0xFF) / 255.0);
        double g = linearize(((argb >> 8) & 0xFF) / 255.0);
        double b = linearize((argb & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearize(double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    public static double contrastRatio(int fg, int bg) {
        double l1 = relativeLuminance(fg);
        double l2 = relativeLuminance(bg);
        double hi = Math.max(l1, l2);
        double lo = Math.min(l1, l2);
        return (hi + 0.05) / (lo + 0.05);
    }

    /** Nudges {@code fg} toward white or black (whichever has higher contrast against {@code bg}) until >= {@code minRatio}. */
    public static int ensureContrast(int fg, int bg, double minRatio) {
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

    private static int blend(int a, int b, double t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) Math.round(ar + (br - ar) * t);
        int g = (int) Math.round(ag + (bg - ag) * t);
        int bl = (int) Math.round(ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Diagnostic summary of every foreground/background contrast pair for dev check reports. */
    public String contrastSummary() {
        return String.format(Locale.ROOT,
                "skin=%s mode=%s dark=%s glass=%s | text=%.2f muted=%.2f error=%.2f | btn=%.2f hover=%.2f dis=%.2f | field=%.2f fieldDis=%.2f | pillOn=%.2f pillOff=%.2f",
                skin, mode, dark, glass,
                contrastRatio(text, panelBg), contrastRatio(muted, panelBg), contrastRatio(error, panelBg),
                contrastRatio(btnText, btnBg), contrastRatio(btnHoverText, btnHoverBg), contrastRatio(btnDisabledText, btnDisabledBg),
                contrastRatio(fieldText, fieldBg), contrastRatio(fieldDisabledText, fieldDisabledBg),
                contrastRatio(pillOnText, pillOnBg), contrastRatio(pillOffText, pillOffBg));
    }
}
