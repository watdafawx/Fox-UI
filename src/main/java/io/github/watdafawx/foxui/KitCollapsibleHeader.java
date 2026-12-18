package io.github.watdafawx.foxui;

import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * The clickable bar over a collapsible section: a {@link KitSprites.Icon#CHEVRON_DOWN} (open) or
 * {@link KitSprites.Icon#CHEVRON_RIGHT} (folded) chevron, then the label. Click, Space or Enter flips it and tells the listener the
 * new state; {@link #setExpanded} syncs from the model without calling back.
 *
 * <p>{@link #paint} is public so other UI toolkits (owo) can draw the same bar.
 */
public class KitCollapsibleHeader extends AbstractButton {
    private final Supplier<GuiKitTheme> themeSupplier;
    private final Consumer<Boolean> onToggle;
    private boolean expanded;

    public KitCollapsibleHeader(Supplier<GuiKitTheme> themeSupplier, int x, int y, int w, int h, Component label, boolean expanded,
                                Consumer<Boolean> onToggle) {
        super(x, y, w, h, label);
        this.themeSupplier = themeSupplier;
        this.expanded = expanded;
        this.onToggle = onToggle;
    }

    public boolean isExpanded() {
        return expanded;
    }

    /** Sets the state without calling the listener. */
    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
    }

    @Override
    public void onPress() {
        expanded = !expanded;
        onToggle.accept(expanded);
    }

    @Override
    protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        boolean hot = active && (isHovered() || (isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()));
        paint(gg, themeSupplier.get(), getX(), getY(), width, height, getMessage(), expanded, hot, active);
    }

    /** Draws a header bar: a row-coloured band (lit when {@code hot}), the chevron and the label, a divider along the bottom. */
    public static void paint(GuiGraphics gg, GuiKitTheme t, int x, int y, int w, int h, Component label, boolean expanded,
                             boolean hot, boolean active) {
        gg.fill(x, y, x + w, y + h - 1, hot ? t.rowHoverFill : t.rowFill);
        gg.fill(x, y + h - 1, x + w, y + h, t.dividerDark);
        int color = active ? t.rowText : t.rowMuted;
        KitSprites.drawIcon(gg, t, expanded ? KitSprites.Icon.CHEVRON_DOWN : KitSprites.Icon.CHEVRON_RIGHT, x, y + (h - 1 - 16) / 2, color);
        Font font = Minecraft.getInstance().font;
        GuiKitTheme.drawClippedText(gg, font, label, x + 15, x + w - 3, y + (h - 1 - 7) / 2, color, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
