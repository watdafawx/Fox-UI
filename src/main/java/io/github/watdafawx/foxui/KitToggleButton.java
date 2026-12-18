package io.github.watdafawx.foxui;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * AE2-styled toggle button: left-aligned label + right-aligned 12 px backlit ON/OFF status pill.
 * The pill uses the theme's AE2 switch colours: ON is the light-blue selection face, OFF the sunken field (dimmed when inactive).
 */
public class KitToggleButton extends KitButton {
    private static final Component DEFAULT_ON = Component.translatable("options.on");
    private static final Component DEFAULT_OFF = Component.translatable("options.off");

    private final Component shortLabel;
    private final BooleanSupplier state;
    private final Component onWord;
    private final Component offWord;
    private boolean warnWhenOff;

    public KitToggleButton(Supplier<GuiKitTheme> themeSupplier, int x, int y, int w, int h,
                           Component shortLabel, BooleanSupplier state, OnPress onPress) {
        this(themeSupplier, x, y, w, h, shortLabel, state, DEFAULT_ON, DEFAULT_OFF, onPress);
    }

    public KitToggleButton(Supplier<GuiKitTheme> themeSupplier, int x, int y, int w, int h,
                           Component shortLabel, BooleanSupplier state,
                           Component onWord, Component offWord, OnPress onPress) {
        super(themeSupplier, x, y, w, h, shortLabel, false, onPress);
        this.shortLabel = shortLabel;
        this.state = state;
        this.onWord = onWord;
        this.offWord = offWord;
    }

    public KitToggleButton setWarnWhenOff(boolean warnWhenOff) {
        this.warnWhenOff = warnWhenOff;
        return this;
    }

    @Override
    protected void renderLabel(GuiGraphics gg, int color, int yOff) {
        GuiKitTheme theme = theme();
        Font font = Minecraft.getInstance().font;
        boolean on = state.getAsBoolean();
        Component stateWord = on ? onWord : offWord;
        int pillW = Math.max(24, Math.max(font.width(onWord), font.width(offWord)) + 6);
        int pillH = Math.min(12, Math.max(10, height - 4));
        int pillX = getX() + width - pillW - 6; // same 6 px inset as the label on the left
        int pillY = getY() + (height - pillH) / 2 + yOff;

        // A setting that should be on reads in AE2's error colour while it is off (AE2 flags problems in text, never with a frame).
        if (active && warnWhenOff && !on && !isHot(this))
            color = GuiKitTheme.ensureContrast(theme.error, theme.btnBg, 4.5);
        int labelX = getX() + 6;
        int labelY = getY() + (height - 7) / 2 + yOff;
        GuiKitTheme.drawClippedText(gg, font, shortLabel, labelX, pillX - 4, labelY, color, theme.btnShadow);

        int pillBg = !active ? theme.pillDisBg : (on ? theme.pillOnBg : theme.pillOffBg);
        int pillBorder = !active ? theme.pillDisBorder : (on ? theme.pillOnBorder : theme.pillOffBorder);
        int pillText = !active
                ? (on ? theme.pillDisOnText : theme.pillDisOffText)
                : (on ? theme.pillOnText : theme.pillOffText);

        gg.fill(pillX, pillY, pillX + pillW, pillY + pillH, pillBorder);
        gg.fill(pillX + 1, pillY + 1, pillX + pillW - 1, pillY + pillH - 1, pillBg);
        int sw = font.width(stateWord);
        gg.drawString(font, stateWord, pillX + (pillW - sw) / 2, pillY + (pillH - 7) / 2, pillText, false);
    }
}
