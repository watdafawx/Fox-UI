package io.github.watdafawx.foxui.layout;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * One line of text that is asked for every frame, so a changing number needs no new layout. It does not wrap: what does not fit
 * ends in an ellipsis. Its width comes from its sizing, not from the text.
 */
public class Label extends Node {
    private final Supplier<String> text;
    private final IntSupplier color;

    public Label(Size horizontal, Supplier<String> text, IntSupplier color) {
        super(horizontal, Size.content());
        this.text = text;
        this.color = color;
    }

    @Override
    protected int contentHeight(int width, int available) {
        return Minecraft.getInstance().font.lineHeight;
    }

    @Override
    protected void draw(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        var font = Minecraft.getInstance().font;
        String shown = text.get();
        int room = width() - padding.width();
        if (font.width(shown) > room)
            shown = font.plainSubstrByWidth(shown, Math.max(0, room - font.width("…"))) + "…";
        gg.drawString(font, shown, x() + padding.left(), y() + padding.top(), color.getAsInt(), false);
    }
}
