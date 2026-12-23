package io.github.watdafawx.foxui.layout;

import java.util.List;
import java.util.function.IntSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A label without drop shadow that wraps to the width it gets. The colour is asked every frame, so it follows the theme. */
public class Text extends Node {
    private final IntSupplier color;
    private Component text;
    private int maxWidth = Integer.MAX_VALUE;
    private List<FormattedCharSequence> lines = List.of();

    public Text(Component text, IntSupplier color) {
        this.text = text;
        this.color = color;
    }

    public Text text(Component text) {
        this.text = text;
        invalidate();
        return this;
    }

    public Text maxWidth(int pixels) {
        this.maxWidth = pixels;
        invalidate();
        return this;
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    private List<FormattedCharSequence> split(int width) {
        return font().split(text, Math.max(1, Math.min(width, maxWidth)));
    }

    @Override
    protected int contentWidth(int available) {
        return split(available).stream().mapToInt(font()::width).max().orElse(0);
    }

    @Override
    protected int contentHeight(int width, int available) {
        return split(width).size() * font().lineHeight;
    }

    @Override
    protected void arrangeContent(int x, int y, int width, int height) {
        lines = split(width);
    }

    @Override
    protected void draw(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        int y = y() + padding.top();
        for (FormattedCharSequence line : lines) {
            gg.drawString(font(), line, x() + padding.left(), y, color.getAsInt(), false);
            y += font().lineHeight;
        }
    }
}
