package io.github.watdafawx.foxui;

import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * One entry of an icon rail (see {@link KitRail}): a switchable thing shown as an icon, optionally with its name beside it. It
 * is drawn as an ordinary kit button, so it reads as one while idle. Hover presses the plate, the selected one stands lit with a bar on the edge that faces the content, a disabled one is flat, and
 * keyboard focus (never mouse focus) draws the kit's focus ring. Always give it a tooltip: it is also the narration text.
 * Since 1.2.1.
 */
public class KitRailButton extends Button {
    /** Draws the icon in a 16 x 16 cell whose top-left is the origin of the current pose. */
    @FunctionalInterface
    public interface IconPainter {
        void paint(GuiGraphics gg, GuiKitTheme theme, int color);
    }

    private final Supplier<GuiKitTheme> themeSupplier;
    private final IconPainter icon;
    private boolean selected;
    private boolean showLabel;
    private int zebra;
    private KitRail.Edge edge = KitRail.Edge.RIGHT;

    public KitRailButton(Supplier<GuiKitTheme> themeSupplier, int x, int y, int w, int h, Component label, Component tooltip,
                         IconPainter icon, OnPress onPress) {
        super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
        this.themeSupplier = themeSupplier;
        this.icon = icon;
        setTooltip(Tooltip.create(tooltip));
    }

    /** A rail button showing an item stack. */
    public static KitRailButton item(Supplier<GuiKitTheme> theme, int x, int y, int w, int h, ItemStack stack, Component label,
                                     Component tooltip, OnPress onPress) {
        return new KitRailButton(theme, x, y, w, h, label, tooltip, (gg, t, c) -> gg.renderItem(stack, 0, 0), onPress);
    }

    /** A rail button showing one kit icon, tinted with the plate's label colour. */
    public static KitRailButton icon(Supplier<GuiKitTheme> theme, int x, int y, int w, int h, KitSprites.Icon icon, Component label,
                                     Component tooltip, OnPress onPress) {
        return new KitRailButton(theme, x, y, w, h, label, tooltip, (gg, t, c) -> KitSprites.drawIcon(gg, t, icon, 0, 0, c), onPress);
    }

    public KitRailButton setSelected(boolean selected) {
        this.selected = selected;
        return this;
    }

    public boolean isSelected() {
        return selected;
    }

    /** Draws the label to the right of the icon; use it in a wide (vertical) rail. */
    public KitRailButton setShowLabel(boolean showLabel) {
        this.showLabel = showLabel;
        return this;
    }

    /** Set by {@link KitRail#add}. */
    KitRailButton place(int zebra, KitRail.Edge edge) {
        this.zebra = zebra;
        this.edge = edge;
        return this;
    }

    @Override
    protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        GuiKitTheme t = themeSupplier.get();
        GuiKitTheme.KeyState state = !active ? GuiKitTheme.KeyState.DISABLED
                : selected ? GuiKitTheme.KeyState.SELECTED
                : isHovered() ? GuiKitTheme.KeyState.HOVER : GuiKitTheme.KeyState.REST;
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        t.drawRailPlate(gg, x, y, w, h, zebra, state, edge);

        int color = t.railText(zebra, state);
        // The 16 px icon is squeezed only when the plate is too short for it (its frame takes 1 px each side).
        float scale = Math.min(1F, (Math.min(w, h) - 2) / 16F);
        float ix = showLabel ? x + 4 : x + (w - 16 * scale) / 2F;
        float iy = y + (h - 16 * scale) / 2F;
        gg.pose().pushPose();
        gg.pose().translate(ix, iy, 0);
        gg.pose().scale(scale, scale, 1);
        icon.paint(gg, t, color);
        gg.pose().popPose();
        if (state == GuiKitTheme.KeyState.DISABLED)
            gg.fill(RenderType.guiOverlay(), x + 1, y + 1, x + w - 1, y + h - 1, 0x88000000 | (t.btnDisabledBg & 0xFFFFFF));

        if (showLabel) {
            Font font = Minecraft.getInstance().font;
            GuiKitTheme.drawClippedText(gg, font, getMessage(), x + 24, x + w - 4, y + (h - 7) / 2, color, false);
        }
        if (active && isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard())
            gg.renderOutline(x, y, w, h, t.focusRing);
    }
}
