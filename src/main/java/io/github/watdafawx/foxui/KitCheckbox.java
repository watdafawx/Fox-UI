package io.github.watdafawx.foxui;

import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * AE2's 14x14 tick box (the sprites AE2 uses for radio buttons in {@code checkbox.png}) with a label to its right.
 * Use {@link KitSwitch} for a setting that is on or off, this for an item you tick in a list or form.
 */
public class KitCheckbox extends AbstractButton {
    public static final int SIZE = 14;

    private final Supplier<GuiKitTheme> themeSupplier;
    private final Component label;
    private final Consumer<Boolean> onToggle;
    private boolean checked;

    public KitCheckbox(Supplier<GuiKitTheme> themeSupplier, int x, int y, Component label, boolean checked, Consumer<Boolean> onToggle) {
        super(x, y, SIZE + (label.getString().isEmpty() ? 0 : 4 + Minecraft.getInstance().font.width(label)), SIZE, label);
        this.themeSupplier = themeSupplier;
        this.label = label;
        this.checked = checked;
        this.onToggle = onToggle;
    }

    public boolean isChecked() {
        return checked;
    }

    /** Sets the state without calling the toggle listener (for syncing from the model). */
    public void setChecked(boolean checked) {
        this.checked = checked;
    }

    @Override
    public void onPress() {
        checked = !checked;
        onToggle.accept(checked);
    }

    @Override
    protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        GuiKitTheme t = themeSupplier.get();
        int x = getX();
        int y = getY() + (height - SIZE) / 2;
        boolean hot = active && (isHovered() || (isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()));

        paint(gg, t, x, y, checked, hot, active);

        if (!label.getString().isEmpty()) {
            int color = active ? t.text : t.muted;
            GuiKitTheme.drawClippedText(gg, Minecraft.getInstance().font, label, x + SIZE + 4, getX() + width, getY() + (height - 7) / 2, color, false);
        }
    }

    /** Draws the 14x14 tick box at {@code (x, y)}; shared with the owo screens. */
    public static void paint(GuiGraphics gg, GuiKitTheme t, int x, int y, boolean checked, boolean hot, boolean active) {
        if (t.skin == GuiKitTheme.Skin.AE2_TEXTURES) {
            // AE2 marks a ticked box with a dash; its empty selected sprite is blue enough, so the box is drawn and ticked here.
            if (checked)
                t.drawTickBox(gg, x, y, true, hot, active);
            else
                gg.blit(KitSprites.CHECKBOX, x, y, SIZE, SIZE, hot ? 42 : 28, 0, SIZE, SIZE, 64, 64);
        } else {
            t.drawTickBox(gg, x, y, checked, hot, active);
        }
        // Washed out towards the panel; on glass, where a veil would show round the shape, it is drawn fainter instead.
        if (!active && !t.glass)
            gg.fill(x, y, x + SIZE, y + SIZE, (0x80 << 24) | (t.panelBg & 0xFFFFFF));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
