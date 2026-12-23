package io.github.watdafawx.foxui.layout;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;

/** A vanilla or kit widget placed by the layout. It keeps its own drawing, input, tooltip, focus and narration. */
public class Widget<W extends AbstractWidget> extends Node {
    private final W widget;
    private final int naturalWidth, naturalHeight;

    public Widget(W widget) {
        this.widget = widget;
        this.naturalWidth = widget.getWidth();
        this.naturalHeight = widget.getHeight();
    }

    public Widget(W widget, Size horizontal, Size vertical) {
        this(widget);
        sizing(horizontal, vertical);
    }

    public W widget() {
        return widget;
    }

    @Override
    protected int contentWidth(int available) {
        return naturalWidth;
    }

    @Override
    protected int contentHeight(int width, int available) {
        return naturalHeight;
    }

    @Override
    protected void arrangeContent(int x, int y, int width, int height) {
        widget.setX(x);
        widget.setY(y);
        widget.setSize(width, height);
    }

    @Override
    protected void draw(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        widget.render(gg, mouseX, mouseY, partialTick);
    }
}
