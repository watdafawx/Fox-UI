package io.github.watdafawx.foxui;

import java.util.function.IntConsumer;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * AE2-styled button with WCAG-verified text contrast, zero drop shadow, hover (or keyboard focus) shown as a
 * lighter, pressed face, optional crosshair icon, optional selected state (AE2's light-blue face, standing), optional primary
 * state (a darker blue with white text) and optional scroll-wheel handler.
 */
public class KitButton extends Button {
    protected final Supplier<GuiKitTheme> themeSupplier;
    private final boolean crosshairIcon;
    private boolean selected;
    private boolean primary;
    @Nullable
    private IntConsumer onScroll;

    public KitButton(Supplier<GuiKitTheme> themeSupplier, int x, int y, int w, int h, Component msg, OnPress onPress) {
        this(themeSupplier, x, y, w, h, msg, false, onPress);
    }

    public KitButton(Supplier<GuiKitTheme> themeSupplier, int x, int y, int w, int h, Component msg,
                     boolean crosshairIcon, OnPress onPress) {
        super(x, y, w, h, msg, onPress, DEFAULT_NARRATION);
        this.themeSupplier = themeSupplier;
        this.crosshairIcon = crosshairIcon;
    }

    public KitButton setSelected(boolean selected) {
        this.selected = selected;
        return this;
    }

    public boolean isSelected() {
        return selected;
    }

    /** Marks the main action of a screen ("Save", "Done"); use it on one button at most. Selected wins over it. */
    public KitButton setPrimary(boolean primary) {
        this.primary = primary;
        return this;
    }

    public KitButton setOnScroll(@Nullable IntConsumer onScroll) {
        this.onScroll = onScroll;
        return this;
    }

    protected GuiKitTheme theme() {
        return themeSupplier.get();
    }

    @Override
    protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        GuiKitTheme theme = theme();
        paintFace(gg, theme, this, selected, primary);
        boolean hot = isHot(this);
        int color = active && primary && !selected ? theme.btnPrimaryText : labelColor(theme, this, selected);
        renderLabel(gg, color, theme.buttonTextYOffset(active, hot));
    }

    /** True while the face is lit: the mouse is over it, or keyboard focus is on it (vanilla's hover-or-focus rule). */
    public static boolean isHot(net.minecraft.client.gui.components.AbstractWidget w) {
        return w.active && (w.isHovered() || (w.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()));
    }

    /** The contrast-checked label colour for a face drawn by {@link #paintFace}. */
    public static int labelColor(GuiKitTheme theme, net.minecraft.client.gui.components.AbstractWidget w, boolean selected) {
        if (!w.active)
            return theme.btnDisabledText;
        return selected ? theme.btnSelectedText : isHot(w) ? theme.btnHoverText : theme.btnText;
    }

    /**
     * The button face of any button-shaped widget, so widgets that cannot extend {@link KitButton} (the owo ones) look exactly
     * the same. A selected button stands lit in AE2's light-blue selection face, a hovered or keyboard-focused one is lighter
     * and pressed 1 px.
     */
    public static void paintFace(GuiGraphics gg, GuiKitTheme theme, net.minecraft.client.gui.components.AbstractWidget w,
                                 boolean selected) {
        theme.drawButtonBg(gg, w.getX(), w.getY(), w.getWidth(), w.getHeight(), w.active, isHot(w), selected);
    }

    /** The same for a button that may be the screen's main action; its label takes {@link GuiKitTheme#btnPrimaryText}. */
    public static void paintFace(GuiGraphics gg, GuiKitTheme theme, net.minecraft.client.gui.components.AbstractWidget w,
                                 boolean selected, boolean primary) {
        if (primary && !selected)
            theme.drawPrimaryButton(gg, w.getX(), w.getY(), w.getWidth(), w.getHeight(), w.active, isHot(w));
        else
            paintFace(gg, theme, w, selected);
    }

    /** A centred label on a button face drawn by {@link #paintFace}: contrast-checked colour, no shadow. */
    public static void paintLabel(GuiGraphics gg, GuiKitTheme theme, net.minecraft.client.gui.components.AbstractWidget w, Component msg) {
        paintLabel(gg, theme, w, msg, false);
    }

    /** {@link #paintLabel(GuiGraphics, GuiKitTheme, net.minecraft.client.gui.components.AbstractWidget, Component)} on a selected face. */
    public static void paintLabel(GuiGraphics gg, GuiKitTheme theme, net.minecraft.client.gui.components.AbstractWidget w, Component msg,
                                  boolean selected) {
        int color = labelColor(theme, w, selected);
        int yOff = theme.buttonTextYOffset(w.active, isHot(w));
        Font font = Minecraft.getInstance().font;
        int startX = w.getX() + Math.max(3, (w.getWidth() - font.width(msg)) / 2);
        GuiKitTheme.drawClippedText(gg, font, msg, startX, w.getX() + w.getWidth() - 3, w.getY() + (w.getHeight() - 7) / 2 + yOff, color, false);
    }

    protected void renderLabel(GuiGraphics gg, int color, int yOff) {
        GuiKitTheme theme = theme();
        Font font = Minecraft.getInstance().font;
        Component msg = getMessage();
        int textW = font.width(msg);
        int iconW = crosshairIcon ? 10 : 0;
        int totalW = iconW + textW;
        int startX = getX() + Math.max(3, (width - totalW) / 2);
        int textY = getY() + (height - 7) / 2 + yOff;
        if (crosshairIcon)
            drawCrosshair(gg, startX, textY, color);
        GuiKitTheme.drawClippedText(gg, font, msg, startX + iconW, getX() + width - 3, textY, color, false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!active || !isHovered() || onScroll == null)
            return false;
        int dir = scrollY > 0 ? 1 : (scrollY < 0 ? -1 : 0);
        if (dir == 0)
            return false;
        onScroll.accept(dir);
        return true;
    }

    private static void drawCrosshair(GuiGraphics gg, int x, int y, int color) {
        // 7x7 crisp pixel-art target reticle
        gg.fill(x + 3, y, x + 4, y + 2, color);
        gg.fill(x + 3, y + 5, x + 4, y + 7, color);
        gg.fill(x, y + 3, x + 2, y + 4, color);
        gg.fill(x + 5, y + 3, x + 7, y + 4, color);
        gg.fill(x + 1, y + 1, x + 2, y + 2, color);
        gg.fill(x + 5, y + 1, x + 6, y + 2, color);
        gg.fill(x + 1, y + 5, x + 2, y + 6, color);
        gg.fill(x + 5, y + 5, x + 6, y + 6, color);
        gg.fill(x + 3, y + 3, x + 4, y + 4, color);
    }
}
