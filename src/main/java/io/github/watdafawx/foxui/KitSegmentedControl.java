package io.github.watdafawx.foxui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * A connected strip of mutually exclusive choices (tabs, tools, modes): equal-width AE2 keys sharing their 1 px outlines, the
 * picked one standing in AE2's light-blue selection face (washed out while disabled). Each segment shows a label, an icon, or both.
 * Click picks; Left/Right move the pick while focused. {@link #setSelected} syncs from the model without calling back.
 *
 * <p>{@link #paint} and {@link #segmentAt} are public so other UI toolkits (owo) can draw and hit-test the same strip.
 */
public class KitSegmentedControl extends AbstractWidget {
    /** Horizontal room around a segment's content, used by {@link #preferredWidth}. */
    public static final int PAD = 6;

    private final Supplier<GuiKitTheme> themeSupplier;
    private final List<Component> labels;
    private final List<KitSprites.Icon> icons = new ArrayList<>();
    private final IntConsumer onSelect;
    private int selected;

    public KitSegmentedControl(Supplier<GuiKitTheme> themeSupplier, int x, int y, int w, int h, List<Component> labels,
                               int selected, IntConsumer onSelect) {
        super(x, y, w, h, labels.isEmpty() ? Component.empty() : labels.get(Math.max(0, Math.min(labels.size() - 1, selected))));
        this.themeSupplier = themeSupplier;
        this.labels = List.copyOf(labels);
        this.selected = selected;
        this.onSelect = onSelect;
    }

    /** Icons per segment (same order as the labels; {@code null} for none). An empty label then shows the icon alone. */
    public KitSegmentedControl icons(List<KitSprites.Icon> icons) {
        this.icons.clear();
        this.icons.addAll(icons);
        return this;
    }

    public int selected() {
        return selected;
    }

    public int count() {
        return labels.size();
    }

    /** Sets the pick without calling the listener. */
    public void setSelected(int index) {
        this.selected = index;
        if (index >= 0 && index < labels.size())
            setMessage(labels.get(index));
    }

    private void pick(int index) {
        if (index < 0 || index >= labels.size() || index == selected)
            return;
        setSelected(index);
        onSelect.accept(index);
    }

    /** Width that fits every segment's content at the same width: {@code n * (widest content + 2 * PAD)} plus the edges. */
    public static int preferredWidth(Font font, List<Component> labels, @Nullable List<KitSprites.Icon> icons) {
        int widest = 0;
        for (int i = 0; i < labels.size(); i++)
            widest = Math.max(widest, contentWidth(font, labels.get(i), iconAt(icons, i)));
        return labels.size() * (widest + 2 * PAD) + 2;
    }

    private static int contentWidth(Font font, Component label, @Nullable KitSprites.Icon icon) {
        int text = label.getString().isEmpty() ? 0 : font.width(label);
        int iconW = icon == null ? 0 : (text > 0 ? 14 : 12);
        return iconW + text;
    }

    private static @Nullable KitSprites.Icon iconAt(@Nullable List<KitSprites.Icon> icons, int i) {
        return icons == null || i >= icons.size() ? null : icons.get(i);
    }

    /** Left x of segment {@code i} of {@code n} in a strip at {@code x}, {@code w} wide ({@code i = n} gives the right end). */
    public static int segmentX(int x, int w, int n, int i) {
        return x + 1 + (w - 2) * i / Math.max(1, n);
    }

    /** The segment under {@code mouseX}, or -1. */
    public static int segmentAt(int x, int w, int n, double mouseX) {
        if (n <= 0 || mouseX < x || mouseX >= x + w)
            return -1;
        for (int i = 0; i < n; i++)
            if (mouseX < segmentX(x, w, n, i + 1))
                return i;
        return n - 1;
    }

    @Override
    protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        int hovered = active && isHovered() ? segmentAt(getX(), width, labels.size(), mouseX) : -1;
        paint(gg, themeSupplier.get(), getX(), getY(), width, height, labels, icons, selected, hovered, active);
        if (active && isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard())
            gg.renderOutline(getX(), getY(), width, height, themeSupplier.get().focusRing);
    }

    /** Draws a segmented strip. {@code hovered} is the segment under the mouse (-1 for none). */
    public static void paint(GuiGraphics gg, GuiKitTheme t, int x, int y, int w, int h, List<Component> labels,
                             @Nullable List<KitSprites.Icon> icons, int selected, int hovered, boolean active) {
        int n = labels.size();
        if (n == 0 || w < 4 || h < 4)
            return;
        Font font = Minecraft.getInstance().font;
        if (t.glass) {
            int[] bounds = new int[n + 1];
            for (int i = 0; i <= n; i++)
                bounds[i] = segmentX(x, w, n, i);
            t.drawGlassStrip(gg, y, h, bounds, selected, hovered, active);
        }
        for (int i = 0; i < n; i++) {
            int x0 = segmentX(x, w, n, i);
            int x1 = segmentX(x, w, n, i + 1);
            boolean sel = i == selected;
            boolean hov = active && i == hovered && !sel;
            // Off glass each segment is an AE2 key sharing its 1 px outline with its neighbours: the picked one stands lit in the
            // light-blue selection face, the hovered one is that face pressed 1 px (AE2's focused vs hovered toolbar button).
            GuiKitTheme.KeyState state = !active ? GuiKitTheme.KeyState.DISABLED
                    : sel ? GuiKitTheme.KeyState.SELECTED : hov ? GuiKitTheme.KeyState.HOVER : GuiKitTheme.KeyState.REST;
            if (!t.glass && !active && sel) {
                t.drawMutedSelectedKey(gg, x0 - 1, y, x1 - x0 + 2, h);
            } else if (!t.glass) {
                if (state == GuiKitTheme.KeyState.HOVER)
                    gg.fill(x0 - 1, y, x1 + 1, y + 1, t.edge);
                t.drawKey(gg, x0 - 1, y, x1 - x0 + 2, h, state);
            }

            int color = !active ? (sel ? t.segmentDisabledSelectedText() : t.btnDisabledText) : sel || hov ? t.btnHoverText : t.btnText;
            Component label = labels.get(i);
            KitSprites.Icon icon = iconAt(icons, i);
            int cw = contentWidth(font, label, icon);
            int cx = Math.max(x0 + 2, x0 + (x1 - x0 - cw) / 2);
            // Text centres on the lit surface, like a kit button: 1 px up, except on the pressed (hovered) key.
            int textY = y + (h - 7) / 2 + t.buttonTextYOffset(active, hov);
            if (icon != null) {
                KitSprites.drawIcon(gg, t, icon, cx - 2, y + (h - 16) / 2 + t.buttonTextYOffset(active, hov), color);
                cx += label.getString().isEmpty() ? 12 : 14;
            }
            if (!label.getString().isEmpty())
                GuiKitTheme.drawClippedText(gg, font, label, cx, x1 - 2, textY, color, false);
        }
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        pick(segmentAt(getX(), width, labels.size(), mouseX));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!active || !visible || !isFocused())
            return false;
        if (keyCode == GLFW.GLFW_KEY_LEFT && selected > 0) {
            pick(selected - 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT && selected < labels.size() - 1) {
            pick(selected + 1);
            return true;
        }
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, createNarrationMessage());
    }
}
