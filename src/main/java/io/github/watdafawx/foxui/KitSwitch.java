package io.github.watdafawx.foxui;

import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * AE2's 22x12 sliding switch (the "checkbox" sprites in AE2's {@code checkbox.png}) with an optional label to its right.
 * Click, Space/Enter on focus, or {@link #setOn} flips it. Off AE2 it is drawn procedurally in the same geometry ({@link GuiKitTheme#drawSwitch}).
 */
public class KitSwitch extends AbstractButton {
    public static final int W = 22;
    public static final int H = 12;

    private final Supplier<GuiKitTheme> themeSupplier;
    private final Component label;
    private final Consumer<Boolean> onToggle;
    private boolean on;

    public KitSwitch(Supplier<GuiKitTheme> themeSupplier, int x, int y, Component label, boolean on, Consumer<Boolean> onToggle) {
        super(x, y, W + (label.getString().isEmpty() ? 0 : 4 + Minecraft.getInstance().font.width(label)), H, label);
        this.themeSupplier = themeSupplier;
        this.label = label;
        this.on = on;
        this.onToggle = onToggle;
    }

    public boolean isOn() {
        return on;
    }

    /** Sets the state without calling the toggle listener (for syncing from the model). */
    public void setOn(boolean on) {
        this.on = on;
    }

    @Override
    public void onPress() {
        on = !on;
        onToggle.accept(on);
    }

    @Override
    protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        GuiKitTheme t = themeSupplier.get();
        int x = getX();
        int y = getY() + (height - H) / 2;
        boolean hot = active && (isHovered() || (isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()));

        paint(gg, t, x, y, on, hot, active);

        if (!label.getString().isEmpty()) {
            int color = active ? t.text : t.muted;
            GuiKitTheme.drawClippedText(gg, Minecraft.getInstance().font, label, x + W + 4, getX() + width, getY() + (height - 7) / 2, color, false);
        }
    }

    /** Draws the 22x12 switch at {@code (x, y)}; the owo screens draw theirs through this too. */
    public static void paint(GuiGraphics gg, GuiKitTheme t, int x, int y, boolean on, boolean hot, boolean active) {
        if (t.skin == GuiKitTheme.Skin.AE2_TEXTURES)
            gg.blit(KitSprites.CHECKBOX, x, y, W, H, hot ? 22 : 0, on ? 40 : 28, W, H, 64, 64);
        else
            t.drawSwitch(gg, x, y, on, hot, active);
        // Washed out towards the panel; on glass, where a veil would show round the shape, it is drawn fainter instead.
        if (!active && !t.glass)
            gg.fill(x, y, x + W, y + H, (0x80 << 24) | (t.panelBg & 0xFFFFFF));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
