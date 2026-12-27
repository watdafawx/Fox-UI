package io.github.watdafawx.foxui;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import io.github.watdafawx.foxui.ThemePalettes.Inks;
import io.github.watdafawx.foxui.ThemePalettes.Palette;

import static io.github.watdafawx.foxui.ThemePalettes.AE2_SELECT;
import static io.github.watdafawx.foxui.ThemePalettes.AE2_SELECT_INK;
import static io.github.watdafawx.foxui.ThemePalettes.PAL_DARK;
import static io.github.watdafawx.foxui.ThemePalettes.PAL_LIGHT;

/**
 * Shared AE2-style visual theme: the resolved colours of one skin and the methods that draw with them.
 *
 * <p>This is the public face. The work is done by {@link ThemePalettes} (raw colours), {@link Ae2Pack} (what the resource packs
 * hold), {@link ContrastMath} (WCAG AA solver), {@link ThemeColors} (every field below) and {@link ThemePainter} (every
 * {@code draw*} method).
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
 * <p><b>Frosted glass</b> ({@link #load(Mode, boolean)} with {@code glass = true}): the same AE2 geometry, keys, sunken
 * fields, selection face and all, with tinted see-through surfaces ("AE2 quartz"), light or dark. A panel is 76 % opaque, resting
 * keys on it 62 % inside a solid outline, selected ones 82 %, fields, wells and slots 45-60 %. No two translucent strips overlap, so
 * every tone stays even. Meant to sit on a blurred world ({@link KitBackdrop}), and readable without. With AE2 installed and its
 * pack's polarity matching, the colours are the ones sampled from that pack's textures; the sprites themselves are not drawn, because
 * one alpha for a whole sprite could not keep the outlines solid, the bodies see-through and shared edges even. Text colours are
 * solved against both a white and a black world behind the glass; the coloured inks on a panel ({@link #error}, {@link #accentGold},
 * {@link #accentGreen}, {@link #accentBlue}) against that world under {@link #backdropFill}, the dim every glass screen draws. The
 * opaque surface fields ({@link #panelBg}, {@link #wellBg}, {@link #rowBg}, ...) then hold what the glass looks like over a typical
 * dimmed world; draw surfaces with the matching {@code *Fill} fields (or {@link #fillFor}) so they stay translucent. Surfaces that
 * open on top of other widgets (menus, popovers) use {@link #drawPopover}, which is nearly solid so what is under them does not read
 * through.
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
    /** @deprecated always false: no kit text has a shadow. Pass {@code false} instead. */
    @Deprecated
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

    /** True when surfaces are drawn see-through: Frosted Glass ({@link #load(Mode, boolean)}). */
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
    // ---- since 1.7.0 ----

    /** Label, colour and fill of a selected button (light blue). {@code btnHover*} is the hovered resting button only. */
    public final int btnSelectedText;
    public final int btnSelectedBg;
    public final int btnSelectedFill;
    /** Label, colour and fill of a screen's main action ({@link KitButton#setPrimary}). */
    public final int btnPrimaryText;
    public final int btnPrimaryBg;
    public final int btnPrimaryFill;
    private final ThemeColors colors;
    private final ThemePainter painter;

    private GuiKitTheme(Skin skin, Mode mode, boolean hasAe2, boolean packIsDark, boolean dark, Palette p, Inks inks, boolean glass) {
        ThemeColors c = new ThemeColors(p, glass, dark, inks);
        this.skin = skin;
        this.mode = mode;
        this.hasAe2 = hasAe2;
        this.packIsDark = packIsDark;
        this.dark = dark;
        this.glass = glass;
        this.colors = c;
        this.painter = new ThemePainter(skin, c);
        this.btnShadow = false;

        this.panelBg = c.panelBg;
        this.text = c.text;
        this.muted = c.muted;
        this.error = c.error;
        this.dividerDark = c.dividerDark;
        this.dividerLight = c.dividerLight;
        this.btnBg = c.btnBg;
        this.btnHoverBg = c.btnHoverBg;
        this.btnDisabledBg = c.btnDisabledBg;
        this.btnText = c.btnText;
        this.btnHoverText = c.btnHoverText;
        this.btnDisabledText = c.btnDisabledText;
        this.fieldBg = c.fieldBg;
        this.fieldDisabledBg = c.fieldDisabledBg;
        this.fieldText = c.fieldText;
        this.fieldDisabledText = c.fieldDisabledText;
        this.fieldHint = c.fieldHint;
        this.focusRing = c.focusRing;
        this.pillOnBg = c.pillOnBg;
        this.pillOnText = c.pillOnText;
        this.pillOnBorder = c.pillOnBorder;
        this.pillOffBg = c.pillOffBg;
        this.pillOffText = c.pillOffText;
        this.pillOffBorder = c.pillOffBorder;
        this.pillDisBg = c.pillDisBg;
        this.pillDisOnText = c.pillDisOnText;
        this.pillDisOffText = c.pillDisOffText;
        this.pillDisBorder = c.pillDisBorder;
        this.accentGold = c.accentGold;
        this.accentGreen = c.accentGreen;
        this.accentBlue = c.accentBlue;
        this.wellBg = c.wellBg;
        this.rowBg = c.rowBg;
        this.rowHoverBg = c.rowHoverBg;
        this.rowSelBg = c.rowSelBg;
        this.rowSelBorder = c.rowSelBorder;
        this.rowText = c.rowText;
        this.rowMuted = c.rowMuted;
        this.rowAccentGold = c.rowAccentGold;
        this.rowAccentGreen = c.rowAccentGreen;
        this.scrollTrack = c.scrollTrack;
        this.scrollThumb = c.scrollThumb;
        this.overlayBg = c.overlayBg;
        this.overlayOuter = c.overlayOuter;
        this.overlayInner = c.overlayInner;
        this.overlayText = c.overlayText;
        this.overlayMuted = c.overlayMuted;
        this.overlayAccent = c.overlayAccent;
        this.overlayHover = c.overlayHover;
        this.panelFill = c.panelFill;
        this.wellFill = c.wellFill;
        this.rowFill = c.rowFill;
        this.rowHoverFill = c.rowHoverFill;
        this.rowSelFill = c.rowSelFill;
        this.btnFill = c.btnFill;
        this.btnHoverFill = c.btnHoverFill;
        this.btnDisabledFill = c.btnDisabledFill;
        this.fieldFill = c.fieldFill;
        this.fieldDisabledFill = c.fieldDisabledFill;
        this.overlayFill = c.overlayFill;
        this.edge = c.edge;
        this.rimLight = c.rimLight;
        this.rimDark = c.rimDark;
        this.rowSelText = c.rowSelText;
        this.insetRim = c.insetRim;
        this.slotBg = c.slotBg;
        this.slotShade = c.slotShade;
        this.popoverFill = c.popoverFill;
        this.backdropFill = c.backdropFill;
        this.btnSelectedText = c.btnSelectedText;
        this.btnSelectedBg = c.btnSelectedBg;
        this.btnSelectedFill = c.btnSelectedFill;
        this.btnPrimaryText = c.btnPrimaryText;
        this.btnPrimaryBg = c.btnPrimaryBg;
        this.btnPrimaryFill = c.btnPrimaryFill;
    }

    /**
     * The fill to draw for one of this theme's opaque surface colours: its translucent glass tint when {@link #glass}, else the
     * colour itself. Any other colour is returned unchanged. Lets code written against {@code panelBg} / {@code rowBg} / ... frost.
     */
    public int fillFor(int surface) {
        return colors.fillFor(surface);
    }

    /** Alpha-composites {@code fill} over an opaque {@code under}; the result is opaque. */
    public static int over(int fill, int under) {
        return ContrastMath.over(fill, under);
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
     * Loads the theme for {@code mode}; {@code glass} draws every surface see-through (Light Glass or Dark Glass). With
     * {@code AUTO} it follows the AE2 pack's polarity (dark without AE2), and whenever the polarities match it uses the colours
     * sampled from that pack's textures. {@link #skin} is then still a procedural one: glass never draws AE2's opaque sprites.
     */
    public static GuiKitTheme load(Mode mode, boolean glass) {
        Ae2Pack ae2 = Ae2Pack.read(Minecraft.getInstance().getResourceManager());
        boolean hasAe2 = ae2.present(), packIsDark = ae2.dark();

        if (glass) {
            boolean dark = mode == Mode.DARK || (mode == Mode.AUTO && (!hasAe2 || packIsDark));
            return hasAe2 && dark == packIsDark
                    ? new GuiKitTheme(dark ? Skin.PROCEDURAL_DARK : Skin.PROCEDURAL_LIGHT, mode, true, packIsDark, dark,
                            ae2.palette(), ae2.inks(), true)
                    : procedural(mode, hasAe2, packIsDark, dark, true);
        }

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
            case AE2_TEXTURES -> new GuiKitTheme(Skin.AE2_TEXTURES, mode, true, packIsDark, packIsDark,
                    ae2.palette(), ae2.inks(), false);
            case PROCEDURAL_LIGHT -> procedural(mode, hasAe2, packIsDark, false, false);
            case PROCEDURAL_DARK -> procedural(mode, hasAe2, packIsDark, true, false);
        };
    }

    /** The Frosted Glass theme without looking at the resource packs (so in AE2's own colours). Since 1.2.0. */
    public static GuiKitTheme frosted(boolean dark) {
        return procedural(dark ? Mode.DARK : Mode.LIGHT, false, true, dark, true);
    }

    /** AE2's own palette (light) or AE2 Darkmode's (dark), without its textures. */
    private static GuiKitTheme procedural(Mode mode, boolean hasAe2, boolean packIsDark, boolean dark, boolean glass) {
        return dark
                ? new GuiKitTheme(Skin.PROCEDURAL_DARK, mode, hasAe2, packIsDark, true, PAL_DARK,
                        new Inks(0xFFF2F2F2, 0xFFCBCCD4, 0xFFFF9090, 0xFFF2F2F2, AE2_SELECT.face()), glass)
                : new GuiKitTheme(Skin.PROCEDURAL_LIGHT, mode, hasAe2, packIsDark, false, PAL_LIGHT,
                        new Inks(0xFF413F54, 0xFF878FA5, 0xFFCE2401, 0xFF1A1C28, AE2_SELECT_INK), glass);
    }

    // ---- Drawing helpers -------------------------------------------------------------------------------------------

    public void drawPanel(GuiGraphics gg, int x, int y, int w, int h) {
        painter.drawPanel(gg, x, y, w, h);
    }

    /**
     * A menu or popover that opens over other widgets: {@link #drawPanel}, but nearly solid when {@link #glass}, so the labels under
     * it do not read through. Since 1.2.0.
     */
    public void drawPopover(GuiGraphics gg, int x, int y, int w, int h) {
        painter.drawPopover(gg, x, y, w, h);
    }

    /** Tight tooltip-proportioned floating overlay frame (outer 1px dark line + inner 1px rim + translucent fill). */
    public void drawOverlayBox(GuiGraphics gg, int x, int y, int w, int h) {
        painter.drawOverlayBox(gg, x, y, w, h);
    }

    public void drawButtonBg(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hovered) {
        drawButtonBg(gg, x, y, w, h, active, hovered, false);
    }

    /**
     * A button face in AE2's language. Resting: the grey key. Hovered: the same grey, lighter, pressed 1 px. Selected (a picked tab,
     * tool or toggle): the light-blue key standing at full height. Disabled: a flat key close to the panel colour. The whole key
     * changes, outline and side band included, on glass too. (AE2 itself hovers in the light blue, which reads as selected.)
     */
    public void drawButtonBg(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hovered, boolean selected) {
        painter.drawButtonBg(gg, x, y, w, h, active, hovered, selected);
    }

    /** The face of a screen's main action: a darker blue than a selected button, for {@link #btnPrimaryText}. Since 1.7.0. */
    public void drawPrimaryButton(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hovered) {
        painter.drawPrimaryButton(gg, x, y, w, h, active, hovered);
    }

    /** What a raised AE2 key is doing; {@link #drawKey} draws it. */
    public enum KeyState { REST, HOVER, SELECTED, DISABLED }

    /**
     * Draws a raised key procedurally in this theme's colours (see-through when {@link #glass}): the geometry of AE2's
     * {@code button*.png} sprites. Resting keys have a 3 px side band, hovered ones are pressed 1 px with a 2 px band, selected
     * ones stand at full height with a 2 px band, disabled ones are flat with a 1 px band.
     */
    public void drawKey(GuiGraphics gg, int x, int y, int w, int h, KeyState state) {
        painter.drawKey(gg, x, y, w, h, state);
    }

    /**
     * The faces of a connected strip of keys, each sharing its 1 px outline with its neighbours: the strip
     * {@link KitSegmentedControl} draws. {@code bounds} holds the left x of every segment, then the right end; {@code selected} and
     * {@code hovered} may be -1. Since 1.2.0; not only for glass since the glass theme has the solid one's geometry.
     */
    public void drawGlassStrip(GuiGraphics gg, int y, int h, int[] bounds, int selected, int hovered, boolean active) {
        painter.drawGlassStrip(gg, y, h, bounds, selected, hovered, active);
    }

    void drawSwitch(GuiGraphics gg, int x, int y, boolean on, boolean hot, boolean active) {
        painter.drawSwitch(gg, x, y, on, hot, active);
    }

    void drawTickBox(GuiGraphics gg, int x, int y, boolean checked, boolean hot, boolean active) {
        painter.drawTickBox(gg, x, y, checked, hot, active);
    }

    void drawSlot(GuiGraphics gg, int x, int y) {
        painter.drawSlot(gg, x, y);
    }

    void drawButtonRail(GuiGraphics gg, int x, int y, int w, int h) {
        painter.drawButtonRail(gg, x, y, w, h);
    }

    void drawStatePill(GuiGraphics gg, int x, int y, int w, int h, boolean on, boolean active) {
        painter.drawStatePill(gg, x, y, w, h, on, active);
    }

    int statePillFill(boolean on, boolean active) {
        return colors.statePillFill(on, active);
    }

    /** {@link #error} on a resting button face. */
    int buttonError() {
        return colors.btnError;
    }

    /** The outline of {@link #drawPopover}, for its caret. */
    int popoverOutline() {
        return colors.popoverOutline;
    }

    /** {@code raw} nudged until it reads on a field with a translucent {@code tint} over it. */
    int inkOnField(int raw, int tint, double ratio) {
        return glass ? colors.ink(raw, ratio, panelFill, fieldFill, tint) : ensureContrast(raw, over(tint, fieldBg), ratio);
    }

    int segmentDisabledSelectedText() {
        return colors.segOffText;
    }

    /** The opaque colour the picked segment of a disabled strip reads as. */
    int segmentDisabledSelectedBg() {
        return colors.segOffBg;
    }

    int segmentDisabledSelectedFill() {
        return colors.segOffFill;
    }

    /** The handle of a slider: a button face, but solid on glass, so its track does not show through. Since 1.2.0. */
    public void drawHandle(GuiGraphics gg, int x, int y, int w, int h, boolean active, boolean hot, boolean selected) {
        painter.drawHandle(gg, x, y, w, h, active, hot, selected);
    }

    /**
     * AE2's 22x12 switch ({@code checkbox.png}) in this theme's colours: a raised 12 px knob and a sunken track. Off, the knob is
     * left and the track shows a ring; on, the knob is right and the track is the light-blue selection face with a bar. {@code hot}
     * (hover or keyboard focus) lights the knob's rim.
     */
    public void drawSwitch(GuiGraphics gg, int x, int y, boolean on, boolean hot) {
        drawSwitch(gg, x, y, on, hot, true);
    }

    /**
     * AE2's 14x14 tick box ({@code checkbox.png}) in this theme's colours: unticked, a raised grey key; ticked, the light-blue key
     * pressed 1 px with AE2's square mark. {@code hot} (hover or keyboard focus) lights the rim.
     */
    public void drawTickBox(GuiGraphics gg, int x, int y, boolean checked, boolean hot) {
        drawTickBox(gg, x, y, checked, hot, true);
    }

    /**
     * Vertical text offset from the centred baseline: 0 while hovered (the face is pressed 1 px), -1 otherwise, disabled included.
     */
    public int buttonTextYOffset(boolean active, boolean hovered) {
        // Measured on AE2's own 20 px button sprites: the lit top surface is rows 1-15 resting and 2-16 hovered, so centred text
        // ((h-7)/2) would sit 1 px low on a resting key. The disabled sprite starts 2 px higher (drawButtonBg), so it takes the same offset.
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
        painter.drawFieldBg(gg, x, y, w, h, editable, focused);
    }

    public void drawDivider(GuiGraphics gg, int x, int y, int w) {
        painter.drawDivider(gg, x, y, w);
    }

    public void drawVerticalDivider(GuiGraphics gg, int x, int y, int h) {
        painter.drawVerticalDivider(gg, x, y, h);
    }

    /**
     * Draws a sunken area (an AE2 slot grid, scroll track or monitor cutout) for previews, lists and inset readouts: the lit 1 px
     * {@link #insetRim} all round, one pixel outside the given rectangle, the fill, and a 1 px shade along its top edge. A fill that is not one of the theme's surfaces, such as a preview's backing, is drawn as given: opaque.
     */
    public void drawInsetFrame(GuiGraphics gg, int x, int y, int w, int h, int innerBg) {
        painter.drawInsetFrame(gg, x, y, w, h, innerBg);
    }

    // ---- Rails (KitRail / KitRailButton), since 1.2.1 -----------------------------------------------------------------

    /** @deprecated {@code zebra} is ignored: a rail plate is an ordinary button face, use {@link #btnFill}. */
    @Deprecated
    public int railTone(int zebra) {
        return btnFill;
    }

    /** The recessed trough a rail sits in, as a sunken well with its rim on the given outer rectangle. */
    public void drawRailGutter(GuiGraphics gg, int x, int y, int w, int h) {
        painter.drawRailGutter(gg, x, y, w, h);
    }

    /**
     * One rail plate: an ordinary kit button ({@link #drawKey}: raised at rest, pressed a pixel when hovered, standing and lit when
     * selected, flat when disabled). A selected plate also gets a bar on the edge that faces the content, {@code side}.
     */
    public void drawRailPlate(GuiGraphics gg, int x, int y, int w, int h, KeyState state, KitRail.Edge side) {
        painter.drawRailPlate(gg, x, y, w, h, state, side);
    }

    /** @deprecated {@code zebra} is ignored: use {@link #drawRailPlate(GuiGraphics, int, int, int, int, KeyState, KitRail.Edge)}. */
    @Deprecated
    public void drawRailPlate(GuiGraphics gg, int x, int y, int w, int h, int zebra, KeyState state, KitRail.Edge side) {
        drawRailPlate(gg, x, y, w, h, state, side);
    }

    /** The label colour for a rail plate in this state: the kit's button text colours. */
    public int railText(KeyState state) {
        return switch (state) {
            case DISABLED -> btnDisabledText;
            case HOVER -> btnHoverText;
            case SELECTED -> btnSelectedText;
            case REST -> btnText;
        };
    }

    /** @deprecated {@code zebra} is ignored: use {@link #railText(KeyState)}. */
    @Deprecated
    public int railText(int zebra, KeyState state) {
        return railText(state);
    }

    /** One list row: resting, hovered or the picked one (AE2's light-blue selection face). See-through when {@link #glass}. */
    public void drawRow(GuiGraphics gg, int x, int y, int w, int h, boolean hovered, boolean selected) {
        painter.drawRow(gg, x, y, w, h, hovered, selected);
    }

    /** Draws a backlit recessed pill badge (12 px tall leaves room for lowercase descenders). */
    public void drawPill(GuiGraphics gg, Font font, int x, int y, int w, int h, Component label, PillColors colors) {
        painter.drawPill(gg, font, x, y, w, h, label, colors);
    }

    /**
     * Draws a slim scroll indicator of any width whose knob length shows how much of the list is visible: AE2's sunken track and its
     * raised scroller key. {@link KitScrollbar} is the draggable bar, with AE2's fixed-size thumb.
     */
    public void drawScrollbar(GuiGraphics gg, int x, int y, int w, int h, int scroll, int maxScroll, int visible, int total) {
        painter.drawScrollbar(gg, x, y, w, h, scroll, maxScroll, visible, total);
    }

    /**
     * AE2's scroller key ({@code small_scroller} / {@code big_scroller}): the resting key with a 2 px side band; when there is
     * nothing to scroll, the flat disabled key one pixel shorter. AE2 gives it no hover state.
     */
    public void drawScroller(GuiGraphics gg, int x, int y, int w, int h, boolean live) {
        painter.drawScroller(gg, x, y, w, h, live);
    }

    /** Draws text clipped to {@code [minX, maxX]}, smoothly panning horizontally if it overflows. */
    public static void drawClippedText(GuiGraphics gg, Font font, Component text, int minX, int maxX, int y, int color, boolean shadow) {
        GuiShapes.drawClippedText(gg, font, text, minX, maxX, y, color, shadow);
    }

    // ---- WCAG contrast math ----------------------------------------------------------------------------------------

    public static double relativeLuminance(int argb) {
        return ContrastMath.relativeLuminance(argb);
    }

    public static double contrastRatio(int fg, int bg) {
        return ContrastMath.contrastRatio(fg, bg);
    }

    /** Nudges {@code fg} toward white or black (whichever has higher contrast against {@code bg}) until >= {@code minRatio}. */
    public static int ensureContrast(int fg, int bg, double minRatio) {
        return ContrastMath.ensureContrast(fg, bg, minRatio);
    }

    /** Diagnostic summary of every foreground/background contrast pair for dev check reports. */
    public String contrastSummary() {
        return String.format(Locale.ROOT,
                "skin=%s mode=%s dark=%s glass=%s | text=%.2f muted=%.2f error=%.2f | btn=%.2f hover=%.2f sel=%.2f primary=%.2f dis=%.2f | field=%.2f fieldDis=%.2f | pillOn=%.2f pillOff=%.2f",
                skin, mode, dark, glass,
                contrastRatio(text, panelBg), contrastRatio(muted, panelBg), contrastRatio(error, panelBg),
                contrastRatio(btnText, btnBg), contrastRatio(btnHoverText, btnHoverBg),
                contrastRatio(btnSelectedText, btnSelectedBg), contrastRatio(btnPrimaryText, btnPrimaryBg), contrastRatio(btnDisabledText, btnDisabledBg),
                contrastRatio(fieldText, fieldBg), contrastRatio(fieldDisabledText, fieldDisabledBg),
                contrastRatio(pillOnText, pillOnBg), contrastRatio(pillOffText, pillOffBg));
    }
}
